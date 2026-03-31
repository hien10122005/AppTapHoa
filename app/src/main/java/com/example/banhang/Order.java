package com.example.banhang;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;

import java.util.List;

@Entity(tableName = "orders")
public class Order {
    @PrimaryKey
    @NonNull
    private String orderId;
    private String orderDate;
    private double baseTotal;
    private double taxAmount;
    private double grandTotal;
    private double discountAmount;
    private String customerTier;
    private double customerPoints;
    private String note;

    @TypeConverters(Converters.class)
    private List<CartItem> purchasedItems;

    public Order(@NonNull String orderId, String orderDate, double baseTotal, double taxAmount, double grandTotal, double discountAmount, String customerTier, double customerPoints, List<CartItem> purchasedItems, String note) {
        this.orderId = orderId;
        this.orderDate = orderDate;
        this.baseTotal = baseTotal;
        this.taxAmount = taxAmount;
        this.grandTotal = grandTotal;
        this.discountAmount = discountAmount;
        this.customerTier = customerTier;
        this.customerPoints = customerPoints;
        this.purchasedItems = purchasedItems;
        this.note = note;
    }

    @NonNull
    public String getOrderId() { return orderId; }
    public String getOrderDate() { return orderDate; }
    public double getBaseTotal() { return baseTotal; }
    public double getTaxAmount() { return taxAmount; }
    public double getGrandTotal() { return grandTotal; }
    public double getDiscountAmount() { return discountAmount; }
    public String getCustomerTier() { return customerTier; }
    public double getCustomerPoints() { return customerPoints; }
    public List<CartItem> getPurchasedItems() { return purchasedItems; }
    public String getNote() { return note; }
}
