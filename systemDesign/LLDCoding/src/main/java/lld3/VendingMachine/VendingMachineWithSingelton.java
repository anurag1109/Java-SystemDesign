package main.java.lld3.VendingMachine;
/*
// There should be multiple slots
// Each slot should contain exactly similar products with same price
// Two slots can contain exactly similar products with same price, but will be treated differently
// User can select one slot with any quantity at a time
// User should not select more than 1 slot at a time
// User should select slot not the product
 No cash Payment,
 Payment will always happen all or nothing
 Dispense the product

 // deep dives
 // multi users are operating on the same machine (via app)
 // Partial dispense - imp

 possible states
// Idle
// Product selected
// Payment
// Dispense
// Idle
 */

import java.util.HashMap;
import java.util.List;

//---------------------
//user story
/*
->user will select single slot and quantity

->user will go to the order page

->User will choose the payment

-> User will do the payment

-> Service will check the payment status

-> Product will be dispense

brownie points
-> multi users are operating on the same machine (via app)
-> Partial dispense - imp
 */
class Product {
    private final String name;
    private final String id;
    private final int price;

    public Product(String name, String id, int price) {
        System.out.println("Creating product: " + name + " (id=" + id + ", price=" + price + ")");
        this.name = name;
        this.id = id;
        this.price = price;
    }

    public String getName() {
        return name;
    }

    public String getId() {
        return id;
    }

    public int getPrice() {
        return price;
    }

}

class Slot {
    private final String slotName;
    private final String slotId;
    private final int capacity;
    private Product product;
    private int quantity;

    public Slot(String slotName, String slotId, int capacity) {
        this.slotName = slotName;
        this.slotId = slotId;
        this.capacity = capacity;
    }

    public String getSlotName() {
        return slotName;
    }

    public String getSlotId() {
        return slotId;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getQuantity() {
        return quantity;
    }

    public Product getProduct() {
        return product;
    }

    boolean addProduct(Product product, int quantity) {
        System.out.println("Adding " + quantity + " product(s) to slot " + slotId);
        // validate if product is same or quantity 0
        if (this.capacity >= this.quantity + quantity) {
            this.quantity = this.quantity + quantity;
            this.product = product;
            System.out.println("Slot " + slotId + " now contains " + this.quantity + " product(s)");
            return true;
        }
        System.out.println("Cannot add products to slot " + slotId + ": capacity exceeded");
        return false;
    }

    Product dispenseProduct(int quantity) {
        System.out.println("Dispensing " + quantity + " product(s) from slot " + slotId);
        this.quantity -= quantity;
        return product;
    }

}

class Inventory {
    // why not map of <SlotId, Product>
    // map of slotId and slot
    private HashMap<String, Slot> map;

    public Inventory() {
        System.out.println("Creating inventory");
        this.map = new HashMap<>();
    }

    boolean addSlot(Slot slot) {
        System.out.println("Adding slot " + slot.getSlotId() + " to inventory");
        if (map.containsKey(slot.getSlotId())) {
            System.out.println("slot already exists");
            return false;
        }
        map.put(slot.getSlotId(), slot);
        System.out.println("Slot " + slot.getSlotId() + " added to inventory");
        return true;
    }

    Slot getSlot(String id) {
        System.out.println("Looking up slot " + id);
        return map.get(id);
    }

    Product dispenseProduct(String id, int quantity) {
        System.out.println("Inventory dispensing " + quantity + " product(s) from slot " + id);
        Slot slot = this.getSlot(id);
        Product product = slot.dispenseProduct(quantity);
        return product;
    }
}

/**
 * InnerVendingMachine
 */
interface VendingMachineState {
    void idle();

    void select(String id, int quantity);

    void order();

    void payment();

    void dispense();

    void cancel();
}

// default behaviour of each state
abstract class AbstractVendingMachineState implements VendingMachineState {

    public void idle() {
        System.out.println("Idle action is invalid");
        throw new IllegalStateException();
    }

    public void select(String id, int quantity) {
        System.out.println("Select action is invalid");
        throw new IllegalStateException();
    }

    public void order() {
        System.out.println("Order action is invalid");
        throw new IllegalStateException();
    }

    public void payment() {
        System.out.println("Payment action is invalid");
        throw new IllegalStateException();
    }

    public void dispense() {
        System.out.println("Dispense action is invalid");
        throw new IllegalStateException();
    }

    public void cancel() {
        System.out.println("Cancel action is invalid");
        throw new IllegalStateException();
    }
}

class IdleState extends AbstractVendingMachineState {
    private final VendingMachine machine;

    public IdleState(VendingMachine machine) {
        this.machine = machine;
    }

    public void select(String id, int quantity) {
        System.out.println("Idle state: selecting slot " + id + " with quantity " + quantity);
        // need to implement
        Inventory inv = machine.getInventory();
        if (inv.getSlot(id) == null) {
            System.out.println("Selection failed: slot " + id + " does not exist");
            return;
        }
        Slot slot = inv.getSlot(id);
        int availableQuantity = slot.getQuantity();
        if (availableQuantity < quantity) {
            System.out.println("Selection failed: requested quantity exceeds stock in slot " + id);
            return;
        }
        machine.setId(id);
        machine.setQty(quantity);
        machine.setState(machine.selectState);
        System.out.println("Selection accepted for slot " + id);
    };

    public void cancel() {
        System.out.println("Cancelling from idle state");
        // need to implement
        machine.setState(machine.idleState);

    };

}

class SelectState extends AbstractVendingMachineState {
    private final VendingMachine machine;

    public SelectState(VendingMachine machine) {
        this.machine = machine;
    }

    public void order() {
        System.out.println("Selection state: preparing order for slot " + machine.getId());
        // need to implement
        Inventory inv = machine.getInventory();
        Slot slot = inv.getSlot(machine.getId());
        Product prd = slot.getProduct();
        int selectedQuantity = machine.getQty();
        System.out.println("You have selected " + selectedQuantity + " " + prd.getName());

        machine.setState(machine.orderState);
        System.out.println("Order details are ready");
    };

    public void cancel() {
        System.out.println("Cancelling selected product");
        // need to implement
        machine.setState(machine.idleState);

    };

}

class OrderState extends AbstractVendingMachineState {
    private final VendingMachine machine;

    public OrderState(VendingMachine machine) {
        this.machine = machine;
    }

    public void select(String id, int newQuantity) {
        System.out.println("Updating order to slot " + id + " with quantity " + newQuantity);
        Inventory inv = machine.getInventory();
        Slot slot = inv.getSlot(id);
        int availableQuantity = slot.getQuantity();
        if (availableQuantity < newQuantity) {
            System.out.println("Order update failed: requested quantity exceeds available stock");
            return;
        }
        machine.setQty(newQuantity);
        machine.setState(machine.selectState);
        System.out.println("Order quantity updated");
        // OR
        // machine.select(id, newQuantity);
    };

    public void payment() {
        System.out.println("Order state: calculating total and proceeding to payment");
        Inventory inv = machine.getInventory();
        Slot slot = inv.getSlot(machine.getId());
        Product prd = slot.getProduct();
        int selectedQuantity = machine.getQty();
        System.out.println("Your total Price is " + prd.getPrice() * selectedQuantity);
        machine.setState(machine.paymentState);
        System.out.println("Order total calculated");

    };

    public void cancel() {
        System.out.println("Cancelling order");
        // need to implement
        machine.setState(machine.idleState);

    };
}

class PaymentState extends AbstractVendingMachineState {
    private final VendingMachine machine;

    public PaymentState(VendingMachine machine) {
        this.machine = machine;
    }

    public void dispense() {
        System.out.println("Payment state: dispensing selected products");
        // need to implement
        Inventory inv = machine.getInventory();
        String id = machine.getId();
        int qty = machine.getQty();
        Product prd = inv.dispenseProduct(id, qty);
        System.out.println("you product " + prd.getName() + "has been dispensed successfully");

        machine.setState(machine.dispenseState);
        System.out.println("Dispensing completed");

    };

    public void cancel() {
        System.out.println("Cancellation is not supported during payment");
        // need to implement
        throw new IllegalStateException();

    };

}

class DispenseState extends AbstractVendingMachineState {

    private final VendingMachine machine;

    public DispenseState(VendingMachine machine) {
        this.machine = machine;
    }

    public void idle() {
        System.out.println("Returning machine to idle state");
        machine.setState(machine.idleState);
    };

    public void select() {
        System.out.println("Starting a new selection");
        machine.setState(machine.selectState);

    };

    public void cancel() {
        System.out.println("Returning to idle state after cancellation");
        // need to implement
        machine.setState(machine.idleState);

    };

}

// class CancelState implements VendingMachineState {

// private final VendingMachine machine;

// CancelState(VendingMachine machine) {
// this.machine = machine;
// }

// public void idle() {
// throw new IllegalStateException();
// };

// public void select() {
// throw new IllegalStateException();

// };

// public void payment() {
// throw new IllegalStateException();
// };

// public void dispense() {
// throw new IllegalStateException();
// };

// public void cancel() {
// throw new IllegalStateException();

// };

// }

// this is like game class in snakeLadder, manage/coordinate the hole vending
// machine use only know abput this class not the internal claas, he only call
// this, it internallys manage all the things based on implementation
class VendingMachine {
    private VendingMachineState currentState;
    private Inventory inventory;
    private String id;
    private int qty;

    // singelton
    public final VendingMachineState idleState;
    public final VendingMachineState selectState;
    public final VendingMachineState orderState;
    public final VendingMachineState paymentState;
    public final VendingMachineState dispenseState;

    public VendingMachine(Inventory inventory) {
        System.out.println("Creating vending machine");
        this.inventory = inventory;

        this.idleState = new IdleState(this);
        this.selectState = new SelectState(this);
        this.orderState = new OrderState(this);
        this.paymentState = new PaymentState(this);
        this.dispenseState = new DispenseState(this);

        this.currentState = this.idleState;
    }

    public void setState(VendingMachineState state) {
        System.out.println("Changing vending machine state to " + state.getClass().getSimpleName());
        this.currentState = state;

    }

    public VendingMachineState getCurrentState() {
        return currentState;
    }

    public Inventory getInventory() {
        return inventory;
    }

    // Public API for vending-machine actions. Delegate to the current state so
    // each state can allow or reject the action based on the current workflow step.
    // this methods are needed here as we dont have access of currentState in main
    // class and we always have to call next state using currentState only to check
    // if next state is a valid state from current state
    public void select(String id, int qty) {
        System.out.println("Vending machine received selection request for slot " + id);
        currentState.select(id, qty);
    }

    public void order() {
        System.out.println("Vending machine received order request");
        currentState.order();
    }

    public void payment() {
        System.out.println("Vending machine received payment request");
        currentState.payment();
    }

    public void dispense() {
        System.out.println("Vending machine received dispense request");
        currentState.dispense();
    }

    public void idle() {
        System.out.println("Vending machine received idle request");
        currentState.idle();
    }

    public void setId(String id) {
        System.out.println("Setting selected slot id to " + id);
        this.id = id;
    }

    public void setQty(int qty) {
        System.out.println("Setting selected quantity to " + qty);
        this.qty = qty;
    }

    public String getId() {
        return id;
    }

    public int getQty() {
        return qty;
    }
}

public class VendingMachineWithSingelton {

    public static void main(String[] args) {
        System.out.println("Starting vending machine demo");
        System.out.println("---------------------------------------------------------------------------");

        Product p1 = new Product("Chips", "p1", 20);
        Product p2 = new Product("Namkeen", "p2", 50);
        Product p3 = new Product("Biscuit", "p3", 10);
        Product p4 = new Product("Juice", "p4", 40);

        Slot s1 = new Slot("s1", "s1", 20);
        Slot s2 = new Slot("s2", "s2", 20);
        Slot s3 = new Slot("s3", "s3", 20);
        Slot s4 = new Slot("s4", "s4", 20);
        System.out.println("---------------------------------------------------------------------------");

        s1.addProduct(p1, 10);
        s2.addProduct(p2, 10);
        s3.addProduct(p3, 10);
        s4.addProduct(p4, 10);
        System.out.println("---------------------------------------------------------------------------");

        Inventory inv = new Inventory();
        inv.addSlot(s1);
        inv.addSlot(s2);
        inv.addSlot(s3);
        inv.addSlot(s4);
        System.out.println("---------------------------------------------------------------------------");

        VendingMachine vm = new VendingMachine(inv);
        System.out.println("Running vending machine");

        vm.select("s2", 5);
        System.out.println("---------------------------------------------------------------------------");

        vm.order();
        System.out.println("---------------------------------------------------------------------------");

        vm.select("s2", 2);
        System.out.println("---------------------------------------------------------------------------");

        vm.order();
        System.out.println("---------------------------------------------------------------------------");

        vm.payment();
        System.out.println("---------------------------------------------------------------------------");

        vm.dispense();
        System.out.println("---------------------------------------------------------------------------");

        vm.idle();
        System.out.println("---------------------------------------------------------------------------");
    }
}