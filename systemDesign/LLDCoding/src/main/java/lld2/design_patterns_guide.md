# Design Patterns Cheat Sheet & Decision Guide

# Introduction

Design Patterns are reusable solutions to common software design problems.

They help you:
- Write scalable code
- Reduce tight coupling
- Improve maintainability
- Reuse proven architecture ideas
- Make communication easier between developers

---

# How to Decide Which Pattern to Use

Always ask these questions:

## 1. What problem am I solving?

- Creating objects?
→ Use **Creational Patterns**

- Managing object structure?
→ Use **Structural Patterns**

- Managing communication/behavior?
→ Use **Behavioral Patterns**

---

# CREATIONAL DESIGN PATTERNS

These patterns deal with OBJECT CREATION.

Use them when object creation becomes complex.

---

# 1. Singleton Pattern

## Purpose
Ensure only ONE instance of a class exists.

## Use When
- One shared database connection
- Logger service
- Config manager
- Cache manager

## Real Example
```java
DatabaseConnection.getInstance()
```

## Signs You Need It
- You keep creating same object again and again
- You need global shared state

## Avoid When
- Multiple instances are required
- Unit testing becomes difficult

---

# 2. Factory Pattern

## Purpose
Create objects without exposing creation logic.

## Use When
You have multiple object types.

## Real Example
```java
VehicleFactory.create("car")
VehicleFactory.create("bike")
```

## Use Cases
- Payment gateways
- Notification systems
- UI themes
- Database drivers

## Signs You Need It
- Too many if-else for object creation
- Object type decided at runtime

## Example
```java
if(type.equals("email"))
   return new EmailNotification();

if(type.equals("sms"))
   return new SMSNotification();
```

Replace with Factory.

---

# 3. Builder Pattern

## Purpose
Create complex objects step-by-step.

## Use When
Object has many optional fields.

## Real Example
```java
new UserBuilder()
   .setName("Anurag")
   .setAge(25)
   .build();
```

## Use Cases
- User profile creation
- HTTP request builders
- Pizza ordering
- Query builders

## Signs You Need It
- Constructor has too many parameters
- Too many overloaded constructors

---

# 4. Prototype Pattern

## Purpose
Clone existing objects instead of creating from scratch.

## Use When
Object creation is expensive.

## Use Cases
- Game development
- Graphics editors
- Templates

## Signs You Need It
- Repeated object initialization cost is high

---

# 5. Object Pool Pattern

## Purpose
Reuse objects instead of creating/destroying repeatedly.

## Use When
Object creation is expensive.

## Real Examples
- Database connection pool
- Thread pool

## Signs You Need It
- Performance issues due to object creation

---

# 6. Registry Pattern

## Purpose
Store reusable shared objects centrally.

## Use Cases
- Service registry
- Plugin systems

---

# STRUCTURAL DESIGN PATTERNS

These patterns organize classes and objects.

---

# 1. Adapter Pattern

## Purpose
Convert one interface into another.

## Use When
Two incompatible systems need to communicate.

## Real Example
```java
Mobile Charger Adapter
```

## Software Example
- Third-party API integration
- Legacy system integration

## Signs You Need It
- Existing class has incompatible interface

---

# 2. Decorator Pattern

## Purpose
Add new functionality dynamically.

## Use When
You want to extend behavior without modifying code.

## Real Example
Coffee:
- Simple coffee
- Milk coffee
- Chocolate coffee

## Signs You Need It
- Too many subclasses
- Features combined dynamically

---

# 3. Facade Pattern

## Purpose
Provide simple interface over complex system.

## Use Cases
- Payment processing
- Video conversion APIs
- Booking systems

## Signs You Need It
- Complex subsystem with many steps

---

# 4. Composite Pattern

## Purpose
Treat individual and group objects similarly.

## Real Example
Folder structure:
- File
- Folder containing files/folders

## Use Cases
- Tree structures
- Menus
- Organization hierarchy

## Signs You Need It
- Recursive parent-child structure

---

# 5. Flyweight Pattern

## Purpose
Save memory by sharing common data.

## Use Cases
- Game engines
- Character rendering
- Icons

## Signs You Need It
- Huge number of similar objects

---

# BEHAVIORAL DESIGN PATTERNS

These patterns manage communication and behavior.

---

# 1. Observer Pattern

## Purpose
Notify multiple objects automatically.

## Real Example
YouTube subscribers notification

## Use Cases
- Event systems
- Redux store updates
- Notification systems

## Signs You Need It
- One object changes, many should update

---

# 2. Strategy Pattern

## Purpose
Switch algorithms dynamically.

## Real Example
Payment methods:
- UPI
- Card
- Net Banking

## Signs You Need It
- Large if-else for behaviors

## Example
```java
paymentStrategy.pay();
```

---

# 3. Command Pattern

## Purpose
Encapsulate requests into objects.

## Use Cases
- Undo/Redo
- Queue systems
- Remote controls

## Signs You Need It
- Need request history
- Need delayed execution

---

# 4. Mediator Pattern

## Purpose
Centralize communication between objects.

## Real Example
Air traffic controller

## Use Cases
- Chat apps
- Complex UI forms

## Signs You Need It
- Too many object dependencies

---

# 5. Chain of Responsibility

## Purpose
Pass request through chain until handled.

## Real Example
Support ticket escalation

## Use Cases
- Middleware
- Authentication pipelines
- Logging systems

## Signs You Need It
- Multiple handlers possible

---

# 6. Template Method

## Purpose
Define algorithm skeleton.

## Use Cases
- Report generation
- Data processing

## Signs You Need It
- Same process with small variations

---

# 7. Memento Pattern

## Purpose
Save and restore object state.

## Use Cases
- Undo feature
- Game save state

---

# 8. Null Object Pattern

## Purpose
Avoid null checks using default object.

## Use Cases
- Default behavior
- Optional services

---

# QUICK DECISION TABLE

| Situation | Pattern |
|---|---|
| Only one object needed | Singleton |
| Many object types | Factory |
| Complex object creation | Builder |
| Clone existing object | Prototype |
| Reuse expensive objects | Object Pool |
| Incompatible interfaces | Adapter |
| Add features dynamically | Decorator |
| Simplify complex system | Facade |
| Tree structure | Composite |
| Memory optimization | Flyweight |
| Multiple listeners/updates | Observer |
| Multiple algorithms | Strategy |
| Undo/redo support | Command |
| Too much object communication | Mediator |
| Multiple processing handlers | Chain of Responsibility |
| Same process different steps | Template Method |
| Save/restore state | Memento |
| Remove null checks | Null Object |

---

# HOW TO IDENTIFY DESIGN PATTERN IN INTERVIEW OR REAL PROJECT

# Step 1: Identify the Main Problem

## Problem: Object creation becoming messy
Use:
- Factory
- Builder
- Singleton

---

## Problem: Too many if-else
Use:
- Strategy
- Factory

---

## Problem: Objects tightly coupled
Use:
- Mediator
- Observer

---

## Problem: Need extension without modifying code
Use:
- Decorator

---

## Problem: Need event notification
Use:
- Observer

---

## Problem: Need API request pipeline
Use:
- Chain of Responsibility

---

## Problem: Need undo/redo
Use:
- Command or Memento

---

# REAL PROJECT EXAMPLES (MERN STACK)

# Authentication System

| Requirement | Pattern |
|---|---|
| JWT service singleton | Singleton |
| Multiple login providers | Factory |
| Role-based middleware | Chain of Responsibility |
| Notification after login | Observer |

---

# E-Commerce

| Requirement | Pattern |
|---|---|
| Payment methods | Strategy |
| Product filters | Decorator |
| Order builder | Builder |
| Inventory notifications | Observer |

---

# React Examples

| Requirement | Pattern |
|---|---|
| Redux store | Observer |
| Higher Order Components | Decorator |
| Dynamic themes | Strategy |
| API service | Singleton |

---

# Node.js Examples

| Requirement | Pattern |
|---|---|
| Express middleware | Chain of Responsibility |
| Logger service | Singleton |
| Payment gateway | Strategy |
| Response formatter | Facade |

---

# MOST IMPORTANT INTERVIEW QUESTION

# "How do you choose a design pattern?"

## Best Answer

1. First identify the problem.
2. Check if object creation, structure, or behavior is problematic.
3. Look for:
   - Tight coupling
   - Repeated code
   - Complex object creation
   - Too many conditions
   - Difficult maintenance
4. Select the pattern solving that specific issue.

Never use design patterns unnecessarily.

---

# COMMON MISTAKE

Do NOT use patterns just because they are famous.

Wrong:
- Using Singleton everywhere
- Overengineering small projects

Correct:
- Use pattern only when problem actually exists

---

# GOLDEN RULE

## If you see:
- Complex object creation → Builder
- Many object types → Factory
- Runtime behavior change → Strategy
- Event updates → Observer
- Middleware chain → Chain of Responsibility
- Feature wrapping → Decorator
- One global instance → Singleton

---

# FINAL SIMPLE MEMORY TRICK

## Creation Problems
→ Creational

## Structure Problems
→ Structural

## Communication/Behavior Problems
→ Behavioral

