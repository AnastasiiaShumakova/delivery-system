package org.example.application;

import java.util.List;
import java.util.Optional;
import org.example.support.UseCaseException;
import org.springframework.stereotype.Service;

@Service
public class CatalogQuery {
    public interface Catalog {
        List<RestaurantView> restaurants();
        Optional<RestaurantView> restaurant(long id);
        List<CategoryView> categories();
        List<ItemView> menu(long restaurantId);
        Optional<ItemView> item(long id);
    }

    private final Catalog catalog;

    public CatalogQuery(Catalog catalog) { this.catalog = catalog; }

    public List<RestaurantView> restaurants() { return catalog.restaurants(); }
    public List<CategoryView> categories() { return catalog.categories(); }

    public List<ItemView> menu(long restaurantId) {
        restaurant(restaurantId);
        return catalog.menu(restaurantId);
    }

    public RestaurantView restaurant(long id) {
        return catalog.restaurant(id).orElseThrow(() -> missing("Restaurant"));
    }

    public ItemView item(long id) {
        return catalog.item(id).orElseThrow(() -> missing("Menu item"));
    }

    private UseCaseException missing(String resource) {
        return new UseCaseException(UseCaseException.Kind.NOT_FOUND, resource + " not found");
    }

    public record RestaurantView(long id, String name, String address, boolean active) {}
    public record CategoryView(long id, String name) {}
    public record ItemView(long id, String name, double price, long restaurantId, long categoryId) {}
}
