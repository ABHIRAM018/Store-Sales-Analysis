package src;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class StoreApp extends JFrame {
    private List<Product> products;
    private JTextArea outputArea;
    private JPanel chartPanel;
    private int salesThreshold = 10;
    private DatabaseManager dbManager;
    private AnalyticsDatabase analyticsDb;

    private JTextField productNameField;
    private JTextField priceField;
    private JTextField stockField;
    private JTextField saleProductField;
    private JTextField quantityField;
    private JLabel statusLabel;
    private JProgressBar memoryBar;
    private Timer statusUpdateTimer;
    private JTable productTable;
    private JTable salesTable;

    // Inner class for shelf visualization
    private class ShelfVisualizationPanel extends JPanel {
        private long startTime = System.currentTimeMillis();
        private final int ANIMATION_DURATION = 1000;

        public ShelfVisualizationPanel() {
            setPreferredSize(new Dimension(1000, 650));
            addMouseWheelListener(e -> resetAnimation());
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            
            // Calculate animation progress
            long currentTime = System.currentTimeMillis();
            float progress = Math.min(1.0f, (currentTime - startTime) / (float) ANIMATION_DURATION);
            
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
                    
                    // Apply animation
                    if (progress < 1.0f) {
                        y = shelfY + (int)((1.0f - progress) * 50);
                        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, progress));
                    }
                    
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
                    
                    // Reset composite if we were animating
                    if (progress < 1.0f) {
                        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
                    }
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
            
            // If animation is still in progress, request another repaint
            if (progress < 1.0f) {
                repaint();
            }
        }

        public void resetAnimation() {
            startTime = System.currentTimeMillis();
            repaint();
        }

        private String getProductCategory(String productName) {
            productName = productName.toLowerCase();
            if (productName.contains("milk") || productName.contains("cheese") || productName.contains("yogurt") || productName.contains("butter")) {
                return "Dairy";
            } else if (productName.contains("bread") || productName.contains("cereal") || productName.contains("cookie") || productName.contains("cake")) {
                return "Bakery";
            } else if (productName.contains("coffee") || productName.contains("tea") || productName.contains("juice") || productName.contains("water")) {
                return "Beverage";
            } else {
                return "Grocery";
            }
        }
    }

    public StoreApp() {
        products = new ArrayList<>();
        try {
            // Initialize main database
            dbManager = new DatabaseManager();
            if (dbManager != null) {
                products = dbManager.getAllProducts();
                if (products.isEmpty()) {
                    System.out.println("No products found in database. Starting with empty product list.");
                } else {
                    System.out.println("Loaded " + products.size() + " products from database.");
                }
            }
            
            // Initialize analytics database
            analyticsDb = new AnalyticsDatabase();
            System.out.println("Analytics database connected successfully.");
            
        } catch (Exception e) {
            System.out.println("Warning: Database connection failed. Running without database support.");
            e.printStackTrace();
            dbManager = null;
            analyticsDb = null;
        }
        setupUI();
    }

    private void setupUI() {
        setTitle("Store Sales Analyzer - Modern UI");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(15, 15));
        
        // Add window listener to close database connections
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeAllDatabases();
            }
        });

        JToolBar toolBar = createToolBar();
        add(toolBar, BorderLayout.NORTH);

        JPanel mainContent = new JPanel(new BorderLayout(15, 15));
        mainContent.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTabbedPane leftTabbedPane = new JTabbedPane();
        leftTabbedPane.setPreferredSize(new Dimension(350, 0));
        leftTabbedPane.addTab("Products", createInputPanel());
        leftTabbedPane.addTab("Sales", createSalesPanel());

        JTabbedPane rightTabbedPane = new JTabbedPane();
        rightTabbedPane.addTab("Sales Chart", chartPanel = createChartPanel());
        rightTabbedPane.addTab("Analytics", createAnalyticsPanel());

        JPanel centerPanel = createOutputPanel();
        centerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(0, 15, 0, 15),
                BorderFactory.createLineBorder(new Color(200, 200, 200), 1, true)
        ));

        mainContent.add(leftTabbedPane, BorderLayout.WEST);
        mainContent.add(centerPanel, BorderLayout.CENTER);
        mainContent.add(rightTabbedPane, BorderLayout.EAST);

        add(mainContent, BorderLayout.CENTER);

        add(createStatusBar(), BorderLayout.SOUTH);

        setSize(1400, 900);
        setLocationRelativeTo(null);

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            SwingUtilities.updateComponentTreeUI(this);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private JToolBar createToolBar() {
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);

        JButton addButton = new JButton("Add Product");
        JButton recordButton = new JButton("Record Sale");
        JButton statsButton = new JButton("Statistics");
        JButton shelfButton = new JButton("Shelf Arrangement");
        JButton aprioriButton = new JButton("Apriori Analysis");
        JButton changeCostButton = new JButton("Change Cost");
        JButton offersButton = new JButton("Products Requiring Offers");
        JButton modifyPriceButton = new JButton("Modify Price");

        addButton.addActionListener(e -> {
            productNameField.requestFocus();
            productNameField.selectAll();
        });

        recordButton.addActionListener(e -> {
            saleProductField.requestFocus();
            saleProductField.selectAll();
        });

        statsButton.addActionListener(e -> showStatistics());
        shelfButton.addActionListener(e -> showShelfArrangement());
        aprioriButton.addActionListener(e -> showAprioriAnalysis());
        changeCostButton.addActionListener(e -> showChangeCostDialog());
        offersButton.addActionListener(e -> showProductsRequiringOffers());
        modifyPriceButton.addActionListener(e -> showModifyPriceDialog());

        toolBar.add(addButton);
        toolBar.add(recordButton);
        toolBar.addSeparator();
        toolBar.add(statsButton);
        toolBar.add(shelfButton);
        toolBar.add(aprioriButton);
        toolBar.add(modifyPriceButton);
        toolBar.add(changeCostButton);
        toolBar.add(offersButton);

        return toolBar;
    }

    private JPanel createInputPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createTitledBorder("Input"));
        panel.setPreferredSize(new Dimension(300, 0));

        JPanel productPanel = new JPanel(new GridLayout(0, 1, 5, 5));
        productPanel.setBorder(BorderFactory.createTitledBorder("Add Product"));

        productNameField = new JTextField(20);
        priceField = new JTextField(20);
        stockField = new JTextField(20);

        productPanel.add(new JLabel("Product Name:"));
        productPanel.add(productNameField);
        productPanel.add(new JLabel("Price:"));
        productPanel.add(priceField);
        productPanel.add(new JLabel("Initial Stock:"));
        productPanel.add(stockField);
        JButton addButton = new JButton("Add Product");

        productPanel.add(addButton);
        panel.add(productPanel);

        JPanel salesPanel = new JPanel(new GridLayout(0, 1, 5, 5));
        salesPanel.setBorder(BorderFactory.createTitledBorder("Record Sale"));

        saleProductField = new JTextField(20);
        quantityField = new JTextField(20);
        JButton recordButton = new JButton("Record Sale");
        JButton multiRecordButton = new JButton("Record Multiple Sales");

        salesPanel.add(new JLabel("Product Name:"));
        salesPanel.add(saleProductField);
        salesPanel.add(new JLabel("Quantity:"));
        salesPanel.add(quantityField);
        salesPanel.add(recordButton);
        salesPanel.add(multiRecordButton);
        panel.add(salesPanel);

        addButton.addActionListener(e -> {
            try {
                String name = productNameField.getText().trim();
                double price = Double.parseDouble(priceField.getText().trim());
                int initialStock = Integer.parseInt(stockField.getText().trim());

                if (name.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Product name cannot be empty", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                Product product = new Product(name, price);
                product.setStockCount(initialStock);
                products.add(product);

                if (dbManager != null) {
                    dbManager.addProduct(product);
                }

                outputArea.append("Added product: " + product + "\n");
                productNameField.setText("");
                priceField.setText("");
                stockField.setText("");

                updateChartPanel();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Invalid price or stock format", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        recordButton.addActionListener(e -> {
            try {
                String productName = saleProductField.getText().trim();
                int quantity = Integer.parseInt(quantityField.getText().trim());

                if (productName.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Product name cannot be empty", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                if (quantity <= 0) {
                    JOptionPane.showMessageDialog(this, "Quantity must be positive", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                Product selectedProduct = findProduct(productName);
                if (selectedProduct == null) {
                    JOptionPane.showMessageDialog(this, "Product not found: " + productName, "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                if (selectedProduct.isOutOfStock()) {
                    JOptionPane.showMessageDialog(this, "Product is out of stock: " + productName, "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                if (quantity > selectedProduct.getStockCount()) {
                    JOptionPane.showMessageDialog(this,
                            "Not enough stock! Available: " + selectedProduct.getStockCount(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                selectedProduct.incrementSales(quantity);

                if (dbManager != null) {
                    try {
                        dbManager.recordSale(selectedProduct, quantity);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Error recording sale in database: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                    }
                }

                outputArea.append(String.format("Recorded sale: %s (Quantity: %d, Remaining Stock: %d)\n",
                        productName, quantity, selectedProduct.getStockCount()));

                saleProductField.setText("");
                quantityField.setText("");

                generateBill(selectedProduct, quantity);

                updateChartPanel();

                if (selectedProduct.getStockCount() < 5) {
                    JOptionPane.showMessageDialog(this,
                            String.format("Low stock warning for %s! Only %d items remaining",
                                    productName, selectedProduct.getStockCount()),
                            "Warning", JOptionPane.WARNING_MESSAGE);
                }

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Invalid quantity format", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        multiRecordButton.addActionListener(e -> showMultipleSalesDialog());

        return panel;
    }

    private Product findProduct(String name) {
        for (Product product : products) {
            if (product.getName().equalsIgnoreCase(name)) {
                return product;
            }
        }
        return null;
    }

    private JPanel createOutputPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Output"));

        outputArea = new JTextArea();
        outputArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(outputArea);
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton statsButton = new JButton("View Statistics");
        JButton shelfButton = new JButton("Shelf Arrangement");
        JButton aprioriButton = new JButton("Apriori Analysis");
        JButton changeCostButton = new JButton("Change Product Costs");
        JButton offersButton = new JButton("Products Requiring Offers");
        JButton modifyPriceButton = new JButton("Modify Price");

        statsButton.addActionListener(e -> showStatistics());
        shelfButton.addActionListener(e -> showShelfArrangement());
        aprioriButton.addActionListener(e -> showAprioriAnalysis());
        changeCostButton.addActionListener(e -> showChangeCostDialog());
        offersButton.addActionListener(e -> showProductsRequiringOffers());
        modifyPriceButton.addActionListener(e -> showModifyPriceDialog());

        buttonPanel.add(statsButton);
        buttonPanel.add(shelfButton);
        buttonPanel.add(aprioriButton);
        buttonPanel.add(changeCostButton);
        buttonPanel.add(offersButton);
        buttonPanel.add(modifyPriceButton);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        return panel;
    }

    private void showStatistics() {
        if (products.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No products available", "Statistics", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Product Performance Dashboard", true);
        dialog.setLayout(new BorderLayout(10, 10));

        JTabbedPane tabbedPane = new JTabbedPane();

        JPanel statsPanel = createStatsPanel();
        JPanel chartPanel = createEnhancedChartPanel();

        tabbedPane.addTab("Statistics", new ImageIcon(), statsPanel, "Detailed Statistics");
        tabbedPane.addTab("Sales Chart", new ImageIcon(), chartPanel, "Visual Sales Analysis");

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JButton modifyPriceButton = new JButton("Modify Price");
        modifyPriceButton.setBackground(new Color(52, 152, 219));
        modifyPriceButton.setForeground(Color.BLUE);
        modifyPriceButton.setFocusPainted(false);
        modifyPriceButton.addActionListener(e -> showModifyPriceDialog());
        buttonPanel.add(modifyPriceButton);

        JButton modifyCostButton = new JButton("Modify Cost");
        modifyCostButton.setBackground(new Color(155, 89, 182));
        modifyCostButton.setForeground(Color.BLUE);
        modifyCostButton.setFocusPainted(false);
        modifyCostButton.addActionListener(e -> showChangeCostDialog());
        buttonPanel.add(modifyCostButton);

        dialog.add(tabbedPane, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.setSize(1000, 700);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JPanel createStatsPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel summaryPanel = new JPanel(new GridLayout(1, 3, 10, 0));
        summaryPanel.add(createMetricPanel("Total Products", String.valueOf(products.size()), new Color(41, 128, 185)));
        summaryPanel.add(createMetricPanel("Total Sales", String.valueOf(products.stream().mapToInt(Product::getSalesCount).sum()), new Color(39, 174, 96)));
        summaryPanel.add(createMetricPanel("Low Stock Items", String.valueOf(products.stream().filter(p -> p.getStockCount() < 5).count()), new Color(192, 57, 43)));

        mainPanel.add(summaryPanel, BorderLayout.NORTH);

        JPanel tablesPanel = new JPanel(new GridLayout(2, 1, 0, 10));

        JPanel topPanel = createProductTable("Top Performing Products", true, new Color(245, 240, 230));
        JPanel lowPanel = createProductTable("Products Needing Attention", false, new Color(139, 240, 230));

        tablesPanel.add(topPanel);
        tablesPanel.add(lowPanel);

        mainPanel.add(tablesPanel, BorderLayout.CENTER);

        return mainPanel;
    }

    private JPanel createMetricPanel(String title, String value, Color color) {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 2),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setForeground(color);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Arial", Font.BOLD, 24));
        valueLabel.setHorizontalAlignment(SwingConstants.CENTER);

        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(valueLabel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createProductTable(String title, boolean topPerformers, Color headerColor) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(headerColor, 2),
                title,
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 14),
                headerColor));

        List<Product> sortedProducts = new ArrayList<>(products);
        Collections.sort(sortedProducts, (p1, p2) -> p2.getSalesCount() - p1.getSalesCount());

        if (!topPerformers) {
            Collections.reverse(sortedProducts);
        }

        String[] columnNames = {"Rank", "Product Name", "Sales", "Stock", "Price", "Trend", "Performance"};
        Object[][] data = new Object[Math.min(5, sortedProducts.size())][7];

        for (int i = 0; i < data.length; i++) {
            Product p = sortedProducts.get(i);
            data[i] = new Object[]{
                    i + 1,
                    p.getName(),
                    p.getSalesCount(),
                    p.getStockCount(),
                    String.format("$%.2f", p.getPrice()),
                    getTrendIndicator(p.getSalesCount()),
                    getPerformanceStars(p.getSalesCount())
            };
        }

        JTable table = new JTable(data, columnNames) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int col) {
                Component comp = super.prepareRenderer(renderer, row, col);
                if (col == 5) { // Trend column
                    String trend = data[row][5].toString();
                    if (trend.contains("+") || trend.equals("GROWING")) {
                        comp.setForeground(new Color(0, 150, 0)); // Green for positive trends
                    } else {
                        comp.setForeground(new Color(150, 0, 0)); // Red for negative trends
                    }
                }
                return comp;
            }
        };

        styleEnhancedTable(table, headerColor);
        panel.add(new JScrollPane(table));
        return panel;
    }

    private void styleEnhancedTable(JTable table, Color headerColor) {
        table.setRowHeight(30);
        table.setFont(new Font("Arial", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        table.getTableHeader().setBackground(headerColor);
        table.getTableHeader().setForeground(Color.BLUE);
        table.setSelectionBackground(new Color(232, 232, 232));
        table.setGridColor(new Color(220, 220, 220));

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);

        for (int i = 0; i < table.getColumnCount(); i++) {
            if (i != 1) { // Skip product name column
                table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
            }
        }

        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(200);
        table.getColumnModel().getColumn(2).setPreferredWidth(70);
        table.getColumnModel().getColumn(3).setPreferredWidth(70);
        table.getColumnModel().getColumn(4).setPreferredWidth(80);
        table.getColumnModel().getColumn(5).setPreferredWidth(60);
        table.getColumnModel().getColumn(6).setPreferredWidth(100);
    }

    private String getTrendIndicator(int salesCount) {
        if (salesCount >= 20) return "HIGH ++";
        if (salesCount >= 10) return "GOOD +";
        if (salesCount >= 5) return "GROWING";
        if (salesCount >= 1) return "STABLE";
        return "LOW -";
    }

    private String getPerformanceStars(int salesCount) {
        StringBuilder performance = new StringBuilder();
        int rating = Math.min(salesCount / 5, 5);

        for (int i = 0; i < 5; i++) {
            if (i < rating) {
                performance.append("*");
            } else {
                performance.append(".");
            }
        }

        String label;
        if (salesCount >= 20) label = " (Excellent)";
        else if (salesCount >= 15) label = " (Very Good)";
        else if (salesCount >= 10) label = " (Good)";
        else if (salesCount >= 5) label = " (Fair)";
        else label = " (Needs Attention)";

        return performance.toString() + label;
    }

    private JPanel createEnhancedChartPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel chartArea = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawChartPanel(g);
            }
        };

        chartArea.setPreferredSize(new Dimension(800, 500));
        panel.add(chartArea, BorderLayout.CENTER);

        return panel;
    }



    private void showShelfArrangement() {
        JDialog dialog = new JDialog(this, "Store Shelf Arrangement", true);
        dialog.setLayout(new BorderLayout(10, 10));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(41, 128, 185));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel titleLabel = new JLabel("Modern Store Shelf Arrangement");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        titleLabel.setForeground(Color.BLUE);
        headerPanel.add(titleLabel, BorderLayout.WEST);

        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        controlPanel.setOpaque(false);

        JLabel typeLabel = new JLabel("Arrangement Type: ");
        typeLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        typeLabel.setForeground(Color.BLUE);

        String[] arrangementOptions = {
                "Performance Based",
                "Category Based",
                "Price Based"
        };

        JComboBox<String> arrangementType = new JComboBox<>(arrangementOptions);
        arrangementType.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        arrangementType.setPreferredSize(new Dimension(200, 30));
        arrangementType.setBackground(new Color(236, 240, 241));
        arrangementType.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(189, 195, 199), 1),
                BorderFactory.createEmptyBorder(2, 5, 2, 5)));

        arrangementType.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (isSelected) {
                    setBackground(new Color(52, 152, 219));
                    setForeground(Color.BLUE);
                } else {
                    setBackground(Color.BLUE);
                    setForeground(new Color(44, 62, 80));
                }
                setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                return c;
            }
        });

        controlPanel.add(typeLabel);
        controlPanel.add(arrangementType);
        headerPanel.add(controlPanel, BorderLayout.EAST);

        ShelfVisualizationPanel shelfPanel = new ShelfVisualizationPanel();
        JScrollPane scrollPane = new JScrollPane(shelfPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        dialog.add(headerPanel, BorderLayout.NORTH);
        dialog.add(scrollPane, BorderLayout.CENTER);

        JPanel footerPanel = new JPanel(new BorderLayout());
        footerPanel.setBackground(new Color(236, 240, 241));
        footerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel infoLabel = new JLabel("<html><body style='width: 400px'>"
                + "<b>About this view:</b> Products are arranged based on the selected criteria. "
                + "Colors indicate product categories. Stock levels are shown with colored bars.</body></html>");
        infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        footerPanel.add(infoLabel, BorderLayout.WEST);

        JButton closeButton = new JButton("Close");
        closeButton.setFont(new Font("Segoe UI", Font.BOLD, 12));
        closeButton.setBackground(new Color(52, 73, 94));
        closeButton.setForeground(Color.BLUE);
        closeButton.setFocusPainted(false);
        closeButton.setBorder(BorderFactory.createEmptyBorder(5, 15, 5, 15));
        closeButton.addActionListener(e -> dialog.dispose());

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.setOpaque(false);
        buttonPanel.add(closeButton);
        footerPanel.add(buttonPanel, BorderLayout.EAST);

        dialog.add(footerPanel, BorderLayout.SOUTH);

        arrangementType.addActionListener(e -> {
            shelfPanel.resetAnimation();
        });

        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showAprioriAnalysis() {
        AprioriRecommendation apriori = new AprioriRecommendation(dbManager);
        apriori.setMinSupport(0.2);
        apriori.setMinConfidence(0.6);

        JDialog dialog = new JDialog(this, "Apriori Analysis - Product Arrangement", true);
        dialog.setLayout(new BorderLayout());

        JTabbedPane tabbedPane = new JTabbedPane();

        JPanel shelfGridPanel = createShelfGridPanel(apriori);
        tabbedPane.addTab("2D Shelf Grid", shelfGridPanel);

        JPanel arrangementPanel = create2DArrangementPanel(apriori);
        tabbedPane.addTab("Visual Arrangement", arrangementPanel);

        String analysisReport = apriori.getAnalysisReport();
        JTextArea reportArea = new JTextArea(analysisReport);
        reportArea.setEditable(false);
        reportArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(reportArea);
        tabbedPane.addTab("Analysis Report", scrollPane);

        dialog.add(tabbedPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel();
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dialog.dispose());
        buttonPanel.add(closeButton);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        dialog.setSize(900, 700);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JPanel createShelfGridPanel(AprioriRecommendation apriori) {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel controlPanel = new JPanel(new FlowLayout());
        controlPanel.add(new JLabel("Grid Size:"));
        JSpinner widthSpinner = new JSpinner(new SpinnerNumberModel(5, 3, 10, 1));
        JSpinner heightSpinner = new JSpinner(new SpinnerNumberModel(4, 3, 8, 1));

        controlPanel.add(new JLabel("Width:"));
        controlPanel.add(widthSpinner);
        controlPanel.add(new JLabel("Height:"));
        controlPanel.add(heightSpinner);

        JButton generateButton = new JButton("Generate Layout");
        controlPanel.add(generateButton);

        JTextArea gridArea = new JTextArea();
        gridArea.setEditable(false);
        gridArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane gridScrollPane = new JScrollPane(gridArea);

        String initialLayout = apriori.getShelfLayoutReport(5, 4);
        gridArea.setText(initialLayout);

        generateButton.addActionListener(e -> {
            int width = (Integer) widthSpinner.getValue();
            int height = (Integer) heightSpinner.getValue();
            String layout = apriori.getShelfLayoutReport(width, height);
            gridArea.setText(layout);
        });

        panel.add(controlPanel, BorderLayout.NORTH);
        panel.add(gridScrollPane, BorderLayout.CENTER);

        JTextArea explanationArea = new JTextArea(
                "This 2D grid shows optimal product placement based on purchase associations.\n" +
                        "Products frequently bought together are placed adjacent to each other.\n" +
                        "Adjust grid size and click 'Generate Layout' to see different arrangements."
        );
        explanationArea.setEditable(false);
        explanationArea.setBackground(panel.getBackground());
        explanationArea.setBorder(BorderFactory.createTitledBorder("Instructions"));
        panel.add(explanationArea, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel create2DArrangementPanel(AprioriRecommendation apriori) {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                draw2DArrangement(g, apriori);
            }
        };
        panel.setBackground(Color.BLUE);
        panel.setPreferredSize(new Dimension(700, 500));
        panel.setBorder(BorderFactory.createTitledBorder("Product Arrangement Based on Purchase Patterns"));
        return panel;
    }

    private void draw2DArrangement(Graphics g, AprioriRecommendation apriori) {
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        List<AprioriRecommendation.ProductPosition> positions = apriori.generate2DArrangement();

        if (positions.isEmpty()) {
            g2d.setColor(Color.GRAY);
            g2d.setFont(new Font("Arial", Font.BOLD, 16));
            String message = "No transaction data available for arrangement";
            FontMetrics fm = g2d.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(message)) / 2;
            int y = getHeight() / 2;
            g2d.drawString(message, x, y);
            return;
        }

        GradientPaint shelfGradient = new GradientPaint(
                0, 0, new Color(245, 240, 230),
                0, getHeight(), new Color(225, 215, 200)
        );
        g2d.setPaint(shelfGradient);
        g2d.fillRect(0, 0, getWidth(), getHeight());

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

        g2d.setColor(new Color(230, 220, 210, 80));
        g2d.setStroke(new BasicStroke(0.8f));
        for (int i = 0; i < getWidth(); i += 50) {
            g2d.drawLine(i, 0, i, getHeight());
        }
        for (int i = 0; i < getHeight(); i += 50) {
            g2d.drawLine(0, i, getWidth(), i);
        }

        for (int i = 0; i < positions.size(); i++) {
            for (int j = i + 1; j < positions.size(); j++) {
                AprioriRecommendation.ProductPosition pos1 = positions.get(i);
                AprioriRecommendation.ProductPosition pos2 = positions.get(j);

                double distance = Math.sqrt(
                        Math.pow(pos1.getX() - pos2.getX(), 2) +
                                Math.pow(pos1.getY() - pos2.getY(), 2)
                );

                if (distance < 200) {
                    double associationStrength = (200 - distance) / 200.0;
                    float lineThickness = (float) (associationStrength * 5.0 + 0.5);

                    Color lineColor;
                    if (associationStrength > 0.7) {
                        lineColor = new Color(50, 150, 255, 180);
                    } else if (associationStrength > 0.4) {
                        lineColor = new Color(100, 180, 100, 150);
                    } else {
                        lineColor = new Color(180, 180, 180, 120);
                    }

                    g2d.setColor(lineColor);
                    g2d.setStroke(new BasicStroke(lineThickness, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2d.drawLine(
                            (int) pos1.getX(), (int) pos1.getY(),
                            (int) pos2.getX(), (int) pos2.getY()
                    );
                }
            }
        }

        for (AprioriRecommendation.ProductPosition position : positions) {
            int x = (int) position.getX();
            int y = (int) position.getY();

            String name = position.getProductName();
            int hash = name.hashCode();
            float hue = Math.abs(hash % 360) / 360.0f;
            Color baseColor = Color.getHSBColor(hue, 0.7f, 0.85f);

            double strength = position.getAssociationStrength();
            float[] hsb = new float[3];
            Color.RGBtoHSB(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), hsb);
            float saturation = Math.min(1.0f, hsb[1] + (float) (strength * 0.3));
            float brightness = Math.min(1.0f, hsb[2] + (float) (strength * 0.15));
            Color productColor = Color.getHSBColor(hue, saturation, brightness);

            int boxWidth = 40;
            int boxHeight = 30;

            g2d.setColor(productColor);
            g2d.fillRoundRect(x - boxWidth / 2, y - boxHeight / 2, boxWidth, boxHeight, 6, 6);

            int[] xPoints = {x - boxWidth / 2, x + boxWidth / 2, x + boxWidth / 2 + 5, x - boxWidth / 2 + 5};
            int[] yPoints = {y - boxHeight / 2, y - boxHeight / 2, y - boxHeight / 2 - 5, y - boxHeight / 2 - 5};
            g2d.setColor(new Color(
                    Math.min(255, productColor.getRed() + 40),
                    Math.min(255, productColor.getGreen() + 40),
                    Math.min(255, productColor.getBlue() + 40)
            ));
            g2d.fillPolygon(xPoints, yPoints, 4);

            int[] xPoints2 = {x + boxWidth / 2, x + boxWidth / 2 + 5, x + boxWidth / 2 + 5, x + boxWidth / 2};
            int[] yPoints2 = {y - boxHeight / 2, y - boxHeight / 2 - 5, y + boxHeight / 2 - 5, y + boxHeight / 2};
            g2d.setColor(new Color(
                    Math.max(0, productColor.getRed() - 40),
                    Math.max(0, productColor.getGreen() - 40),
                    Math.max(0, productColor.getBlue() - 40)
            ));
            g2d.fillPolygon(xPoints2, yPoints2, 4);

            g2d.setColor(new Color(255, 255, 255, 100));
            g2d.fillRoundRect(x - boxWidth / 2 + 3, y - boxHeight / 2 + 3, boxWidth / 2, boxHeight / 4, 4, 4);

            g2d.setStroke(new BasicStroke(1.0f));
            g2d.setColor(new Color(50, 50, 50, 180));
            g2d.drawRoundRect(x - boxWidth / 2, y - boxHeight / 2, boxWidth, boxHeight, 6, 6);
            g2d.drawPolygon(xPoints, yPoints, 4);
            g2d.drawPolygon(xPoints2, yPoints2, 4);

            g2d.setFont(new Font("Arial", Font.BOLD, 11));
            FontMetrics fm = g2d.getFontMetrics();
            int textWidth = fm.stringWidth(name);

            g2d.setColor(new Color(40, 40, 40, 50));
            g2d.fillRoundRect(x - textWidth / 2 - 2, y + 22 - fm.getHeight(), textWidth + 8, fm.getHeight() + 2, 6, 6);

            g2d.setColor(new Color(255, 255, 255, 230));
            g2d.fillRoundRect(x - textWidth / 2 - 4, y + 20 - fm.getHeight(), textWidth + 8, fm.getHeight() + 2, 6, 6);

            g2d.setColor(new Color(200, 200, 200));
            g2d.drawRoundRect(x - textWidth / 2 - 4, y + 20 - fm.getHeight(), textWidth + 8, fm.getHeight() + 2, 6, 6);

            g2d.setColor(new Color(20, 20, 20));
            g2d.drawString(name, x - textWidth / 2, y + 20);
        }

        g2d.setColor(new Color(40, 40, 40, 200));
        g2d.fillRoundRect(5, 5, 290, 80, 10, 10);
        g2d.setColor(new Color(255, 255, 255));
        g2d.setFont(new Font("Arial", Font.BOLD, 12));
        g2d.drawString("Purchase Pattern Visualization", 15, 25);
        g2d.setFont(new Font("Arial", Font.PLAIN, 11));
        g2d.drawString("• Product boxes are colored by category", 15, 45);
        g2d.drawString("• Line thickness shows association strength", 15, 60);
        g2d.drawString("• Products frequently purchased together are connected", 15, 75);
    }

    private void showChangeCostDialog() {
        if (products.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No products available", "Change Product Costs", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Modify Product Cost", true);
        dialog.setLayout(new BorderLayout(10, 10));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(52, 73, 94));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel titleLabel = new JLabel("Select a Product to Modify Cost");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLabel.setForeground(Color.BLUE);
        headerPanel.add(titleLabel, BorderLayout.WEST);

        dialog.add(headerPanel, BorderLayout.NORTH);

        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();

        JComboBox<Product> productCombo = new JComboBox<>();
        for (Product p : products) {
            productCombo.addItem(p);
        }

        productCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Product) {
                    setText(((Product) value).getName());
                }
                return this;
            }
        });

        productCombo.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        mainPanel.add(productCombo, gbc);

        JLabel currentCostLabel = new JLabel();
        currentCostLabel.setFont(new Font("Arial", Font.BOLD, 14));
        currentCostLabel.setForeground(new Color(52, 73, 94));
        gbc.gridx = 1;
        mainPanel.add(currentCostLabel, gbc);

        JLabel currentPriceLabel = new JLabel();
        currentPriceLabel.setFont(new Font("Arial", Font.BOLD, 14));
        currentPriceLabel.setForeground(new Color(52, 73, 94));
        gbc.gridx = 1;
        mainPanel.add(currentPriceLabel, gbc);

        JTextField newCostField = new JTextField();
        newCostField.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        mainPanel.add(newCostField, gbc);

        productCombo.addActionListener(e -> {
            Product selectedProduct = (Product) productCombo.getSelectedItem();
            if (selectedProduct != null) {
                currentCostLabel.setText(String.format("$%.2f", selectedProduct.getCost()));
                currentPriceLabel.setText(String.format("$%.2f", selectedProduct.getPrice()));
                newCostField.setText(String.format("%.2f", selectedProduct.getCost()));
            }
        });

        if (productCombo.getItemCount() > 0) {
            Product firstProduct = (Product) productCombo.getItemAt(0);
            currentCostLabel.setText(String.format("$%.2f", firstProduct.getCost()));
            currentPriceLabel.setText(String.format("$%.2f", firstProduct.getPrice()));
            newCostField.setText(String.format("%.2f", firstProduct.getCost()));
        }

        dialog.add(mainPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton updateButton = new JButton("Update Cost");
        JButton cancelButton = new JButton("Cancel");

        updateButton.setBackground(new Color(46, 204, 113));
        updateButton.setForeground(Color.BLUE);
        updateButton.setFocusPainted(false);

        cancelButton.setBackground(new Color(231, 76, 60));
        cancelButton.setForeground(Color.BLUE);
        cancelButton.setFocusPainted(false);

        updateButton.addActionListener(e -> {
            try {
                Product selectedProduct = (Product) productCombo.getSelectedItem();
                double newCost = Double.parseDouble(newCostField.getText());

                if (newCost <= 0) {
                    JOptionPane.showMessageDialog(dialog, "Cost must be greater than 0", "Invalid Cost", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                if (newCost >= selectedProduct.getPrice()) {
                    int confirm = JOptionPane.showConfirmDialog(dialog,
                            "Warning: Cost is greater than or equal to price. This will result in no profit. Continue?",
                            "Cost Warning", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (confirm != JOptionPane.YES_OPTION) {
                        return;
                    }
                }

                if (dbManager != null) {
                    dbManager.updateProductCost(selectedProduct.getName(), newCost);
                }

                selectedProduct.setCost(newCost);

                outputArea.append(String.format("Updated %s cost to $%.2f\n", selectedProduct.getName(), newCost));

                JOptionPane.showMessageDialog(dialog, "Cost updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Please enter a valid cost", "Invalid Input", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error updating cost: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        buttonPanel.add(updateButton);
        buttonPanel.add(cancelButton);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        dialog.setSize(400, 300);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showProductsRequiringOffers() {
        if (products.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No products available", "Products Requiring Offers", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Products Requiring Offers", true);
        dialog.setLayout(new BorderLayout(9, 10));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(30, 126, 34));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel titleLabel = new JLabel("Products That Need Promotional Offers");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(Color.BLUE);
        headerPanel.add(titleLabel, BorderLayout.WEST);

        JButton refreshButton = new JButton("Check All Products");
        refreshButton.setBackground(new Color(46, 204, 113));
        refreshButton.setForeground(Color.BLUE);
        refreshButton.setFocusPainted(false);
        headerPanel.add(refreshButton, BorderLayout.EAST);

        dialog.add(headerPanel, BorderLayout.NORTH);

        JTabbedPane tabbedPane = new JTabbedPane();

        double avgPrice = 0;
        if (!products.isEmpty()) {
            double totalPrice = 0;
            for (Product p : products) {
                totalPrice += p.getPrice();
            }
            avgPrice = totalPrice / products.size();
        }

        final double averagePrice = avgPrice;

        JPanel lowSalesPanel = createOfferCriteriaPanel("Low Monthly Sales",
                "Products with sales count below 5 in the last month",
                product -> product.getSalesCount() < 5,
                new Color(231, 76, 60));

        JPanel highStockPanel = createOfferCriteriaPanel("Excess Inventory",
                "Products with high stock levels that need to be moved",
                product -> product.getStockCount() > 50,
                new Color(155, 89, 15));

        JPanel highPricePanel = createOfferCriteriaPanel("Above Average Price",
                String.format("Products priced above the average market price ($%.2f)", averagePrice),
                product -> product.getPrice() > averagePrice,
                new Color(52, 152, 219));

        JPanel allOffersPanel = createOfferCriteriaPanel("All Products Requiring Offers",
                "Products that meet any of the offer criteria",
                product -> product.getSalesCount() < 5 || product.getPrice() > averagePrice,
                new Color(192, 57, 43));

        tabbedPane.addTab("Low Sales", lowSalesPanel);
        tabbedPane.addTab("Excess Stock", highStockPanel);
        tabbedPane.addTab("High Price", highPricePanel);
        tabbedPane.addTab("All Offers", allOffersPanel);

        dialog.add(tabbedPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton closeButton = new JButton("Close");
        closeButton.setBackground(new Color(52, 73, 94));
        closeButton.setForeground(Color.BLUE);
        closeButton.setFocusPainted(false);
        closeButton.addActionListener(e -> dialog.dispose());
        buttonPanel.add(closeButton);

        refreshButton.addActionListener(e -> {
            double newAvgPrice = 0;
            if (!products.isEmpty()) {
                double totalPrice = 0;
                for (Product p : products) {
                    totalPrice += p.getPrice();
                }
                newAvgPrice = totalPrice / products.size();
            }
            final double newAveragePrice = newAvgPrice;

            JPanel newLowSalesPanel = createOfferCriteriaPanel("Low Monthly Sales",
                    "Products with sales count below 5 in the last month",
                    product -> product.getSalesCount() < 5,
                    new Color(231, 76, 60));

            JPanel newHighStockPanel = createOfferCriteriaPanel("Excess Inventory",
                    "Products with high stock levels that need to be moved",
                    product -> product.getStockCount() > 50,
                    new Color(155, 89, 182));

            JPanel newHighPricePanel = createOfferCriteriaPanel("Above Average Price",
                    String.format("Products priced above the average market price ($%.2f)", newAveragePrice),
                    product -> product.getPrice() > newAveragePrice,
                    new Color(52, 152, 219));

            JPanel newAllOffersPanel = createOfferCriteriaPanel("All Products Requiring Offers",
                    "Products that meet any of the offer criteria",
                    product -> product.getSalesCount() < 5 || product.getPrice() > newAveragePrice,
                    new Color(192, 57, 43));

            tabbedPane.removeAll();
            tabbedPane.addTab("Low Sales", newLowSalesPanel);
            tabbedPane.addTab("Excess Stock", newHighStockPanel);
            tabbedPane.addTab("High Price", newHighPricePanel);
            tabbedPane.addTab("All Offers", newAllOffersPanel);

            JOptionPane.showMessageDialog(dialog,
                    "Product analysis complete. Products requiring offers have been identified.",
                    "Analysis Complete", JOptionPane.INFORMATION_MESSAGE);
        });

        dialog.add(buttonPanel, BorderLayout.SOUTH);

        dialog.setSize(800, 600);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JPanel createOfferCriteriaPanel(String title, String description,
                                           java.util.function.Predicate<Product> criteria, Color headerColor) {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel descPanel = new JPanel(new BorderLayout());
        descPanel.setBackground(headerColor.brighter());
        descPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        JLabel descLabel = new JLabel("<html><b>" + title + ":</b> " + description + "</html>");
        descLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        descPanel.add(descLabel, BorderLayout.CENTER);

        panel.add(descPanel, BorderLayout.NORTH);

        List<Product> filteredProducts = new ArrayList<>();
        for (Product product : products) {
            if (criteria.test(product)) {
                filteredProducts.add(product);
            }
        }

        if (filteredProducts.isEmpty()) {
            JLabel noProductsLabel = new JLabel("<html><div style='text-align: center; padding: 50px;'>"
                    + "<h3>No products match this criteria</h3>"
                    + "<p>All products are performing well in this category!</p>"
                    + "</div></html>");
            noProductsLabel.setHorizontalAlignment(SwingConstants.CENTER);
            panel.add(noProductsLabel, BorderLayout.CENTER);
        } else {
            String[] columnNames = {"Product Name", "Price", "Stock", "Sales Count", "Recommendation", "Actions"};
            Object[][] data = new Object[filteredProducts.size()][6];

            for (int i = 0; i < filteredProducts.size(); i++) {
                Product product = filteredProducts.get(i);
                data[i][0] = product.getName();
                data[i][1] = String.format("$%.2f", product.getPrice());
                data[i][2] = product.getStockCount();
                data[i][3] = product.getSalesCount();
                data[i][4] = generateRecommendation(product);
                data[i][5] = "Change Price";
            }

            JTable table = new JTable(data, columnNames) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }

                @Override
                public Class<?> getColumnClass(int column) {
                    return getValueAt(0, column).getClass();
                }
            };

            table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            table.setRowHeight(25);
            table.getTableHeader().setBackground(headerColor);
            table.getTableHeader().setForeground(Color.BLUE);
            table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 9));

            table.getColumnModel().getColumn(0).setPreferredWidth(150);
            table.getColumnModel().getColumn(1).setPreferredWidth(80);
            table.getColumnModel().getColumn(2).setPreferredWidth(60);
            table.getColumnModel().getColumn(3).setPreferredWidth(80);
            table.getColumnModel().getColumn(4).setPreferredWidth(200);
            table.getColumnModel().getColumn(5).setPreferredWidth(100);

            table.getColumnModel().getColumn(5).setCellRenderer(new ButtonRenderer());
            table.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int row = table.rowAtPoint(e.getPoint());
                    int col = table.columnAtPoint(e.getPoint());
                    if (col == 5 && row >= 0) {
                        Product product = filteredProducts.get(row);
                        showProductPriceChangeDialog(product);
                    }
                }
            });

            JScrollPane scrollPane = new JScrollPane(table);
            panel.add(scrollPane, BorderLayout.CENTER);

            JPanel summaryPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            summaryPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
            summaryPanel.setBackground(new Color(236, 240, 241));

            JLabel summaryLabel = new JLabel(String.format("Found %d products that need attention", filteredProducts.size()));
            summaryLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
            summaryPanel.add(summaryLabel);

            panel.add(summaryPanel, BorderLayout.SOUTH);
        }

        return panel;
    }

    private String generateRecommendation(Product product) {
        if (product.getSalesCount() == 0) {
            return "Consider 20-30% discount or bundle offer";
        } else if (product.getStockCount() > 50) {
            return "Bulk discount or clearance sale";
        } else if (product.getPrice() > 15.0 && product.getSalesCount() < salesThreshold) {
            return "Premium product promotion or loyalty discount";
        } else if (product.getSalesCount() < salesThreshold) {
            return "10-15% discount or buy-one-get-one offer";
        }
        return "Monitor performance";
    }

    private JPanel createChartPanel() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawChartPanel(g);
            }
        };
        panel.setBorder(BorderFactory.createTitledBorder("Sales Chart"));
        panel.setPreferredSize(new Dimension(300, 0));
        return panel;
    }

    private void drawChartPanel(Graphics g) {
        if (products.isEmpty()) return;

        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int padding = 50;
        int chartWidth = getWidth() - 2 * padding;
        int chartHeight = getHeight() - 2 * padding;
        int barWidth = chartWidth / Math.max(1, products.size()) - 10;

        int maxSales = 0;
        for (Product product : products) {
            maxSales = Math.max(maxSales, product.getSalesCount());
        }
        maxSales = Math.max(1, maxSales);

        g2d.setColor(Color.BLACK);
        g2d.drawLine(padding, getHeight() - padding,
                padding, padding);
        g2d.drawLine(padding, getHeight() - padding,
                getWidth() - padding, getHeight() - padding);

        int x = padding + 5;
        for (Product product : products) {
            int barHeight = (int) ((double) product.getSalesCount() / maxSales * chartHeight);
            g2d.setColor(new Color(65, 105, 225));
            g2d.fillRect(x, getHeight() - padding - barHeight,
                    barWidth, barHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(x, getHeight() - padding - barHeight,
                    barWidth, barHeight);

            g2d.rotate(-Math.PI / 2);
            g2d.drawString(product.getName(),
                    -getHeight() + padding + 5,
                    x + barWidth / 2);
            g2d.rotate(Math.PI / 2);

            String sales = String.valueOf(product.getSalesCount());
            g2d.drawString(sales,
                    x + (barWidth - g2d.getFontMetrics().stringWidth(sales)) / 2,
                    getHeight() - padding - barHeight - 5);

            x += barWidth + 10;
        }

        for (int i = 0; i <= 5; i++) {
            int value = maxSales * i / 5;
            int y = getHeight() - padding - (chartHeight * i / 5);
            g2d.drawString(String.valueOf(value), padding - 30, y + 5);
            g2d.drawLine(padding - 5, y, padding, y);
        }
    }

    private void updateChartPanel() {
        chartPanel.repaint();
    }

    private void showMultipleSalesDialog() {
        JDialog dialog = new JDialog(this, "Record Multiple Sales", true);
        dialog.setLayout(new BorderLayout(10, 10));

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel instructionLabel = new JLabel("<html><b>Select products and quantities for this sale:</b></html>");
        instructionLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

        JPanel productListPanel = new JPanel();
        productListPanel.setLayout(new BoxLayout(productListPanel, BoxLayout.Y_AXIS));

        List<ProductRowPanel> productRows = new ArrayList<>();

        ProductRowPanel firstRow = new ProductRowPanel(productRows, productListPanel);
        productRows.add(firstRow);
        productListPanel.add(firstRow);

        JScrollPane scrollPane = new JScrollPane(productListPanel);
        scrollPane.setPreferredSize(new Dimension(600, 300));
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        JPanel addButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addProductButton = new JButton("+ Add Product");
        addProductButton.addActionListener(e -> {
            ProductRowPanel newRow = new ProductRowPanel(productRows, productListPanel);
            productRows.add(newRow);
            productListPanel.add(newRow);
            productListPanel.revalidate();
            productListPanel.repaint();
        });
        addButtonPanel.add(addProductButton);

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        centerPanel.add(addButtonPanel, BorderLayout.SOUTH);

        JPanel totalPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JLabel totalLabel = new JLabel("Total: $0.00");
        totalLabel.setFont(new Font("Arial", Font.BOLD, 14));
        totalPanel.add(totalLabel);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton processButton = new JButton("Process Sales");
        JButton cancelButton = new JButton("Cancel");

        processButton.addActionListener(e -> {
            List<Product> selectedProducts = new ArrayList<>();
            List<Integer> quantities = new ArrayList<>();

            boolean hasValidProducts = false;
            for (ProductRowPanel row : productRows) {
                Product product = row.getSelectedProduct();
                int quantity = row.getQuantity();

                if (product != null && quantity > 0) {
                    if (product.isOutOfStock()) {
                        JOptionPane.showMessageDialog(dialog, "Product is out of stock: " + product.getName(), "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    if (quantity > product.getStockCount()) {
                        JOptionPane.showMessageDialog(dialog,
                                "Not enough stock for " + product.getName() + "! Available: " + product.getStockCount(),
                                "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    selectedProducts.add(product);
                    quantities.add(quantity);
                    hasValidProducts = true;
                }
            }

            if (!hasValidProducts) {
                JOptionPane.showMessageDialog(dialog, "Please select at least one product with a valid quantity", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (processMultipleSalesFromUI(selectedProducts, quantities)) {
                dialog.dispose();
            }
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        buttonPanel.add(processButton);
        buttonPanel.add(cancelButton);

        mainPanel.add(instructionLabel, BorderLayout.NORTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(totalPanel, BorderLayout.NORTH);
        bottomPanel.add(buttonPanel, BorderLayout.SOUTH);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        dialog.add(mainPanel);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private class ProductRowPanel extends JPanel {
        private JComboBox<Product> productCombo;
        private JSpinner quantitySpinner;
        private JLabel priceLabel;
        private JLabel totalLabel;
        private JButton removeButton;
        private List<ProductRowPanel> allRows;
        private JPanel parentPanel;

        private Consumer<Double> updateCallback;

        public ProductRowPanel(List<ProductRowPanel> allRows, JPanel parentPanel) {
            this.allRows = allRows;
            this.parentPanel = parentPanel;

            setLayout(new FlowLayout(FlowLayout.LEFT));
            setBorder(BorderFactory.createEtchedBorder());

            productCombo = new JComboBox<>();
            productCombo.addItem(null);
            for (Product product : products) {
                productCombo.addItem(product);
            }
            productCombo.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                    super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                    if (value == null) {
                        setText("Select Product...");
                    } else {
                        Product product = (Product) value;
                        setText(product.getName() + " (Stock: " + product.getStockCount() + ")");
                    }
                    return this;
                }
            });

            productCombo.setPreferredSize(new Dimension(150, 25));
            quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 0, 999, 1));
            quantitySpinner.setPreferredSize(new Dimension(80, 25));

            priceLabel = new JLabel("$0.00");
            priceLabel.setPreferredSize(new Dimension(60, 25));
            totalLabel = new JLabel("$0.00");
            totalLabel.setPreferredSize(new Dimension(60, 25));
            totalLabel.setFont(new Font("Arial", Font.BOLD, 12));

            removeButton = new JButton("Remove");
            removeButton.setPreferredSize(new Dimension(80, 25));
            removeButton.addActionListener(e -> removeRow());

            add(new JLabel("Product:"));
            add(productCombo);
            add(new JLabel("Qty:"));
            add(quantitySpinner);
            add(new JLabel("Price:"));
            add(priceLabel);
            add(new JLabel("Total:"));
            add(totalLabel);
            add(removeButton);

            productCombo.addActionListener(e -> updatePriceAndTotal());
            quantitySpinner.addChangeListener(e -> updatePriceAndTotal());
        }

        public void setUpdateCallback(Consumer<Double> callback) {
            this.updateCallback = callback;
        }

        private void updatePriceAndTotal() {
            Product selectedProduct = (Product) productCombo.getSelectedItem();
            int quantity = (Integer) quantitySpinner.getValue();

            if (selectedProduct != null) {
                double price = selectedProduct.getPrice();
                double total = price * quantity;
                priceLabel.setText(String.format("$%.2f", price));
                totalLabel.setText(String.format("$%.2f", total));
            } else {
                priceLabel.setText("$0.00");
                totalLabel.setText("$0.00");
            }

            if (updateCallback != null) {
                double total = 0;
                for (ProductRowPanel row : allRows) {
                    Product product = row.getSelectedProduct();
                    int qty = row.getQuantity();
                    if (product != null) {
                        total += product.getPrice() * qty;
                    }
                }
                updateCallback.accept(total);
            }
        }

        private void removeRow() {
            if (allRows.size() > 1) {
                allRows.remove(this);
                parentPanel.remove(this);
                parentPanel.revalidate();
                parentPanel.repaint();
                if (updateCallback != null) {
                    double total = 0;
                    for (ProductRowPanel row : allRows) {
                        Product product = row.getSelectedProduct();
                        int qty = row.getQuantity();
                        if (product != null) {
                            total += product.getPrice() * qty;
                        }
                    }
                    updateCallback.accept(total);
                }
            }
        }

        public Product getSelectedProduct() {
            return (Product) productCombo.getSelectedItem();
        }

        public int getQuantity() {
            return (Integer) quantitySpinner.getValue();
        }

        public double getRowTotal() {
            Product product = getSelectedProduct();
            if (product != null) {
                return product.getPrice() * getQuantity();
            }
            return 0;
        }
    }

    private boolean processMultipleSalesFromUI(List<Product> saleProducts, List<Integer> saleQuantities) {
        try {
            double totalAmount = 0;

            for (int i = 0; i < saleProducts.size(); i++) {
                Product product = saleProducts.get(i);
                int quantity = saleQuantities.get(i);

                product.incrementSales(quantity);
                totalAmount += product.getPrice() * quantity;

                outputArea.append(String.format("Recorded sale: %s (Quantity: %d, Remaining Stock: %d)\n",
                        product.getName(), quantity, product.getStockCount()));

                if (product.getStockCount() < 5) {
                    outputArea.append(String.format("LOW STOCK WARNING: %s has only %d items remaining!\n",
                            product.getName(), product.getStockCount()));
                }
            }

            if (dbManager != null) {
                dbManager.recordSale(saleProducts, saleQuantities);
            }

            generateMultipleBill(saleProducts, saleQuantities, totalAmount);
            updateChartPanel();

            return true;

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error processing sales: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private void generateMultipleBill(List<Product> products, List<Integer> quantities, double totalAmount) {
        StringBuilder bill = new StringBuilder();
        bill.append("===================================\n");
        bill.append("            SALES RECEIPT           \n");
        bill.append("===================================\n");
        bill.append(String.format("Date: %s\n", new java.util.Date()));
        bill.append("-----------------------------------\n");

        for (int i = 0; i < products.size(); i++) {
            Product product = products.get(i);
            int quantity = quantities.get(i);
            double itemTotal = product.getPrice() * quantity;

            bill.append(String.format("%-20s x%d\n", product.getName(), quantity));
            bill.append(String.format("  $%.2f each = $%.2f\n", product.getPrice(), itemTotal));
        }

        bill.append("-----------------------------------\n");
        bill.append(String.format("TOTAL AMOUNT: $%.2f\n", totalAmount));
        bill.append("-----------------------------------\n");
        bill.append("Thank you for your purchase!\n");
        bill.append("===================================\n");

        JTextArea billArea = new JTextArea(bill.toString());
        billArea.setEditable(false);
        billArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JScrollPane scrollPane = new JScrollPane(billArea);
        scrollPane.setPreferredSize(new Dimension(400, 500));

        JOptionPane.showMessageDialog(this, scrollPane, "Multiple Items Bill", JOptionPane.INFORMATION_MESSAGE);
    }

    private void generateBill(Product product, int quantity) {
        StringBuilder bill = new StringBuilder();
        bill.append("===================================\n");
        bill.append("            SALES RECEIPT           \n");
        bill.append("===================================\n");
        bill.append(String.format("Date: %s\n", new java.util.Date()));
        bill.append("-----------------------------------\n");
        bill.append(String.format("Product: %s\n", product.getName()));
        bill.append(String.format("Quantity: %d\n", quantity));
        bill.append(String.format("Price per unit: $%.2f\n", product.getPrice()));
        bill.append(String.format("Total amount: $%.2f\n", product.getPrice() * quantity));
        bill.append("-----------------------------------\n");
        bill.append("Thank you for your purchase!\n");
        bill.append("===================================\n");

        JTextArea billArea = new JTextArea(bill.toString());
        billArea.setEditable(false);
        billArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JScrollPane scrollPane = new JScrollPane(billArea);
        scrollPane.setPreferredSize(new Dimension(300, 400));

        JOptionPane.showMessageDialog(this, scrollPane, "Bill", JOptionPane.INFORMATION_MESSAGE);
    }

    private JPanel createAnalyticsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        if (analyticsDb == null) {
            JLabel errorLabel = new JLabel("Analytics database not available", JLabel.CENTER);
            errorLabel.setForeground(Color.RED);
            panel.add(errorLabel, BorderLayout.CENTER);
            return panel;
        }
        
        JPanel contentPanel = new JPanel(new GridLayout(3, 1, 0, 15));
        
        // Top Demographics Panel
        JPanel demographicsPanel = new JPanel(new BorderLayout());
        demographicsPanel.setBorder(BorderFactory.createTitledBorder("Top Customer Demographics"));
        JList<String> demographicsList = new JList<>(analyticsDb.getTopDemographics().toArray(new String[0]));
        demographicsList.setFont(new Font("Arial", Font.PLAIN, 14));
        demographicsPanel.add(new JScrollPane(demographicsList), BorderLayout.CENTER);
        contentPanel.add(demographicsPanel);
        
        // Product Preferences Panel
        JPanel preferencesPanel = new JPanel(new BorderLayout());
        preferencesPanel.setBorder(BorderFactory.createTitledBorder("Top Product Preferences"));
        JList<String> preferencesList = new JList<>(analyticsDb.getTopProductPreferences().toArray(new String[0]));
        preferencesList.setFont(new Font("Arial", Font.PLAIN, 14));
        preferencesPanel.add(new JScrollPane(preferencesList), BorderLayout.CENTER);
        contentPanel.add(preferencesPanel);
        
        // Active Campaigns Panel
        JPanel campaignsPanel = new JPanel(new BorderLayout());
        campaignsPanel.setBorder(BorderFactory.createTitledBorder("Active Marketing Campaigns"));
        JList<String> campaignsList = new JList<>(analyticsDb.getActiveCampaigns().toArray(new String[0]));
        campaignsList.setFont(new Font("Arial", Font.PLAIN, 14));
        campaignsPanel.add(new JScrollPane(campaignsList), BorderLayout.CENTER);
        contentPanel.add(campaignsPanel);
        
        panel.add(contentPanel, BorderLayout.CENTER);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshButton = new JButton("Refresh Data");
        refreshButton.addActionListener(e -> refreshAnalyticsData(demographicsList, preferencesList, campaignsList));
        buttonPanel.add(refreshButton);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    private void refreshAnalyticsData(JList<String> demographicsList, JList<String> preferencesList, JList<String> campaignsList) {
        if (analyticsDb != null) {
            demographicsList.setListData(analyticsDb.getTopDemographics().toArray(new String[0]));
            preferencesList.setListData(analyticsDb.getTopProductPreferences().toArray(new String[0]));
            campaignsList.setListData(analyticsDb.getActiveCampaigns().toArray(new String[0]));
            statusLabel.setText("Analytics data refreshed");
        }
    }
    
    private boolean recordSale(String productName, int quantity) {
        // Find the product by name
        Product product = null;
        for (Product p : products) {
            if (p.getName().equalsIgnoreCase(productName)) {
                product = p;
                break;
            }
        }
        
        if (product == null) {
            JOptionPane.showMessageDialog(this, "Product not found: " + productName, "Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        
        if (product.getStockCount() < quantity) {
            JOptionPane.showMessageDialog(this, "Not enough stock available", "Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        
        try {
            // Update product sales count
            product.setSalesCount(product.getSalesCount() + quantity);
            product.setStockCount(product.getStockCount() - quantity);
            
            // Record sale in database if available
            if (dbManager != null) {
                dbManager.recordSale(product, quantity);
            }
            
            return true;
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error recording sale: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
            return false;
        }
    }
    
    private void closeAllDatabases() {
        System.out.println("Closing database connections...");
        if (dbManager != null) {
            try {
                dbManager.close();
                System.out.println("Main database connection closed.");
            } catch (Exception e) {
                System.err.println("Error closing main database: " + e.getMessage());
            }
        }
        
        if (analyticsDb != null) {
            try {
                analyticsDb.close();
                System.out.println("Analytics database connection closed.");
            } catch (Exception e) {
                System.err.println("Error closing analytics database: " + e.getMessage());
            }
        }
    }

    private JPanel createSalesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JPanel formPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createTitledBorder("Record Sale"));
        
        formPanel.add(new JLabel("Product Name:"));
        saleProductField = new JTextField(20);
        formPanel.add(saleProductField);
        
        formPanel.add(new JLabel("Quantity:"));
        quantityField = new JTextField(20);
        formPanel.add(quantityField);
        
        JButton recordButton = new JButton("Record Sale");
        JButton clearButton = new JButton("Clear");
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(clearButton);
        buttonPanel.add(recordButton);
        
        formPanel.add(new JLabel(""));
        formPanel.add(buttonPanel);
        
        panel.add(formPanel, BorderLayout.NORTH);
        
        // Add customer demographic selection if analytics database is available
        if (analyticsDb != null) {
            JPanel analyticsPanel = new JPanel(new BorderLayout(10, 10));
            analyticsPanel.setBorder(BorderFactory.createTitledBorder("Customer Demographics"));
            
            JPanel demographicsForm = new JPanel(new GridLayout(4, 2, 10, 10));
            
            String[] ageGroups = {"18-24", "25-34", "35-44", "45-54", "55-64", "65+"};
            String[] genders = {"Male", "Female", "Non-binary", "Prefer not to say"};
            String[] incomeLevels = {"Low", "Medium", "High", "Very High"};
            String[] locations = {"Urban", "Suburban", "Rural"};
            
            demographicsForm.add(new JLabel("Age Group:"));
            JComboBox<String> ageGroupCombo = new JComboBox<>(ageGroups);
            demographicsForm.add(ageGroupCombo);
            
            demographicsForm.add(new JLabel("Gender:"));
            JComboBox<String> genderCombo = new JComboBox<>(genders);
            demographicsForm.add(genderCombo);
            
            demographicsForm.add(new JLabel("Income Level:"));
            JComboBox<String> incomeCombo = new JComboBox<>(incomeLevels);
            demographicsForm.add(incomeCombo);
            
            demographicsForm.add(new JLabel("Location:"));
            JComboBox<String> locationCombo = new JComboBox<>(locations);
            demographicsForm.add(locationCombo);
            
            analyticsPanel.add(demographicsForm, BorderLayout.CENTER);
            panel.add(analyticsPanel, BorderLayout.CENTER);
        }
        
        recordButton.addActionListener(e -> {
            String productName = saleProductField.getText().trim();
            String quantityText = quantityField.getText().trim();
            
            if (productName.isEmpty() || quantityText.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter product name and quantity", "Input Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            try {
                int quantity = Integer.parseInt(quantityText);
                if (quantity <= 0) {
                    JOptionPane.showMessageDialog(this, "Quantity must be positive", "Input Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                boolean success = recordSale(productName, quantity);
                if (success) {
                    saleProductField.setText("");
                    quantityField.setText("");
                    updateChartPanel();
                    statusLabel.setText("Sale recorded: " + quantity + " x " + productName);
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Quantity must be a number", "Input Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        clearButton.addActionListener(e -> {
            saleProductField.setText("");
            quantityField.setText("");
        });
        
        return panel;
    }

    private JPanel createStatusBar() {
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY));

        statusLabel = new JLabel("Ready");
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 12));

        memoryBar = new JProgressBar();
        memoryBar.setStringPainted(true);
        memoryBar.setPreferredSize(new Dimension(100, 16));

        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(1000);
                    Runnable updateStatus = () -> {
                        Runtime runtime = Runtime.getRuntime();
                        long maxMemory = runtime.maxMemory();
                        long totalMemory = runtime.totalMemory();
                        long freeMemory = runtime.freeMemory();
                        long usedMemory = totalMemory - freeMemory;

                        memoryBar.setValue((int) (usedMemory * 100 / maxMemory));
                        memoryBar.setString(String.format("%.1f%%", usedMemory * 100.0 / maxMemory));

                        statusLabel.setText(String.format("Status: Ready | Memory Usage: %.1f%%", usedMemory * 100.0 / maxMemory));
                    };
                    SwingUtilities.invokeLater(updateStatus);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }).start();

        statusBar.add(statusLabel, BorderLayout.WEST);
        statusBar.add(memoryBar, BorderLayout.EAST);

        return statusBar;
    }

    // ButtonRenderer class
    private class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() {
            setOpaque(true);
            setBackground(new Color(52, 152, 219));
            setForeground(Color.BLUE);
            setFocusPainted(false);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            setText(value.toString());
            return this;
        }
    }

       private void showModifyPriceDialog() {
        if (products.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No products available", "Modify Product Price", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Modify Product Price", true);
        dialog.setLayout(new BorderLayout(10, 10));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(52, 73, 94));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel titleLabel = new JLabel("Select a Product to Modify Price");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLabel.setForeground(Color.BLUE);
        headerPanel.add(titleLabel, BorderLayout.WEST);

        dialog.add(headerPanel, BorderLayout.NORTH);

        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();

        JComboBox<Product> productCombo = new JComboBox<>();
        for (Product p : products) {
            productCombo.addItem(p);
        }

        productCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Product) {
                    setText(((Product) value).getName());
                }
                return this;
            }
        });

        productCombo.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        mainPanel.add(productCombo, gbc);

        JLabel currentPriceLabel = new JLabel();
        currentPriceLabel.setFont(new Font("Arial", Font.BOLD, 14));
        currentPriceLabel.setForeground(new Color(52, 73, 94));
        gbc.gridx = 1;
        mainPanel.add(currentPriceLabel, gbc);

        JTextField newPriceField = new JTextField();
        newPriceField.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        mainPanel.add(newPriceField, gbc);

        productCombo.addActionListener(e -> {
            Product selectedProduct = (Product) productCombo.getSelectedItem();
            if (selectedProduct != null) {
                currentPriceLabel.setText(String.format("Current Price: $%.2f", selectedProduct.getPrice()));
                newPriceField.setText(String.format("%.2f", selectedProduct.getPrice()));
            }
        });

        if (productCombo.getItemCount() > 0) {
            Product firstProduct = (Product) productCombo.getItemAt(0);
            currentPriceLabel.setText(String.format("Current Price: $%.2f", firstProduct.getPrice()));
            newPriceField.setText(String.format("%.2f", firstProduct.getPrice()));
        }

        dialog.add(mainPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton updateButton = new JButton("Update Price");
        JButton cancelButton = new JButton("Cancel");

        updateButton.setBackground(new Color(46, 204, 113));
        updateButton.setForeground(Color.BLUE);
        updateButton.setFocusPainted(false);

        cancelButton.setBackground(new Color(231, 76, 60));
        cancelButton.setForeground(Color.BLUE);
        cancelButton.setFocusPainted(false);

        updateButton.addActionListener(e -> {
            try {
                Product selectedProduct = (Product) productCombo.getSelectedItem();
                double newPrice = Double.parseDouble(newPriceField.getText());

                if (newPrice <= 0) {
                    JOptionPane.showMessageDialog(dialog, "Price must be greater than 0", "Invalid Price", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                if (dbManager != null) {
                    dbManager.updateProductPrice(selectedProduct.getName(), newPrice);
                }

                selectedProduct.setPrice(newPrice);

                outputArea.append(String.format("Updated %s price to $%.2f\n", selectedProduct.getName(), newPrice));

                JOptionPane.showMessageDialog(dialog, "Price updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Please enter a valid price", "Invalid Input", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error updating price: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        buttonPanel.add(updateButton);
        buttonPanel.add(cancelButton);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        dialog.setSize(400, 300);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showProductPriceChangeDialog(Product product) {
        JDialog dialog = new JDialog(this, "Change Product Price", true);
        dialog.setLayout(new BorderLayout(10, 10));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(52, 73, 94));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel titleLabel = new JLabel("Change Price for: " + product.getName());
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLabel.setForeground(Color.BLUE);
        headerPanel.add(titleLabel, BorderLayout.WEST);

        dialog.add(headerPanel, BorderLayout.NORTH);

        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();

        JLabel currentPriceLabel = new JLabel(String.format("Current Price: $%.2f", product.getPrice()));
        currentPriceLabel.setFont(new Font("Arial", Font.BOLD, 14));
        currentPriceLabel.setForeground(new Color(52, 73, 94));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        mainPanel.add(currentPriceLabel, gbc);

        JLabel newPriceLabel = new JLabel("New Price:");
        newPriceLabel.setFont(new Font("Arial", Font.BOLD, 14));
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        mainPanel.add(newPriceLabel, gbc);

        JTextField newPriceField = new JTextField();
        newPriceField.setPreferredSize(new Dimension(200, 30));
        newPriceField.setText(String.format("%.2f", product.getPrice()));
        gbc.gridx = 1;
        gbc.gridy = 1;
        mainPanel.add(newPriceField, gbc);

        dialog.add(mainPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton updateButton = new JButton("Update Price");
        JButton cancelButton = new JButton("Cancel");

        updateButton.setBackground(new Color(46, 204, 113));
        updateButton.setForeground(Color.BLUE);
        updateButton.setFocusPainted(false);

        cancelButton.setBackground(new Color(231, 76, 60));
        cancelButton.setForeground(Color.BLUE);
        cancelButton.setFocusPainted(false);

        updateButton.addActionListener(e -> {
            try {
                double newPrice = Double.parseDouble(newPriceField.getText());

                if (newPrice <= 0) {
                    JOptionPane.showMessageDialog(dialog, "Price must be greater than 0", "Invalid Price", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                if (dbManager != null) {
                    dbManager.updateProductPrice(product.getName(), newPrice);
                }

                product.setPrice(newPrice);

                outputArea.append(String.format("Updated %s price to $%.2f\n", product.getName(), newPrice));

                JOptionPane.showMessageDialog(dialog, "Price updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Please enter a valid price", "Invalid Input", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error updating price: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        buttonPanel.add(updateButton);
        buttonPanel.add(cancelButton);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        dialog.setSize(400, 300);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new StoreApp().setVisible(true);
        });
    }
}