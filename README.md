# Medicine Reminder System

This project is a menu-driven Java console application. It manages medicine records, checks 24-hour reminder schedules, tracks stock quantities, monitors expiry dates, and logs intake history to persistent text files.

---

## 1. Project Structure

```text
MedicineReminderSystem/
|-- src/
|   |-- Main.java
|   |-- Medicine.java
|   |-- TabletMedicine.java
|   |-- SyrupMedicine.java
|   |-- ReminderActions.java
|   `-- FileManager.java
|-- data/
|   |-- medicines.txt
|   `-- intake_history.txt
`-- README.md
```

When the application starts, the `data/` directory is automatically created if it does not exist. Medicine records are stored in `medicines.txt`, and medication intake logs are saved in `intake_history.txt`.

---

## 2. Compile and Run

```bash
javac src/*.java
java -cp src Main
```

If the JDK `bin` folder is not in your `PATH` in MSYS2/UCRT64 Git Bash:

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot"
export PATH="$JAVA_HOME/bin:$PATH"

javac src/*.java
java -cp src Main
```

---

## 3. src/ReminderActions.java

```java
public interface ReminderActions
```

`ReminderActions` is an interface containing abstract method signatures. The `Medicine` class implements this interface.

### Methods

| Method | Purpose |
|---|---|
| `matchesReminderTime(String time)` | Returns `true` if the given time matches the medicine's scheduled reminder time. |
| `getReminderAlert()` | Builds the alert text containing reminder, stock, and expiry information. |
| `isLowStock()` | Returns `true` if stock is less than or equal to `LOW_STOCK_THRESHOLD`. |
| `getExpiryStatus()` | Returns the expiry date along with its expired/expiring status label. |

---

## 4. src/Medicine.java

```java
public abstract class Medicine implements ReminderActions
```

`Medicine` is an abstract parent class that holds shared fields and behavior for `TabletMedicine` and `SyrupMedicine`. Because it is abstract, `new Medicine(...)` cannot be instantiated directly.

### Imports

| Import | Purpose |
|---|---|
| `LocalDate` | Stores expiry dates in `YYYY-MM-DD` format. |
| `LocalTime` | Parses and normalizes reminder times in `HH:mm` format. |
| `DateTimeFormatter` | Defines and formats 24-hour time values. |
| `DateTimeParseException` | Catches invalid date/time parsing errors. |
| `ChronoUnit` | Calculates the number of days between today and the expiry date. |

### `public static final` Constants

| Variable | Value | Description |
|---|---:|---|
| `LOW_STOCK_THRESHOLD` | `5` | Stock at or below 5 is flagged as low stock. |
| `EXPIRING_SOON_DAYS` | `7` | Expiry within 0 to 7 days is flagged as expiring soon. |
| `ONE_DAY_EXPIRY_ALERT_DAYS` | `1` | Triggers a dedicated alert exactly 1 day before expiry. |
| `OUT_OF_STOCK_MESSAGE` | `"Out of stock! Please contact your doctor as per your prescription."` | Doctor/prescription message shown when stock reaches `0`. |
| `TIME_FORMATTER` | `"HH:mm"` | 24-hour format pattern for reminder times. |

`static` means a shared class-level constant, and `final` means the value cannot be reassigned.

### `private` Instance Variables

| Variable | Type | Description |
|---|---|---|
| `medicineId` | `String` | Unique identifier for the medicine (e.g., `MED104`). |
| `name` | `String` | Name of the medicine. |
| `reminderTime` | `String` | 24-hour reminder time (e.g., `22:00`). |
| `expiryDate` | `LocalDate` | Expiration date of the medicine. |
| `stockQuantity` | `int` | Remaining stock count. |

---

### Constructor 1

```java
public Medicine(String medicineId, String name, String reminderTime,
                LocalDate expiryDate, int stockQuantity)
```

Creates an object with all primary fields and enforces validation through each setter.

### Constructor 2

```java
public Medicine(String medicineId, String name, String reminderTime,
                LocalDate expiryDate)
```

Defaults `stockQuantity` to `0` by chaining to the first constructor using `this(...)`.

---

### Getter and Setter Methods

| Method | Purpose |
|---|---|
| `getMedicineId()` | Returns `medicineId`. |
| `setMedicineId(String medicineId)` | Validates ID (rejects `null`/empty, whitespace, newlines, and `|`) and converts it to uppercase. |
| `getName()` | Returns the medicine name. |
| `setName(String name)` | Validates name (rejects `null`/empty, newlines, and `|`). |
| `getReminderTime()` | Returns the reminder time. |
| `setReminderTime(String reminderTime)` | Validates `HH:mm` format and stores the normalized time. |
| `getExpiryDate()` | Returns the expiry date. |
| `setExpiryDate(LocalDate expiryDate)` | Validates that expiry date is not `null`. |
| `getStockQuantity()` | Returns the current stock quantity. |
| `setStockQuantity(int stockQuantity)` | Validates that stock is not negative. |

---

### Stock and Expiration Methods

| Method | Purpose |
|---|---|
| `updateStock(int newStock)` | Sets stock to an exact quantity. |
| `updateStock(int delta, boolean isAddition)` | Overloaded method: adds stock when `true`, subtracts when `false`; validates non-negative delta, underflow, and integer overflow. |
| `markAsTaken()` | Returns `false` if expired or out of stock; otherwise decrements stock by 1 and returns `true`. |
| `undoMarkAsTaken()` | Restores stock by 1 if persisting an intake action fails. |
| `getDaysUntilExpiry()` | Returns the number of days from today until `expiryDate`. |
| `isExpired()` | Returns `true` if `expiryDate` is before today. |
| `isExpiringToday()` | Returns `true` if `expiryDate` is today (`days == 0`). |
| `isExpiringInOneDay()` | Returns `true` if `expiryDate` is tomorrow (`days == 1`). |
| `isExpiringSoon()` | Returns `true` if not expired and expiring within 7 days. |
| `isOutOfStock()` | Returns `true` if stock is `0`. |

### Interface Implementation Methods

| Method | Purpose |
|---|---|
| `matchesReminderTime(String time)` | Compares `reminderTime` against the given time (`null`-safe). |
| `isLowStock()` | Returns `true` if stock is less than or equal to `LOW_STOCK_THRESHOLD`. |
| `getExpiryStatus()` | Appends `[EXPIRED]`, `[EXPIRES TODAY]`, `[EXPIRES IN 1 DAY]`, or `[EXPIRING SOON]`; otherwise returns the date string. |
| `getReminderAlert()` | Uses `StringBuilder` to build the reminder summary with ID, type, dose, stock, expiry tags (`[EXPIRED - DO NOT TAKE]`, `[ALERT: EXPIRES TODAY!]`, `[ALERT: EXPIRES IN 1 DAY!]`, `[EXPIRING SOON]`), and stock alerts (`OUT_OF_STOCK_MESSAGE` or `[LOW STOCK WARNING]`). |

### Display and Abstract Methods

| Method | Purpose |
|---|---|
| `toTableRow()` | Formats a column-aligned table row (`Expiry Date` column width `%-29s` to fit `[EXPIRES IN 1 DAY]`). |
| `getMedicineType()` | Abstract: subclasses return `"Tablet"` or `"Syrup"`. |
| `getSpecificInfo()` | Abstract: subclasses return strength or dose with units. |
| `toFileString()` | Abstract: subclasses return a pipe-delimited storage string. |

`@Override` indicates that a method from the parent class or interface is overridden here.

---

## 5. src/TabletMedicine.java

```java
public class TabletMedicine extends Medicine
```

Tablet-specific implementation of the abstract `Medicine` class.

### Private Variable

| Variable | Type | Purpose |
|---|---|---|
| `strengthMg` | `double` | Tablet strength in milligrams. |

### Constructors

1. Accepts 6 arguments (including `stockQuantity` and `strengthMg`) and calls the full `Medicine` constructor.
2. Accepts 5 arguments without `stockQuantity`, chaining to the overloaded `Medicine` constructor with stock defaulting to `0`.

Providing both constructors demonstrates constructor overloading.

### Methods

| Method | Purpose |
|---|---|
| `setStrengthMg(double strengthMg)` | Validates that strength is finite and greater than `0`. |
| `getMedicineType()` | Returns `"Tablet"`. |
| `getSpecificInfo()` | Formats strength, e.g., `"250.0 mg"`. |
| `getReminderAlert()` | Appends tablet intake instructions (or safe disposal guidance if expired) to the parent alert. |
| `toFileString()` | Returns `TABLET|ID|Name|Time|Expiry|Stock|Strength`. |

---

## 6. src/SyrupMedicine.java

```java
public class SyrupMedicine extends Medicine
```

Syrup-specific implementation of the `Medicine` class.

### Private Variable

| Variable | Type | Purpose |
|---|---|---|
| `doseMl` | `double` | Syrup dose per intake in milliliters. |

### Constructors

1. Accepts 6 arguments (including `stockQuantity` and `doseMl`) and calls the full `Medicine` constructor.
2. Accepts 5 arguments without `stockQuantity`, chaining to the parent constructor with stock defaulting to `0`.

### Methods

| Method | Purpose |
|---|---|
| `setDoseMl(double doseMl)` | Validates that dose is finite and greater than `0`. |
| `getMedicineType()` | Returns `"Syrup"`. |
| `getSpecificInfo()` | Formats dose, e.g., `"10.0 ml"`. |
| `getReminderAlert()` | Appends syrup intake instructions (or safe disposal guidance if expired) to the parent alert. |
| `toFileString()` | Returns `SYRUP|ID|Name|Time|Expiry|Stock|Dose`. |

---

## 7. src/FileManager.java

Handles file/directory I/O, UTF-8 persistence, and loading/saving medicine records and intake history.

### Imports

| Import | Purpose |
|---|---|
| `BufferedReader` / `BufferedWriter` | Efficient buffered text reading and writing. |
| `File` | Checks and creates files and directories. |
| `FileInputStream` / `FileOutputStream` | Reads bytes from and writes bytes to disk. |
| `InputStreamReader` / `OutputStreamWriter` | Bridges byte streams to character streams. |
| `StandardCharsets.UTF_8` | Enforces consistent UTF-8 encoding. |
| `LocalDate` / `LocalDateTime` | Parses expiry dates and formats history timestamps. |
| `ArrayList` / `Collection` / `List` / `Map` / `LinkedHashMap` | Stores and transfers medicine and history collections. |

### Constants

| Variable | Value | Purpose |
|---|---|---|
| `DATA_DIR` | `"data"` | Storage directory name. |
| `MEDICINES_FILE` | `"data/medicines.txt"` | Medicine records file path. |
| `HISTORY_FILE` | `"data/intake_history.txt"` | Intake history file path. |
| `LOG_FORMATTER` | `"yyyy-MM-dd HH:mm:ss"` | Timestamp format for intake logs. |

All constants are declared `private static final`.

### `initializeStorage()`

1. Checks whether the `data` directory exists (and verifies it is a directory).
2. Creates the directory with `mkdirs()` if absent.
3. Creates `medicines.txt` if absent.
4. Creates `intake_history.txt` if absent.
5. Prints a `[Storage Error]` message if initialization fails.

### `sanitizeDelimiter(String text)`

- Returns an empty string if `text` is `null`.
- Trims leading and trailing whitespace.
- Replaces pipe `|` characters with `/`.
- Replaces `\r` and `\n` characters with spaces.
- Prevents pipe-delimited storage records from being corrupted.

### `saveMedicines(Collection<Medicine> medicines)`

- Streams each medicine's `toFileString()` output to `medicines.txt`, overwriting the file.
- Returns `true` on success or `false` on `IOException`.
- Closes the writer inside a `finally` block (setting `saved = false` if closing fails).

### `loadMedicines()`

- Initializes a `LinkedHashMap<String, Medicine>` to preserve insertion order with $O(1)$ ID lookup.
- Reads the medicines file line by line.
- Splits each line with `split("\\|", -1)` into 7 fields.
- Instantiates `TabletMedicine` for `TABLET` or `SyrupMedicine` for `SYRUP`.
- Rejects duplicate medicine IDs.
- Logs a warning for malformed/corrupted lines and continues loading valid records.
- Returns the populated map.

Medicine file format:

```text
CATEGORY|ID|NAME|TIME|EXPIRY|STOCK|STRENGTH_OR_DOSE
```

Example:

```text
TABLET|MED104|Napa|22:00|2026-12-10|5|250.0
SYRUP|MED201|Cough Syrup|09:30|2027-01-15|8|10.0
```

### `appendIntakeHistory(Medicine med)`

- Formats the current timestamp using `LOG_FORMATTER`.
- Builds an entry containing medicine details and remaining stock.
- Opens `intake_history.txt` in append mode (`new FileOutputStream(HISTORY_FILE, true)`).
- Returns `true` on success or `false` on `IOException`.
- Uses `try-with-resources` to close the writer automatically.

### `loadIntakeHistory()`

- Reads `intake_history.txt` line by line.
- Skips blank lines.
- Returns all history lines as an `ArrayList<String>`.

---

## 8. src/Main.java

`Main` is the application entry point containing the interactive console menu and controller logic.

### Static Variables

| Variable | Type | Purpose |
|---|---|---|
| `scanner` | `Scanner` | Reads user input from standard input. |
| `fileManager` | `FileManager` | Performs file storage operations. |
| `medicineMap` | `Map<String, Medicine>` | Maps uppercase medicine IDs to `Medicine` objects. |

`LinkedHashMap` preserves insertion order while supporting $O(1)$ lookups by ID.

### Nested (User-Defined) Exception Classes

```java
private static final class EndOfInputException extends RuntimeException
private static final class BackStepException extends RuntimeException
private static final class CancelOperationException extends RuntimeException
```

- `EndOfInputException`: Gracefully saves all data and exits if the input stream reaches EOF.
- `BackStepException`: Triggered when the user types `back` or `<`, returning to the previous step (or to the Main Menu from step 1).
- `CancelOperationException`: Triggered when the user types `cancel`, aborting the current operation and returning to the Main Menu.

---

### `main(String[] args)`

Execution begins here:

1. Displays the application header.
2. Initializes storage.
3. Loads saved medicine records.
4. Runs the menu loop, calling `displayAutomaticReminders()` before `printMenu()` on every cycle.
5. Reads the menu choice with `readMenuInt(...)`; option `0` saves and exits.
6. Catches `EndOfInputException` to save records safely on EOF.
7. Closes `scanner` in the `finally` block.

A `switch` statement dispatches options `1`–`9` and `0`.

---

### Menu and Display Methods

| Method | Purpose |
|---|---|
| `printHeader()` | Displays the clean application title and disclaimer (without `===` borders). |
| `displayAutomaticReminders()` | Automatically displays `[Soft Reminder - Expired]` (with days past expiry), `[Expiring Today Alert]`, `[1-Day Expiry Alert]`, and `[Out of Stock]` doctor/prescription messages on startup and after every menu cycle. |
| `printMenu()` | Displays menu options `0`–`9`. |
| `displayAllMedicines()` | Displays all saved medicines in a formatted table. |
| `printTableHeader()` | Prints the table header and divider (`Expiry Date` width `%-29s`, 108-hyphen border). |
| `printMedicineWarnings(Medicine med)` | Prints out-of-stock doctor/prescription alerts, low-stock warnings, expired soft reminders, expiring-today alerts, and 1-day expiry alerts after add/update actions. |

---

### CRUD Methods

| Method | Purpose |
|---|---|
| `addMedicine()` | 7-step + Review & Confirm flow to create and persist a medicine. Supports `back`/`<` at any step (keeping prior values on blank Enter), `cancel` to discard, and resets dose/strength when switching categories. |
| `searchMedicine()` | Case-insensitive partial search by ID or name keyword (supports `back`/`cancel`). |
| `updateMedicine()` | 3-step flow (Step 1: ID, Step 2: Field `1`–`5`, Step 3: Value) to update time, expiry, or stock; supports `back`/`cancel` at every step and rolls back on save failure. |
| `deleteMedicine()` | 2-step flow (Step 1: ID, Step 2: `Y`/`N` confirmation); supports `back`/`cancel` and rolls back on save failure. |

`addMedicine()` removes the new entry from `medicineMap` if saving fails. `updateMedicine()` captures the previous time, expiry, and stock and restores them on save failure. `deleteMedicine()` restores the deleted entry if saving fails.

---

### Reminder and Intake Methods

| Method | Purpose |
|---|---|
| `checkReminders()` | Displays matching medicines and alerts for a given `HH:mm` time (supports `back`/`cancel`). |
| `markMedicineAsTaken()` | Supports `back`/`cancel` on ID lookup; blocks expired medicines with a soft reminder, shows `OUT_OF_STOCK_MESSAGE` if stock is `0`, decrements stock, saves, logs intake history, and shows the doctor/prescription alert if stock reaches `0` (plus 1-day/today expiry alerts). |
| `viewIntakeHistoryAndAlerts()` | Lists low-stock, expired, and expiring-soon medicines with sub-lines for out-of-stock doctor/prescription messages, expired soft reminders, expiring-today alerts, and 1-day expiry alerts, followed by intake history. |

---

### Course Topics Demonstration

`runCourseTopicsDemo()` demonstrates `StringBuilder` operations and exception handling.

`StringBuilder` operations demonstrated:

- `append("-OK")`: Appends text to the end.
- `insert(4, "BUBT-")`: Inserts text at a specific index.
- `replace(9, 13, "CSE342")`: Replaces text in a range.
- `charAt(0)`: Reads the character at index `0`.
- `substring(0, 8)`: Extracts the first 8 characters.
- `deleteCharAt(...)`: Deletes a single character.
- `delete(0, 4)`: Deletes a range of characters.
- `reverse()`: Reverses the character sequence.
- `setCharAt(...)` is also used in `FileManager.sanitizeDelimiter()` to replace delimiter characters.

Exception handling demo:

- Explicitly throws `IllegalArgumentException` inside a `try` block for negative stock.
- Captures and prints the message in `catch (IllegalArgumentException e)`.
- Executes cleanup messaging in the `finally` block.

---

### Input Validation Helper Methods

| Method | Purpose |
|---|---|
| `readLine()` | Reads the next line from `scanner`; throws `EndOfInputException` on EOF. |
| `readNavigableLine()` | Calls `readLine()`; throws `BackStepException` on `back`/`<` and `CancelOperationException` on `cancel`. |
| `readMenuInt(String prompt)` | Reads the Main Menu integer choice without triggering navigation exceptions on `back`/`cancel`. |
| `readCategory(Integer currentValue)` | Loops until `1` (Tablet) or `2` (Syrup); keeps `currentValue` on blank Enter. |
| `readInt(String prompt)` | Parses an integer via `readNavigableLine()`, re-prompting on invalid input. |
| `readNonNegativeInt(String prompt, Integer currentValue)` | Reads an integer `>= 0`; keeps `currentValue` on blank Enter. |
| `readPositiveInt(String prompt)` | Reads a strictly positive integer (`> 0`). |
| `readPositiveDouble(String prompt, Double currentValue)` | Reads a finite positive decimal (`> 0`); keeps `currentValue` on blank Enter. |
| `readValidTime(String prompt, String currentValue)` | Parses and normalizes strict `HH:mm` time; keeps `currentValue` on blank Enter. |
| `readValidDate(String prompt, LocalDate currentValue)` | Parses a `YYYY-MM-DD` `LocalDate`; keeps `currentValue` on blank Enter. |

Validation loops prevent invalid user input from crashing the application and allow immediate retries.

---

## 9. data/medicines.txt

Each line represents one medicine record.

| Position | Field |
|---:|---|
| 1 | Category: `TABLET` or `SYRUP` |
| 2 | Medicine ID |
| 3 | Medicine name |
| 4 | Reminder time |
| 5 | Expiry date |
| 6 | Stock quantity |
| 7 | Strength (`mg`) or dose (`ml`) |

Example:

```text
TABLET|MED104|Napa|22:00|2026-12-10|5|250.0
```

---

## 10. data/intake_history.txt

Each confirmed intake appends a log entry to this file.

Log format:

```text
[yyyy-MM-dd HH:mm:ss] Taken: MedicineName (ID: MED104, Tablet - 250.0 mg) | Remaining Stock: 4
```

---

## 11. Java Concepts Used in This Project

| Concept | Where Used |
|---|---|
| Abstract class | `Medicine` |
| Inheritance | `TabletMedicine extends Medicine`, `SyrupMedicine extends Medicine` |
| Interface | `ReminderActions` |
| Polymorphism / overriding | `getReminderAlert()`, `toFileString()` |
| Constructor overloading | `Medicine`, `TabletMedicine`, and `SyrupMedicine` constructors |
| Method overloading | `updateStock(int)` and `updateStock(int, boolean)` |
| Encapsulation | `private` fields with `public` getters and validated setters |
| Validation | Setters and input helper methods |
| Collections | `Map`, `LinkedHashMap`, `List`, `ArrayList` |
| File handling | `FileManager` with UTF-8 buffered readers/writers |
| Exception handling | `try`/`catch`/`finally`, `try-with-resources`, and user-defined unchecked inner exceptions (`EndOfInputException`, `BackStepException`, `CancelOperationException`) |
| Date/time | `LocalDate`, `LocalTime`, `LocalDateTime` |
| `StringBuilder` | Alerts, table rows, file strings, and course demo |
| Menu-driven logic | `main()` loop and `switch` dispatch |

---

## 12. Recent Enhancements

1. **1-Day Before Expiry Reminder Alert**: When a medicine expires tomorrow (`ONE_DAY_EXPIRY_ALERT_DAYS = 1`), alerts are automatically surfaced in `displayAutomaticReminders()`, `getReminderAlert()`, `getExpiryStatus()` (`[EXPIRES IN 1 DAY]`), `viewIntakeHistoryAndAlerts()`, and `markMedicineAsTaken()`. Medicines expiring today display `[EXPIRES TODAY]` / `[Expiring Today Alert]`.
2. **Out-of-Stock Doctor / Prescription Message**: When stock is `0` (`isOutOfStock()`), the system automatically displays `"Out of stock! Please contact your doctor as per your prescription."` in the automatic banner, reminder checks, intake alerts view, and `markMedicineAsTaken()` (including immediately when taking the last unit).
3. **Step-by-Step Back & Cancel Navigation**: Multi-step workflows (`addMedicine()`, `updateMedicine()`, `deleteMedicine()`, `searchMedicine()`, `checkReminders()`, and `markMedicineAsTaken()`) support typing `back` or `<` to return to the previous step (retaining previously entered values on blank Enter) and `cancel` to return to the Main Menu.
4. **Automatic Soft Reminder for Expired Medicines**: Expired medicines (`isExpired()`) trigger a `[Soft Reminder - Expired]` automatically on startup and every menu cycle via `displayAutomaticReminders()` showing how many days ago the expiry passed, advising safe disposal, and blocking intake in `markMedicineAsTaken()`.
5. **UI & Code Cleanup**: Removed all unnecessary comments across `.java` files and removed `===` decorative borders from console output.
