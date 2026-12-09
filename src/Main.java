import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static final FileManager fileManager = new FileManager();
    private static Map<String, Medicine> medicineMap = new LinkedHashMap<>();

    private static final class EndOfInputException extends RuntimeException {
    }

    public static void main(String[] args) {
        printHeader();
        fileManager.initializeStorage();
        medicineMap = fileManager.loadMedicines();
        System.out.println("[System] Loaded " + medicineMap.size() + " medicine record(s) from storage.");

        boolean running = true;
        try {
            while (running) {
                printMenu();
                int choice = readInt("Enter your choice (0-9): ");

                switch (choice) {
                    case 1:
                        addMedicine();
                        break;
                    case 2:
                        displayAllMedicines();
                        break;
                    case 3:
                        searchMedicine();
                        break;
                    case 4:
                        updateMedicine();
                        break;
                    case 5:
                        deleteMedicine();
                        break;
                    case 6:
                        checkReminders();
                        break;
                    case 7:
                        markMedicineAsTaken();
                        break;
                    case 8:
                        viewIntakeHistoryAndAlerts();
                        break;
                    case 9:
                        runCourseTopicsDemo();
                        break;
                    case 0:
                        boolean saved = fileManager.saveMedicines(medicineMap.values());
                        if (saved) {
                            System.out.println("\nAll records saved. Exiting Medicine Reminder System. Stay healthy!");
                        } else {
                            System.out.println("\n[Warning] Failed to save records to storage. Exiting Medicine Reminder System.");
                        }
                        running = false;
                        break;
                    default:
                        System.out.println("[Invalid Choice] Please select a valid option between 0 and 9.");
                }
            }
        } catch (EndOfInputException e) {
            boolean saved = fileManager.saveMedicines(medicineMap.values());
            System.out.println("\n[System] Input stream closed. "
                    + (saved ? "All records saved." : "Warning: Failed to save records.")
                    + " Exiting Medicine Reminder System.");
        } finally {
            scanner.close();
        }
    }

    private static void printHeader() {
        StringBuilder banner = new StringBuilder();
        banner.append("\n===========================================================================\n")
              .append("                  MEDICINE REMINDER SYSTEM (CSE 342 - Java)                \n")
              .append("===========================================================================\n")
              .append("Disclaimer: Educational organizational tool only — not medical advice.\n")
              .append("Always verify dosage and expiry dates against the physical medicine package.\n")
              .append("---------------------------------------------------------------------------");
        System.out.println(banner);
    }

    private static void printMenu() {
        StringBuilder menu = new StringBuilder();
        menu.append("\n----------------------------- MAIN MENU -----------------------------------\n")
            .append("  1. Add New Medicine (Tablet / Syrup)\n")
            .append("  2. Display All Medicines\n")
            .append("  3. Search Medicine (by ID or Name)\n")
            .append("  4. Update Medicine Details / Stock\n")
            .append("  5. Delete Medicine Record\n")
            .append("  6. Check Reminders (24-Hour Time Match)\n")
            .append("  7. Mark Medicine as Taken\n")
            .append("  8. View Intake History & Low-Stock/Expiry Warnings\n")
            .append("  9. Course Topics Demo (StringBuilder & Exception Handling)\n")
            .append("  0. Save & Exit\n")
            .append("---------------------------------------------------------------------------");
        System.out.println(menu);
    }

    private static void addMedicine() {
        System.out.println("\n--- Add New Medicine ---");
        try {
            System.out.print("Enter Medicine ID (e.g., MED101): ");
            String id = fileManager.sanitizeDelimiter(readLine()).toUpperCase();
            if (id.isEmpty()) {
                throw new IllegalArgumentException("Medicine ID cannot be blank.");
            }
            for (int i = 0; i < id.length(); i++) {
                if (Character.isWhitespace(id.charAt(i))) {
                    throw new IllegalArgumentException("Medicine ID cannot contain spaces or line breaks.");
                }
            }
            if (medicineMap.containsKey(id)) {
                throw new IllegalArgumentException("Duplicate Medicine ID '" + id + "' already exists.");
            }

            System.out.print("Enter Medicine Name: ");
            String name = fileManager.sanitizeDelimiter(readLine());
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Medicine name cannot be blank.");
            }

            String reminderTime = readValidTime("Enter Reminder Time in 24-hour format (HH:mm, e.g., 21:00): ");
            LocalDate expiryDate = readValidDate("Enter Expiry Date (YYYY-MM-DD, e.g., 2027-08-15): ");
            int stock = readNonNegativeInt("Enter Initial Stock Quantity: ");
            int typeChoice = readCategory();

            Medicine newMed;
            if (typeChoice == 1) {
                double strengthMg = readPositiveDouble("Enter Tablet Strength (mg, e.g., 500): ");
                newMed = (stock == 0)
                        ? new TabletMedicine(id, name, reminderTime, expiryDate, strengthMg)
                        : new TabletMedicine(id, name, reminderTime, expiryDate, stock, strengthMg);
            } else {
                double doseMl = readPositiveDouble("Enter Syrup Dose per Intake (ml, e.g., 10): ");
                newMed = (stock == 0)
                        ? new SyrupMedicine(id, name, reminderTime, expiryDate, doseMl)
                        : new SyrupMedicine(id, name, reminderTime, expiryDate, stock, doseMl);
            }

            medicineMap.put(newMed.getMedicineId(), newMed);
            if (!fileManager.saveMedicines(medicineMap.values())) {
                medicineMap.remove(newMed.getMedicineId());
                System.out.println("[Save Error] Could not persist new medicine record. Addition rolled back.");
                return;
            }

            System.out.println("[Success] Added " + newMed.getMedicineType() + ": " + newMed.getName() + " (ID: " + newMed.getMedicineId() + ")");
            printMedicineWarnings(newMed);
        } catch (IllegalArgumentException e) {
            System.out.println("[Validation Error] " + e.getMessage());
        }
    }

    private static void displayAllMedicines() {
        System.out.println("\n--- All Saved Medicines ---");
        if (medicineMap.isEmpty()) {
            System.out.println("No medicine records found.");
            return;
        }
        printTableHeader();
        for (Medicine med : medicineMap.values()) {
            System.out.println(med.toTableRow());
        }
        System.out.println("---------------------------------------------------------------------------------------------------------");
    }

    private static void searchMedicine() {
        System.out.println("\n--- Search Medicine ---");
        if (medicineMap.isEmpty()) {
            System.out.println("No medicine records available to search.");
            return;
        }
        System.out.print("Enter Medicine ID or Name keyword: ");
        String query = readLine().trim().toLowerCase();

        if (query.isEmpty()) {
            System.out.println("[Error] Search query cannot be empty.");
            return;
        }

        List<Medicine> matches = new ArrayList<>();
        for (Medicine med : medicineMap.values()) {
            if (med.getMedicineId().toLowerCase().contains(query) ||
                med.getName().toLowerCase().contains(query)) {
                matches.add(med);
            }
        }

        if (matches.isEmpty()) {
            System.out.println("No matching medicines found for: \"" + query + "\"");
        } else {
            System.out.println("Found " + matches.size() + " matching record(s):");
            printTableHeader();
            for (Medicine med : matches) {
                System.out.println(med.toTableRow());
            }
            System.out.println("---------------------------------------------------------------------------------------------------------");
        }
    }

    private static void updateMedicine() {
        System.out.println("\n--- Update Medicine Record ---");
        if (medicineMap.isEmpty()) {
            System.out.println("No records available to update.");
            return;
        }

        System.out.print("Enter Medicine ID to update: ");
        String id = readLine().trim().toUpperCase();
        Medicine med = medicineMap.get(id);

        if (med == null) {
            System.out.println("[Not Found] No medicine exists with ID: " + id);
            return;
        }

        System.out.println("Selected: " + med.getName() + " (" + med.getMedicineType() + " - " + med.getSpecificInfo() + ")");
        System.out.println("1. Update Reminder Time");
        System.out.println("2. Update Expiry Date");
        System.out.println("3. Set Exact Stock Quantity");
        System.out.println("4. Add Restock Quantity");
        System.out.println("5. Subtract Stock Quantity");
        int option = readInt("Choose field to update (1-5): ");

        String oldTime = med.getReminderTime();
        LocalDate oldExpiry = med.getExpiryDate();
        int oldStock = med.getStockQuantity();

        try {
            switch (option) {
                case 1:
                    String newTime = readValidTime("Enter New Reminder Time (HH:mm): ");
                    med.setReminderTime(newTime);
                    break;
                case 2:
                    LocalDate newExpiry = readValidDate("Enter New Expiry Date (YYYY-MM-DD): ");
                    med.setExpiryDate(newExpiry);
                    break;
                case 3:
                    int exactStock = readNonNegativeInt("Enter New Exact Stock Quantity: ");
                    med.updateStock(exactStock);
                    break;
                case 4:
                    int addedStock = readPositiveInt("Enter Quantity to Add: ");
                    med.updateStock(addedStock, true);
                    break;
                case 5:
                    int deductedStock = readPositiveInt("Enter Quantity to Subtract: ");
                    med.updateStock(deductedStock, false);
                    break;
                default:
                    System.out.println("[Error] Invalid update option.");
                    return;
            }

            if (!fileManager.saveMedicines(medicineMap.values())) {
                med.setReminderTime(oldTime);
                med.setExpiryDate(oldExpiry);
                med.updateStock(oldStock);
                System.out.println("[Save Error] Could not save updates. Changes were rolled back.");
                return;
            }

            System.out.println("[Success] Medicine record updated and saved.");
            printMedicineWarnings(med);
        } catch (IllegalArgumentException e) {
            System.out.println("[Update Error] " + e.getMessage());
        }
    }

    private static void deleteMedicine() {
        System.out.println("\n--- Delete Medicine Record ---");
        if (medicineMap.isEmpty()) {
            System.out.println("No records available to delete.");
            return;
        }

        System.out.print("Enter Medicine ID to delete: ");
        String id = readLine().trim().toUpperCase();
        Medicine med = medicineMap.get(id);

        if (med == null) {
            System.out.println("[Not Found] No medicine found with ID: " + id);
            return;
        }

        System.out.print("Are you sure you want to delete '" + med.getName() + "'? (Y/N): ");
        String confirm = readLine().trim();
        if (confirm.equalsIgnoreCase("Y")) {
            medicineMap.remove(id);
            if (!fileManager.saveMedicines(medicineMap.values())) {
                medicineMap.put(id, med);
                System.out.println("[Save Error] Could not update storage. Deletion rolled back.");
                return;
            }
            System.out.println("[Deleted] Medicine '" + med.getName() + "' has been removed.");
        } else {
            System.out.println("Deletion cancelled.");
        }
    }

    private static void checkReminders() {
        System.out.println("\n--- Check Medicine Reminders ---");
        if (medicineMap.isEmpty()) {
            System.out.println("No medicines saved in the system.");
            return;
        }

        String checkTime = readValidTime("Enter Time to Check in 24-hour format (HH:mm, e.g., 21:00): ");
        boolean foundMatch = false;

        System.out.println("\nChecking reminders scheduled for " + checkTime + ":");
        for (Medicine med : medicineMap.values()) {
            if (med.matchesReminderTime(checkTime)) {
                System.out.println("  * " + med.getReminderAlert());
                foundMatch = true;
            }
        }

        if (!foundMatch) {
            System.out.println("No medicines scheduled for " + checkTime + ".");
        }
    }

    private static void markMedicineAsTaken() {
        System.out.println("\n--- Mark Medicine as Taken ---");
        if (medicineMap.isEmpty()) {
            System.out.println("No medicines available.");
            return;
        }

        displayAllMedicines();
        System.out.print("Enter Medicine ID to mark as taken: ");
        String id = readLine().trim().toUpperCase();
        Medicine med = medicineMap.get(id);

        if (med == null) {
            System.out.println("[Not Found] No medicine found with ID: " + id);
            return;
        }

        if (med.isExpired()) {
            System.out.println("[Expired Medicine Warning] Cannot mark '" + med.getName() + "' as taken because it expired on " + med.getExpiryDate() + "!");
            return;
        }

        if (med.markAsTaken()) {
            if (!fileManager.saveMedicines(medicineMap.values())) {
                med.undoMarkAsTaken();
                System.out.println("[Save Error] Could not save updated stock. Action rolled back.");
                return;
            }

            boolean logged = fileManager.appendIntakeHistory(med);
            System.out.println("[Success] Marked '" + med.getName() + "' as taken. Remaining stock: " + med.getStockQuantity());
            if (!logged) {
                System.out.println("[Warning] Stock was updated, but intake history could not be logged.");
            }
            if (med.isLowStock()) {
                System.out.println("[LOW-STOCK WARNING] Stock is now " + med.getStockQuantity()
                        + " (" + Medicine.LOW_STOCK_THRESHOLD + " or fewer). Please restock soon!");
            }
        } else {
            System.out.println("[Out of Stock Warning] Cannot mark '" + med.getName() + "' as taken because stock is 0!");
        }
    }

    private static void viewIntakeHistoryAndAlerts() {
        System.out.println("\n--- Low-Stock & Expiry Alerts ---");
        if (medicineMap.isEmpty()) {
            System.out.println("  No medicines saved in the system.");
        } else {
            boolean anyAlerts = false;
            for (Medicine med : medicineMap.values()) {
                if (med.isLowStock() || med.isExpired() || med.isExpiringSoon()) {
                    System.out.println("  ! " + med.getName() + " (ID: " + med.getMedicineId() + ") -> Stock: "
                            + med.getStockQuantity() + " | Expiry: " + med.getExpiryStatus());
                    anyAlerts = true;
                }
            }
            if (!anyAlerts) {
                System.out.println("  All medicines have sufficient stock (> " + Medicine.LOW_STOCK_THRESHOLD + ") and valid expiry dates.");
            }
        }

        System.out.println("\n--- Medicine Intake History ---");
        List<String> history = fileManager.loadIntakeHistory();
        if (history.isEmpty()) {
            System.out.println("No intake history recorded yet.");
        } else {
            for (String record : history) {
                System.out.println("  " + record);
            }
        }
    }

    private static void runCourseTopicsDemo() {
        System.out.println("\n--- CSE 342 Course Concepts Demonstration ---");

        StringBuilder sb = new StringBuilder("MED-2026-TEMP");
        System.out.println("1. Initial StringBuilder      : " + sb);
        sb.append("-OK");
        System.out.println("2. After append(\"-OK\")        : " + sb);
        sb.insert(4, "BUBT-");
        System.out.println("3. After insert(4, \"BUBT-\")   : " + sb);
        sb.replace(9, 13, "CSE342");
        System.out.println("4. After replace(9,13,\"CSE342\"): " + sb);
        System.out.println("5. charAt(0) & substring(0,8) : '" + sb.charAt(0) + "' & \"" + sb.substring(0, 8) + "\"");
        sb.deleteCharAt(sb.length() - 1);
        sb.delete(0, 4);
        System.out.println("6. After delete & deleteCharAt: " + sb);

        StringBuilder rev = new StringBuilder("JAVA");
        System.out.println("7. reverse() on \"JAVA\"        : " + rev.reverse());

        System.out.println("\n--- Exception Handling Demo ---");
        try {
            int invalidStock = -3;
            if (invalidStock < 0) {
                throw new IllegalArgumentException("Unchecked Exception Demo -> Stock cannot be " + invalidStock);
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Caught Unchecked Exception: " + e.getMessage());
        } finally {
            System.out.println("Finally Block Executed: Validation resources cleaned up safely.");
        }
    }

    private static void printMedicineWarnings(Medicine med) {
        if (med.isLowStock()) {
            System.out.println("[Low-Stock Warning] Remaining stock is " + med.getStockQuantity()
                    + " (" + Medicine.LOW_STOCK_THRESHOLD + " or fewer).");
        }
        if (med.isExpired()) {
            System.out.println("[Expiry Warning] This medicine is already expired (" + med.getExpiryDate() + ").");
        } else if (med.isExpiringSoon()) {
            System.out.println("[Expiry Warning] This medicine is expiring soon (" + med.getExpiryDate() + ").");
        }
    }

    private static void printTableHeader() {
        System.out.println("---------------------------------------------------------------------------------------------------------");
        System.out.printf("%-8s | %-18s | %-7s | %-10s | %-6s | %-26s | %-12s%n",
                "ID", "Name", "Type", "Dose/Str", "Time", "Expiry Date", "Stock");
        System.out.println("---------------------------------------------------------------------------------------------------------");
    }

    private static String readLine() {
        if (!scanner.hasNextLine()) {
            throw new EndOfInputException();
        }
        return scanner.nextLine();
    }

    private static int readCategory() {
        while (true) {
            System.out.println("Select Medicine Category: [1] Tablet   [2] Syrup");
            int choice = readInt("Category (1 or 2): ");
            if (choice == 1 || choice == 2) {
                return choice;
            }
            System.out.println("[Input Error] Invalid category selection. Choose 1 for Tablet or 2 for Syrup.");
        }
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = readLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("[Input Error] Please enter a valid integer.");
            }
        }
    }

    private static int readNonNegativeInt(String prompt) {
        while (true) {
            int value = readInt(prompt);
            if (value >= 0) {
                return value;
            }
            System.out.println("[Input Error] Value cannot be negative.");
        }
    }

    private static int readPositiveInt(String prompt) {
        while (true) {
            int value = readInt(prompt);
            if (value > 0) {
                return value;
            }
            System.out.println("[Input Error] Value must be greater than 0.");
        }
    }

    private static double readPositiveDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = readLine().trim();
            try {
                double value = Double.parseDouble(input);
                if (Double.isFinite(value) && value > 0) {
                    return value;
                }
                System.out.println("[Input Error] Value must be a finite number greater than 0.");
            } catch (NumberFormatException e) {
                System.out.println("[Input Error] Please enter a valid decimal number.");
            }
        }
    }

    private static String readValidTime(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = readLine().trim();
            try {
                LocalTime parsed = LocalTime.parse(input, Medicine.TIME_FORMATTER);
                return parsed.format(Medicine.TIME_FORMATTER);
            } catch (DateTimeParseException e) {
                System.out.println("[Format Error] Enter time in strict 24-hour HH:mm format (e.g., 09:00 or 21:30).");
            }
        }
    }

    private static LocalDate readValidDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = readLine().trim();
            try {
                return LocalDate.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("[Format Error] Enter date in YYYY-MM-DD format (e.g., 2027-05-20).");
            }
        }
    }
}
