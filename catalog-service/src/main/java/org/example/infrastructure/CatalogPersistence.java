package org.example.infrastructure;

import java.util.List;
import java.util.Optional;
import org.example.application.CatalogQuery.*;
import org.example.domain.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class CatalogPersistence implements Catalog {
    private final RestaurantRepository restaurants;
    private final CategoryRepository categories;
    private final MenuItemRepository items;

    public CatalogPersistence(RestaurantRepository restaurants, CategoryRepository categories, MenuItemRepository items) {
        this.restaurants = restaurants;
        this.categories = categories;
        this.items = items;
    }

    public List<RestaurantView> restaurants() {
        return restaurants.findAll(Sort.by("id")).stream().map(CatalogPersistence::view).toList();
    }

    public Optional<RestaurantView> restaurant(long id) { return restaurants.findById(id).map(CatalogPersistence::view); }

    public List<CategoryView> categories() {
        return categories.findAll(Sort.by("id")).stream()
            .map(category -> new CategoryView(category.getId(), category.getName())).toList();
    }

    public List<ItemView> menu(long restaurantId) {
        return items.findByRestaurantIdOrderById(restaurantId).stream().map(CatalogPersistence::view).toList();
    }

    public Optional<ItemView> item(long id) { return items.findById(id).map(CatalogPersistence::view); }

    private static RestaurantView view(Restaurant r) {
        return new RestaurantView(r.getId(), r.getName(), r.getAddress(), r.isActive());
    }

    private static ItemView view(MenuItem item) {
        return new ItemView(item.getId(), item.getName(), item.getPrice(), item.getRestaurant().getId(),
            item.getCategory().getId());
    }
}
