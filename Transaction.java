import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Type { INCOME, EXPENSE }

    private UUID id;
    private LocalDateTime timestamp;
    private Type type;
    private String category;
    private String note;
    private double amount;

    public Transaction(Type type, double amount, String category, String note) {
        this.id = UUID.randomUUID();
        this.timestamp = LocalDateTime.now();
        this.type = type;
        this.amount = amount;
        this.category = category;
        this.note = note;
    }

    public UUID getId() { return id; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public Type getType() { return type; }
    public String getCategory() { return category; }
    public String getNote() { return note; }
    public double getAmount() { return amount; }

    public String toString() {
        return String.format("%s | %s | %.2f | %s | %s",
                timestamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), type, amount, category, note);
    }
}
