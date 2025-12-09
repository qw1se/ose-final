import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class FileStorage {
    private static final Path DATA_DIR = Paths.get(System.getProperty("user.home"), ".pfm_app");
    private static final Path TRANSACTIONS_FILE = DATA_DIR.resolve("transactions.dat");
    private static final Path HISTORY_FILE = DATA_DIR.resolve("history.log");

    public static void ensureDataDir() throws IOException {
        if (!Files.exists(DATA_DIR)) {
            Files.createDirectories(DATA_DIR);
        }
    }

    public static void saveFinanceManager(FinanceManager fm) throws IOException {
        ensureDataDir();
        try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(TRANSACTIONS_FILE))) {
            oos.writeObject(fm);
        }
    }

    public static FinanceManager loadFinanceManager() throws IOException, ClassNotFoundException {
        ensureDataDir();
        if (!Files.exists(TRANSACTIONS_FILE)) return new FinanceManager();
        try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(TRANSACTIONS_FILE))) {
            Object obj = ois.readObject();
            if (obj instanceof FinanceManager) return (FinanceManager) obj;
            else return new FinanceManager();
        }
    }

    public static void appendHistory(String line) throws IOException {
        ensureDataDir();
        String stamped = String.format("%s - %s%n",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), line);
        Files.write(HISTORY_FILE, stamped.getBytes(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    public static List<String> readHistory() throws IOException {
        ensureDataDir();
        if (!Files.exists(HISTORY_FILE)) return new ArrayList<>();
        return Files.readAllLines(HISTORY_FILE);
    }
}
