package org.example.infrastructure;

import io.grpc.StatusRuntimeException;
import java.util.concurrent.TimeUnit;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.example.application.OrderPorts.Catalog;
import org.example.application.OrderPorts.MenuItem;
import org.example.grpc.*;
import org.example.support.UseCaseException;
import org.springframework.stereotype.Component;

import static org.example.support.UseCaseException.Kind.*;

@Component
public class CatalogGrpcClient implements Catalog {
    @GrpcClient("catalog-service")
    private CatalogServiceGrpc.CatalogServiceBlockingStub catalog;

    public boolean restaurantActive(long id) {
        try {
            return catalog.withDeadlineAfter(2, TimeUnit.SECONDS)
                .getRestaurantInfo(RestaurantRequest.newBuilder().setRestaurantId(id).build()).getIsActive();
        } catch (StatusRuntimeException e) {
            throw translate(e, "Restaurant");
        }
    }

    public MenuItem getItem(long id) {
        try {
            var item = catalog.withDeadlineAfter(2, TimeUnit.SECONDS)
                .getMenuItemInfo(MenuItemRequest.newBuilder().setMenuItemId(id).build());
            return new MenuItem(item.getId(), item.getRestaurantId(), item.getName(), item.getPrice());
        } catch (StatusRuntimeException e) {
            throw translate(e, "Menu item");
        }
    }

    private UseCaseException translate(StatusRuntimeException e, String resource) {
        return switch (e.getStatus().getCode()) {
            case NOT_FOUND -> new UseCaseException(NOT_FOUND, resource + " not found");
            default -> new UseCaseException(UNAVAILABLE, "Catalog is currently unavailable");
        };
    }
}
