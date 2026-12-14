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

    private static final class BackStepException extends RuntimeException {
    }

    private static final class CancelOperationException extends RuntimeException {
    }

    public static void main(String[] args) {
        printHeader();
        fileManager.initializeStorage();
        medicineMap = fileManager.loadMedicines();
        System.out.println("[System] Loaded " + medicineMap.size() + " medicine record(s) from storage.");

        boolean running = true;
        try {
            while (running) {
                displayAutomaticReminders();
                printMenu();
                int choice = readMenuInt("Enter your choice (0-9): ");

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
                            System.out.println(
                                    "\n[Warning] Failed to save records to storage. Exiting Medicine Reminder System.");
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
        banner.append("\nMEDICINE REMINDER SYSTEM (CSE 342 - Java)\n")
                .append("Disclaimer: Educational organizational tool only — not medical advice.\n")
                .append("Always verify dosage and expiry dates against the physical medicine package.\n")
                .append("---------------------------------------------------------------------------");
        System.out.println(banner);
    }

    private static void displayAutomaticReminders() {
        if (medicineMap.isEmpty()) {
            return;
        }
        List<String> alerts = new ArrayList<>();
        for (Medicine med : medicineMap.values()) {
            if (med.isExpired()) {
                alerts.add("  [Soft Reminder - Expired] '" + med.getName() + "' (ID: " + med.getMedicineId()
                        + ") passed its expiry date on " + med.getExpiryDate()
                        + " (" + Math.abs(med.getDaysUntilExpiry())
                        + " day(s) ago). Kindly do not take it and dispose of it safely.");
            } else if (med.isExpiringToday()) {
                alerts.add("  [Expiring Today Alert] '" + med.getName() + "' (ID: " + med.getMedicineId()
                        + ") expires TODAY (" + med.getExpiryDate() + ")! Please check or replace it.");
            } else if (med.isExpiringInOneDay()) {
                alerts.add("  [1-Day Expiry Alert] '" + med.getName() + "' (ID: " + med.getMedicineId()
                        + ") will expire tomorrow (" + med.getExpiryDate()
                        + ")! Please replace it or consult your doctor.");
            }
            if (med.isOutOfStock()) {
                alerts.add("  [Out of Stock] '" + med.getName() + "' (ID: " + med.getMedicineId()
                        + ") -> " + Medicine.OUT_OF_STOCK_MESSAGE);
            }
        }

        if (!alerts.isEmpty()) {
            System.out.println("\nAUTOMATIC REMINDERS & ALERTS");
            for (String alert : alerts) {
                System.out.println(alert);
            }
        }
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
        System.out.println("(Type 'back' or '<' to return to previous step, 'cancel' to return to Main Menu)");

        String id = null;
        String name = null;
        String reminderTime = null;
        LocalDate expiryDate = null;
        Integer stock = null;
        Integer typeChoice = null;
        Double specificValue = null;

        int step = 0;
        try {
            while (true) {
                try {
                    switch (step) {
                        case 0:
                            System.out.print(id != null
                                    ? "Step 1/7 - Enter Medicine ID (e.g., MED101) [Current: " + id
                                            + ", Enter to keep]: "
                                    : "Step 1/7 - Enter Medicine ID (e.g., MED101): ");
                            String rawId = readNavigableLine();
                            if (rawId.trim().isEmpty() && id != null) {
                                step = 1;
                                break;
                            }
                            String candidateId = fileManager.sanitizeDelimiter(rawId).toUpperCase();
                            if (candidateId.isEmpty()) {
                                throw new IllegalArgumentException("Medicine ID cannot be blank.");
                            }
                            for (int i = 0; i < candidateId.length(); i++) {
                                if (Character.isWhitespace(candidateId.charAt(i))) {
                                    throw new IllegalArgumentException(
                                            "Medicine ID cannot contain spaces or line breaks.");
                                }
                            }
                            if (medicineMap.containsKey(candidateId)) {
                                throw new IllegalArgumentException(
                                        "Duplicate Medicine ID '" + candidateId + "' already exists.");
                            }
                            id = candidateId;
                            step = 1;
                            break;
                        case 1:
                            System.out.print(name != null
                                    ? "Step 2/7 - Enter Medicine Name [Current: " + name + ", Enter to keep]: "
                                    : "Step 2/7 - Enter Medicine Name: ");
                            String rawName = readNavigableLine();
                            if (rawName.trim().isEmpty() && name != null) {
                                step = 2;
                                break;
                            }
                            String candidateName = fileManager.sanitizeDelimiter(rawName);
                            if (candidateName.isEmpty()) {
                                throw new IllegalArgumentException("Medicine name cannot be blank.");
                            }
                            name = candidateName;
                            step = 2;
                            break;
                        case 2:
                            reminderTime = readValidTime(
                                    "Step 3/7 - Enter Reminder Time in 24-hour format (HH:mm, e.g., 21:00): ",
                                    reminderTime);
                            step = 3;
                            break;
                        case 3:
                            expiryDate = readValidDate("Step 4/7 - Enter Expiry Date (YYYY-MM-DD, e.g., 2027-08-15): ",
                                    expiryDate);
                            step = 4;
                            break;
                        case 4:
                            stock = readNonNegativeInt("Step 5/7 - Enter Initial Stock Quantity: ", stock);
                            step = 5;
                            break;
                        case 5:
                            int chosenCategory = readCategory(typeChoice);
                            if (typeChoice != null && !typeChoice.equals(chosenCategory)) {
                                specificValue = null;
                            }
                            typeChoice = chosenCategory;
                            step = 6;
                            break;
                        case 6:
                            if (typeChoice == 1) {
                                specificValue = readPositiveDouble("Step 7/7 - Enter Tablet Strength (mg, e.g., 500): ",
                                        specificValue);
                            } else {
                                specificValue = readPositiveDouble(
                                        "Step 7/7 - Enter Syrup Dose per Intake (ml, e.g., 10): ", specificValue);
                            }
                            step = 7;
                            break;
                        case 7:
                            System.out.println("\n--- Review New Medicine ---");
                            System.out.println("  ID            : " + id);
                            System.out.println("  Name          : " + name);
                            System.out.println("  Reminder Time : " + reminderTime);
                            System.out.println("  Expiry Date   : " + expiryDate);
                            System.out.println("  Initial Stock : " + stock);
                            System.out.println("  Category      : " + (typeChoice == 1 ? "Tablet" : "Syrup"));
                            System.out
                                    .println("  Dose/Strength : " + specificValue + (typeChoice == 1 ? " mg" : " ml"));
                            System.out
                                    .print("Confirm & Save? (Y = Save, 'back' = Previous Step, 'cancel' = Discard): ");
                            String confirm = readNavigableLine().trim();
                            if (confirm.equalsIgnoreCase("Y") || confirm.equalsIgnoreCase("YES")) {
                                Medicine newMed;
                                if (typeChoice == 1) {
                                    newMed = (stock == 0)
                                            ? new TabletMedicine(id, name, reminderTime, expiryDate, specificValue)
                                            : new TabletMedicine(id, name, reminderTime, expiryDate, stock,
                                                    specificValue);
                                } else {
                                    newMed = (stock == 0)
                                            ? new SyrupMedicine(id, name, reminderTime, expiryDate, specificValue)
                                            : new SyrupMedicine(id, name, reminderTime, expiryDate, stock,
                                                    specificValue);
                                }

                                medicineMap.put(newMed.getMedicineId(), newMed);
                                if (!fileManager.saveMedicines(medicineMap.values())) {
                                    medicineMap.remove(newMed.getMedicineId());
                                    System.out.println(
                                            "[Save Error] Could not persist new medicine record. Addition rolled back.");
                                    return;
                                }

                                System.out.println("[Success] Added " + newMed.getMedicineType() + ": "
                                        + newMed.getName() + " (ID: " + newMed.getMedicineId() + ")");
                                printMedicineWarnings(newMed);
                                return;
                            } else if (confirm.equalsIgnoreCase("N") || confirm.equalsIgnoreCase("NO")) {
                                throw new CancelOperationException();
                            } else {
                                System.out.println(
                                        "[Input Error] Enter Y to save, 'back' to edit previous step, or 'cancel' to discard.");
                            }
                            break;
                        default:
                            return;
                    }
                } catch (IllegalArgumentException e) {
                    System.out.println("[Validation Error] " + e.getMessage());
                } catch (BackStepException e) {
                    if (step > 0) {
                        step--;
                        System.out.println("[Back] Returning to previous step...");
                    } else {
                        System.out.println("[Back] Returning to Main Menu.");
                        return;
                    }
                }
            }
        } catch (CancelOperationException e) {
            System.out.println("[Cancelled] Returning to Main Menu.");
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
        System.out.println(
                "------------------------------------------------------------------------------------------------------------");
    }

    private static void searchMedicine() {
        System.out.println("\n--- Search Medicine ---");
        if (medicineMap.isEmpty()) {
            System.out.println("No medicine records available to search.");
            return;
        }
        System.out.println("(Type 'back' or 'cancel' to return to Main Menu)");

        try {
            System.out.print("Enter Medicine ID or Name keyword: ");
            String query = readNavigableLine().trim().toLowerCase();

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
                System.out.println(
                        "------------------------------------------------------------------------------------------------------------");
            }
        } catch (BackStepException | CancelOperationException e) {
            System.out.println("[Back] Returning to Main Menu.");
        }
    }

    private static void updateMedicine() {
        System.out.println("\n--- Update Medicine Record ---");
        if (medicineMap.isEmpty()) {
            System.out.println("No records available to update.");
            return;
        }
        System.out.println("(Type 'back' or '<' to return to previous step, 'cancel' to return to Main Menu)");

        Medicine med = null;
        int option = -1;
        int step = 0;

        try {
            while (true) {
                try {
                    switch (step) {
                        case 0:
                            System.out.print(med != null
                                    ? "Step 1/3 - Enter Medicine ID to update [Current: " + med.getMedicineId()
                                            + ", Enter to keep]: "
                                    : "Step 1/3 - Enter Medicine ID to update: ");
                            String rawId = readNavigableLine().trim();
                            if (rawId.isEmpty() && med != null) {
                                step = 1;
                                break;
                            }
                            String id = rawId.toUpperCase();
                            Medicine found = medicineMap.get(id);
                            if (found == null) {
                                System.out.println("[Not Found] No medicine exists with ID: " + id);
                            } else {
                                med = found;
                                step = 1;
                            }
                            break;
                        case 1:
                            System.out.println("Selected: " + med.getName() + " (" + med.getMedicineType() + " - "
                                    + med.getSpecificInfo() + ")");
                            System.out.println("1. Update Reminder Time");
                            System.out.println("2. Update Expiry Date");
                            System.out.println("3. Set Exact Stock Quantity");
                            System.out.println("4. Add Restock Quantity");
                            System.out.println("5. Subtract Stock Quantity");
                            int chosen = readInt("Step 2/3 - Choose field to update (1-5): ");
                            if (chosen < 1 || chosen > 5) {
                                System.out.println("[Error] Invalid update option. Choose 1 to 5.");
                            } else {
                                option = chosen;
                                step = 2;
                            }
                            break;
                        case 2:
                            String oldTime = med.getReminderTime();
                            LocalDate oldExpiry = med.getExpiryDate();
                            int oldStock = med.getStockQuantity();

                            try {
                                switch (option) {
                                    case 1:
                                        String newTime = readValidTime("Step 3/3 - Enter New Reminder Time (HH:mm): ",
                                                med.getReminderTime());
                                        med.setReminderTime(newTime);
                                        break;
                                    case 2:
                                        LocalDate newExpiry = readValidDate(
                                                "Step 3/3 - Enter New Expiry Date (YYYY-MM-DD): ", med.getExpiryDate());
                                        med.setExpiryDate(newExpiry);
                                        break;
                                    case 3:
                                        int exactStock = readNonNegativeInt(
                                                "Step 3/3 - Enter New Exact Stock Quantity: ", med.getStockQuantity());
                                        med.updateStock(exactStock);
                                        break;
                                    case 4:
                                        int addedStock = readPositiveInt("Step 3/3 - Enter Quantity to Add: ");
                                        med.updateStock(addedStock, true);
                                        break;
                                    case 5:
                                        int deductedStock = readPositiveInt("Step 3/3 - Enter Quantity to Subtract: ");
                                        med.updateStock(deductedStock, false);
                                        break;
                                    default:
                                        step = 1;
                                        continue;
                                }

                                if (!fileManager.saveMedicines(medicineMap.values())) {
                                    med.setReminderTime(oldTime);
                                    med.setExpiryDate(oldExpiry);
                                    med.updateStock(oldStock);
                                    System.out
                                            .println("[Save Error] Could not save updates. Changes were rolled back.");
                                    return;
                                }

                                System.out.println("[Success] Medicine record updated and saved.");
                                printMedicineWarnings(med);
                                return;
                            } catch (IllegalArgumentException e) {
                                System.out.println("[Update Error] " + e.getMessage());
                            }
                            break;
                        default:
                            return;
                    }
                } catch (BackStepException e) {
                    if (step > 0) {
                        step--;
                        System.out.println("[Back] Returning to previous step...");
                    } else {
                        System.out.println("[Back] Returning to Main Menu.");
                        return;
                    }
                }
            }
        } catch (CancelOperationException e) {
            System.out.println("[Cancelled] Returning to Main Menu.");
        }
    }

    private static void deleteMedicine() {
        System.out.println("\n--- Delete Medicine Record ---");
        if (medicineMap.isEmpty()) {
            System.out.println("No records available to delete.");
            return;
        }
        System.out.println("(Type 'back' or '<' to return to previous step, 'cancel' to return to Main Menu)");

        Medicine med = null;
        String id = null;
        int step = 0;

        try {
            while (true) {
                try {
                    switch (step) {
                        case 0:
                            System.out.print("Step 1/2 - Enter Medicine ID to delete: ");
                            String candidateId = readNavigableLine().trim().toUpperCase();
                            Medicine found = medicineMap.get(candidateId);
                            if (found == null) {
                                System.out.println("[Not Found] No medicine found with ID: " + candidateId);
                            } else {
                                id = candidateId;
                                med = found;
                                step = 1;
                            }
                            break;
                        case 1:
                            System.out.print(
                                    "Step 2/2 - Are you sure you want to delete '" + med.getName() + "'? (Y/N): ");
                            String confirm = readNavigableLine().trim();
                            if (confirm.equalsIgnoreCase("Y") || confirm.equalsIgnoreCase("YES")) {
                                medicineMap.remove(id);
                                if (!fileManager.saveMedicines(medicineMap.values())) {
                                    medicineMap.put(id, med);
                                    System.out.println("[Save Error] Could not update storage. Deletion rolled back.");
                                    return;
                                }
                                System.out.println("[Deleted] Medicine '" + med.getName() + "' has been removed.");
                                return;
                            } else if (confirm.equalsIgnoreCase("N") || confirm.equalsIgnoreCase("NO")) {
                                System.out.println("Deletion cancelled.");
                                return;
                            } else {
                                System.out.println(
                                        "[Input Error] Enter Y to delete, N to cancel, or 'back' to choose another ID.");
                            }
                            break;
                        default:
                            return;
                    }
                } catch (BackStepException e) {
                    if (step > 0) {
                        step--;
                        System.out.println("[Back] Returning to previous step...");
                    } else {
                        System.out.println("[Back] Returning to Main Menu.");
                        return;
                    }
                }
            }
        } catch (CancelOperationException e) {
            System.out.println("[Cancelled] Returning to Main Menu.");
        }
    }

    private static void checkReminders() {
        System.out.println("\n--- Check Medicine Reminders ---");
        if (medicineMap.isEmpty()) {
            System.out.println("No medicines saved in the system.");
            return;
        }
        System.out.println("(Type 'back' or 'cancel' to return to Main Menu)");

        try {
            String checkTime = readValidTime("Enter Time to Check in 24-hour format (HH:mm, e.g., 21:00): ", null);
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
        } catch (BackStepException | CancelOperationException e) {
            System.out.println("[Back] Returning to Main Menu.");
        }
    }

    private static void markMedicineAsTaken() {
        System.out.println("\n--- Mark Medicine as Taken ---");
        if (medicineMap.isEmpty()) {
            System.out.println("No medicines available.");
            return;
        }

        displayAllMedicines();
        System.out.println("(Type 'back' or 'cancel' to return to Main Menu)");

        Medicine med;
        try {
            while (true) {
                System.out.print("Enter Medicine ID to mark as taken: ");
                String id = readNavigableLine().trim().toUpperCase();
                med = medicineMap.get(id);
                if (med != null) {
                    break;
                }
                System.out.println("[Not Found] No medicine found with ID: " + id);
            }
        } catch (BackStepException | CancelOperationException e) {
            System.out.println("[Back] Returning to Main Menu.");
            return;
        }

        if (med.isExpired()) {
            System.out.println("[Soft Reminder - Expired] Cannot mark '" + med.getName()
                    + "' as taken because its expiry date passed on " + med.getExpiryDate()
                    + ". Kindly dispose of it safely.");
            return;
        }

        if (med.isOutOfStock()) {
            System.out.println("[Out of Stock] '" + med.getName() + "' (ID: " + med.getMedicineId()
                    + ") -> " + Medicine.OUT_OF_STOCK_MESSAGE);
            return;
        }

        if (med.markAsTaken()) {
            if (!fileManager.saveMedicines(medicineMap.values())) {
                med.undoMarkAsTaken();
                System.out.println("[Save Error] Could not save updated stock. Action rolled back.");
                return;
            }

            boolean logged = fileManager.appendIntakeHistory(med);
            System.out.println(
                    "[Success] Marked '" + med.getName() + "' as taken. Remaining stock: " + med.getStockQuantity());
            if (!logged) {
                System.out.println("[Warning] Stock was updated, but intake history could not be logged.");
            }
            if (med.isOutOfStock()) {
                System.out.println("[OUT OF STOCK ALERT] '" + med.getName()
                        + "' is now out of stock! Please contact your doctor as per your prescription.");
            } else if (med.isLowStock()) {
                System.out.println("[LOW-STOCK WARNING] Stock is now " + med.getStockQuantity()
                        + " (" + Medicine.LOW_STOCK_THRESHOLD + " or fewer). Please restock soon!");
            }
            if (med.isExpiringToday()) {
                System.out.println(
                        "[Expiring Today Alert] '" + med.getName() + "' expires TODAY (" + med.getExpiryDate() + ")!");
            } else if (med.isExpiringInOneDay()) {
                System.out.println("[1-Day Expiry Alert] '" + med.getName() + "' will expire tomorrow ("
                        + med.getExpiryDate() + ")!");
            }
        } else {
            System.out.println("[Out of Stock] '" + med.getName() + "' -> " + Medicine.OUT_OF_STOCK_MESSAGE);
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
                    if (med.isOutOfStock()) {
                        System.out.println("    -> " + Medicine.OUT_OF_STOCK_MESSAGE);
                    }
                    if (med.isExpired()) {
                        System.out.println(
                                "    -> Soft Reminder: Expiry date passed. Kindly do not take this medicine and dispose of it safely.");
                    } else if (med.isExpiringToday()) {
                        System.out.println("    -> Alert: Expires TODAY! Please check or replace it.");
                    } else if (med.isExpiringInOneDay()) {
                        System.out.println(
                                "    -> Alert: Expires in 1 day (tomorrow)! Please replace it or consult your doctor.");
                    }
                    anyAlerts = true;
                }
            }
            if (!anyAlerts) {
                System.out.println("  All medicines have sufficient stock (> " + Medicine.LOW_STOCK_THRESHOLD
                        + ") and valid expiry dates.");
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
        if (med.isOutOfStock()) {
            System.out.println("[Out of Stock] '" + med.getName() + "' -> " + Medicine.OUT_OF_STOCK_MESSAGE);
        } else if (med.isLowStock()) {
            System.out.println("[Low-Stock Warning] Remaining stock is " + med.getStockQuantity()
                    + " (" + Medicine.LOW_STOCK_THRESHOLD + " or fewer).");
        }
        if (med.isExpired()) {
            System.out.println("[Soft Reminder - Expired] '" + med.getName() + "' passed its expiry date on "
                    + med.getExpiryDate() + " (" + Math.abs(med.getDaysUntilExpiry())
                    + " day(s) ago). Kindly dispose of it safely.");
        } else if (med.isExpiringToday()) {
            System.out.println(
                    "[Expiring Today Alert] '" + med.getName() + "' expires TODAY (" + med.getExpiryDate() + ")!");
        } else if (med.isExpiringInOneDay()) {
            System.out.println("[1-Day Expiry Alert] '" + med.getName() + "' will expire tomorrow ("
                    + med.getExpiryDate() + ")! Please replace it or consult your doctor.");
        } else if (med.isExpiringSoon()) {
            System.out.println("[Expiry Warning] This medicine is expiring soon (" + med.getExpiryDate() + ").");
        }
    }

    private static void printTableHeader() {
        System.out.println(
                "------------------------------------------------------------------------------------------------------------");
        System.out.printf("%-8s | %-18s | %-7s | %-10s | %-6s | %-29s | %-12s%n",
                "ID", "Name", "Type", "Dose/Str", "Time", "Expiry Date", "Stock");
        System.out.println(
                "------------------------------------------------------------------------------------------------------------");
    }

    private static String readLine() {
        if (!scanner.hasNextLine()) {
            throw new EndOfInputException();
        }
        return scanner.nextLine();
    }

    private static String readNavigableLine() {
        String line = readLine();
        String trimmed = line.trim();
        if (trimmed.equalsIgnoreCase("back") || trimmed.equals("<")) {
            throw new BackStepException();
        }
        if (trimmed.equalsIgnoreCase("cancel")) {
            throw new CancelOperationException();
        }
        return line;
    }

    private static int readMenuInt(String prompt) {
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

    private static int readCategory(Integer currentValue) {
        while (true) {
            System.out.println("Select Medicine Category: [1] Tablet   [2] Syrup");
            System.out.print(currentValue != null
                    ? "Step 6/7 - Category (1 or 2) [Current: " + (currentValue == 1 ? "Tablet" : "Syrup")
                            + ", Enter to keep]: "
                    : "Step 6/7 - Category (1 or 2): ");
            String input = readNavigableLine().trim();
            if (input.isEmpty() && currentValue != null) {
                return currentValue;
            }
            try {
                int choice = Integer.parseInt(input);
                if (choice == 1 || choice == 2) {
                    return choice;
                }
            } catch (NumberFormatException ignored) {
            }
            System.out.println("[Input Error] Invalid category selection. Choose 1 for Tablet or 2 for Syrup.");
        }
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = readNavigableLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("[Input Error] Please enter a valid integer.");
            }
        }
    }

    private static int readNonNegativeInt(String prompt, Integer currentValue) {
        while (true) {
            System.out.print(currentValue != null
                    ? prompt + "[Current: " + currentValue + ", Enter to keep]: "
                    : prompt);
            String input = readNavigableLine().trim();
            if (input.isEmpty() && currentValue != null) {
                return currentValue;
            }
            try {
                int value = Integer.parseInt(input);
                if (value >= 0) {
                    return value;
                }
                System.out.println("[Input Error] Value cannot be negative.");
            } catch (NumberFormatException e) {
                System.out.println("[Input Error] Please enter a valid integer.");
            }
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

    private static double readPositiveDouble(String prompt, Double currentValue) {
        while (true) {
            System.out.print(currentValue != null
                    ? prompt + "[Current: " + currentValue + ", Enter to keep]: "
                    : prompt);
            String input = readNavigableLine().trim();
            if (input.isEmpty() && currentValue != null) {
                return currentValue;
            }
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

    private static String readValidTime(String prompt, String currentValue) {
        while (true) {
            System.out.print(currentValue != null
                    ? prompt + "[Current: " + currentValue + ", Enter to keep]: "
                    : prompt);
            String input = readNavigableLine().trim();
            if (input.isEmpty() && currentValue != null) {
                return currentValue;
            }
            try {
                LocalTime parsed = LocalTime.parse(input, Medicine.TIME_FORMATTER);
                return parsed.format(Medicine.TIME_FORMATTER);
            } catch (DateTimeParseException e) {
                System.out.println("[Format Error] Enter time in strict 24-hour HH:mm format (e.g., 09:00 or 21:30).");
            }
        }
    }

    private static LocalDate readValidDate(String prompt, LocalDate currentValue) {
        while (true) {
            System.out.print(currentValue != null
                    ? prompt + "[Current: " + currentValue + ", Enter to keep]: "
                    : prompt);
            String input = readNavigableLine().trim();
            if (input.isEmpty() && currentValue != null) {
                return currentValue;
            }
            try {
                return LocalDate.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("[Format Error] Enter date in YYYY-MM-DD format (e.g., 2027-05-20).");
            }
        }
    }
}
