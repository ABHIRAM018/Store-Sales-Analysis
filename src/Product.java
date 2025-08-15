package src;

public class Product implements Comparable<Product> {
    private String name;
    private int salesCount;
    private double price;
    private double cost;
    private int stockCount;

    public Product(String name, double price) {
        this.name = name;
        this.price = price;
        this.cost = price * 0.7; // Default cost is 70% of price
        this.salesCount = 0;
        this.stockCount = 0;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }
    
    public double getCost() {
        return cost;
    }

    public int getSalesCount() {
        return salesCount;
    }

    public void setSalesCount(int salesCount) {
        this.salesCount = salesCount;
    }

    public int getStockCount() {
        return stockCount;
    }

    public void setStockCount(int stockCount) {
        this.stockCount = stockCount;
    }
    
    public void setCost(double cost) {
        this.cost = cost;
    }
    
    public void setPrice(double price) {
        this.price = price;
    }

    public boolean isOutOfStock() {
        return stockCount <= 0;
    }

    public void incrementSales(int count) {
        if (count > stockCount) {
            throw new IllegalArgumentException("Not enough stock available");
        }
        this.salesCount += count;
        this.stockCount -= count;
    }

    @Override
    public String toString() {
        return String.format("%s (Sales: %d, Stock: %d, Price: $%.2f, Cost: $%.2f)", 
            name, salesCount, stockCount, price, cost);
    }

    @Override
    public int compareTo(Product other) {
        return other.salesCount - this.salesCount;
    }
}