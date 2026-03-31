package com.example.banhang;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

public class OrderManager {
    private static OrderManager instance;
    private AppDatabase db;
    private List<Product> cachedInventory;

    private OrderManager() {
    }

    public static OrderManager getInstance() {
        if (instance == null) {
            instance = new OrderManager();
        }
        return instance;
    }

    public void init(Context context) {
        db = AppDatabase.getInstance(context);
        cachedInventory = db.productDao().getAllProducts();
    }

    public void addOrder(Order order) {
        if (db != null) db.orderDao().insertOrder(order);
    }

    public List<Order> getOrders() {
        if (db != null) return db.orderDao().getAllOrders();
        return new ArrayList<>();
    }

    public Order getOrderById(String orderId) {
        if (db != null) return db.orderDao().getOrderById(orderId);
        return null;
    }

    public List<String> getTop5BestSellers() {
        if (db == null) return new ArrayList<>();
        List<Order> allOrders = db.orderDao().getAllOrders();
        java.util.Map<String, Integer> pQs = new java.util.HashMap<>();
        for (Order order : allOrders) {
            if (order.getPurchasedItems() != null) {
                for (CartItem item : order.getPurchasedItems()) {
                    String pId = item.getProduct().getId();
                    pQs.put(pId, pQs.getOrDefault(pId, 0) + item.getQuantity());
                }
            }
        }
        
        List<java.util.Map.Entry<String, Integer>> list = new ArrayList<>(pQs.entrySet());
        java.util.Collections.sort(list, (o1, o2) -> o2.getValue().compareTo(o1.getValue()));
        
        List<String> top5 = new ArrayList<>();
        for (int i = 0; i < Math.min(5, list.size()); i++) {
            top5.add(list.get(i).getKey());
        }
        return top5;
    }

    public List<Product> getGlobalInventory() {
        return cachedInventory != null ? cachedInventory : new ArrayList<>();
    }
    
    public void addNewProduct(Product product) {
        if (db != null) db.productDao().insertProduct(product);
        if (cachedInventory != null) cachedInventory.add(0, product);
    }

    public void updateProductInfo(Product product) {
        if (db != null) {
            db.productDao().updateProduct(product);
            if (cachedInventory != null) {
                for (int i = 0; i < cachedInventory.size(); i++) {
                    if (cachedInventory.get(i).getId().equals(product.getId())) {
                        cachedInventory.set(i, product);
                        break;
                    }
                }
            }
        }
    }

    public void deleteProductInfo(Product product) {
        if (db != null) {
            db.productDao().deleteProduct(product);
            if (cachedInventory != null) {
                for (int i = 0; i < cachedInventory.size(); i++) {
                    if (cachedInventory.get(i).getId().equals(product.getId())) {
                        cachedInventory.remove(i);
                        break;
                    }
                }
            }
        }
    }

    public void updateProductStock(String productId, int quantitySold) {
        if (db != null) {
            Product p = db.productDao().getProductById(productId);
            if (p != null) {
                int newStock = p.getStockQuantity() - quantitySold;
                if (newStock < 0) newStock = 0;
                p.setStockQuantity(newStock);
                
                db.productDao().updateProduct(p);
                
                if (cachedInventory != null) {
                    for (Product cp : cachedInventory) {
                        if (cp.getId().equals(productId)) {
                            cp.setStockQuantity(newStock);
                            break;
                        }
                    }
                }
            }
        }
    }

    public java.util.List<Customer> getCustomers() {
        if (db != null) return db.customerDao().getAllCustomers();
        return new ArrayList<>();
    }
    
    public void addCustomer(Customer customer) {
        if (db != null) db.customerDao().insert(customer);
    }
    
    public void updateCustomer(Customer customer) {
        if (db != null) db.customerDao().update(customer);
    }
    
    public void deleteCustomer(Customer customer) {
        if (db != null) db.customerDao().delete(customer);
    }

    public void addStockLog(StockLog log) {
        if (db != null) db.stockLogDao().insertLog(log);
    }

    public List<StockLog> getStockLogs(String productId) {
        if (db != null) return db.stockLogDao().getLogsByProduct(productId);
        return new ArrayList<>();
    }

    public List<Category> getAllCategories() {
        if (db != null) return db.categoryDao().getAllCategories();
        return new ArrayList<>();
    }

    public void addCategory(Category category) {
        if (db != null) db.categoryDao().insert(category);
    }

    public void deleteCategory(Category category) {
        if (db != null) db.categoryDao().delete(category);
    }

    public boolean hasProductsInCategory(String categoryName) {
        if (cachedInventory != null) {
            for (Product p : cachedInventory) {
                if (categoryName.equals(p.getCategory())) {
                    return true;
                }
            }
        }
        return false;
    }
}
