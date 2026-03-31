package com.example.banhang;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "products")
public class Product {
    @PrimaryKey
    @NonNull
    private String id;
    private String name;
    private double costPrice;
    private double price;
    private int stockQuantity;
    private String category;
    private String imageUri;

    public Product(@NonNull String id, String name, double costPrice, double price, int stockQuantity, String category, String imageUri) {
        this.id = id;
        this.name = name;
        this.costPrice = costPrice;
        this.price = price;
        this.stockQuantity = stockQuantity;
        this.category = (category == null || category.trim().isEmpty()) ? "Chưa phân loại" : category;
        this.imageUri = imageUri;
    }

    @NonNull
    public String getId() { return id; }
    public void setId(@NonNull String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public int getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }

    public String getImageUri() { return imageUri; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri; }

    public double getCostPrice() { return costPrice; }
    public void setCostPrice(double costPrice) { this.costPrice = costPrice; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
}
