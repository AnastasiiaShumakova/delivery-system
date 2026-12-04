package org.example.presentation;

public record OrderRequest(Long restaurantId, Long menuItemId, Integer quantity, Long courierId,
                           String deliveryAddress) {}
