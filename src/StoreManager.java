package src;

import java.util.*;
import java.io.*;
import java.sql.SQLException;

public class StoreManager {
    private List<Product> products;
    private DatabaseManager dbManager;

    public StoreManager() {
        products = new ArrayList<>();
        try {
            dbManager = new DatabaseManager();
            products = dbManager.getAllProducts();
            System.out.println("Loaded " + products.size() + " products from database.");
        } catch (Exception e) {
            System.out.println("Warning: Database connection failed. Running without database support.");
            dbManager = null;
        }
    }

    public void addProduct(String name, double price) {
        Product product = new Product(name, price);
        products.add(product);
        
        if (dbManager != null) {
            dbManager.addProduct(product);
        }
    }

    public void recordSale(String productName, int quantity) {
        for (Product product : products) {
            if (product.getName().equalsIgnoreCase(productName)) {
                product.incrementSales(quantity);
                
                if (dbManager != null) {
                    try {
                        dbManager.recordSale(product, quantity);
                        dbManager.updateProduct(product);
                    } catch (SQLException e) {
                        System.out.println("Error recording sale in database: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
                break;
            }
        }
    }

    public List<Product> getAllProducts() {
        return new ArrayList<>(products);
    }

    public List<Product> getTopProducts(int count) {
        List<Product> sortedProducts = new ArrayList<>(products);
        Collections.sort(sortedProducts);
        return sortedProducts.subList(0, Math.min(count, sortedProducts.size()));
    }

    public List<Product> getLowPerformingProducts(int count) {
        List<Product> sortedProducts = new ArrayList<>(products);
        Collections.sort(sortedProducts, (p1, p2) -> p1.getSalesCount() - p2.getSalesCount());
        return sortedProducts.subList(0, Math.min(count, sortedProducts.size()));
    }
}