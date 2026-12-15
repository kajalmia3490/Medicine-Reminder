import java.time.LocalDate;

public class TabletMedicine extends Medicine {
    private double strengthMg;

    public TabletMedicine(String medicineId, String name, String reminderTime,
            LocalDate expiryDate, int stockQuantity, double strengthMg) {
        super(medicineId, name, reminderTime, expiryDate, stockQuantity);
        setStrengthMg(strengthMg);
    }

    public TabletMedicine(String medicineId, String name, String reminderTime,
            LocalDate expiryDate, double strengthMg) {
        super(medicineId, name, reminderTime, expiryDate);
        setStrengthMg(strengthMg);
    }

    public void setStrengthMg(double strengthMg) {
        if (!Double.isFinite(strengthMg) || strengthMg <= 0) {
            throw new IllegalArgumentException("Tablet strength (mg) must be a finite number greater than 0.");
        }
        this.strengthMg = strengthMg;
    }

    @Override
    public String getMedicineType() {
        return "Tablet";
    }

    @Override
    public String getSpecificInfo() {
        return strengthMg + " mg";
    }

    @Override
    public String getReminderAlert() {
        StringBuilder alert = new StringBuilder(super.getReminderAlert());
        if (isExpired()) {
            alert.append(" -> Action: Discard expired tablet safely.");
        } else {
            alert.append(" -> Instruction: Swallow tablet with water.");
        }
        return alert.toString();
    }

    @Override
    public String toFileString() {
        StringBuilder sb = new StringBuilder();
        sb.append("TABLET|")
                .append(getMedicineId()).append("|")
                .append(getName()).append("|")
                .append(getReminderTime()).append("|")
                .append(getExpiryDate()).append("|")
                .append(getStockQuantity()).append("|")
                .append(strengthMg);
        return sb.toString();
    }
}
