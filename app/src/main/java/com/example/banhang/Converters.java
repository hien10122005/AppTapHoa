package com.example.banhang;

import androidx.room.TypeConverter;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.List;

public class Converters {
    @TypeConverter
    public static List<CartItem> fromString(String value) {
        Type listType = new TypeToken<List<CartItem>>() {}.getType();
        return new Gson().fromJson(value, listType);
    }

    @TypeConverter
    public static String fromList(List<CartItem> list) {
        Gson gson = new Gson();
        return gson.toJson(list);
    }
}
