package model;

import exception.InvalidDataException;

/**
 * ENCAPSULATION: price/stock are private with validation in setters
 * so a Product can never end up with negative price or stock from
 * any part of the codebase.
 */
public class Product {

    private static int idCounter = 5000;

    private final int productId;
    private String name;
    private String description;
    private double price;
    private int stockQuantity;
    private final int vendorId; // ASSOCIATION: links back to the owning Vendor by id

    public Product(String name, String description, double price, int stockQuantity, int vendorId) {
        this.productId = ++idCounter;
        this.name = name;
        this.description = description;
        setPrice(price);
        setStockQuantity(stockQuantity);
        this.vendorId = vendorId;
    }

    public int getProductId() {
        return productId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        if (price < 0) throw new InvalidDataException("Price cannot be negative");
        this.price = price;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        if (stockQuantity < 0) throw new InvalidDataException("Stock cannot be negative");
        this.stockQuantity = stockQuantity;
    }

    public void reduceStock(int qty) {
        if (qty > stockQuantity) {
            throw new InvalidDataException("Not enough stock for product: " + name);
        }
        stockQuantity -= qty;
    }

    public int getVendorId() {
        return vendorId;
    }

    @Override
    public String toString() {
        return "Product#" + productId + " " + name + " | Rs." + price + " | Stock: " + stockQuantity;
    }
}
