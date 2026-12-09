# Medicine Reminder System - সম্পূর্ণ বাংলায় ব্যাখ্যা

এই প্রকল্পটি একটি menu-driven Java console application। এটি ওষুধের রেকর্ড সংরক্ষণ, রিমাইন্ডার দেখানো, স্টক নিয়ন্ত্রণ, expiry check এবং intake history সংরক্ষণ করে।

---

## 1. Project structure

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

Application চালু হলে `data/` directory না থাকলে নিজে তৈরি হয়। ওষুধগুলো `medicines.txt` ফাইলেও এবং medication নেওয়ার ইতিহাস `intake_history.txt` ফাইলেও সংরক্ষিত হয়।

---

## 2. Compile এবং run

```bash
javac src/*.java
java -cp src Main
```

MSYS2/UCRT64 Git Bash-এ JDK-র `bin` ফোল্ডারটি PATH-এ না থাকলে:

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

`ReminderActions` একটি interface। Interface-এর মধ্যে abstract method-এর signature থাকে। `Medicine` class এই interface implement করে।

### Method-gুলো

| Method | কাজ |
|---|---|
| `matchesReminderTime(String time)` | দেওয়া সময়টির সঙ্গে ওষুধের scheduled reminder time মিললে `true` দেয়। |
| `getReminderAlert()` | ওষুধের reminder, stock এবং expiry সম্পর্কিত alert text তৈরি করে। |
| `isLowStock()` | Stock LOW_STOCK_THRESHOLD-এর মধ্যে/এর কম হলে `true` দেয়। |
| `getExpiryStatus()` | Expiry date এবং medicine expired/expiring soon status-এর text দেয়। |

---

## 4. src/Medicine.java

```java
public abstract class Medicine implements ReminderActions
```

`Medicine` abstract parent class। এটি Tablet ও Syrup-এর common fields এবং behavior রাখে। Abstract class হওয়ার কারণে সরাসরি `new Medicine(...)` করা যায় না।

### import-gুলো

| Import | কাজ |
|---|---|
| `LocalDate` | YYYY-MM-DD format-এর expiry date রাখে। |
| `LocalTime` | HH:mm format-এর reminder time রাখে। |
| `DateTimeFormatter` | 24-hour time format নির্ধারণ ও formatting করে। |
| `DateTimeParseException` | Date/time parsing error ধরতে ব্যবহৃত। |
| `ChronoUnit` | আজকের তারিখ ও expiry date-এর মধ্যকার দিন গণনা করে। |

### public static final constants

| Variable | মান | ব্যাখ্যা |
|---|---:|---|
| `LOW_STOCK_THRESHOLD` | `5` | Stock 5 বা তার কম হলে low stock। |
| `EXPIRING_SOON_DAYS` | `7` | 0 থেকে 7 দিনের মধ্যে expiry হলে expiring soon। |
| `TIME_FORMATTER` | `"HH:mm"` | Reminder time এর 24-hour format। |

`static` মানে class-নির্ভর common constant। `final` মানে পরিবর্তন করা যাবে না।

### private instance variables

| Variable | Type | ব্যাখ্যা |
|---|---|---|
| `medicineId` | `String` | Medicine-এর unique ID। যেমন MED104। |
| `name` | `String` | Medicine-এর নাম। |
| `reminderTime` | `String` | 24-hour time। যেমন 22:00। |
| `expiryDate` | `LocalDate` | Medicine-এর expiry date। |
| `stockQuantity` | `int` | বাকি stock-এর সংখ্যা। |

---

### Constructor-১

```java
public Medicine(String medicineId, String name, String reminderTime,
                LocalDate expiryDate, int stockQuantity)
```

সব main properties দিয়ে object তৈরি করে। প্রতিটি setter call করে validation কার্যকর করে।

### Constructor-২

```java
public Medicine(String medicineId, String name, String reminderTime,
                LocalDate expiryDate)
```

Stock-সংখ্যা না দিলে 0 ধরে object তৈরি করে। `this(...)` দিয়ে প্রথম constructor call করে।

---

### Getter ও Setter methods

| Method | কাজ |
|---|---|
| `getMedicineId()` | medicineId ফেরত দেয়। |
| `setMedicineId(String medicineId)` | ID validate করে; null/empty, space, newline ও `|` নিষিদ্ধ; ID uppercase করে। |
| `getName()` | Medicine name ফেরত দেয়। |
| `setName(String name)` | Name validate করে; null/empty, newline ও `|` নিষিদ্ধ। |
| `getReminderTime()` | Reminder time ফেরত দেয়। |
| `setReminderTime(String reminderTime)` | `HH:mm` format validate করে এবং normalized time সংরক্ষণ করে। |
| `getExpiryDate()` | Expiry date ফেরত দেয়। |
| `setExpiryDate(LocalDate expiryDate)` | Expiry date null নয় কি না validate করে। |
| `getStockQuantity()` | বর্তমান stock ফেরত দেয়। |
| `setStockQuantity(int stockQuantity)` | Stock negative নয় কি না validate করে। |

---

### Stock এবং expiration methods

| Method | কাজ |
|---|---|
| `updateStock(int newStock)` | Stock exact value-তে set করে। |
| `updateStock(int delta, boolean isAddition)` | Overloaded method। `true` হলে stock যোগ; `false` হলে stock বাদ; negative বা overflow validate করে। |
| `markAsTaken()` | Medicine expired বা stock zero হলে false। অন্যথায় stock 1 কমিয়ে true। |
| `undoMarkAsTaken()` | Intake action save না হলে stock পুনরায় 1 বাড়ায়। |
| `getDaysUntilExpiry()` | আজকের তারিখ থেকে expiry পর্যন্ত day সংখ্যা দেয়। |
| `isExpired()` | Expiry date আজকের আগে থাকলে true। |
| `isExpiringSoon()` | Expired নয় এবং 7 দিনের মধ্যে expire হবে কি না check করে। |

### Interface implementation methods

| Method | কাজ |
|---|---|
| `matchesReminderTime(String time)` | reminderTime ও দেওয়া time তুলনা করে। |
| `isLowStock()` | Stock `LOW_STOCK_THRESHOLD` বা তার কম হলে true। |
| `getExpiryStatus()` | Expired হলে `[EXPIRED]`; expiring soon হলে `[EXPIRING SOON]`; নয়তো normal date। |
| `getReminderAlert()` | `StringBuilder` দিয়ে reminder, ID, type, dose, stock এবং expiry/stock warning text বানায়। |

### Display ও abstract methods

| Method | কাজ |
|---|---|
| `toTableRow()` | Medicine-র column-aligned table row তৈরি করে। |
| `getMedicineType()` | Abstract: child class `"Tablet"` বা `"Syrup"` দেয়। |
| `getSpecificInfo()` | Abstract: child class strength/dose দেয়। |
| `toFileString()` | Abstract: child class pipe-separated data string দেয়। |

`@Override` নির্দেশ করে যে child class বা interface-এর method এখানে override করা হয়েছে।

---

## 5. src/TabletMedicine.java

```java
public class TabletMedicine extends Medicine
```

`Medicine` abstract class-এর Tablet-specific implementation।

### private variable

| Variable | Type | কাজ |
|---|---|---|
| `strengthMg` | `double` | Tablet-এর milligram strength। |

### Constructors

১. সাতটি argument গ্রহণ করে Medicine-র full constructor call করে।
২. Stock argument ছাড়া constructor। এখানে parent overload call হয় এবং stock 0 হয়।

দুইটি constructor মানে constructor overloading।

### Methods

| Method | কাজ |
|---|---|
| `setStrengthMg(double strengthMg)` | Strength finite এবং 0-এর বেশি কি না validate করে। |
| `getMedicineType()` | `"Tablet"` string দেয়। |
| `getSpecificInfo()` | যেমন `"250 mg"` string বানায়। |
| `getReminderAlert()` | Parent alert-এর শেষে tablet instruction যোগ করে। |
| `toFileString()` | Data format: `TABLET|ID|Name|Time|Expiry|Stock|Strength`। |

---

## 6. src/SyrupMedicine.java

```java
public class SyrupMedicine extends Medicine
```

`Medicine` class-এর Syrup-specific implementation।

### private variable

| Variable | Type | কাজ |
|---|---|---|
| `doseMl` | `double` | প্রতিবার নেওয়ার syrup dose মিলিলিটারে। |

### Constructors

১. সব properties এবং stock সহ object তৈরি করে।
২. Stock argument ছাড়া object তৈরি করে এবং parent constructor দিয়ে stock 0 সেট হয়।

### Methods

| Method | কাজ |
|---|---|
| `setDoseMl(double doseMl)` | Dose finite এবং 0-এর বেশি কি না validate করে। |
| `getMedicineType()` | `"Syrup"` string দেয়। |
| `getSpecificInfo()` | যেমন `"10 ml"` string বানায়। |
| `getReminderAlert()` | Parent alert-এর শেষে syrup instruction যোগ করে। |
| `toFileString()` | Data format: `SYRUP|ID|Name|Time|Expiry|Stock|Dose`। |

---

## 7. src/FileManager.java

এই class file/directory I/O, UTF-8 storage এবং medicine/intake history load/save করে।

### Import-gুলো

| Import | কাজ |
|---|---|
| `BufferedReader/BufferedWriter` | Efficient text reading/writing। |
| `File` | file/directory check বা create করে। |
| `FileInputStream/FileOutputStream` | Disk থেকে read বা disk-এ write করে। |
| `InputStreamReader/OutputStreamWriter` | Byte stream-কে text character stream-এ রূপান্তর করে। |
| `StandardCharsets.UTF_8` | UTF-8 encoding নিশ্চিত করে। |
| `LocalDate/LocalDateTime` | Date এবং timestamp ধরতে। |
| `ArrayList/Collection/List/Map/LinkedHashMap` | Medicine এবং history collections ব্যবহার করতে। |

### Constants

| Variable | মান | কাজ |
|---|---|---|
| `DATA_DIR` | `"data"` | Storage directory name। |
| `MEDICINES_FILE` | `"data/medicines.txt"` | Medicine records file। |
| `HISTORY_FILE` | `"data/intake_history.txt"` | Intake history file। |
| `LOG_FORMATTER` | `"yyyy-MM-dd HH:mm:ss"` | Intake history timestamp format। |

সবগুলো `private static final`।

### `initializeStorage()`

কার্যক্রম:

1. `data` directory আছে কি না চেক করে।
2. Directory না থাকলে `mkdirs()` দিয়ে তৈরি করে।
3. `medicines.txt` না থাকলে তৈরি করে।
4. `intake_history.txt` না থাকলে তৈরি করে।
5. Exception হলে `[Storage Error]` message দেখায়।

### `sanitizeDelimiter(String text)`

- null হলে empty string ফেরত দেয়।
- Leading/trailing whitespace remove করে।
- Pipe `|` character-কে `/` বদলায়।
- `\r` ও `\n`-কে space দেয়।
- ফলে text file-এর pipe-separated format নষ্ট হয় না।

### `saveMedicines(Collection<Medicine> medicines)`

- সব medicine-এর `toFileString()` নিয়ে medicine file overwrite করে।
- সফল হলে `true`, IOException হলে `false` দেয়।
- `finally` block writer close করার চেষ্টা করে।
- `writer.close()`-এ error হলেও `saved = false` করা হয়।

### `loadMedicines()`

- `LinkedHashMap` তৈরি করে।
- Medicine file line-by-line পড়ে।
- `split("\\|", -1)` দিয়ে 7টি field আলাদা করে।
- `TABLET` হলে `TabletMedicine` object, `SYRUP` হলে `SyrupMedicine` object তৈরি করে।
- Duplicate medicine ID থাকলে record skip করে।
- Corrupt বা invalid line হলে warning দেয় এবং পরের line পড়ে।
- সবগুলো map হিসেবে ফেরত দেয়।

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

- বর্তমান date/time LOG_FORMATTER দিয়ে format করে।
- Medicine details ও remaining stockসহ একটি history entry বানায়।
- `FileOutputStream(..., true)`-এর `true` append mode বোঝায়।
- সফল হলে true, write error হলে false।
- try-with-resources writer নিজে বন্ধ করে।

### `loadIntakeHistory()`

- `intake_history.txt` line-by-line read করে।
- Blank line skip করে।
- সব history `ArrayList<String>` হিসেবে ফেরত দেয়।

---

## 8. src/Main.java

`Main` class application-এর entry point এবং menu/controller logic।

### static variables

| Variable | Type | কাজ |
|---|---|---|
| `scanner` | `Scanner` | Keyboard থেকে console input নেয়। |
| `fileManager` | `FileManager` | File storage operations চালায়। |
| `medicineMap` | `Map<String, Medicine>` | Medicine ID-কে medicine object-এর সঙ্গে map করে। |

`LinkedHashMap` ব্যবহার করা হয়েছে ফলে insertion order ধরে রাখা যায়।

### nested exception class

```java
private static final class EndOfInputException extends RuntimeException
```

Scanner-এর input stream হঠাৎ বন্ধ হলে custom exception হিসেবে application safeভাবে শেষ করতে সাহায্য করে।

---

### `main(String[] args)`

Program execution এখান থেকে শুরু হয়।

1. Header দেখায়।
2. Storage initialize করে।
3. পুরোনো medicine records load করে।
4. Infinite menu loop চালায়।
5. 0 দিলে data save করে exit।
6. EOF/input stream বন্ধ হলে সব data save করে।
7. `finally` Scanner close করে।

`switch` statement-এ 1 থেকে 9 এবং 0-এর menu action গুলো নির্ধারিত।

---

### Menu এবং display methods

| Method | কাজ |
|---|---|
| `printHeader()` | Application title ও disclaimer দেখায়। |
| `printMenu()` | 0-9 পর্যন্ত menu দেখায়। |
| `displayAllMedicines()` | সব medicine table row হিসেবে দেখায়। |
| `printTableHeader()` | Medicine table-এর column heading ও border দেখায়। |
| `printMedicineWarnings(Medicine med)` | নতুন বা update করা medicine-এর low-stock/expiry warning দেখায়। |

---

### CRUD methods

| Method | কাজ |
|---|---|
| `addMedicine()` | নতুন medicine-এর সব তথ্য input নিয়ে tablet/syrup object তৈরি ও persist করে। |
| `searchMedicine()` | ID বা name keyword দিয়ে partial case-insensitive search করে। |
| `updateMedicine()` | Time, expiry বা stock update করে; save fail হলে old values restore করে। |
| `deleteMedicine()` | Medicine ID দিয়ে record খুঁজে Y/N confirmation নিয়ে delete করে। |

`addMedicine()` save fail হলে newly inserted map entry rollback করে। `updateMedicine()` old time/expiry/stock ধরে রেখে save fail হলে rollback করে। `deleteMedicine()` save fail হলে deleted entry আবার map-এ ফেরত দেয়।

---

### Reminder and intake methods

| Method | কাজ |
|---|---|
| `checkReminders()` | দেওয়া HH:mm time-এর matching medicineগুলো এবং তাদের alert দেখায়। |
| `markMedicineAsTaken()` | Medicine expired হলে intake বাধা দেয়; stock আছে হলে stock কমায়, file save ও history log করে। |
| `viewIntakeHistoryAndAlerts()` | Low stock, expired এবং expiring-soon medicines; পরে history দেখায়। |

---

### Course topics demonstration

`runCourseTopicsDemo()` StringBuilder এবং exception handling দেখায়।

StringBuilder operations:

- `append("-OK")`: শেষে text যোগ।
- `insert(4, "BUBT-")`: নির্দিষ্ট index-এ text ঢোকায়।
- `replace(9, 13, "CSE342")`: নির্দিষ্ট range text বদলায়।
- `charAt(0)`: প্রথম character পড়ে।
- `substring(0, 8)`: প্রথম 8 character-এর string দেয়।
- `deleteCharAt(...)`: একটি character মুছে।
- `delete(0, 4)`: range-এর text মুছে।
- `reverse()`: text reverse করে।
- `setCharAt(...)` implementation-wise StringBuilder method হলেও data-file methods-এ character replace করতে ব্যবহৃত হয়েছে।

Exception demo:

- `try` block-এ negative stock throw করা হয়।
- `catch (IllegalArgumentException e)` exception capture করে message দেখায়।
- `finally` block সবসময় শেষে execute হয়।

---

### Input validation helper methods

| Method | কাজ |
|---|---|
| `readLine()` | Scanner next line পড়ে; EOF হলে EndOfInputException throw করে। |
| `readCategory()` | Tablet/Syrup category 1/2 হিসাবে loop দিয়ে নেয়। |
| `readInt(String prompt)` | Integer parse করে; invalid হলে আবার input নেয়। |
| `readNonNegativeInt(String prompt)` | 0 বা তার বেশি integer নেয়। |
| `readPositiveInt(String prompt)` | Strictly positive integer নেয়। |
| `readPositiveDouble(String prompt)` | Finite এবং positive decimal value নেয়। |
| `readValidTime(String prompt)` | Strict `HH:mm` format নেয় এবং normalize করে। |
| `readValidDate(String prompt)` | `YYYY-MM-DD` `LocalDate` নেয়। |

Loop ব্যবহার করা হয়েছে যাতে ভুল input দিলে application crash না করে এবং ব্যবহারকারী আবার সঠিক value দিতে পারে।

---

## 9. data/medicines.txt

প্রতি line একটি medicine record নির্দেশ করে।

| Position | Field |
|---:|---|
| 1 | Category: TABLET/SYRUP |
| 2 | Medicine ID |
| 3 | Medicine name |
| 4 | Reminder time |
| 5 | Expiry date |
| 6 | Stock quantity |
| 7 | Strength mg বা dose ml |

উদাহরণ:

```text
TABLET|MED104|Napa|22:00|2026-12-10|5|250.0
```

---

## 10. data/intake_history.txt

Medicine taken confirm করলে এখানে append mode-এ log লেখা হয়।

Log format:

```text
[yyyy-MM-dd HH:mm:ss] Taken: MedicineName (ID: MED104, Tablet - 250.0 mg) | Remaining Stock: 4
```

---

## 11. Java concepts এই project-এ

| Concept | যেখানে |
|---|---|
| Abstract class | `Medicine` |
| Inheritance | `TabletMedicine extends Medicine`, `SyrupMedicine extends Medicine` |
| Interface | `ReminderActions` |
| Polymorphism/override | `getReminderAlert()`, `toFileString()` |
| Constructor overloading | Medicine, Tablet ও Syrup constructors |
| Method overloading | `updateStock(int)` এবং `updateStock(int, boolean)` |
| Encapsulation | private fields এবং public getters/setters |
| Validation | setters ও input helper methods |
| Collections | `Map`, `LinkedHashMap`, `List`, `ArrayList` |
| File handling | `FileManager`, UTF-8 reader/writer |
| Exception handling | try/catch/finally ও try-with-resources |
| Date/time | `LocalDate`, `LocalTime`, `LocalDateTime` |
| StringBuilder | Alerts, table rows, file strings ও demo |
| Menu-driven logic | `main()` এবং `switch` |
