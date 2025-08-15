package src;

public class TestAnalyticsDB {
    public static void main(String[] args) {
        System.out.println("Creating AnalyticsDatabase...");
        try {
            AnalyticsDatabase db = new AnalyticsDatabase();
            System.out.println("AnalyticsDatabase created successfully.");
            
            System.out.println("\nTop Demographics:");
            for (String demographic : db.getTopDemographics()) {
                System.out.println(" - " + demographic);
            }
            
            System.out.println("\nTop Product Preferences:");
            for (String preference : db.getTopProductPreferences()) {
                System.out.println(" - " + preference);
            }
            
            System.out.println("\nActive Campaigns:");
            for (String campaign : db.getActiveCampaigns()) {
                System.out.println(" - " + campaign);
            }
            
            db.close();
            System.out.println("\nDatabase connection closed.");
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}