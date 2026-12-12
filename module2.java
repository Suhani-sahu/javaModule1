import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class BankingSystem {

    // Abstraction: what every account must be able to do
    interface Transactable {
        void deposit(BigDecimal amount);
        void withdraw(BigDecimal amount);
    }

    static class Transaction {
        private final String type;
        private final BigDecimal amount;
        private final BigDecimal balanceAfter;
        private final LocalDateTime time = LocalDateTime.now();

        Transaction(String type, BigDecimal amount, BigDecimal balanceAfter) {
            this.type = type;
            this.amount = amount;
            this.balanceAfter = balanceAfter;
        }

        @Override
        public String toString() {
            DateTimeFormatter f = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
            return time.format(f) + " | " + type + " | " + amount + " | Balance: " + balanceAfter;
        }
    }

    static abstract class Account implements Transactable {
        // Encapsulation: fields are private and change only through methods
        private final int number;
        private final String holder;
        private BigDecimal balance = BigDecimal.ZERO;
        private final List<Transaction> history = new ArrayList<>();

        protected Account(int number, String holder) {
            this.number = number;
            this.holder = holder;
        }

        public int getNumber() { return number; }
        public String getHolder() { return holder; }
        public BigDecimal getBalance() { return balance; }
        public List<Transaction> getHistory() { return Collections.unmodifiableList(history); }

        @Override
        public void deposit(BigDecimal amount) {
            checkPositive(amount);
            balance = balance.add(amount);
            history.add(new Transaction("Deposit", amount, balance));
        }

        @Override
        public void withdraw(BigDecimal amount) {
            checkPositive(amount);
            if (amount.compareTo(availableToWithdraw()) > 0) {
                throw new IllegalArgumentException("Insufficient funds. Available: " + availableToWithdraw());
            }
            balance = balance.subtract(amount);
            history.add(new Transaction("Withdraw", amount, balance));
        }

        private void checkPositive(BigDecimal amount) {
            if (amount.signum() <= 0) {
                throw new IllegalArgumentException("Amount must be greater than zero.");
            }
        }

        // Each account type has its own rule
        protected abstract BigDecimal availableToWithdraw();
        public abstract String getType();
    }

    static class SavingsAccount extends Account {
        private static final BigDecimal MINIMUM = new BigDecimal("500");

        SavingsAccount(int number, String holder) { super(number, holder); }

        @Override
        protected BigDecimal availableToWithdraw() {
            return getBalance().subtract(MINIMUM).max(BigDecimal.ZERO);
        }

        @Override
        public String getType() { return "Savings"; }
    }

    static class CurrentAccount extends Account {
        private static final BigDecimal OVERDRAFT = new BigDecimal("5000");

        CurrentAccount(int number, String holder) { super(number, holder); }

        @Override
        protected BigDecimal availableToWithdraw() {
            return getBalance().add(OVERDRAFT);
        }

        @Override
        public String getType() { return "Current"; }
    }

    static class Bank {
        private final Map<Integer, Account> accounts = new HashMap<>();
        private int nextNumber = 1001;

        Account open(String type, String holder) {
            if (holder.isEmpty()) throw new IllegalArgumentException("Name cannot be empty.");
            Account account;
            if (type.equals("1")) account = new SavingsAccount(nextNumber, holder);
            else if (type.equals("2")) account = new CurrentAccount(nextNumber, holder);
            else throw new IllegalArgumentException("Invalid account type.");
            accounts.put(nextNumber++, account);
            return account;
        }

        Account find(int number) {
            Account account = accounts.get(number);
            if (account == null) throw new IllegalArgumentException("Account not found.");
            return account;
        }
    }

    private static final Scanner sc = new Scanner(System.in);

    private static String ask(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private static BigDecimal askAmount() {
        String text = ask("Amount: ");
        if (!text.matches("\\d{1,9}(\\.\\d{1,2})?")) {
            throw new IllegalArgumentException("Enter an amount such as 500 or 99.50");
        }
        return new BigDecimal(text);
    }

    public static void main(String[] args) {
        Bank bank = new Bank();
        while (true) {
            System.out.println("\n1.Open account  2.Deposit  3.Withdraw  4.Balance  5.History  0.Exit");
            try {
                String choice = ask("Choice: ");
                if (choice.equals("0")) return;
                if (choice.equals("1")) {
                    String holder = ask("Name: ");
                    Account a = bank.open(ask("Type (1.Savings 2.Current): "), holder);
                    System.out.println(a.getType() + " account created. Number: " + a.getNumber());
                    continue;
                }
                if (!choice.matches("[2-5]")) {
                    System.out.println("Invalid choice.");
                    continue;
                }
                Account a = bank.find(Integer.parseInt(ask("Account number: ")));
                switch (choice) {
                    case "2":
                        a.deposit(askAmount());
                        System.out.println("Deposited. Balance: " + a.getBalance());
                        break;
                    case "3":
                        a.withdraw(askAmount());
                        System.out.println("Withdrawn. Balance: " + a.getBalance());
                        break;
                    case "4":
                        System.out.println(a.getHolder() + " (" + a.getType() + "): " + a.getBalance());
                        break;
                    default:
                        if (a.getHistory().isEmpty()) System.out.println("No transactions yet.");
                        else a.getHistory().forEach(System.out::println);
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid account number.");
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (NoSuchElementException e) {
                return;
            }
        }
    }
}
