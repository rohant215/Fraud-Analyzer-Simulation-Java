# Financial Fraud Pattern Analyzer
**MIT-WPU · Department of Computer Engineering · Mini Project (Java) · Group 1**

---

## Project Structure

```
FraudAnalyzer/
├── src/main/java/com/fraudanalyzer/
│   ├── model/          — Entity classes (Transaction, FraudAlert, User …)
│   ├── dao/            — JDBC Data Access Objects (GenericDAO interface + implementations)
│   ├── ml/             — Logistic Regression model (pure Java)
│   ├── detection/      — Fraud rules (abstract class + concrete subclasses)
│   ├── service/        — TransactionProcessor (multithreading)
│   ├── ui/             — Java Swing GUI (MainFrame)
│   └── util/           — DBConnection, IDGenerator
├── src/main/resources/
│   └── schema.sql      — MySQL schema (run this first)
├── data/               — model_weights.txt, transaction_log.txt (auto-created)
├── lib/                — Put mysql-connector-j-8.x.x.jar here
└── .vscode/
    └── launch.json
```

---

## Java Concepts Covered (for examiner reference)

| Concept | Where |
|---|---|
| OOP – Encapsulation | All model classes (private fields + getters/setters) |
| OOP – Inheritance | `HighAmountRule`, `RapidTransactionRule` etc. extend `FraudRule` |
| OOP – Polymorphism | `engine.analyse()` calls `rule.evaluate()` on different rule types |
| OOP – Abstraction | `FraudRule` is an abstract class; `GenericDAO` is an interface |
| Interface | `GenericDAO<T,ID>` implemented by `TransactionDAO`, `AlertDAO`, `UserDAO` |
| Multithreading | `ExecutorService.newFixedThreadPool(4)` in `TransactionProcessor` |
| Runnable / Callable | `TransactionTask implements Callable<FraudAlert>` |
| Thread Safety | `ConcurrentHashMap`, `synchronized` block in `TransactionProcessor` |
| Exception Handling | `try-catch-finally` in every DAO and the processor |
| Collections | `ArrayList`, `HashMap`, `ConcurrentHashMap`, `List`, `Map` |
| File Handling | `BufferedWriter`/`FileReader` for audit log and model weights |
| JDBC | `PreparedStatement`, `ResultSet`, `Connection` in all DAOs |
| java.lang.Math | `Math.exp()`, `Math.log()`, `Math.min()` in the ML model |
| Java Swing | `JFrame`, `JTabbedPane`, `JTable`, `JButton`, `JTextField` in `MainFrame` |
| Generic types | `GenericDAO<T,ID>` uses Java Generics |

---

## Recommended Dataset

### Option 1 — Kaggle: Credit Card Fraud Detection (Recommended ✅)
- **URL:** https://www.kaggle.com/datasets/mlg-ulb/creditcardfraud
- **Size:** 284,807 transactions, 492 fraudulent
- **Features:** Time, Amount, V1–V28 (PCA-anonymised), Class (0=normal, 1=fraud)
- **Use:** Load into MySQL `transactions` table; map `Amount` → `amount`, `Class` → fraud label

### Option 2 — IEEE-CIS Fraud Detection (Kaggle)
- **URL:** https://www.kaggle.com/c/ieee-fraud-detection/data
- **Size:** ~590,000 transactions
- **Features:** TransactionAmt, ProductCD, card fields, addr, email domain, device info
- **Use:** Best for location + device-based rules

### Option 3 — Synthetic (built-in)
- Already included in `LogisticRegressionModel.trainOnSampleData()`
- 16 hand-crafted samples; good for a demo/viva

---

## Setup Instructions

### Step 1: Install Prerequisites
- Java 17+ (JDK)
- VS Code + "Extension Pack for Java" extension
- MySQL 8.x

### Step 2: Download MySQL Connector
```
https://dev.mysql.com/downloads/connector/j/
```
Place `mysql-connector-j-8.x.x.jar` in the `lib/` folder.

Add to `.vscode/settings.json`:
```json
{
  "java.project.referencedLibraries": ["lib/**/*.jar"]
}
```

### Step 3: Set up the Database
```bash
mysql -u root -p < src/main/resources/schema.sql
```
Edit `DBConnection.java` line 9 to match your MySQL password.

### Step 4: Create data directory
```bash
mkdir data
```

### Step 5: Run
In VS Code: open `MainFrame.java` → click **Run** (▶) or press F5.

**Login credentials:** `admin` / `admin123`

---

## Loading the Kaggle Dataset (Optional)

Download `creditcard.csv` from Kaggle and run:

```sql
LOAD DATA INFILE '/path/to/creditcard.csv'
INTO TABLE transactions
FIELDS TERMINATED BY ','
IGNORE 1 ROWS
(@time, @v1, @v2, @v3, @v4, @v5, @v6, @v7, @v8, @v9, @v10,
 @v11, @v12, @v13, @v14, @v15, @v16, @v17, @v18, @v19, @v20,
 @v21, @v22, @v23, @v24, @v25, @v26, @v27, @v28, @amount, @class)
SET
  txn_id      = CONCAT('T', @time),
  user_id     = 'U001',
  amount      = @amount,
  location    = 'Mumbai',
  device_id   = 'CSV_IMPORT',
  status      = IF(@class=1, 'SUSPICIOUS', 'NORMAL');
```
