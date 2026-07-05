import java.io.*;
import java.util.*;
import java.security.MessageDigest;
import java.time.LocalDateTime;

public class BankApp {
    static final String DATA_FILE = "bank_data.dat";

    static class Transaction implements Serializable {
        String time;
        String type;
        double amount;
        String note;

        Transaction(String type, double amount, String note) {
            this.time = LocalDateTime.now().toString();
            this.type = type;
            this.amount = amount;
            this.note = note;
        }

        public String toString() {
            return time + " | " + type + " | " + amount + " | " + note;
        }
    }

    static class Account implements Serializable {
        String accountNumber;
        String name;
        String phone;
        String accountType;
        double balance;
        String pinHash;
        ArrayList<Transaction> history = new ArrayList<>();

        Account(String accountNumber, String name, String phone, String accountType, double initialDeposit, String pin) {
            this.accountNumber = accountNumber;
            this.name = name;
            this.phone = phone;
            this.accountType = accountType;
            this.balance = initialDeposit;
            this.pinHash = hash(pin);
            history.add(new Transaction("CREDIT", initialDeposit, "Initial deposit"));
        }

        boolean verifyPin(String pin) {
            return pinHash.equals(hash(pin));
        }

        void changePin(String newPin) {
            this.pinHash = hash(newPin);
        }

        void deposit(double amount) {
            balance += amount;
            history.add(new Transaction("CREDIT", amount, "Cash deposit"));
        }

        boolean withdraw(double amount) {
            if (amount > balance) return false;
            balance -= amount;
            history.add(new Transaction("DEBIT", amount, "Cash withdrawal"));
            return true;
        }

        boolean transferOut(double amount, String toAccount) {
            if (amount > balance) return false;
            balance -= amount;
            history.add(new Transaction("TRANSFER OUT", amount, "To " + toAccount));
            return true;
        }

        void transferIn(double amount, String fromAccount) {
            balance += amount;
            history.add(new Transaction("TRANSFER IN", amount, "From " + fromAccount));
        }

        void addCustom(String type, double amount, String note) {
            history.add(new Transaction(type, amount, note));
        }

        static String hash(String pin) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] bytes = md.digest(pin.getBytes());
                StringBuilder sb = new StringBuilder();
                for (byte b : bytes) sb.append(String.format("%02x", b));
                return sb.toString();
            } catch (Exception e) {
                return pin;
            }
        }
    }

    static class DataStore implements Serializable {
        HashMap<String, Account> accounts = new HashMap<>();
        int nextAccountNumber = 100001;
    }

    static DataStore data = load();
    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        while (true) {
            System.out.println("\n===== BANK MANAGEMENT SYSTEM =====");
            System.out.println("1. Create account");
            System.out.println("2. Open account");
            System.out.println("3. View all accounts");
            System.out.println("4. Delete account");
            System.out.println("5. Save and exit");
            System.out.print("Choose: ");

            String choice = sc.nextLine().trim();

            switch (choice) {
                case "1":
                    createAccount();
                    break;
                case "2":
                    openAccount();
                    break;
                case "3":
                    viewAllAccounts();
                    break;
                case "4":
                    deleteAccount();
                    break;
                case "5":
                    save();
                    System.out.println("Data saved. Goodbye.");
                    return;
                default:
                    System.out.println("Invalid option.");
            }

            save();
        }
    }

    static void createAccount() {
        System.out.println("\n--- Create Account ---");
        System.out.print("Enter name: ");
        String name = sc.nextLine().trim();

        System.out.print("Enter phone: ");
        String phone = sc.nextLine().trim();

        System.out.print("Enter account type (Savings/Current): ");
        String type = sc.nextLine().trim();
        if (type.isEmpty()) type = "Savings";

        System.out.print("Set PIN: ");
        String pin = sc.nextLine().trim();

        System.out.print("Enter initial deposit (min 500): ");
        double deposit = Double.parseDouble(sc.nextLine().trim());
        if (deposit < 500) {
            System.out.println("Minimum initial deposit is 500.");
            return;
        }

        String accNo = String.valueOf(data.nextAccountNumber++);
        Account acc = new Account(accNo, name, phone, type, deposit, pin);
        data.accounts.put(accNo, acc);

        System.out.println("Account created successfully.");
        System.out.println("Account Number: " + accNo);
    }

    static void openAccount() {
        System.out.print("Enter account number: ");
        String accNo = sc.nextLine().trim();

        Account acc = data.accounts.get(accNo);
        if (acc == null) {
            System.out.println("Account not found.");
            return;
        }

        System.out.print("Enter PIN: ");
        String pin = sc.nextLine().trim();
        if (!acc.verifyPin(pin)) {
            System.out.println("Authentication failed.");
            return;
        }

        while (true) {
            System.out.println("\n--- ACCOUNT MENU ---");
            System.out.println("1. View account details");
            System.out.println("2. Deposit");
            System.out.println("3. Withdraw");
            System.out.println("4. Transfer");
            System.out.println("5. Balance inquiry");
            System.out.println("6. Transaction history");
            System.out.println("7. Update details");
            System.out.println("8. Change PIN");
            System.out.println("9. Back");
            System.out.print("Choose: ");

            String choice = sc.nextLine().trim();

            switch (choice) {
                case "1":
                    printAccount(acc);
                    break;
                case "2":
                    deposit(acc);
                    save();
                    break;
                case "3":
                    withdraw(acc);
                    save();
                    break;
                case "4":
                    transfer(acc);
                    save();
                    break;
                case "5":
                    System.out.println("Current balance: " + acc.balance);
                    break;
                case "6":
                    showHistory(acc);
                    break;
                case "7":
                    updateDetails(acc);
                    save();
                    break;
                case "8":
                    changePin(acc);
                    save();
                    break;
                case "9":
                    return;
                default:
                    System.out.println("Invalid option.");
            }
        }
    }

    static void deposit(Account acc) {
        System.out.print("Enter deposit amount: ");
        double amt = Double.parseDouble(sc.nextLine().trim());
        if (amt <= 0) {
            System.out.println("Invalid amount.");
            return;
        }
        acc.deposit(amt);
        System.out.println("Deposit successful.");
    }

    static void withdraw(Account acc) {
        System.out.print("Enter withdrawal amount: ");
        double amt = Double.parseDouble(sc.nextLine().trim());
        if (amt <= 0) {
            System.out.println("Invalid amount.");
            return;
        }
        if (acc.withdraw(amt)) {
            System.out.println("Withdrawal successful.");
        } else {
            System.out.println("Insufficient balance.");
        }
    }

    static void transfer(Account fromAcc) {
        System.out.print("Enter receiver account number: ");
        String toAccNo = sc.nextLine().trim();

        Account toAcc = data.accounts.get(toAccNo);
        if (toAcc == null) {
            System.out.println("Receiver account not found.");
            return;
        }

        System.out.print("Enter transfer amount: ");
        double amt = Double.parseDouble(sc.nextLine().trim());
        if (amt <= 0) {
            System.out.println("Invalid amount.");
            return;
        }

        if (fromAcc.transferOut(amt, toAccNo)) {
            toAcc.transferIn(amt, fromAcc.accountNumber);
            System.out.println("Transfer successful.");
        } else {
            System.out.println("Insufficient balance.");
        }
    }

    static void updateDetails(Account acc) {
        System.out.print("New name (blank to skip): ");
        String name = sc.nextLine().trim();
        System.out.print("New phone (blank to skip): ");
        String phone = sc.nextLine().trim();
        System.out.print("New account type (blank to skip): ");
        String type = sc.nextLine().trim();

        if (!name.isEmpty()) acc.name = name;
        if (!phone.isEmpty()) acc.phone = phone;
        if (!type.isEmpty()) acc.accountType = type;

        System.out.println("Details updated.");
    }

    static void changePin(Account acc) {
        System.out.print("Enter old PIN: ");
        String oldPin = sc.nextLine().trim();
        if (!acc.verifyPin(oldPin)) {
            System.out.println("Incorrect PIN.");
            return;
        }

        System.out.print("Enter new PIN: ");
        String newPin = sc.nextLine().trim();
        if (newPin.length() < 4) {
            System.out.println("PIN must be at least 4 digits.");
            return;
        }

        acc.changePin(newPin);
        System.out.println("PIN changed successfully.");
    }

    static void showHistory(Account acc) {
        System.out.println("\n--- Transaction History ---");
        if (acc.history.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }
        for (int i = 0; i < acc.history.size(); i++) {
            System.out.println((i + 1) + ". " + acc.history.get(i));
        }
    }

    static void viewAllAccounts() {
        System.out.println("\n--- All Accounts ---");
        if (data.accounts.isEmpty()) {
            System.out.println("No accounts available.");
            return;
        }
        for (Account acc : data.accounts.values()) {
            System.out.println(acc.accountNumber + " | " + acc.name + " | " + acc.accountType + " | " + acc.balance);
        }
    }

    static void deleteAccount() {
        System.out.print("Enter account number: ");
        String accNo = sc.nextLine().trim();

        Account acc = data.accounts.get(accNo);
        if (acc == null) {
            System.out.println("Account not found.");
            return;
        }

        System.out.print("Enter PIN: ");
        String pin = sc.nextLine().trim();
        if (!acc.verifyPin(pin)) {
            System.out.println("Authentication failed.");
            return;
        }

        System.out.print("Type YES to confirm deletion: ");
        String confirm = sc.nextLine().trim();
        if (!confirm.equalsIgnoreCase("YES")) {
            System.out.println("Cancelled.");
            return;
        }

        data.accounts.remove(accNo);
        System.out.println("Account deleted.");
    }

    static void printAccount(Account acc) {
        System.out.println("Account No : " + acc.accountNumber);
        System.out.println("Name       : " + acc.name);
        System.out.println("Phone      : " + acc.phone);
        System.out.println("Type       : " + acc.accountType);
        System.out.println("Balance    : " + acc.balance);
    }

    static DataStore load() {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(DATA_FILE))) {
            return (DataStore) in.readObject();
        } catch (Exception e) {
            return new DataStore();
        }
    }

    static void save() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            out.writeObject(data);
        } catch (Exception e) {
            System.out.println("Error saving data.");
        }
    }
}