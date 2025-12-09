public class HistoryLogger {
    public static void log(String message) {
        try {
            FileStorage.appendHistory(message);
        } catch (Exception e) {
            System.err.println("Failed to write history: " + e.getMessage());
        }
    }
}
