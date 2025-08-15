package src;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class AnalyticsDatabase {
    private static final String DB_URL = "jdbc:sqlite:analytics.db";
    private Connection connection;
    private Random random = new Random();

    public AnalyticsDatabase() {
        initializeDatabase();
    }

    private void initializeDatabase() {
        try {
            connection = DriverManager.getConnection(DB_URL);
            createTables();
            if (isTableEmpty("customer_demographics")) {
                populateDummyData();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private boolean isTableEmpty(String tableName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + tableName;
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1) == 0;
            }
            return true;
        } catch (SQLException e) {
            // Table might not exist yet
            return true;
        }
    }

    private void createTables() throws SQLException {
        String createCustomerDemographicsTable = """
            CREATE TABLE IF NOT EXISTS customer_demographics (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                age_group TEXT NOT NULL,
                gender TEXT NOT NULL,
                income_level TEXT NOT NULL,
                location TEXT NOT NULL
            )
            """;

        String createProductPreferencesTable = """
            CREATE TABLE IF NOT EXISTS product_preferences (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                customer_id INTEGER NOT NULL,
                product_name TEXT NOT NULL,
                preference_score INTEGER NOT NULL,
                last_purchase_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (customer_id) REFERENCES customer_demographics(id)
            )
            """;

        String createMarketingCampaignsTable = """
            CREATE TABLE IF NOT EXISTS marketing_campaigns (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                campaign_name TEXT NOT NULL,
                target_product TEXT NOT NULL,
                target_demographic TEXT,
                start_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                end_date TIMESTAMP,
                budget REAL NOT NULL,
                expected_roi REAL
            )
            """;

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createCustomerDemographicsTable);
            stmt.execute(createProductPreferencesTable);
            stmt.execute(createMarketingCampaignsTable);
        }
    }

    private void populateDummyData() {
        try {
            // Add dummy customer demographics
            addDummyCustomerDemographics();
            
            // Add dummy product preferences
            addDummyProductPreferences();
            
            // Add dummy marketing campaigns
            addDummyMarketingCampaigns();
            
            System.out.println("Analytics database populated with dummy data.");
        } catch (SQLException e) {
            System.out.println("Error populating analytics database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void addDummyCustomerDemographics() throws SQLException {
        String[] ageGroups = {"18-24", "25-34", "35-44", "45-54", "55-64", "65+"};
        String[] genders = {"Male", "Female", "Non-binary", "Prefer not to say"};
        String[] incomeLevels = {"Low", "Medium", "High", "Very High"};
        String[] locations = {"Urban", "Suburban", "Rural"};
        
        String sql = "INSERT INTO customer_demographics (age_group, gender, income_level, location) VALUES (?, ?, ?, ?)";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            // Add 50 dummy customers
            for (int i = 0; i < 50; i++) {
                pstmt.setString(1, ageGroups[random.nextInt(ageGroups.length)]);
                pstmt.setString(2, genders[random.nextInt(genders.length)]);
                pstmt.setString(3, incomeLevels[random.nextInt(incomeLevels.length)]);
                pstmt.setString(4, locations[random.nextInt(locations.length)]);
                pstmt.executeUpdate();
            }
        }
    }

    private void addDummyProductPreferences() throws SQLException {
        String[] productNames = {
            "Milk", "Bread", "Eggs", "Cheese", "Yogurt", "Cereal", "Coffee", 
            "Tea", "Juice", "Water", "Cookies", "Chocolate", "Chips", "Soda", "Fruit"
        };
        
        String sql = "INSERT INTO product_preferences (customer_id, product_name, preference_score, last_purchase_date) VALUES (?, ?, ?, datetime('now', '-' || ? || ' days'))";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            // For each customer, add 3-8 product preferences
            for (int customerId = 1; customerId <= 50; customerId++) {
                int numPreferences = 3 + random.nextInt(6); // 3 to 8 preferences
                
                for (int i = 0; i < numPreferences; i++) {
                    pstmt.setInt(1, customerId);
                    pstmt.setString(2, productNames[random.nextInt(productNames.length)]);
                    pstmt.setInt(3, 1 + random.nextInt(10)); // 1-10 preference score
                    pstmt.setInt(4, random.nextInt(30)); // 0-29 days ago
                    pstmt.executeUpdate();
                }
            }
        }
    }

    private void addDummyMarketingCampaigns() throws SQLException {
        String[] campaignNames = {
            "Summer Sale", "Back to School", "Holiday Special", "Spring Promotion",
            "Loyalty Rewards", "New Customer Discount", "Weekend Flash Sale"
        };
        
        String[] targetProducts = {
            "Milk", "Bread", "Cereal", "Coffee", "Chocolate", "Soda", "All Dairy", "Beverages"
        };
        
        String[] targetDemographics = {
            "Young Adults", "Families", "Seniors", "High Income", "Urban Residents", "All"
        };
        
        String sql = "INSERT INTO marketing_campaigns (campaign_name, target_product, target_demographic, start_date, end_date, budget, expected_roi) " +
                    "VALUES (?, ?, ?, datetime('now', '-' || ? || ' days'), datetime('now', '+' || ? || ' days'), ?, ?)";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            // Add 10 dummy marketing campaigns
            for (int i = 0; i < 10; i++) {
                pstmt.setString(1, campaignNames[random.nextInt(campaignNames.length)]);
                pstmt.setString(2, targetProducts[random.nextInt(targetProducts.length)]);
                pstmt.setString(3, targetDemographics[random.nextInt(targetDemographics.length)]);
                pstmt.setInt(4, random.nextInt(30)); // Started 0-29 days ago
                pstmt.setInt(5, 30 + random.nextInt(60)); // Ends in 30-89 days
                pstmt.setDouble(6, 1000 + random.nextInt(9000)); // Budget $1000-$10000
                pstmt.setDouble(7, 1.2 + random.nextDouble() * 2.8); // Expected ROI 1.2-4.0
                pstmt.executeUpdate();
            }
        }
    }

    public List<String> getTopDemographics() {
        List<String> demographics = new ArrayList<>();
        
        String sql = """
            SELECT age_group, gender, COUNT(*) as count 
            FROM customer_demographics 
            GROUP BY age_group, gender 
            ORDER BY count DESC 
            LIMIT 5
            """;
        
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                String demographic = rs.getString("age_group") + ", " + rs.getString("gender") + 
                                   " (" + rs.getInt("count") + " customers)";
                demographics.add(demographic);
            }
        } catch (SQLException e) {
            System.out.println("Error getting top demographics: " + e.getMessage());
            e.printStackTrace();
        }
        
        return demographics;
    }

    public List<String> getTopProductPreferences() {
        List<String> preferences = new ArrayList<>();
        
        String sql = """
            SELECT product_name, AVG(preference_score) as avg_score, COUNT(*) as count 
            FROM product_preferences 
            GROUP BY product_name 
            ORDER BY avg_score DESC, count DESC 
            LIMIT 5
            """;
        
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                String preference = rs.getString("product_name") + 
                                  " (Score: " + String.format("%.1f", rs.getDouble("avg_score")) + 
                                  ", Customers: " + rs.getInt("count") + ")";
                preferences.add(preference);
            }
        } catch (SQLException e) {
            System.out.println("Error getting top product preferences: " + e.getMessage());
            e.printStackTrace();
        }
        
        return preferences;
    }

    public List<String> getActiveCampaigns() {
        List<String> campaigns = new ArrayList<>();
        
        String sql = """
            SELECT campaign_name, target_product, budget, expected_roi 
            FROM marketing_campaigns 
            WHERE datetime('now') BETWEEN start_date AND end_date 
            ORDER BY budget DESC
            """;
        
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                String campaign = rs.getString("campaign_name") + 
                                " (Target: " + rs.getString("target_product") + 
                                ", Budget: $" + String.format("%.2f", rs.getDouble("budget")) + 
                                ", Expected ROI: " + String.format("%.1fx", rs.getDouble("expected_roi")) + ")";
                campaigns.add(campaign);
            }
        } catch (SQLException e) {
            System.out.println("Error getting active campaigns: " + e.getMessage());
            e.printStackTrace();
        }
        
        return campaigns;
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