import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

public abstract class Medicine implements ReminderActions {
    public static final int LOW_STOCK_THRESHOLD = 5;
    public static final int EXPIRING_SOON_DAYS = 7;
    public static final int ONE_DAY_EXPIRY_ALERT_DAYS = 1;
    public static final String OUT_OF_STOCK_MESSAGE = "Out of stock! Please contact your doctor as per your prescription.";
    public static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private String medicineId;
    private String name;
    private String reminderTime;
    private LocalDate expiryDate;
    private int stockQuantity;

    public Medicine(String medicineId, String name, String reminderTime, LocalDate expiryDate, int stockQuantity) {
        setMedicineId(medicineId);
        setName(name);
        setReminderTime(reminderTime);
        setExpiryDate(expiryDate);
        setStockQuantity(stockQuantity);
    }

    public Medicine(String medicineId, String name, String reminderTime, LocalDate expiryDate) {
        this(medicineId, name, reminderTime, expiryDate, 0);
    }

    public String getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(String medicineId) {
        if (medicineId == null) {
            throw new IllegalArgumentException("Medicine ID cannot be empty.");
        }
        String trimmed = medicineId.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Medicine ID cannot be empty.");
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (Character.isWhitespace(c) || c == '|') {
                throw new IllegalArgumentException("Medicine ID cannot contain spaces, line breaks, or '|'.");
            }
        }
        this.medicineId = trimmed.toUpperCase();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null) {
            throw new IllegalArgumentException("Medicine name cannot be empty.");
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Medicine name cannot be empty.");
        }
        if (trimmed.indexOf('|') >= 0 || trimmed.indexOf('\r') >= 0 || trimmed.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("Medicine name cannot contain line breaks or '|'.");
        }
        this.name = trimmed;
    }

    public String getReminderTime() {
        return reminderTime;
    }

    public void setReminderTime(String reminderTime) {
        if (reminderTime == null || reminderTime.trim().isEmpty()) {
            throw new IllegalArgumentException("Reminder time cannot be empty.");
        }
        try {
            LocalTime parsedTime = LocalTime.parse(reminderTime.trim(), TIME_FORMATTER);
            this.reminderTime = parsedTime.format(TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid time format. Use 24-hour HH:mm (e.g., 08:30 or 21:00).");
        }
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        if (expiryDate == null) {
            throw new IllegalArgumentException("Expiry date cannot be null.");
        }
        this.expiryDate = expiryDate;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        if (stockQuantity < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative.");
        }
        this.stockQuantity = stockQuantity;
    }

    public void updateStock(int newStock) {
        setStockQuantity(newStock);
    }

    public void updateStock(int delta, boolean isAddition) {
        if (delta < 0) {
            throw new IllegalArgumentException("Quantity change cannot be negative.");
        }
        if (isAddition) {
            if (delta > Integer.MAX_VALUE - this.stockQuantity) {
                throw new IllegalArgumentException("Stock quantity exceeds maximum allowed limit.");
            }
            this.stockQuantity += delta;
        } else {
            if (delta > this.stockQuantity) {
                throw new IllegalArgumentException("Resulting stock cannot be negative.");
            }
            this.stockQuantity -= delta;
        }
    }

    public boolean markAsTaken() {
        if (isExpired() || this.stockQuantity <= 0) {
            return false;
        }
        this.stockQuantity--;
        return true;
    }

    public void undoMarkAsTaken() {
        updateStock(1, true);
    }

    public long getDaysUntilExpiry() {
        return ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
    }

    public boolean isExpired() {
        return getDaysUntilExpiry() < 0;
    }

    public boolean isExpiringToday() {
        return getDaysUntilExpiry() == 0;
    }

    public boolean isExpiringInOneDay() {
        return getDaysUntilExpiry() == ONE_DAY_EXPIRY_ALERT_DAYS;
    }

    public boolean isExpiringSoon() {
        long days = getDaysUntilExpiry();
        return days >= 0 && days <= EXPIRING_SOON_DAYS;
    }

    public boolean isOutOfStock() {
        return this.stockQuantity == 0;
    }

    @Override
    public boolean matchesReminderTime(String time) {
        if (time == null) {
            return false;
        }
        return this.reminderTime.equals(time.trim());
    }

    @Override
    public boolean isLowStock() {
        return this.stockQuantity <= LOW_STOCK_THRESHOLD;
    }

    @Override
    public String getExpiryStatus() {
        long daysUntilExpiry = getDaysUntilExpiry();
        if (daysUntilExpiry < 0) {
            return expiryDate + " [EXPIRED]";
        } else if (daysUntilExpiry == 0) {
            return expiryDate + " [EXPIRES TODAY]";
        } else if (daysUntilExpiry == ONE_DAY_EXPIRY_ALERT_DAYS) {
            return expiryDate + " [EXPIRES IN 1 DAY]";
        } else if (daysUntilExpiry <= EXPIRING_SOON_DAYS) {
            return expiryDate + " [EXPIRING SOON]";
        }
        return expiryDate.toString();
    }

    @Override
    public String getReminderAlert() {
        StringBuilder sb = new StringBuilder();
        sb.append("[REMINDER @ ").append(reminderTime).append("] ")
          .append(name).append(" (ID: ").append(medicineId)
          .append(", Type: ").append(getMedicineType())
          .append(", Dose: ").append(getSpecificInfo())
          .append(") | Remaining Stock: ").append(stockQuantity);
        if (isExpired()) {
            sb.append(" [EXPIRED - DO NOT TAKE]");
        } else if (isExpiringToday()) {
            sb.append(" [ALERT: EXPIRES TODAY!]");
        } else if (isExpiringInOneDay()) {
            sb.append(" [ALERT: EXPIRES IN 1 DAY!]");
        } else if (isExpiringSoon()) {
            sb.append(" [EXPIRING SOON]");
        }
        if (isOutOfStock()) {
            sb.append(" [").append(OUT_OF_STOCK_MESSAGE).append("]");
        } else if (isLowStock()) {
            sb.append(" [LOW STOCK WARNING]");
        }
        return sb.toString();
    }

    public String toTableRow() {
        StringBuilder row = new StringBuilder();
        String stockDisplay = stockQuantity + (isLowStock() ? " (LOW!)" : "");
        row.append(String.format("%-8s | %-18s | %-7s | %-10s | %-6s | %-29s | %-12s",
                medicineId,
                name.length() > 18 ? name.substring(0, 15) + "..." : name,
                getMedicineType(),
                getSpecificInfo(),
                reminderTime,
                getExpiryStatus(),
                stockDisplay));
        return row.toString();
    }

    public abstract String getMedicineType();
    public abstract String getSpecificInfo();
    public abstract String toFileString();
}
