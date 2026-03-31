package com.example.banhang;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface StockLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertLog(StockLog log);

    @Query("SELECT * FROM stock_logs WHERE productId = :productId ORDER BY date DESC")
    List<StockLog> getLogsByProduct(String productId);
}
