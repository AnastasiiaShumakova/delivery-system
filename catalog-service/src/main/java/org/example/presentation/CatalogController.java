package org.example.presentation;

import java.util.List;
import org.example.application.CatalogQuery;
import org.example.application.CatalogQuery.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {
    private final CatalogQuery catalog;

    public CatalogController(CatalogQuery catalog) { this.catalog = catalog; }

    @GetMapping("/restaurants")
    public List<RestaurantView> restaurants() { return catalog.restaurants(); }

    @GetMapping("/restaurants/{id}/menu")
    public List<ItemView> menu(@PathVariable long id) { return catalog.menu(id); }

    @GetMapping("/categories")
    public List<CategoryView> categories() { return catalog.categories(); }
}
