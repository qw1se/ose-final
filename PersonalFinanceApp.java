import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.Files;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PersonalFinanceApp {
    private JFrame frame;
    private FinanceManager manager;
    private DefaultTableModel tableModel;
    private JTable table;
    private JLabel balanceLabel, incomeLabel, expenseLabel, budgetLabel;
    private DecimalFormat moneyFmt = new DecimalFormat("#,##0.00");

    public PersonalFinanceApp(FinanceManager manager) {
        this.manager = manager;
        SwingUtilities.invokeLater(this::createAndShowGUI);
    }

    private void createAndShowGUI() {
        UIManager.put("Button.font", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("Label.font", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("Table.font", new Font("Segoe UI", Font.PLAIN, 13));

        frame = new JFrame(" Personal Finance Manager ");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 600);
        frame.setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(12,12));
        root.setBorder(new EmptyBorder(12,12,12,12));
        root.setBackground(new Color(245,245,248));

        root.add(topPanel(), BorderLayout.NORTH);
        root.add(centerPanel(), BorderLayout.CENTER);
        root.add(rightPanel(), BorderLayout.EAST);

        frame.setContentPane(root);
        frame.setVisible(true);

        refreshTable();
        refreshSummary();

        frame.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                try {
                    FileStorage.saveFinanceManager(manager);
                    HistoryLogger.log("Application closed and state saved.");
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            }
        });
    }

    private JPanel topPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);

        JLabel title = new JLabel("Personal Finance Manager");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));

        JLabel subtitle = new JLabel("Учти, контролируй, наслаждайся — твои деньги под контролем");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(Color.DARK_GRAY);

        JPanel texts = new JPanel(new GridLayout(2,1));
        texts.setOpaque(false);
        texts.add(title);
        texts.add(subtitle);

        p.add(texts, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        JButton exportBtn = new JButton("Экспорт истории");
        exportBtn.addActionListener(e -> exportHistory());
        JButton importBtn = new JButton("Импорт (файл)");
        importBtn.addActionListener(e -> importTransactions());

        actions.add(importBtn);
        actions.add(exportBtn);

        p.add(actions, BorderLayout.EAST);
        return p;
    }

    private JPanel centerPanel() {
        JPanel p = new JPanel(new BorderLayout(8,8));
        p.setOpaque(false);

        tableModel = new DefaultTableModel(new Object[]{"ID","Дата","Тип","Сумма","Категория","Заметка"}, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);

        JScrollPane sc = new JScrollPane(table);
        sc.setPreferredSize(new Dimension(600,400));

        p.add(sc, BorderLayout.CENTER);
        p.add(formPanel(), BorderLayout.SOUTH);
        return p;
    }

    private JPanel formPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6,6,6,6);

        JComboBox<String> typeBox = new JComboBox<>(new String[]{"EXPENSE","INCOME"});
        JTextField amountField = new JTextField(8);
        JTextField categoryField = new JTextField(10);
        JTextField noteField = new JTextField(12);
        JButton addBtn = new JButton("Добавить транзакцию");
        JButton delBtn = new JButton("Удалить выбранную");

        addBtn.addActionListener(e -> {
            try {
                String t = (String) typeBox.getSelectedItem();
                double amt = Double.parseDouble(amountField.getText().trim());
                String cat = categoryField.getText().trim();
                String note = noteField.getText().trim();
                if (cat.isEmpty()) cat = "—";
                Transaction.Type type = t.equals("INCOME") ? Transaction.Type.INCOME : Transaction.Type.EXPENSE;
                Transaction tx = new Transaction(type, Math.abs(amt), cat, note);
                manager.addTransaction(tx);
                HistoryLogger.log(String.format("Added: %s", tx.toString()));
                FileStorage.saveFinanceManager(manager);
                refreshTable();
                refreshSummary();
                amountField.setText(""); categoryField.setText(""); noteField.setText("");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Сумма указана неверно", "Ошибка", JOptionPane.ERROR_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(frame, "Не удалось сохранить данные: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });

        delBtn.addActionListener(e -> {
            int sel = table.getSelectedRow();
            if (sel < 0) return;
            String idStr = (String) tableModel.getValueAt(sel, 0);
            UUID id = UUID.fromString(idStr);
            manager.removeTransaction(id);
            try {
                FileStorage.saveFinanceManager(manager);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
            HistoryLogger.log("Deleted transaction: " + id.toString());
            refreshTable();
            refreshSummary();
        });

        c.gridx = 0; c.gridy = 0; p.add(new JLabel("Тип"), c);
        c.gridx = 1; p.add(typeBox, c);
        c.gridx = 2; p.add(new JLabel("Сумма"), c);
        c.gridx = 3; p.add(amountField, c);
        c.gridx = 0; c.gridy = 1; p.add(new JLabel("Категория"), c);
        c.gridx = 1; p.add(categoryField, c);
        c.gridx = 2; p.add(new JLabel("Заметка"), c);
        c.gridx = 3; p.add(noteField, c);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; p.add(addBtn, c);
        c.gridx = 2; c.gridwidth = 2; p.add(delBtn, c);

        return p;
    }

    private JPanel rightPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setPreferredSize(new Dimension(260, 0));
        p.setOpaque(false);

        balanceLabel = styledStatLabel("Баланс: —");
        incomeLabel = styledStatLabel("Доходы: —");
        expenseLabel = styledStatLabel("Расходы: —");
        budgetLabel = styledStatLabel("Бюджет: —");

        JPanel stats = new JPanel(new GridLayout(4,1,6,6));
        stats.setOpaque(false);
        stats.add(balanceLabel);
        stats.add(incomeLabel);
        stats.add(expenseLabel);
        stats.add(budgetLabel);

        p.add(stats);

        JButton setBudget = new JButton("Установить бюджет");
        setBudget.setAlignmentX(Component.CENTER_ALIGNMENT);
        setBudget.addActionListener(e -> {
            String s = JOptionPane.showInputDialog(frame, "Введите сумму бюджета (положительное число):", manager.getBudget());
            if (s == null) return;
            try {
                double b = Double.parseDouble(s);
                manager.setBudget(Math.abs(b));
                FileStorage.saveFinanceManager(manager);
                HistoryLogger.log("Budget set to " + b);
                refreshSummary();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Некорректная сумма", "Ошибка", JOptionPane.ERROR_MESSAGE);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        });

        p.add(Box.createVerticalStrut(12));
        p.add(setBudget);

        JButton showHistory = new JButton("Показать лог действий");
        showHistory.setAlignmentX(Component.CENTER_ALIGNMENT);
        showHistory.addActionListener(e -> showHistoryDialog());
        p.add(Box.createVerticalStrut(8));
        p.add(showHistory);

        JButton summaryBtn = new JButton("Показать категорийную сводку");
        summaryBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        summaryBtn.addActionListener(e -> showCategorySummary());
        p.add(Box.createVerticalStrut(8));
        p.add(summaryBtn);

        return p;
    }

    private JLabel styledStatLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 14));
        l.setBorder(new EmptyBorder(6,6,6,6));
        l.setOpaque(true);
        l.setBackground(new Color(255,255,255));
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    private void refreshTable() {
        SwingUtilities.invokeLater(() -> {
            tableModel.setRowCount(0);
            for (Transaction t : manager.getTransactions()) {
                tableModel.addRow(new Object[]{t.getId().toString(),
                        t.getTimestamp().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
                        t.getType().toString(), moneyFmt.format(t.getAmount()), t.getCategory(), t.getNote()});
            }
        });
    }

    private void refreshSummary() {
        SwingUtilities.invokeLater(() -> {
            balanceLabel.setText("Баланс: " + moneyFmt.format(manager.getBalance()));
            incomeLabel.setText("Доходы: " + moneyFmt.format(manager.getTotalIncome()));
            expenseLabel.setText("Расходы: " + moneyFmt.format(manager.getTotalExpense()));
            budgetLabel.setText("Бюджет: " + moneyFmt.format(manager.getBudget()));

            double budget = manager.getBudget();
            if (budget > 0) {
                double spent = manager.getTotalExpense();
                if (spent > budget) budgetLabel.setForeground(Color.RED);
                else budgetLabel.setForeground(new Color(0,128,0));
            } else {
                budgetLabel.setForeground(Color.DARK_GRAY);
            }
        });
    }

    private void showHistoryDialog() {
        try {
            List<String> lines = FileStorage.readHistory();
            JTextArea area = new JTextArea();
            area.setEditable(false);
            for (String l : lines) area.append(l + "\n");
            JScrollPane sc = new JScrollPane(area);
            sc.setPreferredSize(new Dimension(700,400));
            JOptionPane.showMessageDialog(frame, sc, "Лог действий", JOptionPane.PLAIN_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, "Не удалось загрузить лог: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showCategorySummary() {
        Map<String, Double> inc = manager.categoryTotals(Transaction.Type.INCOME);
        Map<String, Double> exp = manager.categoryTotals(Transaction.Type.EXPENSE);
        StringBuilder sb = new StringBuilder();
        sb.append("--- Доходы по категориям ---\n");
        for (var en : inc.entrySet()) sb.append(String.format("%s: %s\n", en.getKey(), moneyFmt.format(en.getValue())));
        sb.append("\n--- Расходы по категориям ---\n");
        for (var en : exp.entrySet()) sb.append(String.format("%s: %s\n", en.getKey(), moneyFmt.format(en.getValue())));
        JTextArea area = new JTextArea(sb.toString());
        area.setEditable(false);
        JScrollPane sc = new JScrollPane(area);
        sc.setPreferredSize(new Dimension(500,400));
        JOptionPane.showMessageDialog(frame, sc, "Сводка по категориям", JOptionPane.PLAIN_MESSAGE);
    }

    private void exportHistory() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Экспорт: выбрать файл-назначение для экспорта истории");
        int res = fc.showSaveDialog(frame);
        if (res == JFileChooser.APPROVE_OPTION) {
            java.io.File dest = fc.getSelectedFile();
            try {
                java.util.List<String> hist = FileStorage.readHistory();
                Files.write(dest.toPath(), hist);
                JOptionPane.showMessageDialog(frame, "История экспортирована в: " + dest.getAbsolutePath());
            } catch (IOException e) {
                JOptionPane.showMessageDialog(frame, "Ошибка экспорта: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void importTransactions() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Импорт: выберите файл с транзакциями (простой текстовый формат)");
        int res = fc.showOpenDialog(frame);
        if (res == JFileChooser.APPROVE_OPTION) {
            java.io.File src = fc.getSelectedFile();
            try {
                java.util.List<String> lines = Files.readAllLines(src.toPath());
                int imported = 0;
                for (String l : lines) {
                    String[] parts = l.split(";");
                    if (parts.length >= 2) {
                        String ty = parts[0].trim();
                        double amt = Double.parseDouble(parts[1].trim());
                        String cat = parts.length >= 3 ? parts[2].trim() : "—";
                        String note = parts.length >= 4 ? parts[3].trim() : "";
                        Transaction.Type type = ty.equalsIgnoreCase("INCOME") ? Transaction.Type.INCOME : Transaction.Type.EXPENSE;
                        Transaction tx = new Transaction(type, Math.abs(amt), cat, note);
                        manager.addTransaction(tx);
                        imported++;
                    }
                }
                FileStorage.saveFinanceManager(manager);
                HistoryLogger.log("Imported " + imported + " transactions from file: " + src.getName());
                JOptionPane.showMessageDialog(frame, "Импортировано транзакций: " + imported);
                refreshTable();
                refreshSummary();
            } catch (IOException | NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Ошибка импорта: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // main
    public static void main(String[] args) {
        try {
            FinanceManager fm = FileStorage.loadFinanceManager();
            HistoryLogger.log("Application started");
            new PersonalFinanceApp(fm);
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Не удалось загрузить состояние приложения: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
