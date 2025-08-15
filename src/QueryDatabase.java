package src;

import java.sql.*;
import java.util.*;

public class QueryDatabase {
    public static void main(String[] args) {
        Connection connection = null;
        try {
            // Connect to the database
            connection = DriverManager.getConnection("jdbc:sqlite:store.db");
            System.out.println("Connected to the database successfully.");
            
            // Query products
            String productQuery = "SELECT * FROM products";
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery(productQuery)) {
                
                System.out.println("\nProducts in the database:");
                System.out.println("ID\tName\tPrice\tStock\tSales");
                System.out.println("------------------------------------------");
                
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String name = rs.getString("name");
                    double price = rs.getDouble("price");
                    int stock = rs.getInt("stock_count");
                    int sales = rs.getInt("sales_count");
                    
                    System.out.printf("%d\t%s\t$%.2f\t%d\t%d\n", id, name, price, stock, sales);
                }
            }
            
            // Query sales
            String salesQuery = "SELECT s.id, p.name, s.quantity, s.sale_date FROM sales s JOIN products p ON s.product_id = p.id ORDER BY s.sale_date";
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery(salesQuery)) {
                
                System.out.println("\nSales transactions in the database:");
                System.out.println("ID\tProduct\tQuantity\tDate");
                System.out.println("------------------------------------------");
                
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String name = rs.getString("name");
                    int quantity = rs.getInt("quantity");
                    String date = rs.getString("sale_date");
                    
                    System.out.printf("%d\t%s\t%d\t%s\n", id, name, quantity, date);
                }
            }
            
            // Query transactions by day
            String transactionQuery = "SELECT DATE(s.sale_date) as sale_day, GROUP_CONCAT(p.name) as products FROM sales s JOIN products p ON s.product_id = p.id GROUP BY sale_day ORDER BY sale_day";
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery(transactionQuery)) {
                
                System.out.println("\nTransactions by day:");
                System.out.println("Date\tProducts");
                System.out.println("------------------------------------------");
                
                while (rs.next()) {
                    String day = rs.getString("sale_day");
                    String products = rs.getString("products");
                    
                    System.out.printf("%s\t%s\n", day, products);
                }
            }
            
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try {
                if (connection != null) {
                    connection.close();
                }
            } catch (SQLException e) {
                System.err.println("Error closing connection: " + e.getMessage());
            }
        }
    }
}