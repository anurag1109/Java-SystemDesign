import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

// ============================================================
// Account
// Stores account details and balance.
// ============================================================
class Account {

    private final String accountNumber;
    private int balance;

    public Account(String accountNumber, int balance) {
        this.accountNumber = accountNumber;
        this.balance = balance;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public int getBalance() {
        return balance;
    }

    // Deduct money after a successful withdrawal.
    public void deductBalance(int amount) {
        balance -= amount;
    }
}

// ============================================================
// Card
// Stores card details and its associated account.
// Simplified PIN validation for this interview exercise.
// ============================================================
class Card {

    private final String cardNumber;
    private final String pin;
    private final Account account;

    public Card(String cardNumber, String pin, Account account) {
        this.cardNumber = cardNumber;
        this.pin = pin;
        this.account = account;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public boolean validatePin(String enteredPin) {
        return pin.equals(enteredPin);
    }

    public Account getAccount() {
        return account;
    }
}

// ============================================================
// ATMState
// Defines operations supported by every ATM state.

// The ATMState interface defines the operations supported by the ATM in each
// state. Each concrete state implements these operations
// differently depending on the current state of the ATM.
// ============================================================
// ============================================================
/*
 * why its name is ATMState and not ATMOperation?
 * Because ATMState represents the ATM's behavior in its current state, not just
 * a list of operations.
 * 
 * For example, IdleState implements ATMState and defines what happens when
 * checkBalance() or insertCard() is called while the ATM is idle.
 * 
 * If you named it ATMOperation, that would suggest the interface represents
 * operations themselves, rather than the different states
 * that determine how those operations behave.
 */
interface ATMState {

    void insertCard(Card card);

    void enterPin(String pin);

    void checkBalance();

    void withdrawCash(int amount);

    void ejectCard();
}

// ============================================================
// ATM
// Owns ATM cash, current card, current state, and operations.
// ============================================================
class ATM {

    private Card currentCard;
    private final Map<Integer, Integer> notes;
    private int totalCash;
    private ATMState state;

    public ATM(Map<Integer, Integer> initialNotes) {
        this.notes = new HashMap<>(initialNotes);
        this.currentCard = null;
        this.totalCash = 0;

        // Calculate total cash from the initial note inventory.
        for (Map.Entry<Integer, Integer> entry : notes.entrySet()) {
            totalCash += entry.getKey() * entry.getValue();
        }

        // Every ATM starts without a card.
        this.state = new IdleState(this);
    }

    public void setState(ATMState state) {
        this.state = state;
    }

    public void setCurrentCard(Card card) {
        this.currentCard = card;
    }

    public Card getCurrentCard() {
        return currentCard;
    }

    // Public operations delegate to the current state.
    public void insertCard(Card card) {
        state.insertCard(card);
    }

    public void enterPin(String pin) {
        state.enterPin(pin);
    }

    public void checkBalance() {
        state.checkBalance();
    }

    public void withdrawCash(int amount) {
        state.withdrawCash(amount);
    }

    public void ejectCard() {
        state.ejectCard();
    }

    // Performs the actual cash withdrawal.
    /*
     * Withdraws the requested amount from the ATM.
     *
     * Steps:
     * 1. Get the account associated with the inserted card.
     * 2. Validate the amount, account balance, and ATM cash availability.
     * 3. Create a temporary dispensing plan by selecting larger denominations
     * first.
     * 4. Check whether the exact requested amount can be formed using available
     * notes.
     * 5. If the amount cannot be formed, reject the request without modifying the
     * balance or inventory.
     * 6. If valid, update the note inventory, reduce total ATM cash, and deduct the
     * account balance.
     * 7. Print the withdrawal result.
     */
    public void withdrawCashFromMachine(int amount) {

        Account account = currentCard.getAccount();

        if (amount <= 0) {
            System.out.println("Invalid withdrawal amount.");
            return;
        }

        if (account.getBalance() < amount) {
            System.out.println("Insufficient account balance.");
            return;
        }

        if (totalCash < amount) {
            System.out.println("Insufficient cash in ATM.");
            return;
        }

        // Calculate the dispensing plan without modifying
        // the actual inventory until the request is validated.
        Map<Integer, Integer> dispensedNotes = new TreeMap<>();
        int remainingAmount = amount;

        // Try larger denominations first.
        for (Map.Entry<Integer, Integer> entry : new TreeMap<>(notes).descendingMap().entrySet()) {

            int denomination = entry.getKey();
            int availableCount = entry.getValue();

            int notesNeeded = remainingAmount / denomination;
            int notesToDispense = Math.min(notesNeeded, availableCount);

            if (notesToDispense > 0) {
                dispensedNotes.put(denomination, notesToDispense);
                remainingAmount -= denomination * notesToDispense;
            }
        }

        // Do not change account balance or inventory if
        // the exact amount cannot be formed.
        if (remainingAmount != 0) {
            System.out.println(
                    "Cannot dispense requested amount with available denominations.");
            return;
        }

        // Commit the dispensing plan.
        for (Map.Entry<Integer, Integer> entry : dispensedNotes.entrySet()) {

            int denomination = entry.getKey();
            int count = entry.getValue();

            notes.put(denomination, notes.get(denomination) - count);

            System.out.println(
                    "Dispensed " + count + " note(s) of ₹" + denomination);
        }

        totalCash -= amount;
        account.deductBalance(amount);

        System.out.println("Withdrawal successful: ₹" + amount);
    }
}

// ============================================================
// IdleState
// No card is inserted.
// ============================================================
class IdleState implements ATMState {

    private final ATM atm;

    public IdleState(ATM atm) {
        this.atm = atm;
    }

    @Override
    public void insertCard(Card card) {
        if (card == null) {
            System.out.println("Invalid card.");
            return;
        }

        atm.setCurrentCard(card);
        atm.setState(new CardInsertedState(atm));

        System.out.println("Card inserted successfully.");
    }

    @Override
    public void enterPin(String pin) {
        System.out.println("Please insert your card first.");
    }

    @Override
    public void checkBalance() {
        System.out.println("Please insert your card first.");
    }

    @Override
    public void withdrawCash(int amount) {
        System.out.println("Please insert your card first.");
    }

    @Override
    public void ejectCard() {
        System.out.println("No card is inserted.");
    }
}

// ============================================================
// CardInsertedState
// Card is inserted, but the customer is not authenticated.
// ============================================================
class CardInsertedState implements ATMState {

    private final ATM atm;

    public CardInsertedState(ATM atm) {
        this.atm = atm;
    }

    @Override
    public void insertCard(Card card) {
        System.out.println("A card is already inserted.");
    }

    @Override
    public void enterPin(String pin) {
        if (atm.getCurrentCard().validatePin(pin)) {
            System.out.println("PIN validated successfully.");
            atm.setState(new AuthenticatedState(atm));
        } else {
            System.out.println("Invalid PIN. Please try again.");
        }
    }

    @Override
    public void checkBalance() {
        System.out.println("Please enter your PIN first.");
    }

    @Override
    public void withdrawCash(int amount) {
        System.out.println("Please enter your PIN first.");
    }

    @Override
    public void ejectCard() {
        atm.setCurrentCard(null);
        atm.setState(new IdleState(atm));

        System.out.println("Card ejected successfully.");
    }
}

// ============================================================
// AuthenticatedState
// PIN is valid; balance inquiry and withdrawal are allowed.
// ============================================================
class AuthenticatedState implements ATMState {

    private final ATM atm;

    public AuthenticatedState(ATM atm) {
        this.atm = atm;
    }

    @Override
    public void insertCard(Card card) {
        System.out.println("A card is already inserted.");
    }

    @Override
    public void enterPin(String pin) {
        System.out.println("You are already authenticated.");
    }

    @Override
    public void checkBalance() {
        Account account = atm.getCurrentCard().getAccount();

        System.out.println("Available balance: ₹" + account.getBalance());
    }

    @Override
    public void withdrawCash(int amount) {
        atm.withdrawCashFromMachine(amount);
    }

    @Override
    public void ejectCard() {
        atm.setCurrentCard(null);
        atm.setState(new IdleState(atm));

        System.out.println("Card ejected successfully.");
    }
}

// ============================================================
// Main
// Demonstrates the ATM workflow.
// ============================================================
public class YoutubeATMMachine {

    public static void main(String[] args) {

        // Create an account and its card.
        Account account = new Account("ACC101", 5000);
        Card card = new Card("CARD101", "1234", account);

        // Load one ATM with available notes.
        Map<Integer, Integer> notes = new HashMap<>();
        notes.put(2000, 2);
        notes.put(500, 4);
        notes.put(100, 10);

        ATM atm = new ATM(notes);

        // Execute the ATM workflow.
        atm.insertCard(card);
        atm.enterPin("1234");
        atm.checkBalance();
        atm.withdrawCash(1300);
        atm.ejectCard();

        System.out.println(
                "Final account balance: ₹" + account.getBalance());
    }
}