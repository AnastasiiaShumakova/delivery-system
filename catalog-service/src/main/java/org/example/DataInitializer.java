package org.example;

import org.example.domain.*;
import org.example.infrastructure.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "delivery.seed-demo", havingValue = "true")
public class DataInitializer implements CommandLineRunner {
    private final RestaurantRepository restaurants;
    private final CategoryRepository categories;
    private final MenuItemRepository items;

    public DataInitializer(RestaurantRepository restaurants, CategoryRepository categories, MenuItemRepository items) {
        this.restaurants = restaurants;
        this.categories = categories;
        this.items = items;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (items.count() > 0) {
            return;
        }
        Restaurant restaurant = restaurants.findAll(Sort.by("id")).stream().findFirst().orElseGet(() -> {
            var demo = new Restaurant();
            demo.setName("Вкусный Дом");
            demo.setAddress("ул. Пушкина, д. 10");
            demo.setActive(true);
            return restaurants.save(demo);
        });
        Category category = categories.findAll(Sort.by("id")).stream().findFirst().orElseGet(() -> {
            var demo = new Category();
            demo.setName("Пицца");
            return categories.save(demo);
        });
        var item = new MenuItem();
        item.setName("Маргарита");
        item.setPrice(500.0);
        item.setRestaurant(restaurant);
        item.setCategory(category);
        items.save(item);
    }
}
