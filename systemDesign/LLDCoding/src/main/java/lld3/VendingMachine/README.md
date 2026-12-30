Unlike the Tic Tac Toe example, this machine’s next step is not computed by a generic index increment. Each concrete state explicitly chooses the next state. This is valuable when transitions are not a simple cycle: e.g. selection can be rejected, cancelled, or revised.

### “Explain how your State pattern works.”

`VendingMachine` is the context and stores `currentState`. Each public operation forwards to that state. The state implementation validates whether the operation is legal and can call `setState` on the context to make the next behavior active. For example, `IdleState.select` saves a valid selection and transitions to `SelectState`; `SelectState.order` prepares the order and transitions to `OrderState`.

### “Why does each state know the machine?”

The state needs access to inventory and transaction data and needs to request transitions. Holding a context reference is a common State-pattern design. It does mean the state implementation is coupled to the concrete context; if multiple contexts needed the same state logic, a narrower context interface could be considered.

