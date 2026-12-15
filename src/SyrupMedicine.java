import java.time.LocalDate;

public class SyrupMedicine extends Medicine {
    private double doseMl;

    public SyrupMedicine(String medicineId, String name, String reminderTime,
            LocalDate expiryDate, int stockQuantity, double doseMl) {
        super(medicineId, name, reminderTime, expiryDate, stockQuantity);
        setDoseMl(doseMl);
    }

    public SyrupMedicine(String medicineId, String name, String reminderTime,
            LocalDate expiryDate, double doseMl) {
        super(medicineId, name, reminderTime, expiryDate);
        setDoseMl(doseMl);
    }

    public void setDoseMl(double doseMl) {
        if (!Double.isFinite(doseMl) || doseMl <= 0) {
            throw new IllegalArgumentException("Syrup dose (ml) must be a finite number greater than 0.");
        }
        this.doseMl = doseMl;
    }

    @Override
    public String getMedicineType() {
        return "Syrup";
    }

    @Override
    public String getSpecificInfo() {
        return doseMl + " ml";
    }

    @Override
    public String getReminderAlert() {
        StringBuilder alert = new StringBuilder(super.getReminderAlert());
        if (isExpired()) {
            alert.append(" -> Action: Discard expired syrup safely.");
        } else {
            alert.append(" -> Instruction: Shake bottle well and measure ").append(doseMl).append(" ml.");
        }
        return alert.toString();
    }

    @Override
    public String toFileString() {
        StringBuilder sb = new StringBuilder();
        sb.append("SYRUP|")
                .append(getMedicineId()).append("|")
                .append(getName()).append("|")
                .append(getReminderTime()).append("|")
                .append(getExpiryDate()).append("|")
                .append(getStockQuantity()).append("|")
                .append(doseMl);
        return sb.toString();
    }
}
