# Requires PowerShell 7 and an already running docker compose stack.
[CmdletBinding()]
param(
    [string]$BaseUrl = 'http://127.0.0.1',
    [string]$AdminUsername = 'admin',
    [Parameter(Mandatory)]
    [string]$AdminPassword
)
$ErrorActionPreference = 'Stop'

function Invoke-Api {
    param([int]$Port, [string]$Path, [string]$Method = 'GET', $Body = $null,
          [string]$Token = '', [int]$Expected = 200)
    $arguments = @{
        Uri = "${BaseUrl}:${Port}$Path"
        Method = $Method
        SkipHttpErrorCheck = $true
        TimeoutSec = 10
    }
    if ($Token) { $arguments.Headers = @{ Authorization = "Bearer $Token" } }
    if ($null -ne $Body) {
        $arguments.ContentType = 'application/json'
        $arguments.Body = ConvertTo-Json -InputObject $Body -Compress
    }
    $response = Invoke-WebRequest @arguments
    $content = if ($response.Content -is [byte[]]) {
        [System.Text.Encoding]::UTF8.GetString($response.Content)
    } else {
        $response.Content
    }
    if ([int]$response.StatusCode -ne $Expected) {
        throw "$Method $Port$Path expected HTTP $Expected, got $($response.StatusCode): $content"
    }
    if ($response.Headers['Content-Type'] -match 'json') {
        return ConvertFrom-Json -InputObject $content -NoEnumerate
    }
    return $content
}

function Wait-Order {
    param([long]$OrderId, [string]$Status, [string]$Token)
    $deadline = [DateTime]::UtcNow.AddSeconds(60)
    do {
        $order = Invoke-Api 8083 "/api/orders/$OrderId" -Token $Token
        if ($order.status -eq $Status) { return $order }
        if ($order.status -in @('CANCELLED', 'DELIVERED')) {
            throw "Order $OrderId reached $($order.status), expected $Status."
        }
        Start-Sleep -Milliseconds 350
    } while ([DateTime]::UtcNow -lt $deadline)
    throw "Order $OrderId timed out waiting for $Status. Last status: $($order.status)."
}

$credentials = @{ username = 'smoke_' + [guid]::NewGuid().ToString('N'); password = 'smoke-' + [guid]::NewGuid().ToString('N') }
$other = @{ username = 'smoke_' + [guid]::NewGuid().ToString('N'); password = 'smoke-' + [guid]::NewGuid().ToString('N') }
Invoke-Api 8082 '/api/auth/register' POST $credentials | Out-Null
Invoke-Api 8082 '/api/auth/register' POST $other | Out-Null
$customerToken = Invoke-Api 8082 '/api/auth/login' POST $credentials
$otherToken = Invoke-Api 8082 '/api/auth/login' POST $other
$adminToken = Invoke-Api 8082 '/api/auth/login' POST @{ username = $AdminUsername; password = $AdminPassword }
$profile = Invoke-Api 8082 '/api/auth/me' -Token $customerToken
Invoke-Api 8082 '/api/auth/me' -Token $customerToken | Out-Null
if ($profile.username -ne $credentials.username -or $profile.role -ne 'USER') { throw 'Incorrect user profile.' }
Invoke-Api 8082 '/api/auth/addresses' POST @{ label = 'Home'; address = 'Test Street 12' } $customerToken 201 | Out-Null
$addresses = Invoke-Api 8082 '/api/auth/addresses' -Token $customerToken
$otherAddresses = Invoke-Api 8082 '/api/auth/addresses' -Token $otherToken
if (@($addresses).Count -ne 1 -or @($otherAddresses).Count -ne 0) { throw 'Address ownership failed.' }

Invoke-Api 8083 '/api/orders/1' -Expected 401 | Out-Null
$parts = $customerToken.Split('.')
$replacement = if ($parts[2][0] -eq 'A') { 'B' } else { 'A' }
$parts[2] = $replacement + $parts[2].Substring(1)
Invoke-Api 8083 '/api/orders/1' -Token ($parts -join '.') -Expected 401 | Out-Null
Invoke-Api 8084 '/api/delivery/couriers' POST @{ name = 'Forbidden' } $customerToken 403 | Out-Null
Write-Output 'PASS JWT signature, role checks and address ownership'

$restaurants = Invoke-Api 8081 '/api/catalog/restaurants'
$restaurant = $restaurants.Where({ $_.active }, 'First') | Select-Object -First 1
if (!$restaurant) { throw 'No active restaurant is available.' }
$menu = Invoke-Api 8081 "/api/catalog/restaurants/$($restaurant.id)/menu"
$item = if ($menu.Count -gt 0) { $menu[0] }
if (!$item) { throw 'No menu item is available.' }
$courier = Invoke-Api 8084 '/api/delivery/couriers' POST @{ name = 'Smoke Test Courier' } $adminToken 201
Invoke-Api 8084 "/api/delivery/couriers/$($courier.id)/locations" POST @{ latitude = 51.53; longitude = 46.03 } $adminToken 201 | Out-Null

$request = @{
    restaurantId = $restaurant.id
    menuItemId = $item.id
    quantity = 1
    courierId = $courier.id
    deliveryAddress = 'Test Street 12'
}
$order = Invoke-Api 8083 '/api/orders' POST $request $customerToken 202
Wait-Order $order.id 'CONFIRMED' $customerToken | Out-Null
$payment = Invoke-Api 8085 "/api/payments/orders/$($order.id)" -Token $customerToken
$delivery = Invoke-Api 8084 "/api/delivery/orders/$($order.id)" -Token $customerToken
if ($payment.status -ne 'SUCCESS' -or $payment.amount -ne $item.price -or $delivery.status -ne 'ASSIGNED' -or
    $delivery.courierId -ne $courier.id -or $delivery.address -ne $request.deliveryAddress) {
    throw 'Payment or delivery did not match the confirmed order.'
}
Invoke-Api 8083 "/api/orders/$($order.id)" -Token $otherToken -Expected 404 | Out-Null
Invoke-Api 8085 "/api/payments/orders/$($order.id)" -Token $otherToken -Expected 404 | Out-Null
Invoke-Api 8084 "/api/delivery/orders/$($order.id)" -Token $otherToken -Expected 404 | Out-Null
Write-Output 'PASS REST, gRPC catalog lookup, Kafka assignment and Saga confirmation'

$rejected = Invoke-Api 8083 '/api/orders' POST $request $customerToken 202
$cancelled = Wait-Order $rejected.id 'CANCELLED' $customerToken
$refund = Invoke-Api 8085 "/api/payments/orders/$($rejected.id)" -Token $customerToken
if ($cancelled.reason -ne 'COURIER_UNAVAILABLE' -or $refund.status -ne 'REFUNDED') {
    throw 'Saga failed to refund the rejected delivery.'
}
Invoke-Api 8084 "/api/delivery/orders/$($rejected.id)" -Token $customerToken -Expected 404 | Out-Null
Write-Output 'PASS Saga compensates: courier unavailable, payment refunded, order cancelled'

Invoke-Api 8084 "/api/delivery/orders/$($order.id)/complete" POST $null $adminToken | Out-Null
Invoke-Api 8084 "/api/delivery/orders/$($order.id)/complete" POST $null $adminToken | Out-Null
Wait-Order $order.id 'DELIVERED' $customerToken | Out-Null
$next = Invoke-Api 8083 '/api/orders' POST $request $customerToken 202
Wait-Order $next.id 'CONFIRMED' $customerToken | Out-Null
Invoke-Api 8084 "/api/delivery/orders/$($next.id)/complete" POST $null $adminToken | Out-Null
Wait-Order $next.id 'DELIVERED' $customerToken | Out-Null
Write-Output 'PASS idempotent delivery completion and courier reuse'
