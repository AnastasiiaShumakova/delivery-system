package org.example.domain;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(name = "order_items")
@Getter
public class OrderItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long menuItemId;
    private String name;
    private Integer quantity;
    private Double price;

    protected OrderItem() {}

    public static OrderItem snapshot(long menuItemId, String name, int quantity, double price) {
        var item = new OrderItem();
        item.menuItemId = menuItemId;
        item.name = name;
        item.quantity = quantity;
        item.price = price;
        return item;
    }
}
