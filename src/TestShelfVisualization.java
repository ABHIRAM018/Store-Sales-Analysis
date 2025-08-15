package src;

import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class TestShelfVisualization {
    public static void main(String[] args) {
        System.out.println("Testing shelf visualization with sample data...");
        
        // Create sample products instead of loading from database
        List<Product> products = createSampleProducts();
        
        System.out.println("Created " + products.size() + " sample products.");
        
        // Create and display the shelf visualization in a frame
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Shelf Visualization Test");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1200, 800);
            frame.setLocationRelativeTo(null);
            
            // Create a simple frame with a custom panel that uses the same visualization logic
            JPanel shelfPanel = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2d = (Graphics2D) g;
                    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    
                    // Draw shelf background
                    GradientPaint shelfGradient = new GradientPaint(
                        0, 0, new Color(245, 240, 230),
                        0, getHeight(), new Color(225, 215, 200)
                    );
                    g2d.setPaint(shelfGradient);
                    g2d.fillRect(0, 0, getWidth(), getHeight());
                    
                    // Draw shelf lines
                    g2d.setColor(new Color(180, 160, 140));
                    g2d.setStroke(new BasicStroke(3));
                    for (int i = 80; i < getHeight(); i += 120) {
                        g2d.drawLine(0, i, getWidth(), i);
                        g2d.setColor(new Color(200, 180, 150, 100));
                        g2d.setStroke(new BasicStroke(1, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{3, 7}, 0));
                        g2d.drawLine(0, i + 5, getWidth(), i + 5);
                        g2d.drawLine(0, i - 5, getWidth(), i - 5);
                        g2d.setColor(new Color(180, 160, 140));
                        g2d.setStroke(new BasicStroke(3));
                    }
                    
                    // Draw grid
                    g2d.setColor(new Color(230, 220, 210, 80));
                    g2d.setStroke(new BasicStroke(0.8f));
                    for (int i = 0; i < getWidth(); i += 50) {
                        g2d.drawLine(i, 0, i, getHeight());
                    }
                    for (int i = 0; i < getHeight(); i += 50) {
                        g2d.drawLine(0, i, getWidth(), i);
                    }
                    
                    // Draw products
                    if (products != null && !products.isEmpty()) {
                        int shelfCount = Math.min(5, (getHeight() / 120) + 1);
                        int productsPerShelf = Math.max(1, products.size() / shelfCount);
                        
                        for (int i = 0; i < Math.min(products.size(), shelfCount * productsPerShelf); i++) {
                            Product product = products.get(i);
                            int shelfIndex = i / productsPerShelf;
                            int positionOnShelf = i % productsPerShelf;
                            
                            int shelfY = 40 + (shelfIndex * 120);
                            int x = 50 + (positionOnShelf * (getWidth() - 100) / Math.max(1, productsPerShelf - 1));
                            int y = shelfY;
                            
                            // Draw product box
                            String category = getProductCategory(product.getName());
                            Color baseColor;
                            switch (category) {
                                case "Dairy": baseColor = new Color(100, 180, 255); break;
                                case "Bakery": baseColor = new Color(255, 200, 100); break;
                                case "Beverage": baseColor = new Color(100, 200, 150); break;
                                default: baseColor = new Color(200, 150, 200); break;
                            }
                            
                            int boxWidth = 80;
                            int boxHeight = 60;
                            
                            // Draw 3D box effect
                            g2d.setColor(baseColor);
                            g2d.fillRoundRect(x - boxWidth/2, y - boxHeight/2, boxWidth, boxHeight, 10, 10);
                            
                            // Top face
                            int[] xPoints = {x - boxWidth/2, x + boxWidth/2, x + boxWidth/2 + 10, x - boxWidth/2 + 10};
                            int[] yPoints = {y - boxHeight/2, y - boxHeight/2, y - boxHeight/2 - 10, y - boxHeight/2 - 10};
                            g2d.setColor(baseColor.brighter());
                            g2d.fillPolygon(xPoints, yPoints, 4);
                            
                            // Right face
                            int[] xPoints2 = {x + boxWidth/2, x + boxWidth/2 + 10, x + boxWidth/2 + 10, x + boxWidth/2};
                            int[] yPoints2 = {y - boxHeight/2, y - boxHeight/2 - 10, y + boxHeight/2 - 10, y + boxHeight/2};
                            g2d.setColor(baseColor.darker());
                            g2d.fillPolygon(xPoints2, yPoints2, 4);
                            
                            // Draw product name
                            g2d.setColor(Color.BLACK);
                            g2d.setFont(new Font("Arial", Font.BOLD, 10));
                            String displayName = product.getName();
                            if (displayName.length() > 12) {
                                displayName = displayName.substring(0, 10) + "...";
                            }
                            FontMetrics fm = g2d.getFontMetrics();
                            g2d.drawString(displayName, x - fm.stringWidth(displayName)/2, y);
                            
                            // Draw price
                            g2d.setFont(new Font("Arial", Font.PLAIN, 9));
                            String price = String.format("$%.2f", product.getPrice());
                            g2d.drawString(price, x - fm.stringWidth(price)/2, y + 15);
                            
                            // Draw stock indicator
                            int stockBarWidth = 60;
                            int stockBarHeight = 5;
                            g2d.setColor(Color.GRAY);
                            g2d.fillRect(x - stockBarWidth/2, y + 20, stockBarWidth, stockBarHeight);
                            
                            // Calculate stock percentage (max at 20 items)
                            float stockPercentage = Math.min(1.0f, product.getStockCount() / 20.0f);
                            Color stockColor = new Color(
                                (int)(255 * (1 - stockPercentage)),
                                (int)(255 * stockPercentage),
                                0
                            );
                            g2d.setColor(stockColor);
                            g2d.fillRect(x - stockBarWidth/2, y + 20, (int)(stockBarWidth * stockPercentage), stockBarHeight);
                        }
                    } else {
                        // No products to display
                        g2d.setColor(Color.GRAY);
                        g2d.setFont(new Font("Arial", Font.BOLD, 16));
                        String message = "No products available to display";
                        FontMetrics fm = g2d.getFontMetrics();
                        int x = (getWidth() - fm.stringWidth(message)) / 2;
                        int y = getHeight() / 2;
                        g2d.drawString(message, x, y);
                    }
                }
                
                // Helper method to categorize products
                private String getProductCategory(String productName) {
                    productName = productName.toLowerCase();
                    if (productName.contains("milk") || productName.contains("cheese") || 
                        productName.contains("yogurt") || productName.contains("butter")) {
                        return "Dairy";
                    } else if (productName.contains("bread") || productName.contains("cake") || 
                               productName.contains("cookie") || productName.contains("pastry")) {
                        return "Bakery";
                    } else if (productName.contains("juice") || productName.contains("water") || 
                               productName.contains("soda") || productName.contains("coffee")) {
                        return "Beverage";
                    } else {
                        return "Other";
                    }
                }
            };
            
            shelfPanel.setPreferredSize(new Dimension(1000, 650));
            frame.add(new JScrollPane(shelfPanel), BorderLayout.CENTER);
            
            JLabel infoLabel = new JLabel("<html><body style='width: 400px'>"
                    + "<b>About this view:</b> Products are arranged on shelves. "
                    + "Colors indicate product categories. Stock levels are shown with colored bars.</body></html>");
            infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            frame.add(infoLabel, BorderLayout.SOUTH);
            
            frame.pack();
            frame.setVisible(true);
        });
    }
    
    private static List<Product> createSampleProducts() {
        List<Product> products = new ArrayList<>();
        
        // Add dairy products
        products.add(new Product("Milk 1L", 2.99));
        products.add(new Product("Cheese 500g", 4.99));
        products.add(new Product("Yogurt Pack", 3.49));
        products.add(new Product("Butter 250g", 2.79));
        
        // Add bakery products
        products.add(new Product("White Bread", 1.99));
        products.add(new Product("Chocolate Cake", 12.99));
        products.add(new Product("Cookies 12pk", 3.99));
        products.add(new Product("Croissants 6pk", 4.49));
        
        // Add beverage products
        products.add(new Product("Orange Juice 1L", 2.49));
        products.add(new Product("Bottled Water 6pk", 3.99));
        products.add(new Product("Cola 2L", 1.79));
        products.add(new Product("Coffee Beans 500g", 8.99));
        
        // Add other products
        products.add(new Product("Pasta 500g", 1.29));
        products.add(new Product("Rice 1kg", 2.49));
        products.add(new Product("Canned Soup", 1.19));
        products.add(new Product("Chocolate Bar", 0.99));
        products.add(new Product("Potato Chips", 2.29));
        products.add(new Product("Cereal 500g", 3.49));
        products.add(new Product("Frozen Pizza", 4.99));
        
        // Set some stock counts for visualization
        for (Product product : products) {
            // Set random stock between 1 and 20
            product.setStockCount((int)(Math.random() * 20) + 1);
        }
        
        return products;
    }
}