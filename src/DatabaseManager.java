package src;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:store.db";
    private Connection connection;

    public DatabaseManager() {
        initializeDatabase();
    }

    private void initializeDatabase() {
        try {
            // Explicitly load the SQLite JDBC driver
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(DB_URL);
            createTables();
        } catch (SQLException e) {
            e.printStackTrace();
        } catch (ClassNotFoundException e) {
            System.err.println("SQLite JDBC Driver not found: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void createTables() throws SQLException {
        String createProductsTable = """
            CREATE TABLE IF NOT EXISTS products (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT UNIQUE NOT NULL,
                price REAL NOT NULL,
                cost REAL,
                stock_count INTEGER NOT NULL,
                sales_count INTEGER DEFAULT 0
            )
            """;

        String createSalesTable = """
            CREATE TABLE IF NOT EXISTS sales (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                product_id INTEGER NOT NULL,
                quantity INTEGER NOT NULL,
                sale_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (product_id) REFERENCES products(id)
            )
            """;

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createProductsTable);
            stmt.execute(createSalesTable);
        }
    }

    public void addProduct(Product product) {
        if (connection == null) {
            System.out.println("Warning: Database not available. Product added to memory only.");
            return;
        }
        
        String sql = "INSERT INTO products (name, price, cost, stock_count) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, product.getName());
            pstmt.setDouble(2, product.getPrice());
            pstmt.setDouble(3, product.getCost());
            pstmt.setInt(4, product.getStockCount());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void updateProduct(Product product) {
        if (connection == null) {
            System.out.println("Warning: Database not available. Product updated in memory only.");
            return;
        }
        
        String sql = "UPDATE products SET price = ?, cost = ?, stock_count = ?, sales_count = ? WHERE name = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setDouble(1, product.getPrice());
            pstmt.setDouble(2, product.getCost());
            pstmt.setInt(3, product.getStockCount());
            pstmt.setInt(4, product.getSalesCount());
            pstmt.setString(5, product.getName());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    public void updateProductPrice(String productName, double newPrice) {
        if (connection == null) {
            System.out.println("Warning: Database not available. Product price updated in memory only.");
            return;
        }
        
        String sql = "UPDATE products SET price = ? WHERE name = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setDouble(1, newPrice);
            pstmt.setString(2, productName);
            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected == 0) {
                System.out.println("Warning: No product found with name: " + productName);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to update product price: " + e.getMessage());
        }
    }
    
    public void updateProductCost(String productName, double newCost) {
        if (connection == null) {
            System.out.println("Warning: Database not available. Product cost updated in memory only.");
            return;
        }
        
        String sql = "UPDATE products SET cost = ? WHERE name = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setDouble(1, newCost);
            pstmt.setString(2, productName);
            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected == 0) {
                System.out.println("Warning: No product found with name: " + productName);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to update product cost: " + e.getMessage());
        }
    }

    public void recordSale(List<Product> products, List<Integer> quantities) throws SQLException {
        if (products.size() != quantities.size()) {
            throw new IllegalArgumentException("Number of products must match number of quantities");
        }
        
        // Check if database connection is available
        if (connection == null) {
            System.out.println("Warning: Database not available. Sales recorded in memory only.");
            return;
        }
        
        try {
            connection.setAutoCommit(false);
            
            // Update sales count in products table
            String updateProductSql = "UPDATE products SET sales_count = sales_count + ? WHERE name = ?";
            // First get the product_id, then insert into sales table
            String getProductIdSql = "SELECT id FROM products WHERE name = ?";
            String insertSaleSql = "INSERT INTO sales (product_id, quantity, sale_date) VALUES (?, ?, datetime('now'))";
            
            for (int i = 0; i < products.size(); i++) {
                Product product = products.get(i);
                int quantity = quantities.get(i);
                
                try (PreparedStatement pstmt = connection.prepareStatement(updateProductSql)) {
                    pstmt.setInt(1, quantity);
                    pstmt.setString(2, product.getName());
                    pstmt.executeUpdate();
                }
                
                // Get the product_id first
                int productId = -1;
                try (PreparedStatement pstmt = connection.prepareStatement(getProductIdSql)) {
                    pstmt.setString(1, product.getName());
                    ResultSet rs = pstmt.executeQuery();
                    if (rs.next()) {
                        productId = rs.getInt("id");
                    } else {
                        throw new SQLException("Product not found in database: " + product.getName());
                    }
                }
                
                // Now insert the sale with the retrieved product_id
                try (PreparedStatement pstmt = connection.prepareStatement(insertSaleSql)) {
                    pstmt.setInt(1, productId);
                    pstmt.setInt(2, quantity);
                    pstmt.executeUpdate();
                }
            }
            
            connection.commit();
        } catch (SQLException e) {
            if (connection != null) {
                connection.rollback();
            }
            throw e;
        }
    }

    // Keep the original method for backward compatibility
    public void recordSale(Product product, int quantity) throws SQLException {
        List<Product> products = new ArrayList<>();
        List<Integer> quantities = new ArrayList<>();
        products.add(product);
        quantities.add(quantity);
        recordSale(products, quantities);
    }

    public List<Product> getAllProducts() {
        List<Product> products = new ArrayList<>();
        String sql = "SELECT name, price, cost, stock_count, sales_count FROM products";
        
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                Product product = new Product(rs.getString("name"), rs.getDouble("price"));
                if (rs.getObject("cost") != null) {
                    product.setCost(rs.getDouble("cost"));
                }
                product.setStockCount(rs.getInt("stock_count"));
                product.setSalesCount(rs.getInt("sales_count"));
                products.add(product);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return products;
    }

    // Get sales transactions grouped by time windows (same day = same transaction)
    public List<List<String>> getSalesTransactions() {
        List<List<String>> transactions = new ArrayList<>();
        
        if (connection == null) {
            System.out.println("Warning: Database not available. No transaction data.");
            return transactions;
        }
        
        String sql = """
            SELECT DATE(s.sale_date) as sale_day, p.name
            FROM sales s
            JOIN products p ON s.product_id = p.id
            ORDER BY sale_day, p.name
            """;
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            
            String currentDay = null;
            List<String> currentTransaction = new ArrayList<>();
            
            while (rs.next()) {
                String saleDay = rs.getString("sale_day");
                String productName = rs.getString("name");
                
                if (currentDay == null || !currentDay.equals(saleDay)) {
                    // Start new transaction
                    if (currentTransaction.size() > 0) {
                        transactions.add(new ArrayList<>(currentTransaction));
                    }
                    currentDay = saleDay;
                    currentTransaction.clear();
                }
                
                if (!currentTransaction.contains(productName)) {
                    currentTransaction.add(productName);
                }
            }
            
            // Add the last transaction
            if (currentTransaction.size() > 0) {
                transactions.add(currentTransaction);
            }
            
        } catch (SQLException e) {
            System.out.println("Error retrieving transactions: " + e.getMessage());
            e.printStackTrace();
        }
        
        return transactions;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}