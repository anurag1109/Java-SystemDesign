package main.java.lld3.VendingMachine;

import java.util.Arrays;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

// ============================================================
// Product
// Represents a product sold by the vending machine.
// Stores product details, not inventory quantity.
// ============================================================
class Product {

    private final String id;
    private final String name;
    private final int price;

    public Product(String id, String name, int price) {
        this.id = id;
        this.name = name;
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getPrice() {
        return price;
    }
}

// ============================================================
// Slot
// Represents one product-holding position in the machine.
// Owns the product reference and available quantity.
// ============================================================
class Slot {

    private final String slotCode;
    private final Product product;
    private int quantity;

    public Slot(String slotCode, Product product, int quantity) {
        this.slotCode = slotCode;
        this.product = product;
        this.quantity = quantity;
    }

    public boolean isAvailable() {
        return quantity > 0;
    }

    // Abhi - how to get intution that decreaseQuantity will be part of Slot
    public void decreaseQuantity() {
        if (quantity <= 0) {
            throw new IllegalStateException("Slot is empty");
        }

        quantity--;
    }

    public String getSlotCode() {
        return slotCode;
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }
}

// ============================================================
// VendingMachineState
// Defines the operations supported by every machine state.
// ============================================================
interface VendingMachineState {

    void selectProduct(String slotCode);

    void insertMoney(int amount);

    void dispense();

    void cancel();
}

// ============================================================
// VendingMachine
// Coordinates product selection, payment and dispensing.
// Delegates state-dependent behavior to the current state.
// ============================================================
class VendingMachine {

    private final Map<String, Slot> slots = new HashMap<>();

    private VendingMachineState currentState;

    private Slot selectedSlot;

    private int totalInserted;

    public VendingMachine(List<Slot> slotList) {

        if (slotList == null) {
            throw new IllegalArgumentException("Slot list cannot be null");
        }

        // Build inventory and reject duplicate slot codes
        for (Slot slot : slotList) {

            if (slot == null) {
                throw new IllegalArgumentException("Slot cannot be null");
            }

            if (slots.containsKey(slot.getSlotCode())) {
                throw new IllegalArgumentException(
                        "Duplicate slot code: " + slot.getSlotCode());
            }

            slots.put(slot.getSlotCode(), slot);
        }

        // Every new machine starts in IdleState
        this.currentState = new IdleState(this);
    }

    // Delegate product selection to the current state
    public void selectProduct(String slotCode) {
        currentState.selectProduct(slotCode);
    }

    // Delegate payment to the current state
    public void insertMoney(int amount) {
        currentState.insertMoney(amount);
    }

    // Delegate dispensing to the current state
    public void dispense() {
        currentState.dispense();
    }

    // Delegate cancellation to the current state
    public void cancel() {
        currentState.cancel();
    }

    // Internal methods: package-private to restrict external access
    void setState(VendingMachineState state) {
        if (state == null) {
            throw new IllegalArgumentException("State cannot be null");
        }

        this.currentState = state;
    }

    public Slot getSlot(String slotCode) {
        return slots.get(slotCode);
    }

    public Slot getSelectedSlot() {
        return selectedSlot;
    }

    void setSelectedSlot(Slot slot) {
        this.selectedSlot = slot;
    }

    public int getTotalInserted() {
        return totalInserted;
    }

    // Accept money into the current transaction
    /*
     * Abhi - VendingMachine owns totalInserted, so its addMoney() method updates
     * that shared
     * transaction data. The state decides whether payment is allowed and calls
     * addMoney() when it is.
     */
    void addMoney(int amount) {

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be positive");
        }

        totalInserted += amount;
    }

    // Refund inserted money and reset transaction data
    void refundMoney() {

        if (totalInserted > 0) {
            System.out.println("Refunding ₹" + totalInserted);
        }

        resetTransaction();
    }

    // Reset transaction data after completion or cancellation
    void resetTransaction() {
        selectedSlot = null;
        totalInserted = 0;
    }
}

// ============================================================
// IdleState
// Machine is waiting for a customer to select a product.
// ============================================================
class IdleState implements VendingMachineState {

    private final VendingMachine machine;

    public IdleState(VendingMachine machine) {
        this.machine = machine;
    }

    // Abhi - setting few things of VendingMachine like setSelectedSlot, setState
    @Override
    public void selectProduct(String slotCode) {

        Slot slot = machine.getSlot(slotCode);

        if (slot == null) {
            throw new IllegalArgumentException("Invalid slot code");
        }

        if (!slot.isAvailable()) {
            throw new IllegalStateException("Product is out of stock");
        }

        machine.setSelectedSlot(slot);
        machine.setState(new ProductSelectedState(machine));

        System.out.println(
                "Selected: " + slot.getProduct().getName());
    }

    @Override
    public void insertMoney(int amount) {
        throw new IllegalStateException(
                "Select a product before inserting money");
    }

    @Override
    public void dispense() {
        throw new IllegalStateException(
                "Select a product before dispensing");
    }

    @Override
    public void cancel() {
        System.out.println("No active transaction to cancel");
    }
}

// ============================================================
// ProductSelectedState
// A product is selected, but payment may be incomplete.
// ============================================================
class ProductSelectedState implements VendingMachineState {

    private final VendingMachine machine;

    public ProductSelectedState(VendingMachine machine) {
        this.machine = machine;
    }

    // Allow the customer to change the selected product
    @Override
    public void selectProduct(String slotCode) {

        Slot newSlot = machine.getSlot(slotCode);

        if (newSlot == null) {
            throw new IllegalArgumentException("Invalid slot code");
        }

        if (!newSlot.isAvailable()) {
            throw new IllegalStateException("Product is out of stock");
        }

        // Refund any previous payment
        machine.refundMoney();

        // Save the new selection
        machine.setSelectedSlot(newSlot);

        // Remain in ProductSelectedState
        System.out.println(
                "Selected: " + newSlot.getProduct().getName());
    }

    @Override
    public void insertMoney(int amount) {

        machine.addMoney(amount);

        int price = machine.getSelectedSlot()
                .getProduct()
                .getPrice();

        System.out.println(
                "Total inserted: ₹" + machine.getTotalInserted());

        if (machine.getTotalInserted() >= price) {
            machine.setState(new PaymentCompleteState(machine));
            System.out.println("Payment complete");
        }
    }

    @Override
    public void dispense() {
        throw new IllegalStateException(
                "Insufficient payment");
    }

    @Override
    public void cancel() {

        // Refund also resets the transaction
        machine.refundMoney();

        machine.setState(new IdleState(machine));

        System.out.println("Transaction cancelled");
    }
}

// ============================================================
// PaymentCompleteState
// Sufficient money has been inserted.
// ============================================================
class PaymentCompleteState implements VendingMachineState {

    private final VendingMachine machine;

    public PaymentCompleteState(VendingMachine machine) {
        this.machine = machine;
    }

    // Allow changing selection before dispensing
    @Override
    public void selectProduct(String slotCode) {

        Slot newSlot = machine.getSlot(slotCode);

        if (newSlot == null) {
            throw new IllegalArgumentException("Invalid slot code");
        }

        if (!newSlot.isAvailable()) {
            throw new IllegalStateException("Product is out of stock");
        }

        // Refund the previous transaction
        machine.refundMoney();

        // Save the new selection
        machine.setSelectedSlot(newSlot);

        // Require payment for the new product
        machine.setState(new ProductSelectedState(machine));

        System.out.println(
                "Selected: " + newSlot.getProduct().getName());
    }

    @Override
    public void insertMoney(int amount) {
        throw new IllegalStateException(
                "Payment is already complete");
    }

    @Override
    public void dispense() {

        machine.setState(new DispensingState(machine));

        // Delegate dispensing to the new current state
        machine.dispense();
    }

    @Override
    public void cancel() {

        machine.refundMoney();

        machine.setState(new IdleState(machine));

        System.out.println("Transaction cancelled");
    }
}

// ============================================================
// DispensingState
// Releases the selected product and completes the transaction.
// ============================================================
class DispensingState implements VendingMachineState {

    private final VendingMachine machine;

    public DispensingState(VendingMachine machine) {
        this.machine = machine;
    }

    @Override
    public void selectProduct(String slotCode) {
        throw new IllegalStateException(
                "Product is currently being dispensed");
    }

    @Override
    public void insertMoney(int amount) {
        throw new IllegalStateException(
                "Product is currently being dispensed");
    }

    @Override
    public void dispense() {

        Slot slot = machine.getSelectedSlot();

        int price = slot.getProduct().getPrice();
        int inserted = machine.getTotalInserted();

        // Reduce inventory after dispensing
        slot.decreaseQuantity();

        System.out.println(
                "Dispensed: " + slot.getProduct().getName());

        // Return excess money
        int change = inserted - price;

        if (change > 0) {
            System.out.println("Returning change: ₹" + change);
        }

        // Clear transaction data
        machine.resetTransaction();

        // Prepare for the next customer
        machine.setState(new IdleState(machine));

        System.out.println("Transaction completed");
    }

    @Override
    public void cancel() {
        throw new IllegalStateException(
                "Cannot cancel while dispensing");
    }
}

// ============================================================
// Main
// Tests a successful purchase, cancellation and invalid payment.
// Save this file as Test.java inside e_vending_machine.
// ============================================================
public class YoutubeVendingMachine {

    public static void main(String[] args) {

        // Create products
        Product chocolate = new Product("P1", "Chocolate", 40);
        Product chips = new Product("P2", "Chips", 30);

        // Create slots and initialize inventory
        Slot slotA1 = new Slot("A1", chocolate, 5);
        Slot slotA2 = new Slot("A2", chips, 3);

        List<Slot> slots = Arrays.asList(slotA1, slotA2);

        // Create the vending machine
        VendingMachine machine = new VendingMachine(slots);

        // Test 1: Successful purchase with change
        System.out.println("--- Successful Purchase ---");

        machine.selectProduct("A1");
        machine.insertMoney(20);
        machine.insertMoney(30);
        machine.dispense();

        System.out.println(
                "Chocolate stock: " + slotA1.getQuantity());

        // Test 2: Cancellation and refund
        System.out.println("\n--- Cancellation ---");

        machine.selectProduct("A2");
        machine.insertMoney(10);
        machine.cancel();

        System.out.println(
                "Chips stock: " + slotA2.getQuantity());

        // Test 3: Invalid operation
        System.out.println("\n--- Invalid Operation ---");

        try {
            machine.insertMoney(20);
        } catch (IllegalStateException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
    }
}