import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.*;

public class FinanceManager implements Serializable {
    private static final long serialVersionUID = 1L;

    private List<Transaction> transactions = new ArrayList<>();
    private double budget = 0.0; // monthly/user budget
    private LocalDateTime budgetSetAt = null;

    public synchronized void addTransaction(Transaction t) {
        transactions.add(t);
    }

    public synchronized List<Transaction> getTransactions() {
        return new ArrayList<>(transactions);
    }

    public synchronized void removeTransaction(java.util.UUID id) {
        transactions.removeIf(t -> t.getId().equals(id));
    }

    public synchronized double getBalance() {
        double bal = 0.0;
        for (Transaction t : transactions) {
            bal += (t.getType() == Transaction.Type.INCOME) ? t.getAmount() : -t.getAmount();
        }
        return bal;
    }

    public synchronized double getTotalIncome() {
        double s = 0;
        for (Transaction t : transactions) if (t.getType() == Transaction.Type.INCOME) s += t.getAmount();
        return s;
    }

    public synchronized double getTotalExpense() {
        double s = 0;
        for (Transaction t : transactions) if (t.getType() == Transaction.Type.EXPENSE) s += t.getAmount();
        return s;
    }

    public synchronized void setBudget(double amount) {
        this.budget = amount;
        this.budgetSetAt = LocalDateTime.now();
    }

    public synchronized double getBudget() { return budget; }
    public synchronized LocalDateTime getBudgetSetAt() { return budgetSetAt; }

    public synchronized Map<String, Double> categoryTotals(Transaction.Type type) {
        Map<String, Double> map = new HashMap<>();
        for (Transaction t : transactions) if (t.getType() == type) {
            map.put(t.getCategory(), map.getOrDefault(t.getCategory(), 0.0) + t.getAmount());
        }
        return map;
    }
}
