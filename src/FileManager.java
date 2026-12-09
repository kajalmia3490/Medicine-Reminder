import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FileManager {
    private static final String DATA_DIR = "data";
    private static final String MEDICINES_FILE = DATA_DIR + File.separator + "medicines.txt";
    private static final String HISTORY_FILE = DATA_DIR + File.separator + "intake_history.txt";
    private static final DateTimeFormatter LOG_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void initializeStorage() {
        try {
            File directory = new File(DATA_DIR);
            if (directory.exists()) {
                if (!directory.isDirectory()) {
                    System.out.println("[Storage Error] Path exists and is not a directory: " + directory.getPath());
                    return;
                }
            } else if (directory.mkdirs()) {
                System.out.println("[System] Created directory: " + directory.getPath());
            } else {
                System.out.println("[Storage Error] Unable to create directory: " + directory.getPath());
                return;
            }

            File medFile = new File(MEDICINES_FILE);
            if (!medFile.exists() && medFile.createNewFile()) {
                System.out.println("[System] Created file: " + medFile.getPath());
            }

            File histFile = new File(HISTORY_FILE);
            if (!histFile.exists() && histFile.createNewFile()) {
                System.out.println("[System] Created file: " + histFile.getPath());
            }
        } catch (IOException e) {
            System.out.println("[Storage Error] Unable to initialize data directory/files: " + e.getMessage());
        }
    }

    public String sanitizeDelimiter(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.trim());
        for (int i = 0; i < sb.length(); i++) {
            char ch = sb.charAt(i);
            if (ch == '|') {
                sb.setCharAt(i, '/');
            } else if (ch == '\r' || ch == '\n') {
                sb.setCharAt(i, ' ');
            }
        }
        return sb.toString().trim();
    }

    public boolean saveMedicines(Collection<Medicine> medicines) {
        BufferedWriter writer = null;
        boolean saved = false;
        try {
            writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(MEDICINES_FILE), StandardCharsets.UTF_8));
            for (Medicine med : medicines) {
                writer.write(med.toFileString());
                writer.newLine();
            }
            saved = true;
        } catch (IOException e) {
            System.out.println("[File Write Error] Failed to save medicine records: " + e.getMessage());
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException e) {
                    saved = false;
                    System.out.println("[Cleanup Error] Could not close file writer: " + e.getMessage());
                }
            }
        }
        return saved;
    }

    public Map<String, Medicine> loadMedicines() {
        Map<String, Medicine> medicines = new LinkedHashMap<>();
        File file = new File(MEDICINES_FILE);

        if (!file.exists()) {
            return medicines;
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }

                try {
                    String[] parts = line.split("\\|", -1);
                    if (parts.length != 7) {
                        throw new IllegalArgumentException("Expected 7 fields, found " + parts.length);
                    }

                    String category = parts[0].trim().toUpperCase();
                    String id = parts[1].trim();
                    String name = parts[2].trim();
                    String time = parts[3].trim();
                    LocalDate expiry = LocalDate.parse(parts[4].trim());
                    int stock = Integer.parseInt(parts[5].trim());
                    double specificValue = Double.parseDouble(parts[6].trim());

                    Medicine loadedMed;
                    if ("TABLET".equals(category)) {
                        loadedMed = new TabletMedicine(id, name, time, expiry, stock, specificValue);
                    } else if ("SYRUP".equals(category)) {
                        loadedMed = new SyrupMedicine(id, name, time, expiry, stock, specificValue);
                    } else {
                        throw new IllegalArgumentException("Unknown medicine category: " + category);
                    }

                    if (medicines.containsKey(loadedMed.getMedicineId())) {
                        throw new IllegalArgumentException("Duplicate Medicine ID '" + loadedMed.getMedicineId() + "'");
                    }
                    medicines.put(loadedMed.getMedicineId(), loadedMed);
                } catch (DateTimeParseException | IllegalArgumentException e) {
                    System.out.println("[Warning] Skipped corrupted record on line " + lineNumber + ": " + e.getMessage());
                }
            }
        } catch (FileNotFoundException e) {
            System.out.println("[File Error] Medicines file not found: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("[File Read Error] Error reading medicines file: " + e.getMessage());
        }

        return medicines;
    }

    public boolean appendIntakeHistory(Medicine med) {
        String timestamp = LocalDateTime.now().format(LOG_FORMATTER);
        StringBuilder entry = new StringBuilder();
        entry.append("[").append(timestamp).append("] ")
             .append("Taken: ").append(med.getName())
             .append(" (ID: ").append(med.getMedicineId())
             .append(", ").append(med.getMedicineType())
             .append(" - ").append(med.getSpecificInfo()).append(") | ")
             .append("Remaining Stock: ").append(med.getStockQuantity());

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(HISTORY_FILE, true), StandardCharsets.UTF_8))) {
            writer.write(entry.toString());
            writer.newLine();
            return true;
        } catch (IOException e) {
            System.out.println("[File Write Error] Could not record intake history: " + e.getMessage());
            return false;
        }
    }

    public List<String> loadIntakeHistory() {
        List<String> history = new ArrayList<>();
        File file = new File(HISTORY_FILE);

        if (!file.exists()) {
            return history;
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    history.add(line);
                }
            }
        } catch (FileNotFoundException e) {
            System.out.println("[File Error] History file not found: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("[File Read Error] Could not read intake history: " + e.getMessage());
        }

        return history;
    }
}
