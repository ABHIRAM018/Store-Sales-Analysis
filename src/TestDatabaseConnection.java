import java.util.List;
import java.util.Map;
import java.util.Set;
import java.sql.Connection;

public class TestDatabaseConnection {
    public static void main(String[] args) {
        System.out.println("=== Database Connection and Apriori Analysis Test ===\n");
        
        // Initialize database manager
        DatabaseManager dbManager = new DatabaseManager();
        System.out.println("Database manager initialized.");
        
        // Test connection
        System.out.println("\n=== Testing Database Connection ===");
        if (dbManager.getConnection() != null) {
            System.out.println("Database connection successful!");
        } else {
            System.out.println("Database connection failed!");
        }
        
        // Test product retrieval
        System.out.println("\n=== Testing Product Retrieval ===");
        List<Product> products = dbManager.getAllProducts();
        System.out.println("Found " + products.size() + " products in database.");
        if (products.size() > 0) {
            System.out.println("Sample products:");
            for (int i = 0; i < Math.min(5, products.size()); i++) {
                System.out.println(" - " + products.get(i).getName());
            }
        }
        
        // Add a test product and record a sale
        System.out.println("\n=== Testing Product Addition and Sale Recording ===");
        String testProductName = "Test Product " + System.currentTimeMillis();
        double testPrice = 9.99;
        int testStock = 10;
        
        Product testProduct = new Product(testProductName, testPrice);
        testProduct.setStockCount(testStock);
        
        System.out.println("Adding product: " + testProduct);
        dbManager.addProduct(testProduct);
        
        try {
            System.out.println("Recording sale for test product...");
            dbManager.recordSale(testProduct, 2);
            System.out.println("Sale recorded successfully.");
        } catch (Exception e) {
            System.out.println("Error recording sale: " + e.getMessage());
        }
        
        // Test transaction retrieval
        System.out.println("\n=== Testing Transaction Retrieval ===");
        List<List<String>> transactions = dbManager.getSalesTransactions();
        System.out.println("Found " + transactions.size() + " transactions in database.");
        if (transactions.size() > 0) {
            System.out.println("Sample transactions:");
            for (int i = 0; i < Math.min(3, transactions.size()); i++) {
                System.out.println("Transaction " + (i+1) + ": " + transactions.get(i));
            }
        } else {
            System.out.println("No transactions found in database!");
            System.out.println("This explains why Apriori analysis is not working properly.");
        }
        
        // Test Apriori with database
        System.out.println("\n=== Testing Apriori Recommendation ===");
        AprioriRecommendation apriori = new AprioriRecommendation(dbManager);
        List<AprioriRecommendation.Transaction> aprioriTransactions = apriori.getTransactions();
        System.out.println("Apriori loaded " + aprioriTransactions.size() + " transactions.");
        System.out.println("Are these sample transactions? " + 
                          (aprioriTransactions.size() == 10 ? "Likely YES" : "Likely NO"));
        
        // Print first few transactions to verify
        if (aprioriTransactions.size() > 0) {
            System.out.println("\nFirst few transactions:");
            for (int i = 0; i < Math.min(3, aprioriTransactions.size()); i++) {
                System.out.println(aprioriTransactions.get(i).getId() + ": " + 
                                  aprioriTransactions.get(i).getItems());
            }
        }
        
        // Run Apriori algorithm and check results
        Map<Set<String>, Integer> frequentItemsets = apriori.apriori(aprioriTransactions);
        System.out.println("\nFound " + frequentItemsets.size() + " frequent itemsets.");
        
        // Close the database connection
        dbManager.close();
        System.out.println("\n=== Test Complete ===");
    }
}