public interface ReminderActions {
    boolean matchesReminderTime(String time);

    String getReminderAlert();

    boolean isLowStock();

    String getExpiryStatus();
}
