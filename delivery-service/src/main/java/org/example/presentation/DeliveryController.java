package org.example.presentation;

import java.time.Instant;
import org.example.application.DeliveryService;
import org.example.domain.Courier;
import org.example.support.UseCaseException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/delivery")
public class DeliveryController {
    private final DeliveryService service;

    public DeliveryController(DeliveryService service) { this.service = service; }

    @GetMapping("/hello")
    public String hello() { return "Delivery Service is working!"; }

    @PostMapping("/couriers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public Courier createCourier(@RequestBody CourierRequest request) {
        return service.registerCourier(request.name(), request.phone());
    }

    @PostMapping("/couriers/{id}/locations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public LocationView recordLocation(@PathVariable long id, @RequestBody Coordinates coordinates) {
        if (coordinates.latitude() == null || coordinates.longitude() == null) {
            throw new UseCaseException(UseCaseException.Kind.INVALID, "Both coordinates are required");
        }
        var location = service.recordLocation(id, coordinates.latitude(), coordinates.longitude());
        return new LocationView(location.getId(), id, location.getLatitude(), location.getLongitude(), location.getObservedAt());
    }

    @GetMapping("/orders/{orderId}")
    public DeliveryService.DeliveryView get(@PathVariable long orderId, @AuthenticationPrincipal Jwt jwt) {
        return service.get(orderId, Long.parseLong(jwt.getSubject()), "ADMIN".equals(jwt.getClaimAsString("role")));
    }

    @PostMapping("/orders/{orderId}/complete")
    @PreAuthorize("hasRole('ADMIN')")
    public DeliveryService.DeliveryView complete(@PathVariable long orderId) { return service.complete(orderId); }

    public record CourierRequest(String name, String phone) {}
    public record Coordinates(Double latitude, Double longitude) {}
    public record LocationView(long id, long courierId, double latitude, double longitude, Instant observedAt) {}
}
