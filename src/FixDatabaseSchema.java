package src;

import java.sql.*;

public class FixDatabaseSchema {
    private static final String DB_URL = "jdbc:sqlite:store.db";
    
    public static void main(String[] args) {
        Connection connection = null;
        
        try {
            // Connect to the database
            System.out.println("Connecting to database...");
            connection = DriverManager.getConnection(DB_URL);
            System.out.println("Connected successfully.");
            
            // Check if the cost column exists
            boolean costColumnExists = checkIfColumnExists(connection, "products", "cost");
            
            if (!costColumnExists) {
                // Add the cost column to the products table
                System.out.println("Adding 'cost' column to products table...");
                String alterTableSql = "ALTER TABLE products ADD COLUMN cost REAL";
                
                try (Statement stmt = connection.createStatement()) {
                    stmt.execute(alterTableSql);
                    System.out.println("Column 'cost' added successfully.");
                    
                    // Update cost values for existing products (set to 70% of price)
                    String updateCostSql = "UPDATE products SET cost = price * 0.7 WHERE cost IS NULL";
                    int rowsUpdated = stmt.executeUpdate(updateCostSql);
                    System.out.println(rowsUpdated + " products updated with default cost values.");
                }
            } else {
                System.out.println("Column 'cost' already exists in products table.");
            }
            
            // Verify the schema
            System.out.println("\nCurrent products table schema:");
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery("PRAGMA table_info(products)")) {
                
                while (rs.next()) {
                    System.out.println(rs.getInt("cid") + ": " + 
                                     rs.getString("name") + " (" + 
                                     rs.getString("type") + ")");
                }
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
    
    private static boolean checkIfColumnExists(Connection connection, String tableName, String columnName) throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(" + tableName + ")")) {
            
            while (rs.next()) {
                if (columnName.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }
}