package src;

import java.util.*;
import java.sql.*;

public class AprioriRecommendation {
    private DatabaseManager dbManager;
    private double minSupport;
    private double minConfidence;
    
    public AprioriRecommendation(DatabaseManager dbManager) {
        this.dbManager = dbManager;
        this.minSupport = 0.2; // 20% minimum support
        this.minConfidence = 0.6; // 60% minimum confidence
    }
    
    // Transaction class to represent a single purchase
    public static class Transaction {
        private Set<String> items;
        private String transactionId;
        
        public Transaction(String transactionId) {
            this.transactionId = transactionId;
            this.items = new HashSet<>();
        }
        
        public void addItem(String item) {
            items.add(item);
        }
        
        public Set<String> getItems() {
            return items;
        }
        
        public String getTransactionId() {
            return transactionId;
        }
    }
    
    // Association Rule class
    public static class AssociationRule {
        private Set<String> antecedent;
        private Set<String> consequent;
        private double support;
        private double confidence;
        
        public AssociationRule(Set<String> antecedent, Set<String> consequent, double support, double confidence) {
            this.antecedent = antecedent;
            this.consequent = consequent;
            this.support = support;
            this.confidence = confidence;
        }
        
        public Set<String> getAntecedent() { return antecedent; }
        public Set<String> getConsequent() { return consequent; }
        public double getSupport() { return support; }
        public double getConfidence() { return confidence; }
        
        @Override
        public String toString() {
            return String.format("%s => %s (Support: %.2f, Confidence: %.2f)", 
                antecedent, consequent, support, confidence);
        }
    }
    
    // Get transactions from database (group by time window)
    public List<Transaction> getTransactions() {
        List<Transaction> transactions = new ArrayList<>();
        
        if (dbManager == null) {
            System.out.println("Warning: Database not available. Using sample data.");
            return generateSampleTransactions();
        }
        
        try {
            // Get real transaction data from database
            List<List<String>> dbTransactions = dbManager.getSalesTransactions();
            
            if (dbTransactions == null || dbTransactions.isEmpty()) {
                System.out.println("No transaction data found in database. Using sample data.");
                return generateSampleTransactions();
            }
            
            // Convert database transactions to Transaction objects
            for (int i = 0; i < dbTransactions.size(); i++) {
                Transaction transaction = new Transaction("T" + (i + 1));
                for (String productName : dbTransactions.get(i)) {
                    transaction.addItem(productName);
                }
                transactions.add(transaction);
            }
            
            System.out.println("Loaded " + transactions.size() + " real transactions from database.");
            return transactions;
        } catch (Exception e) {
            System.out.println("Error loading transactions: " + e.getMessage() + ". Using sample data.");
            return generateSampleTransactions();
        }
    }
    
    // Generate sample transactions for demonstration
    private List<Transaction> generateSampleTransactions() {
        List<Transaction> transactions = new ArrayList<>();
        
        // Sample transaction data
        String[][] sampleData = {
            {"Pen", "Notebook", "Eraser"},
            {"Pen", "Pencil"},
            {"Notebook", "Eraser", "Ruler"},
            {"Pen", "Notebook"},
            {"Pencil", "Eraser"},
            {"Pen", "Notebook", "Pencil"},
            {"Ruler", "Eraser"},
            {"Pen", "Eraser"},
            {"Notebook", "Pencil", "Ruler"},
            {"Pen", "Notebook", "Eraser", "Pencil"}
        };
        
        for (int i = 0; i < sampleData.length; i++) {
            Transaction transaction = new Transaction("T" + (i + 1));
            for (String item : sampleData[i]) {
                transaction.addItem(item);
            }
            transactions.add(transaction);
        }
        
        return transactions;
    }
    
    // Find frequent 1-itemsets
    public Map<Set<String>, Integer> findFrequentOneItemsets(List<Transaction> transactions) {
        Map<Set<String>, Integer> itemCounts = new HashMap<>();
        
        for (Transaction transaction : transactions) {
            for (String item : transaction.getItems()) {
                Set<String> itemset = new HashSet<>();
                itemset.add(item);
                itemCounts.put(itemset, itemCounts.getOrDefault(itemset, 0) + 1);
            }
        }
        
        // Filter by minimum support
        Map<Set<String>, Integer> frequentItemsets = new HashMap<>();
        int minSupportCount = (int) Math.ceil(minSupport * transactions.size());
        
        for (Map.Entry<Set<String>, Integer> entry : itemCounts.entrySet()) {
            if (entry.getValue() >= minSupportCount) {
                frequentItemsets.put(entry.getKey(), entry.getValue());
            }
        }
        
        return frequentItemsets;
    }
    
    // Generate candidate itemsets of size k+1 from frequent itemsets of size k
    public Set<Set<String>> generateCandidates(Set<Set<String>> frequentItemsets, int k) {
        Set<Set<String>> candidates = new HashSet<>();
        List<Set<String>> itemsetList = new ArrayList<>(frequentItemsets);
        
        for (int i = 0; i < itemsetList.size(); i++) {
            for (int j = i + 1; j < itemsetList.size(); j++) {
                Set<String> itemset1 = itemsetList.get(i);
                Set<String> itemset2 = itemsetList.get(j);
                
                Set<String> union = new HashSet<>(itemset1);
                union.addAll(itemset2);
                
                if (union.size() == k + 1) {
                    candidates.add(union);
                }
            }
        }
        
        return candidates;
    }
    
    // Count support for candidate itemsets
    public Map<Set<String>, Integer> countSupport(List<Transaction> transactions, Set<Set<String>> candidates) {
        Map<Set<String>, Integer> supportCounts = new HashMap<>();
        
        for (Set<String> candidate : candidates) {
            int count = 0;
            for (Transaction transaction : transactions) {
                if (transaction.getItems().containsAll(candidate)) {
                    count++;
                }
            }
            supportCounts.put(candidate, count);
        }
        
        return supportCounts;
    }
    
    // Main Apriori algorithm
    public Map<Set<String>, Integer> apriori(List<Transaction> transactions) {
        Map<Set<String>, Integer> allFrequentItemsets = new HashMap<>();
        
        // Find frequent 1-itemsets
        Map<Set<String>, Integer> frequentItemsets = findFrequentOneItemsets(transactions);
        allFrequentItemsets.putAll(frequentItemsets);
        
        int k = 1;
        while (!frequentItemsets.isEmpty()) {
            // Generate candidates
            Set<Set<String>> candidates = generateCandidates(frequentItemsets.keySet(), k);
            
            if (candidates.isEmpty()) break;
            
            // Count support for candidates
            Map<Set<String>, Integer> candidateSupport = countSupport(transactions, candidates);
            
            // Filter by minimum support
            frequentItemsets = new HashMap<>();
            int minSupportCount = (int) Math.ceil(minSupport * transactions.size());
            
            for (Map.Entry<Set<String>, Integer> entry : candidateSupport.entrySet()) {
                if (entry.getValue() >= minSupportCount) {
                    frequentItemsets.put(entry.getKey(), entry.getValue());
                }
            }
            
            allFrequentItemsets.putAll(frequentItemsets);
            k++;
        }
        
        return allFrequentItemsets;
    }
    
    // Generate association rules from frequent itemsets
    public List<AssociationRule> generateAssociationRules(Map<Set<String>, Integer> frequentItemsets, int totalTransactions) {
        List<AssociationRule> rules = new ArrayList<>();
        
        for (Map.Entry<Set<String>, Integer> entry : frequentItemsets.entrySet()) {
            Set<String> itemset = entry.getKey();
            int itemsetSupport = entry.getValue();
            
            if (itemset.size() < 2) continue; // Need at least 2 items for a rule
            
            // Generate all possible antecedent-consequent combinations
            List<String> items = new ArrayList<>(itemset);
            for (int i = 1; i < (1 << items.size()) - 1; i++) {
                Set<String> antecedent = new HashSet<>();
                Set<String> consequent = new HashSet<>();
                
                for (int j = 0; j < items.size(); j++) {
                    if ((i & (1 << j)) != 0) {
                        antecedent.add(items.get(j));
                    } else {
                        consequent.add(items.get(j));
                    }
                }
                
                if (antecedent.isEmpty() || consequent.isEmpty()) continue;
                
                // Calculate confidence
                Integer antecedentSupport = frequentItemsets.get(antecedent);
                if (antecedentSupport != null && antecedentSupport > 0) {
                    double confidence = (double) itemsetSupport / antecedentSupport;
                    double support = (double) itemsetSupport / totalTransactions;
                    
                    if (confidence >= minConfidence) {
                        rules.add(new AssociationRule(antecedent, consequent, support, confidence));
                    }
                }
            }
        }
        
        // Sort rules by confidence (descending)
        rules.sort((r1, r2) -> Double.compare(r2.getConfidence(), r1.getConfidence()));
        
        return rules;
    }
    
    // Get product recommendations based on current cart
    public List<String> getRecommendations(List<String> currentCart) {
        List<Transaction> transactions = getTransactions();
        Map<Set<String>, Integer> frequentItemsets = apriori(transactions);
        List<AssociationRule> rules = generateAssociationRules(frequentItemsets, transactions.size());
        
        Set<String> recommendations = new HashSet<>();
        Set<String> cartSet = new HashSet<>(currentCart);
        
        for (AssociationRule rule : rules) {
            if (cartSet.containsAll(rule.getAntecedent())) {
                recommendations.addAll(rule.getConsequent());
            }
        }
        
        // Remove items already in cart
        recommendations.removeAll(cartSet);
        
        return new ArrayList<>(recommendations);
    }
    
    // Get analysis report
    public String getAnalysisReport() {
        List<Transaction> transactions = getTransactions();
        Map<Set<String>, Integer> frequentItemsets = apriori(transactions);
        List<AssociationRule> rules = generateAssociationRules(frequentItemsets, transactions.size());
        
        StringBuilder report = new StringBuilder();
        report.append("=== APRIORI MARKET BASKET ANALYSIS ===\n\n");
        report.append(String.format("Total Transactions: %d\n", transactions.size()));
        report.append(String.format("Minimum Support: %.1f%%\n", minSupport * 100));
        report.append(String.format("Minimum Confidence: %.1f%%\n\n", minConfidence * 100));
        
        report.append("FREQUENT ITEMSETS:\n");
        for (Map.Entry<Set<String>, Integer> entry : frequentItemsets.entrySet()) {
            double support = (double) entry.getValue() / transactions.size();
            report.append(String.format("%s: Support = %.2f (Count: %d)\n", 
                entry.getKey(), support, entry.getValue()));
        }
        
        report.append("\nASSOCIATION RULES:\n");
        for (AssociationRule rule : rules) {
            report.append(rule.toString()).append("\n");
        }
        
        return report.toString();
    }
    
    // Setters for parameters
    public void setMinSupport(double minSupport) {
        this.minSupport = minSupport;
    }
    
    public void setMinConfidence(double minConfidence) {
        this.minConfidence = minConfidence;
    }
    
    // Product Position class for 2D arrangement
    public static class ProductPosition {
        private String productName;
        private double x;
        private double y;
        private double associationStrength;
        
        public ProductPosition(String productName, double x, double y, double associationStrength) {
            this.productName = productName;
            this.x = x;
            this.y = y;
            this.associationStrength = associationStrength;
        }
        
        public String getProductName() { return productName; }
        public double getX() { return x; }
        public double getY() { return y; }
        public double getAssociationStrength() { return associationStrength; }
    }
    
    // Generate 2D arrangement based on Apriori algorithm results
    public List<ProductPosition> generate2DArrangement() {
        List<Transaction> transactions = getTransactions();
        Map<Set<String>, Integer> frequentItemsets = apriori(transactions);
        List<AssociationRule> rules = generateAssociationRules(frequentItemsets, transactions.size());
        
        // Get all unique products
        Set<String> allProducts = new HashSet<>();
        for (Transaction transaction : transactions) {
            allProducts.addAll(transaction.getItems());
        }
        
        List<ProductPosition> positions = new ArrayList<>();
        
        // Calculate association matrix
        Map<String, Map<String, Double>> associationMatrix = new HashMap<>();
        for (String product : allProducts) {
            associationMatrix.put(product, new HashMap<>());
        }
        
        // Fill association matrix with rule confidences
        for (AssociationRule rule : rules) {
            for (String antecedent : rule.antecedent) {
                for (String consequent : rule.consequent) {
                    associationMatrix.get(antecedent).put(consequent, rule.confidence);
                    associationMatrix.get(consequent).put(antecedent, rule.confidence);
                }
            }
        }
        
        // Use force-directed layout algorithm for 2D positioning
        Map<String, Double> xPos = new HashMap<>();
        Map<String, Double> yPos = new HashMap<>();
        
        // Initialize random positions
        Random random = new Random(42); // Fixed seed for consistency
        for (String product : allProducts) {
            xPos.put(product, random.nextDouble() * 400 + 100);
            yPos.put(product, random.nextDouble() * 400 + 100);
        }
        
        // Force-directed layout iterations
        for (int iteration = 0; iteration < 100; iteration++) {
            Map<String, Double> forceX = new HashMap<>();
            Map<String, Double> forceY = new HashMap<>();
            
            // Initialize forces
            for (String product : allProducts) {
                forceX.put(product, 0.0);
                forceY.put(product, 0.0);
            }
            
            // Calculate attractive forces between associated products
            for (String product1 : allProducts) {
                for (String product2 : allProducts) {
                    if (!product1.equals(product2)) {
                        double association = associationMatrix.get(product1).getOrDefault(product2, 0.0);
                        
                        double dx = xPos.get(product2) - xPos.get(product1);
                        double dy = yPos.get(product2) - yPos.get(product1);
                        double distance = Math.sqrt(dx * dx + dy * dy);
                        
                        if (distance > 0) {
                            // Attractive force for associated products
                            double attractiveForce = association * 0.1;
                            forceX.put(product1, forceX.get(product1) + attractiveForce * dx / distance);
                            forceY.put(product1, forceY.get(product1) + attractiveForce * dy / distance);
                            
                            // Repulsive force to prevent overlap
                            double repulsiveForce = 1000.0 / (distance * distance);
                            forceX.put(product1, forceX.get(product1) - repulsiveForce * dx / distance);
                            forceY.put(product1, forceY.get(product1) - repulsiveForce * dy / distance);
                        }
                    }
                }
            }
            
            // Update positions
            for (String product : allProducts) {
                double newX = xPos.get(product) + forceX.get(product) * 0.1;
                double newY = yPos.get(product) + forceY.get(product) * 0.1;
                
                // Keep within bounds
                newX = Math.max(50, Math.min(550, newX));
                newY = Math.max(50, Math.min(450, newY));
                
                xPos.put(product, newX);
                yPos.put(product, newY);
            }
        }
        
        // Create final positions with association strength
        for (String product : allProducts) {
            double totalAssociation = 0.0;
            for (String other : allProducts) {
                if (!product.equals(other)) {
                    totalAssociation += associationMatrix.get(product).getOrDefault(other, 0.0);
                }
            }
            
            positions.add(new ProductPosition(
                product, 
                xPos.get(product), 
                yPos.get(product), 
                totalAssociation
            ));
        }
        
        return positions;
    }
    
    // Generate 2D grid layout as a 2D array with product names
    public String[][] generate2DShelfLayout(int gridWidth, int gridHeight) {
        List<Transaction> transactions = getTransactions();
        Map<Set<String>, Integer> frequentItemsets = apriori(transactions);
        List<AssociationRule> rules = generateAssociationRules(frequentItemsets, transactions.size());
        
        // Get all unique products
        Set<String> allProducts = new HashSet<>();
        for (Transaction transaction : transactions) {
            allProducts.addAll(transaction.getItems());
        }
        
        List<String> productList = new ArrayList<>(allProducts);
        String[][] shelfLayout = new String[gridHeight][gridWidth];
        
        // Initialize grid with empty cells
        for (int i = 0; i < gridHeight; i++) {
            for (int j = 0; j < gridWidth; j++) {
                shelfLayout[i][j] = "[EMPTY]";
            }
        }
        
        if (productList.isEmpty()) {
            return shelfLayout;
        }
        
        // Calculate association matrix
        Map<String, Map<String, Double>> associationMatrix = new HashMap<>();
        for (String product : allProducts) {
            associationMatrix.put(product, new HashMap<>());
        }
        
        // Fill association matrix with rule confidences
        for (AssociationRule rule : rules) {
            for (String antecedent : rule.antecedent) {
                for (String consequent : rule.consequent) {
                    double currentConfidence = associationMatrix.get(antecedent).getOrDefault(consequent, 0.0);
                    associationMatrix.get(antecedent).put(consequent, Math.max(currentConfidence, rule.confidence));
                    associationMatrix.get(consequent).put(antecedent, Math.max(currentConfidence, rule.confidence));
                }
            }
        }
        
        // Place products using greedy algorithm
        Set<String> placedProducts = new HashSet<>();
        
        // Start with the product that has the most associations
        String startProduct = findProductWithMostAssociations(productList, associationMatrix);
        int startRow = gridHeight / 2;
        int startCol = gridWidth / 2;
        shelfLayout[startRow][startCol] = startProduct;
        placedProducts.add(startProduct);
        
        // Place remaining products
        while (placedProducts.size() < productList.size() && placedProducts.size() < gridWidth * gridHeight) {
            String bestProduct = null;
            int bestRow = -1, bestCol = -1;
            double bestScore = -1;
            
            // Find the best product-position combination
            for (String product : productList) {
                if (placedProducts.contains(product)) continue;
                
                for (int row = 0; row < gridHeight; row++) {
                    for (int col = 0; col < gridWidth; col++) {
                        if (!shelfLayout[row][col].equals("[EMPTY]")) continue;
                        
                        double score = calculatePositionScore(product, row, col, shelfLayout, associationMatrix, gridHeight, gridWidth);
                        if (score > bestScore) {
                            bestScore = score;
                            bestProduct = product;
                            bestRow = row;
                            bestCol = col;
                        }
                    }
                }
            }
            
            if (bestProduct != null) {
                shelfLayout[bestRow][bestCol] = bestProduct;
                placedProducts.add(bestProduct);
            } else {
                // Place remaining products in any available spot
                for (String product : productList) {
                    if (placedProducts.contains(product)) continue;
                    for (int row = 0; row < gridHeight; row++) {
                        for (int col = 0; col < gridWidth; col++) {
                            if (shelfLayout[row][col].equals("[EMPTY]")) {
                                shelfLayout[row][col] = product;
                                placedProducts.add(product);
                                break;
                            }
                        }
                        if (placedProducts.contains(product)) break;
                    }
                }
                break;
            }
        }
        
        return shelfLayout;
    }
    
    private String findProductWithMostAssociations(List<String> products, Map<String, Map<String, Double>> associationMatrix) {
        String bestProduct = products.get(0);
        int maxAssociations = 0;
        
        for (String product : products) {
            int associationCount = associationMatrix.get(product).size();
            if (associationCount > maxAssociations) {
                maxAssociations = associationCount;
                bestProduct = product;
            }
        }
        
        return bestProduct;
    }
    
    private double calculatePositionScore(String product, int row, int col, String[][] grid, 
                                        Map<String, Map<String, Double>> associationMatrix, 
                                        int gridHeight, int gridWidth) {
        double score = 0.0;
        
        // Check all adjacent positions (8-directional)
        int[] dRow = {-1, -1, -1, 0, 0, 1, 1, 1};
        int[] dCol = {-1, 0, 1, -1, 1, -1, 0, 1};
        
        for (int i = 0; i < 8; i++) {
            int newRow = row + dRow[i];
            int newCol = col + dCol[i];
            
            if (newRow >= 0 && newRow < gridHeight && newCol >= 0 && newCol < gridWidth) {
                String adjacentProduct = grid[newRow][newCol];
                if (!adjacentProduct.equals("[EMPTY]")) {
                    double association = associationMatrix.get(product).getOrDefault(adjacentProduct, 0.0);
                    // Weight closer positions more heavily
                    double weight = (i < 4) ? 1.0 : 0.7; // Direct neighbors vs diagonal neighbors
                    score += association * weight;
                }
            }
        }
        
        return score;
    }
    
    // Get formatted shelf layout as string
    public String getShelfLayoutReport(int gridWidth, int gridHeight) {
        String[][] layout = generate2DShelfLayout(gridWidth, gridHeight);
        StringBuilder report = new StringBuilder();
        
        report.append("\n=== 2D SHELF LAYOUT ===\n");
        report.append(String.format("Grid Size: %dx%d\n\n", gridWidth, gridHeight));
        
        // Add column headers
        report.append("    ");
        for (int col = 0; col < gridWidth; col++) {
            report.append(String.format("%12s", "Col " + col));
        }
        report.append("\n");
        
        // Add rows with data
        for (int row = 0; row < gridHeight; row++) {
            report.append(String.format("R%d: ", row));
            for (int col = 0; col < gridWidth; col++) {
                String cellContent = layout[row][col];
                if (cellContent.length() > 10) {
                    cellContent = cellContent.substring(0, 10);
                }
                report.append(String.format("%12s", cellContent));
            }
            report.append("\n");
        }
        
        report.append("\nNote: Products with strong associations are placed adjacent to each other.\n");
        report.append("Empty cells are marked as [EMPTY].\n");
        
        return report.toString();
    }
}