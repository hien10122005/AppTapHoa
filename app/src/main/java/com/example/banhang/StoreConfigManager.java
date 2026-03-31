package com.example.banhang;

import android.content.Context;
import android.content.SharedPreferences;

public class StoreConfigManager {
    private static final String PREF_NAME = "StoreSettings";
    private static final String KEY_NAME = "store_name";
    private static final String KEY_ADDRESS = "store_address";
    private static final String KEY_PHONE = "store_phone";

    private SharedPreferences sharedPreferences;

    public StoreConfigManager(Context context) {
        sharedPreferences = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getStoreName() {
        return sharedPreferences.getString(KEY_NAME, "TẠP HÓA CỦA TÔI");
    }

    public void setStoreName(String name) {
        sharedPreferences.edit().putString(KEY_NAME, name).apply();
    }

    public String getStoreAddress() {
        return sharedPreferences.getString(KEY_ADDRESS, "Ngã Bảy, Hậu Giang");
    }

    public void setStoreAddress(String address) {
        sharedPreferences.edit().putString(KEY_ADDRESS, address).apply();
    }

    public String getStorePhone() {
        return sharedPreferences.getString(KEY_PHONE, "0909.xxx.xxx");
    }

    public void setStorePhone(String phone) {
        sharedPreferences.edit().putString(KEY_PHONE, phone).apply();
    }

    public int getTierSilverDiscount() {
        return sharedPreferences.getInt("tier_silver_discount", 2);
    }
    public void setTierSilverDiscount(int val) {
        sharedPreferences.edit().putInt("tier_silver_discount", val).apply();
    }

    public int getTierGoldDiscount() {
        return sharedPreferences.getInt("tier_gold_discount", 5);
    }
    public void setTierGoldDiscount(int val) {
        sharedPreferences.edit().putInt("tier_gold_discount", val).apply();
    }

    public int getTierDiamondDiscount() {
        return sharedPreferences.getInt("tier_diamond_discount", 10);
    }
    public void setTierDiamondDiscount(int val) {
        sharedPreferences.edit().putInt("tier_diamond_discount", val).apply();
    }
}
