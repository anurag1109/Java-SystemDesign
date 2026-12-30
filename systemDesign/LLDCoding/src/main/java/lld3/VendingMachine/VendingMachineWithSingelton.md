# Vending Machine (state design walkthrough)

This guide is about [`VendingMachineWithSingelton.java`](VendingMachineWithSingelton.java). The spelling `Singelton` is the spelling used by the source file and class.

## The key clarification: what is “singleton” here?

The file does **not** implement the Singleton design pattern for `VendingMachine`. There is no static `getInstance()`, no static instance field, and the constructor is public. `main` creates a vending machine with `new VendingMachine(inv)`.

What the constructor does is create one instance of each state and keep those instances in `final` fields on that particular machine:

```java
this.idleState = new IdleState(this);
this.selectState = new SelectState(this);
this.orderState = new OrderState(this);
this.paymentState = new PaymentState(this);
this.dispenseState = new DispenseState(this);
this.currentState = this.idleState;
```

Those are **one state object per state per vending machine**. The state objects are reused when the machine moves back and forth. They are not one global state object shared by every machine. This is a state-pattern implementation with cached state instances; calling it “singleton” can be misleading.

## 1. Problem Understanding

The code models a vending machine that stores products in slots. A customer selects one slot and a quantity, prepares an order, advances through payment, dispenses the chosen quantity, and returns the machine to idle. Different actions are legal at different points in that process.

The central design problem is not only “how to store products.” It is “how to make the same user action behave differently depending on the machine’s current step.” For example, `payment()` is meaningful in an order, but should be rejected while the machine is idle.

### Requirements represented by the code

| Type | Requirement / assumption |
| --- | --- |
| Functional | Store products and slots in an inventory. |
| Functional | Select an existing slot and ensure requested stock is available. |
| Functional | Prepare an order, calculate total, and proceed through payment. |
| Functional | Dispense the selected quantity and announce the result. |
| Functional | Reject operations that are invalid for the current state. |
| Assumption | One selected slot per transaction. |
| Assumption | Payment is represented as a state transition; no real payment provider is implemented. |
| Assumption | The demo uses one machine and two-stage selection/order actions. |

## 2. Requirement Analysis

Break the problem into concepts and responsibilities:

1. **Product facts:** name, id, price → `Product`.
2. **Stock location:** slot id, capacity, its product, and quantity → `Slot`.
3. **Lookup and stock access:** find a slot by id and dispense from it → `Inventory`.
4. **Transaction context:** remember inventory, selected slot id, quantity, and current step → `VendingMachine`.
5. **Step-dependent behavior:** determine what `select`, `order`, `payment`, `dispense`, and `cancel` mean in each step → `VendingMachineState` and its implementations.
6. **Startup/demo:** build products, slots, inventory, and machine, then invoke actions → `main`.

When identifying classes, look for nouns that own data (`Product`, `Slot`) and concepts with rules that change over time (`VendingMachine`, its states). Do not create a state class for every phrase in the use case automatically; create one when the legal operations or their effects differ in that phase.

## 3. Design Thinking & Approach

An experienced designer asks what can happen before deciding how to represent it. The crucial questions here are:

- Which actions are valid while idle, selected, ordering, paying, or dispensing?
- When does a selection become committed to the transaction?
- What information must survive a state change (slot id and quantity)?
- What should happen on cancellation, invalid input, or out-of-stock selection?
- Does payment mean “user says paid,” “money accepted,” or “payment provider confirmed”?
- Can more than one customer operate the same machine at once?

The State pattern is appropriate when an object has a finite set of modes and the same request needs different behavior in each mode. Rather than writing one large method with many checks like `if (state == IDLE) ... else if (...)`, the context forwards the operation to its current state object. Each state contains the behavior allowed in that mode and chooses the next state.

Think of `VendingMachine` as the **context**: it owns the current state and transaction data. `IdleState`, `SelectState`, etc. are **state objects**: they implement the same operations but decide differently. The state objects keep a reference to the context so they can validate and update the machine.

### State pattern in one tiny example

```text
machine.order()
   └─ currentState.order()
        ├─ if currentState is IdleState: inherited invalid-operation exception
        ├─ if currentState is SelectState: prepare order, then move to OrderState
        └─ if currentState is OrderState: inherited invalid-operation exception
```

`VendingMachine.order()` does not decide what “order” means. It delegates. The active state decides.

## 4. Class-by-Class Explanation

### `Product`

Stores immutable `name`, `id`, and integer `price`. The fields are `private final`, so product identity and price cannot be changed after construction. Getters expose the values. It does not own stock because stock belongs to a slot. Without it, product details would be duplicated in inventory/slot structures.

### `Slot`

Represents a physical stock location. It stores slot name/id, capacity, the product reference, and current quantity. `addProduct` updates quantity if the capacity allows it. `dispenseProduct` subtracts the requested amount and returns the product.

The class is the right owner for quantity because the quantity describes stock at this particular location. However, current validation is incomplete: `addProduct` does not reject negative or zero quantity and does not verify that the new product matches the product already stored. `dispenseProduct` does not check available quantity, so misuse can make stock negative.

### `Inventory`

Owns a `HashMap<String, Slot>` keyed by slot id. `addSlot` rejects duplicate ids; `getSlot` performs lookup; `dispenseProduct` finds the slot and delegates the stock reduction to it. This makes inventory the lookup boundary, while the slot owns its own quantity.

`map` could be `private final Map<String, Slot>`: callers only need the interface, and the reference does not need to be reassigned. `dispenseProduct` should handle a missing id instead of dereferencing `null`.

### `VendingMachineState`

Defines the operations that can be sent to the machine: `idle`, `select(id, quantity)`, `order`, `payment`, `dispense`, and `cancel`. Every state has the same surface API so `VendingMachine` can delegate without knowing the concrete state type.

This interface is the core abstraction of the State pattern. It is not a data model of the current state; each implementing object supplies behavior.

### `AbstractVendingMachineState`

Provides default implementations for all operations. Each default prints an invalid-action message and throws `IllegalStateException`. Concrete states override only actions they support.

Why useful: without the base class, each state would need to repeat the same exception methods for every disallowed operation. Trade-off: the interface plus abstract class is more ceremony, and printing inside the default behavior mixes policy with output. Also, the base class prints before throwing, so callers cannot choose how errors are presented.

### Concrete state classes

Each concrete state holds `private final VendingMachine machine`. This reference is how the state reads transaction/inventory data and asks the context to move to another state.

| State | Implemented behavior | Typical transition |
| --- | --- | --- |
| `IdleState` | `select` validates slot and stock, stores id/quantity | Idle → Select |
| `SelectState` | `order` displays selected product and quantity | Select → Order |
| `OrderState` | `payment` calculates total; `select` attempts to revise quantity; `cancel` | Order → Payment, or back to Select/Idle |
| `PaymentState` | `dispense` removes stock; `cancel` rejects | Payment → Dispense |
| `DispenseState` | `idle` returns machine to idle; `cancel` also returns idle | Dispense → Idle |

`DispenseState.select()` is a parameterless method and therefore does **not** override `VendingMachineState.select(String, int)`. It is an unrelated overload, so a call through `machine.select(id, qty)` while in `DispenseState` uses the inherited default implementation and throws. This likely indicates an incomplete/mistyped method.

### `VendingMachine`

This is the context in the State pattern. It stores inventory, current state, and transaction data (`id`, `qty`). Its public operation methods forward calls to `currentState`; for example, `payment()` invokes `currentState.payment()`.

It also owns five `final` state references. These are initialized once in its constructor and then reused. `setState` changes which one is active. The getters/setters expose context data to the states; they are public even though most are internal collaboration points, which makes invariants easier to bypass than necessary.

### `VendingMachineWithSingelton.main`

Creates four products and four slots, loads ten items into each slot, inserts slots into inventory, creates one machine, and invokes a demonstration sequence. The demo selects slot `s2` with quantity 5, prepares the order, changes quantity to 2, prepares again, proceeds to payment, dispenses, then returns to idle.

## 5. Code Explanation: State Mechanics and Other Important Methods

### State construction and activation

In `VendingMachine` constructor, all state objects are created with `this` as their context. `currentState` starts as `idleState`. This makes the initial state explicit and means the machine always has a state after construction.

The state object itself is not copied into the machine when a request arrives. `setState` just changes the `currentState` reference. The old state object remains available in its final field and can become active again later.

### Public delegation methods

```java
public void select(String id, int qty) {
    currentState.select(id, qty);
}
```

The same shape is used for `order`, `payment`, `dispense`, and `idle`. This is the defining delegation step: callers speak to the machine, while the current state supplies the behavior. The machine’s public API remains stable while behavior varies.

### `IdleState.select`

It looks up the slot, rejects a missing slot, checks available quantity, saves the selected slot id and requested quantity on the machine, and changes state to `selectState`. Selection state is stored on the context because later state objects need to use it.

The method returns normally after an invalid selection instead of throwing or returning a result. Thus the caller cannot programmatically distinguish success except by observing output or state. A result type/boolean would be clearer for a real API.

### `SelectState.order`

It uses the saved id to find the slot, gets its product, prints selected quantity/product, and moves to `orderState`. The board-equivalent principle is: state behavior uses context data established by an earlier transition.

### `OrderState.select`

This method tries to update the order quantity, but it looks up the slot using the supplied `id` and then only stores `newQuantity`; it never stores the new id. It also does not check whether `inv.getSlot(id)` returned `null` before calling `getQuantity()`. If the new id differs from the previous selection, subsequent payment still uses the previous id. The demo uses the same `s2`, so that defect is hidden.

### `OrderState.payment`

Reads the current slot and quantity, computes `price * quantity`, prints the total, and transitions to `paymentState`. This code does **not** process or verify payment. It treats calling `payment()` as if payment succeeded. A real design would introduce payment authorization/status and transition only after a successful result.

### `PaymentState.dispense`

Gets the selected id and quantity, asks inventory to dispense, prints success, and sets state to `dispenseState`. The physical stock decrement happens before entering `DispenseState`. So despite the name, the state is a post-dispense phase, and `dispense()` is the method that performs the actual dispense while the machine is still in `PaymentState`.

### `DispenseState`

`idle()` transitions to idle. `cancel()` also transitions to idle. There is no reset of `id` or `qty`; a later successful selection overwrites them, but stale transaction data remains in between. The `select()` overload described above does not match the interface.

### `switchTurn`-style distinction

Unlike the Tic Tac Toe example, this machine’s next step is not computed by a generic index increment. Each concrete state explicitly chooses the next state. This is valuable when transitions are not a simple cycle: e.g. selection can be rejected, cancelled, or revised.

## 6. OOP Concepts & SOLID Principles

### OOP concepts

- **Encapsulation:** Product fields and inventory map are private. Machine transaction state is private. Operations are exposed through methods. The public setters/getters on `VendingMachine` weaken this boundary because any caller can set an arbitrary id/quantity/state.
- **Abstraction:** `VendingMachineState` describes available operations without exposing each state’s implementation. Clients call `VendingMachine` methods rather than state-specific methods.
- **Inheritance:** Each concrete state extends `AbstractVendingMachineState`; this is implementation inheritance to reuse invalid-operation behavior.
- **Polymorphism:** `currentState` is typed as `VendingMachineState`. At runtime, `currentState.payment()` dispatches to the active implementation (or inherited default). This is the main object-oriented mechanism behind the pattern.

### SOLID

- **Single Responsibility:** `Product`, `Slot`, and `Inventory` have fairly clear responsibilities. `VendingMachine` coordinates and stores transaction data. State methods both implement business behavior and print messages; output could be separated if multiple interfaces are required.
- **Open/Closed:** Adding a new state can preserve the machine API, but new operations require editing the state interface and every implementation/default. New transition rules require changes to state classes. The design is extensible along state behavior, but not completely change-proof.
- **Liskov Substitution:** Each state is intended to be usable wherever `VendingMachineState` is expected. The `DispenseState.select()` overload does not fulfill the intended interface-specific behavior; inherited behavior still works, but the method is misleading and likely a bug.
- **Interface Segregation:** Every state interface includes every operation, even those invalid in most states. The abstract base class absorbs repetitive rejection behavior. For a state machine, a uniform event interface is often practical; alternative event-specific interfaces would complicate dispatch.
- **Dependency Inversion:** `VendingMachine` depends on the `VendingMachineState` abstraction for its active state. But state implementations depend on the concrete `VendingMachine` context, and the context creates concrete states. This is a common, simple State pattern arrangement, though construction is tightly coupled. A factory can help only if state creation varies.

## 7. Design Patterns

### State pattern: present

The roles map as follows:

| Pattern role | Code |
| --- | --- |
| Context | `VendingMachine` |
| State abstraction | `VendingMachineState` |
| Default state behavior | `AbstractVendingMachineState` |
| Concrete states | `IdleState`, `SelectState`, `OrderState`, `PaymentState`, `DispenseState` |
| State transition | `machine.setState(...)` in a concrete state |

The benefit is that state-specific rules are distributed by phase instead of becoming a large conditional inside every machine operation. The machine delegates and the current state decides.

### Singleton pattern: absent

Despite the filename and comment `// singelton`, there is no Singleton implementation for the machine. Also, the state objects are not global singletons. They are cached once on a machine. This is often a better choice because each state has a reference to its owning machine; a globally shared state object with a mutable machine reference could accidentally cross-contaminate machines.

No additional pattern is necessary yet. A payment gateway abstraction or repository could be introduced for real payment/persistence requirements, but those are integration boundaries rather than reasons to force patterns into this demo.

## 8. Class Relationships & UML

```mermaid
classDiagram
    class VendingMachineWithSingelton {
        +main(String[] args)
    }
    class Product {
        -String name
        -String id
        -int price
    }
    class Slot {
        -String slotName
        -String slotId
        -int capacity
        -Product product
        -int quantity
        +addProduct(Product, int) boolean
        +dispenseProduct(int) Product
    }
    class Inventory {
        -HashMap map
        +addSlot(Slot) boolean
        +getSlot(String) Slot
        +dispenseProduct(String, int) Product
    }
    class VendingMachine {
        -VendingMachineState currentState
        -Inventory inventory
        -String id
        -int qty
        +select(String, int) void
        +order() void
        +payment() void
        +dispense() void
        +idle() void
    }
    class VendingMachineState {
        <<interface>>
    }
    class AbstractVendingMachineState
    class IdleState
    class SelectState
    class OrderState
    class PaymentState
    class DispenseState
    Slot --> Product : holds
    Inventory o-- Slot : indexes slots
    VendingMachine *-- Inventory : holds
    VendingMachine --> VendingMachineState : current state
    VendingMachineState <|.. AbstractVendingMachineState
    AbstractVendingMachineState <|-- IdleState
    AbstractVendingMachineState <|-- SelectState
    AbstractVendingMachineState <|-- OrderState
    AbstractVendingMachineState <|-- PaymentState
    AbstractVendingMachineState <|-- DispenseState
    IdleState --> VendingMachine : context reference
    SelectState --> VendingMachine : context reference
    OrderState --> VendingMachine : context reference
    PaymentState --> VendingMachine : context reference
    DispenseState --> VendingMachine : context reference
```

The machine owns an inventory reference and one current-state reference. Every concrete state has a back-reference to the context. Inventory indexes slots; a slot holds a product. State changes are associations changing at runtime, not inheritance between states.

## 9. Execution Flow: Actual Demo

The calls in `main` produce this path:

```text
IdleState
  -- select("s2", 5) --> SelectState
  -- order() ---------> OrderState
  -- select("s2", 2) --> SelectState
  -- order() ---------> OrderState
  -- payment() -------> PaymentState
  -- dispense() ------> DispenseState
  -- idle() ----------> IdleState
```

Step by step:

1. `main` creates four `Product`s and four `Slot`s, adds stock, and registers slots in `Inventory`.
2. `new VendingMachine(inv)` creates the five state objects, each holding the new machine as its context, then sets `currentState` to `idleState`.
3. `vm.select("s2", 5)` delegates to `IdleState.select`. It confirms slot exists and has 10 available, stores `id="s2"` and `qty=5`, then sets `selectState`.
4. `vm.order()` delegates to `SelectState.order`. It reads the saved slot and quantity, prints Namkeen and 5, then sets `orderState`.
5. `vm.select("s2", 2)` now delegates to `OrderState.select`. It confirms the slot has enough stock and updates quantity to 2. It moves to `selectState`; the id stays `s2` in this demo.
6. `vm.order()` prepares the revised order and moves to `orderState` again.
7. `vm.payment()` calculates `50 * 2 = 100`, prints the total, and sets `paymentState`. No external or actual payment confirmation occurs.
8. `vm.dispense()` delegates to `PaymentState.dispense`. Inventory finds `s2`, slot quantity drops from 10 to 8, and the product is printed as dispensed. Then current state becomes `dispenseState`.
9. `vm.idle()` delegates to `DispenseState.idle`, returning the machine to `idleState`.

The critical mental model: **the machine’s public call is forwarded to whichever state reference is active at that moment**. The call sequence does not directly call `IdleState` or `OrderState` from `main`.

## 10. Design Alternatives & Trade-offs

| Decision | Current design | Alternative and trade-off |
| --- | --- | --- |
| State behavior | One class per state | A single class with a state enum and `switch` can be simpler for very small flows, but conditional logic grows and mixes rules. State objects are clearer when behavior is substantial or changing. |
| State object lifetime | One cached instance per machine | Create a new state object on every transition. Simpler fields/no pre-created references, but more allocations and repeated constructors. Here caching is easy because state objects are stateless except for their machine reference. |
| Context reference in states | Each state stores `VendingMachine` | Pass context into every method. That avoids a persistent back-reference but makes every operation signature noisy. |
| Invalid operation | Base class prints and throws | Return a result/error value or use domain-specific exceptions. Returning results is easier for UIs/APIs; throwing is concise for an invalid command in a demo. |
| Transaction storage | `id` and `qty` fields directly on machine | A `Transaction`/`Order` object can group selected slot, quantity, total, and payment status as the process grows. |
| Payment | `payment()` means payment is complete | Inject a payment service and model pending/success/failure. More realistic but requires defining payment lifecycle and failure handling. |

## 11. Extensibility & Future Requirements

- **More products or slots:** `Inventory` already maps ids to slots; it can grow without changing state logic.
- **More states:** Add a `VendingMachineState` implementation and transition to it where the flow requires. Keep transitions explicit and ensure every interface operation has intentional behavior.
- **Real payment:** Add a payment service that returns an authorization result. A payment-pending state could call the service; transition to dispense only on success. Refund/cancel behavior should be based on payment status.
- **Multiple machines:** Current cached state instances are per machine, which keeps their back-references isolated. Do not make these state instances static global objects while they retain a machine field.
- **Concurrent users:** Current `id` and `qty` are single shared transaction fields. Two users would overwrite each other’s selections. Use a transaction/session object per customer and synchronization/locking for inventory and physical dispensing.
- **Partial dispense:** Model actual dispensed quantity and failure results. Inventory should decrement only what is physically released, and payment/refund logic should reconcile the remainder.
- **Alternate UI:** Move `System.out` and input concerns behind a UI/controller boundary. Keep state decisions callable without printing directly.

## 12. Interview Perspective

### “Explain how your State pattern works.”

`VendingMachine` is the context and stores `currentState`. Each public operation forwards to that state. The state implementation validates whether the operation is legal and can call `setState` on the context to make the next behavior active. For example, `IdleState.select` saves a valid selection and transitions to `SelectState`; `SelectState.order` prepares the order and transitions to `OrderState`.

### “Why not just use an enum and if/else?”

For a small, stable flow an enum plus switch is valid and may use fewer classes. The State pattern is useful when each mode has enough distinct behavior that a conditional would become large or repeatedly duplicated. Here, the state classes make invalid operations and transitions visible by phase, but the design is more verbose.

### “Where is the Singleton?”

There is no Singleton pattern in this file. The machine has a public constructor and is instantiated with `new`. It constructs one reusable instance of each state for itself. Those state instances are per-machine, not global singletons.

### “Why does each state know the machine?”

The state needs access to inventory and transaction data and needs to request transitions. Holding a context reference is a common State-pattern design. It does mean the state implementation is coupled to the concrete context; if multiple contexts needed the same state logic, a narrower context interface could be considered.

### “What is the biggest correctness issue?”

The order update path does not save the incoming slot id and can dereference a missing slot. Payment is only a printed total and state transition, not a real payment result. Also `Slot.dispenseProduct` can subtract beyond available stock if called incorrectly.

### “How would you test it?”

Test transitions and outcomes: valid selection moves from idle to select; invalid slot does not proceed; insufficient stock is rejected; only order state allows payment; dispensing decreases the right slot’s stock; cancellation returns to idle; calls invalid for a state fail predictably. To make this straightforward, avoid asserting console text as the only signal and return outcomes or expose a small read-only state/status API.

## 13. Code Improvements

Suggestions below are not present in the current code.

### Correct the order update and null handling

The current method validates a requested slot but never stores its id. If changing slots is allowed, update both id and quantity. If changing only quantity is intended, remove the id parameter and use the existing selection.

```java
public void select(String id, int newQuantity) {
    Slot slot = machine.getInventory().getSlot(id);
    if (slot == null) {
        throw new IllegalArgumentException("Unknown slot: " + id);
    }
    if (newQuantity <= 0 || slot.getQuantity() < newQuantity) {
        throw new IllegalArgumentException("Invalid quantity");
    }
    machine.setId(id);
    machine.setQty(newQuantity);
    machine.setState(machine.selectState);
}
```

### Fix the `DispenseState` method signature

Current `public void select()` does not override the interface’s `select(String, int)`. If selection should be invalid while dispensing, remove the no-argument method and let the inherited default throw, or override the correct method to provide a clearer message:

```java
@Override
public void select(String id, int quantity) {
    throw new IllegalStateException("Cannot select while dispensing");
}
```

### Validate stock mutation at the owner

Make `Slot` defend its own invariant so every caller is safe:

```java
Product dispenseProduct(int quantity) {
    if (quantity <= 0 || quantity > this.quantity) {
        throw new IllegalArgumentException("Invalid dispense quantity");
    }
    this.quantity -= quantity;
    return product;
}
```

Likewise, reject invalid quantities in `addProduct`, and verify that additions to an already-loaded slot use the same product.

### Group transaction data

As more transaction fields arrive, replace separate `id` and `qty` fields with an `Order` object. Then states receive a coherent transaction rather than manipulating unrelated setters. This also gives a natural place for a total and payment status.

### Make the “singleton” naming honest

Rename the file/class to `VendingMachineWithStatePattern` (or similar) if the intent is to teach State. If the intent truly is one machine per process, implement a proper Singleton deliberately—but for tests, multiple machines, and multi-user scenarios, constructor injection is usually more useful. Do not turn the state instances into static globals while they point to a machine.

## 14. Key Learnings

- In the State pattern, the context delegates to its active state; the active object changes the meaning of requests.
- A state object represents behavior for a mode, not necessarily the data of a transaction.
- Store transaction data in the context (or an order object) so it survives state transitions.
- State transitions should be explicit and tied to successful actions.
- “One object per state per machine” is cached state construction, not the Singleton pattern.
- A class name/comment is not proof of a design pattern; verify the structure and behavior.
- Let the object that owns an invariant validate it. `Slot` should prevent invalid stock quantities even if a caller makes a mistake.
- This implementation is a useful State-pattern exercise, while its payment and dispense phases are simplified and a few transition/input paths need correction before production use.
