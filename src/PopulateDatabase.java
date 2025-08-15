package src;

import java.sql.*;
import java.util.*;

public class PopulateDatabase {
    public static void main(String[] args) {
        DatabaseManager dbManager = new DatabaseManager();
        
        // Add sample products
        List<Product> products = new ArrayList<>();
        products.add(new Product("Milk", 2.99));
        products.add(new Product("Bread", 1.99));
        products.add(new Product("Eggs", 3.49));
        products.add(new Product("Cheese", 4.99));
        products.add(new Product("Butter", 2.49));
        products.add(new Product("Yogurt", 1.79));
        products.add(new Product("Cereal", 3.99));
        products.add(new Product("Coffee", 5.99));
        products.add(new Product("Tea", 4.49));
        products.add(new Product("Sugar", 2.29));
        
        // Set stock counts
        for (Product product : products) {
            product.setStockCount(100); // Initial stock of 100 for each product
            dbManager.addProduct(product);
            System.out.println("Added product: " + product.getName());
        }
        
        // Create some sample sales transactions
        try {
            // Transaction 1: Milk, Bread, Eggs
            List<Product> transaction1 = new ArrayList<>();
            List<Integer> quantities1 = new ArrayList<>();
            transaction1.add(products.get(0)); // Milk
            transaction1.add(products.get(1)); // Bread
            transaction1.add(products.get(2)); // Eggs
            quantities1.add(2); // 2 Milk
            quantities1.add(1); // 1 Bread
            quantities1.add(1); // 1 Eggs
            dbManager.recordSale(transaction1, quantities1);
            System.out.println("Recorded transaction 1");
            
            // Transaction 2: Bread, Cheese, Butter
            List<Product> transaction2 = new ArrayList<>();
            List<Integer> quantities2 = new ArrayList<>();
            transaction2.add(products.get(1)); // Bread
            transaction2.add(products.get(3)); // Cheese
            transaction2.add(products.get(4)); // Butter
            quantities2.add(1); // 1 Bread
            quantities2.add(1); // 1 Cheese
            quantities2.add(1); // 1 Butter
            dbManager.recordSale(transaction2, quantities2);
            System.out.println("Recorded transaction 2");
            
            // Transaction 3: Coffee, Tea, Sugar
            List<Product> transaction3 = new ArrayList<>();
            List<Integer> quantities3 = new ArrayList<>();
            transaction3.add(products.get(7)); // Coffee
            transaction3.add(products.get(8)); // Tea
            transaction3.add(products.get(9)); // Sugar
            quantities3.add(1); // 1 Coffee
            quantities3.add(1); // 1 Tea
            quantities3.add(1); // 1 Sugar
            dbManager.recordSale(transaction3, quantities3);
            System.out.println("Recorded transaction 3");
            
            // Transaction 4: Milk, Cereal, Yogurt
            List<Product> transaction4 = new ArrayList<>();
            List<Integer> quantities4 = new ArrayList<>();
            transaction4.add(products.get(0)); // Milk
            transaction4.add(products.get(6)); // Cereal
            transaction4.add(products.get(5)); // Yogurt
            quantities4.add(1); // 1 Milk
            quantities4.add(1); // 1 Cereal
            quantities4.add(2); // 2 Yogurt
            dbManager.recordSale(transaction4, quantities4);
            System.out.println("Recorded transaction 4");
            
            // Transaction 5: Bread, Butter, Eggs
            List<Product> transaction5 = new ArrayList<>();
            List<Integer> quantities5 = new ArrayList<>();
            transaction5.add(products.get(1)); // Bread
            transaction5.add(products.get(4)); // Butter
            transaction5.add(products.get(2)); // Eggs
            quantities5.add(1); // 1 Bread
            quantities5.add(1); // 1 Butter
            quantities5.add(1); // 1 Eggs
            dbManager.recordSale(transaction5, quantities5);
            System.out.println("Recorded transaction 5");
            
        } catch (SQLException e) {
            System.err.println("Error recording sales: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("Database populated successfully!");
        dbManager.close();
    }
}