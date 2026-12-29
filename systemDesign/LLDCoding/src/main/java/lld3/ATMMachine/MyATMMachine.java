
package main.java.lld3.ATMMachine;
/* 
 functional requirement
 -> User should be able to insert card
 -> User should be able to enter and validate pin 
 -> wong pin should ask to enter the pin again
 -> User should be able to dispense money
 -> User should be able to check balance
 -> User should be able to cancel before cash is dispensed, and card will be ejected
 -> Atm should validate note Denominations, means if it has 100 and 500 rs notes, transaction of 110 should be rejected

 Non fun ctional requirement
 -> code should be extensible
 -> Thread safety is not required here I believe

 */

import java.util.HashMap;
import java.util.Map;

/*
 User will have a card with name and card number and pin
 An account will be linked to the card
 There will be an ATM machine
 User will insert the card
 User will enter pin
 Pin validation will happen
 User will enter the amount
 Amount validation will happen
 Dispense money and deduct money from account
 Eject card
 User can be able to check balance
 User should be able to cancel 
 */

/*
Assumptions to make our code simple
-> balance is integer

*/

class Account {
    private final String name;
    private final String number;
    private int balance = 0;

    public Account(String name, String number, int balance) {
        this.name = name;
        this.number = number;
        this.balance = balance;
    }

    public int getBalance() {
        return balance;
    }

    public String getName() {
        return name;
    }

    public String getNumber() {
        return number;
    }

    public void setBalance(int balance) {
        this.balance += balance;
    }

    public void deductMoney(int amount) {
        this.balance -= amount;
    }

}

class Card {
    private final String cardNumber;
    private final int pin;
    private final Account account;

    public Card(String cardNumber, int pin, Account account) {
        this.cardNumber = cardNumber;
        this.pin = pin;
        this.account = account;
    }

    public Account getAccount() {
        return account;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public int getPin() {
        return pin;
    }

    public boolean validatePIN(int pin) {
        return this.pin == pin;
    }

}

// state - Idle, cardInsertedState, AuthenticatedState, cashDispenseState,

interface ATMState {
    void insertcard(Card card);

    void enterPin(int pin);

    void enterAmount(int amount);

    void dispense();

    void cancel();

}

class IdleState implements ATMState {

    private final ATMMachine atmMachine;

    public IdleState(ATMMachine atmMachine) {
        this.atmMachine = atmMachine;
    }

    public void insertcard(Card card) {
        // can perform card validation before setting
        this.atmMachine.setCard(card);
        System.out.println("card inserted");
        atmMachine.updateState(new CardInsertedState(atmMachine));
    }

    public void enterPin(int pin) {
        throw new IllegalStateException("enter card first");

    }

    public void enterAmount(int amount) {
        throw new IllegalStateException("enter card first");

    }

    public void dispense() {
        throw new IllegalStateException("enter card first");

    }

    public void cancel() {
        throw new IllegalStateException("Already at idle statet");

    }

}

class CardInsertedState implements ATMState {

    private final ATMMachine atmMachine;

    public CardInsertedState(ATMMachine atmMachine) {
        this.atmMachine = atmMachine;
    }

    public void insertcard(Card card) {
        throw new IllegalStateException("card already inserted");

    }

    public void enterPin(int pin) {

        boolean isPinValid = atmMachine.getCard().validatePIN(pin);
        if (!isPinValid) {
            // exception or console??
            throw new IllegalStateException("Invalid pin");
        }

        System.out.println("PIN validated");
        atmMachine.updateState(new AuthenticatedState(atmMachine));

    }

    public void enterAmount(int amount) {
        throw new IllegalStateException("enter pin");

    }

    public void dispense() {
        throw new IllegalStateException("enter pin");

    }

    public void cancel() {
        atmMachine.updateState(new IdleState(atmMachine));

    }

}

class AuthenticatedState implements ATMState {

    private final ATMMachine atmMachine;

    public AuthenticatedState(ATMMachine atmMachine) {
        this.atmMachine = atmMachine;
    }

    public void insertcard(Card card) {
        throw new IllegalStateException("card already inserted");

    }

    public void enterPin(int pin) {
        throw new IllegalStateException("pin is already entered");

    }

    public void enterAmount(int amount) {

        Card card = atmMachine.getCard();
        Account act = card.getAccount();
        int availableBalance = act.getBalance();
        int ATMMoney = atmMachine.getTotalMoney();

        if (amount > ATMMoney) {
            throw new IllegalStateException("Money not available");
        }
        if (availableBalance < amount) {
            throw new IllegalStateException("Insufficient Balance");
        }

        Denominations denominations = atmMachine.getDenominations();
        HashMap<Integer, Integer> notesToDispense = denominations.checkDenominations(atmMachine.getNotesMap(), amount);
        // will perform the note demonition logic here,
        // if amount is possible,

    }

    public void dispense() {

    }

    public void cancel() {

    }

}

class CashDispenseState implements ATMState {

    public void insertcard(Card card) {

    }

    public void enterPin(int pin) {

    }

    public void enterAmount(int amount) {

    }

    public void dispense() {

    }

    public void cancel() {

    }
}

/**
 * InnerMyATMMachine
 */
/**
 * InnerMyATMMachine
 */

interface Denominations {
    HashMap<Integer, Integer> checkDenominations(HashMap<Integer, Integer> notesMap, int amount);

}

class BiggerFirst implements Denominations {

    public HashMap<Integer, Integer> checkDenominations(HashMap<Integer, Integer> notesMap, int amount) {

        return new HashMap<>();
    }
}

enum DenominationsStrategy {
    BIGGERFIRST
}

class DenominationsFactory {
    public Denominations getDenominationsStrategy(DenominationsStrategy strategy) {
        switch (strategy) {
            case BIGGERFIRST:
                return new BiggerFirst();

            default:
                throw new IllegalStateException("No such strategy exist");
        }

    }
}

class ATMMachine {

    private Card card;
    private final String id;
    private ATMState currentState;
    private final HashMap<Integer, Integer> notesMap;
    private int totalMoney = 0;
    private Denominations denominations;

    public ATMMachine(String id, HashMap<Integer, Integer> notesHashMap, Denominations denominations) {
        this.id = id;
        this.currentState = new IdleState(this);
        this.notesMap = notesHashMap;
        this.setTotalMoney();
        this.denominations = denominations;

    }

    private void setTotalMoney() {
        for (Map.Entry<Integer, Integer> entry : notesMap.entrySet()) {
            totalMoney += entry.getKey() * entry.getValue();
        }
    }

    public int getTotalMoney() {
        return totalMoney;
    }

    public Denominations getDenominations() {
        return denominations;
    }

    public HashMap<Integer, Integer> getNotesMap() {
        return notesMap;
    }

    public void updateState(ATMState state) {
        this.currentState = state;
    }

    public void insertcard(Card card) {
        this.currentState.insertcard(card);

    }

    public void enterPin(int pin) {
        this.currentState.enterPin(pin);

    }

    public void enterAmount(int amount) {
        this.currentState.enterAmount(amount);

    }

    public void dispense() {
        this.currentState.dispense();

    }

    public void cancel() {
        this.currentState.cancel();

    }

    public void setCard(Card card) {
        this.card = card;
    }

    public Card getCard() {
        return card;
    }
}

public class MyATMMachine {
    public static void main(String[] args) {
        System.out.println("hello");
    }

}