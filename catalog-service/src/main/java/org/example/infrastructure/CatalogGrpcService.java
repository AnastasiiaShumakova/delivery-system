package org.example.infrastructure;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.example.application.CatalogQuery;
import org.example.grpc.*;
import org.example.support.UseCaseException;

@GrpcService
public class CatalogGrpcService extends CatalogServiceGrpc.CatalogServiceImplBase {
    private final CatalogQuery catalog;

    public CatalogGrpcService(CatalogQuery catalog) { this.catalog = catalog; }

    @Override
    public void getRestaurantInfo(RestaurantRequest request, StreamObserver<RestaurantResponse> response) {
        try {
            var restaurant = catalog.restaurant(request.getRestaurantId());
            response.onNext(RestaurantResponse.newBuilder().setId(restaurant.id()).setName(restaurant.name())
                .setAddress(restaurant.address()).setIsActive(restaurant.active()).build());
            response.onCompleted();
        } catch (UseCaseException e) {
            response.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void getMenuItemInfo(MenuItemRequest request, StreamObserver<MenuItemResponse> response) {
        try {
            var item = catalog.item(request.getMenuItemId());
            response.onNext(MenuItemResponse.newBuilder().setId(item.id()).setName(item.name())
                .setPrice(item.price()).setRestaurantId(item.restaurantId()).build());
            response.onCompleted();
        } catch (UseCaseException e) {
            response.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
        }
    }
}
