package com.example.banhang;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "stock_logs")
public class StockLog {

    @PrimaryKey
    @NonNull
    private String id;
    private String productId;
    private int quantityAdded;
    private double entryPrice;
    private String date;

    public StockLog(@NonNull String id, String productId, int quantityAdded, double entryPrice, String date) {
        this.id = id;
        this.productId = productId;
        this.quantityAdded = quantityAdded;
        this.entryPrice = entryPrice;
        this.date = date;
    }

    @NonNull
    public String getId() {
        return id;
    }

    public void setId(@NonNull String id) {
        this.id = id;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public int getQuantityAdded() {
        return quantityAdded;
    }

    public void setQuantityAdded(int quantityAdded) {
        this.quantityAdded = quantityAdded;
    }

    public double getEntryPrice() {
        return entryPrice;
    }

    public void setEntryPrice(double entryPrice) {
        this.entryPrice = entryPrice;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }
}
