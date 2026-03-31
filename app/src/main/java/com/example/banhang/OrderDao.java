package com.example.banhang;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface OrderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrder(Order order);

    @Query("SELECT * FROM orders")
    List<Order> getAllOrders();
    
    @Query("SELECT * FROM orders WHERE orderId = :orderId LIMIT 1")
    Order getOrderById(String orderId);
}
