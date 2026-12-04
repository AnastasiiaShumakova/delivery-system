package org.example.infrastructure;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.util.List;
import java.util.Optional;
import org.example.application.CatalogQuery;
import org.example.application.CatalogQuery.*;
import org.example.grpc.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogGrpcServiceTest {
    private final Catalog store = mock(Catalog.class);
    private final CatalogQuery query = new CatalogQuery(store);
    private final CatalogGrpcService grpc = new CatalogGrpcService(query);

    @Test
    @SuppressWarnings("unchecked")
    void grpcSharesRestaurantReadModel() {
        when(store.restaurant(1)).thenReturn(Optional.of(new RestaurantView(1, "Kitchen", "Main Street", true)));
        StreamObserver<RestaurantResponse> response = mock(StreamObserver.class);
        grpc.getRestaurantInfo(RestaurantRequest.newBuilder().setRestaurantId(1).build(), response);
        verify(response).onNext(RestaurantResponse.newBuilder().setId(1).setName("Kitchen")
            .setAddress("Main Street").setIsActive(true).build());
        verify(response).onCompleted();
    }

    @Test
    @SuppressWarnings("unchecked")
    void missingMenuItemReturnsGrpcNotFound() {
        when(store.item(99)).thenReturn(Optional.empty());
        StreamObserver<MenuItemResponse> response = mock(StreamObserver.class);
        grpc.getMenuItemInfo(MenuItemRequest.newBuilder().setMenuItemId(99).build(), response);
        verify(response).onError(argThat(error -> Status.fromThrowable(error).getCode() == Status.Code.NOT_FOUND));
        verify(response, never()).onNext(any());
    }

    @Test
    void menuReadsItemsForExistingRestaurant() {
        var item = new ItemView(5, "Pizza", 500, 1, 3);
        when(store.restaurant(1)).thenReturn(Optional.of(new RestaurantView(1, "Kitchen", "Main Street", true)));
        when(store.menu(1)).thenReturn(List.of(item));
        assertEquals(List.of(item), query.menu(1));
    }
}
