package com.example.banhang;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "customers")
public class Customer {
    @PrimaryKey
    @NonNull
    private String id;
    private String name;
    private String phone;
    private double points;
    private double debt;
    private double totalProfit;

    public Customer(@NonNull String id, String name, String phone, double points, double debt, double totalProfit) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.points = points;
        this.debt = debt;
        this.totalProfit = totalProfit;
    }

    @NonNull
    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name;}
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone;}
    public double getPoints() { return points; }
    public void setPoints(double points) { this.points = points; }
    public double getDebt() { return debt; }
    public void setDebt(double debt) { this.debt = debt; }
    public double getTotalProfit() { return totalProfit; }
    public void setTotalProfit(double totalProfit) { this.totalProfit = totalProfit; }

    public String getMembershipTier() {
        if (points >= 5000) return "KIM CƯƠNG";
        if (points >= 1500) return "VÀNG";
        if (points >= 500) return "BẠC";
        return "ĐỒNG";
    }

    public double getDiscountRate() {
        if (points >= 5000) return 0.10;
        if (points >= 1500) return 0.05;
        if (points >= 500) return 0.02;
        return 0.0;
    }
}
