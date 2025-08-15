package src;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VerifyProducts {
    private static final String DB_URL = "jdbc:sqlite:store.db";
    
    public static void main(String[] args) {
        Connection connection = null;
        
        try {
            // Connect to the database
            System.out.println("Connecting to database...");
            connection = DriverManager.getConnection(DB_URL);
            System.out.println("Connected successfully.\n");
            
            // Get all products from the database
            List<Product> products = getAllProducts(connection);
            
            // Display all products
            System.out.println("Found " + products.size() + " products in database:");
            for (Product product : products) {
                System.out.println(" - " + product);
            }
            
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try {
                if (connection != null && !connection.isClosed()) {
                    connection.close();
                    System.out.println("\nDatabase connection closed.");
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    private static List<Product> getAllProducts(Connection connection) throws SQLException {
        List<Product> products = new ArrayList<>();
        
        String sql = "SELECT id, name, price, stock_count, sales_count, cost FROM products";
        
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                double price = rs.getDouble("price");
                int stockCount = rs.getInt("stock_count");
                int salesCount = rs.getInt("sales_count");
                double cost = rs.getDouble("cost");
                
                Product product = new Product(name, price);
                product.setStockCount(stockCount);
                product.setCost(cost);
                product.setSalesCount(salesCount);
                
                products.add(product);
            }
        }
        
        return products;
    }
}