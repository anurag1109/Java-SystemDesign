# Tic Tac Toe: Design and Code Walkthrough

This guide explains the implementation in [`TicTacToe.java`](TicTacToe.java). It is written for someone learning low-level design: the goal is to understand the reasoning behind the boundaries, state, and control flow, as well as what could be improved.

## 1. Problem Understanding

Tic Tac Toe is a two-player, turn-based game played on a 3-by-3 board. Players use `X` and `O`. A player wins by placing their symbol in three cells in one row, one column, or one of the two diagonals. If all nine cells are occupied and neither player has won, the game is a draw.

### Core requirements

| Type | Requirement in this implementation |
| --- | --- |
| Functional | Create two named players, each with a symbol. |
| Functional | Display the board and prompt the player whose turn it is. |
| Functional | Accept a row and column from 1 through 3. |
| Functional | Reject out-of-range moves and moves to occupied cells. |
| Functional | After a valid move, detect a win or draw; otherwise switch turns. |
| Non-functional | Keep the game rules easy to understand and change. |
| Non-functional | Keep board mutation behind a small API instead of exposing its array. |

The program is a console version of the game. It does not persist games, support a computer opponent, allow more than two players, or offer a graphical interface.

## 2. Requirement Analysis

Break the prompt into responsibilities before choosing classes:

1. Represent the allowed marks: `X` and `O`.
2. Represent a participant and the mark assigned to them.
3. Store the board and enforce whether a move can be placed.
4. Determine board facts: whether a symbol won and whether the board is full.
5. Coordinate turns, input, and the end of the game.
6. Create the initial objects and start the game.

This gives the main entities `Symbol`, `Player`, `Board`, and `Game`. A useful class-discovery heuristic is to look for nouns that own state (player, board), verbs or policies that coordinate multiple objects (game flow), and a small fixed set of values (symbols). Avoid creating a class for every noun automatically: a class is most useful when it gives a concept a clear responsibility or boundary.

## 3. Design Thinking & Approach

An experienced developer first clarifies edge cases and scope, then assigns each decision to the narrowest sensible owner.

### Questions to ask before coding

- Is the board always 3-by-3, or should board size be configurable?
- Are there exactly two human players? Can a computer play?
- What should invalid text input do? Should the player retry?
- Can the same player make consecutive moves? (Here, no.)
- What counts as a draw? (Here, a full board with no winner.)
- Is this console-only, or should game rules be reusable from a UI/API?

The current code assumes a fixed board, exactly two players, console input, and no persistence. Those are reasonable assumptions for a small learning exercise. `Board` owns cell-level rules because it owns the cells. `Game` owns turn selection and the overall sequence because those decisions involve players and the board together. `Player` holds the stable facts about one participant. `Symbol` is an enum because the set of marks is small and closed.

Possible alternatives include representing a cell as an enum with `EMPTY`, using a `List<Player>` instead of an array, injecting an input/output interface, or making board size configurable. Each adds flexibility but also adds concepts and code. Prefer them when a requirement needs that flexibility.

## 4. Class-by-Class Explanation

All types other than the public outer class are nested inside `TicTacToe`. `Symbol` and `Player`, `Board`, and `Game` are package-private nested types; `Player`, `Board`, and `Game` are `static`, so they do not need an instance of the outer `TicTacToe` class.

### `Symbol`

- **Purpose:** Defines the only marks a player can use: `X` and `O`.
- **Why it exists:** An enum prevents arbitrary strings such as `"x"`, `"cross"`, or a typo from becoming valid marks. Enum values can be compared directly.
- **State and methods:** It has two enum constants and no custom methods.
- **Relationships:** A `Player` has one `Symbol`; a `Board` stores `Symbol` values.
- **Without it:** The code would likely pass strings or characters around, making validation and comparisons less reliable.

### `Player`

- **Purpose:** Carries a player's `name` and assigned `symbol`.
- **Why it exists:** It keeps identity and mark together, so the game can ask one object who is playing and what they place.
- **Fields:** `name` and `symbol` are `private final`: callers cannot mutate them after construction.
- **Methods:** The constructor establishes both values; `getName()` and `getSymbol()` expose read-only access.
- **Why these methods belong here:** Name and symbol are player data. `Player` should not decide turns or inspect the board; those are game-level concerns.
- **Relationships:** `Game` holds two players. The board receives a player's symbol when a move is made, not the whole player object.
- **Without it:** `Game` would need parallel name and symbol variables or duplicated player data.

### `Board`

- **Purpose:** Owns and operates on the 3-by-3 grid.
- **Fields:** `SIZE` is a fixed constant. `board` is a 2D array of `Symbol`; a `null` cell means empty.
- **`Board()`:** Allocates the array. Java initializes its reference cells to `null`, giving the initial empty board.
- **`makeMove(row, col, symbol)`:** First validates bounds, then checks that the target cell is empty, then writes the mark and returns `true`. Invalid attempts return `false` without changing state. This makes move validation and mutation one operation, reducing the chance a caller checks one thing and later writes incorrectly.
- **`isValidPosition(row, col)`:** Private helper containing the bounds rule. It belongs inside `Board` because board coordinates are its concern.
- **`hasWon(symbol)`:** Checks all three rows, all three columns, and the two diagonals. It returns immediately when it finds a complete line for that symbol.
- **`isFull()`:** Scans for any `null`; the first empty cell means the board is not full.
- **`printBoard()`:** Renders the grid using console output. This is convenient for the exercise, though it couples board state management to presentation.
- **Relationships:** `Game` owns one `Board`; the board stores symbols rather than players.
- **Without it:** Board storage and rules would be spread through `Game`, making that class harder to read and reuse.

### `Game`

- **Purpose:** Coordinates the match: players, active turn, board, input, win/draw checks, and turn changes.
- **Fields:** A `Board`, a two-element `Player[]`, and `currentPlayerIndex`.
- **`Game(player1, player2)`:** Creates a new board, stores the supplied players in order, and selects index `0` so the first player starts.
- **`play()`:** Owns the main loop. It renders the board, gets the current player, reads coordinates, asks the board to make the move, retries invalid moves, checks win then draw, and switches the turn only if play continues.
- **`switchTurn()`:** Changes between indexes `0` and `1` with `1 - currentPlayerIndex`. This compact expression works because there are exactly two players.
- **Relationships:** `Game` has a board and references players. It calls board methods; `Board` does not need to know about turns or names.
- **Without it:** `main` would need to hold the whole game loop and coordinate rules, input, and display itself.

### `main`

Creates `Player 1` with `X`, `Player 2` with `O`, constructs `Game`, and calls `play()`. It is the composition/startup point: it wires together the concrete objects and starts the application.

## 5. Code Explanation

### Board representation and move flow

`new Symbol[3][3]` is a compact representation. `null` means “not played yet”; `X` and `O` mean occupied. A move uses zero-based indexes internally even though prompts are one-based. `play()` converts with `nextInt() - 1`; the board then checks `0 <= row,col < 3` before indexing, so invalid coordinates cannot cause an array access in `makeMove`.

`makeMove` returns a boolean instead of printing an error. This is a good boundary: the board reports whether the operation succeeded, while `Game` decides how to communicate that outcome. The method receives a `Symbol` rather than a `Player`, keeping the board independent of player identity.

### Win and draw checks

For each possible winning line, `hasWon` compares the three cells to the requested enum value. Comparing enum references with `==` is correct. `isFull` checks all nine cells. `Game` checks victory before fullness: the last move can fill the board and win simultaneously, so the win should take precedence over draw.

### Input and game loop

The loop prints the board before each prompt. If `makeMove` fails, `continue` restarts the loop without changing the active player. On a successful move, the game checks for a win and then a draw. It calls `switchTurn()` only if neither happened. This ordering preserves the central rule: invalid moves do not consume turns, and a completed game does not switch to another player.

### Practical concerns in the current implementation

- `Scanner.nextInt()` throws if the user types a word, and may throw at end-of-input. The code does not recover from that.
- The prompt says `1-3`, but the code only validates after parsing a number. Numeric out-of-range values are handled as invalid moves.
- `play()` closes its `Scanner`, which closes `System.in`. This can surprise other code in the same process. A console application can own that stream, but reusable game logic generally should not close a caller-owned input stream.
- `printBoard()` makes `Board` responsible for both rules/state and console presentation. This is fine at this scale but complicates alternate UIs and testing.
- There is no explicit check that the two players have different symbols. `main` constructs them correctly, but another caller could pass two `X` players.

## 6. OOP Concepts & SOLID Principles

### OOP concepts

- **Encapsulation:** `Board.board`, `Player` fields, and `Game` state are private. Callers use methods instead of directly editing the grid or changing a player's mark. Encapsulation protects invariants such as “a move cannot overwrite an occupied cell.”
- **Abstraction:** `Board.makeMove`, `hasWon`, and `isFull` provide meaningful operations while hiding array traversal details. `Game` does not know how winning lines are implemented.
- **Inheritance:** None is used. There is no need for an inheritance hierarchy in this small fixed scope.
- **Polymorphism:** No runtime subtype polymorphism is used. The code uses enums and concrete classes. Avoid claiming that `Symbol` itself demonstrates polymorphism; it is a closed set of values.

### SOLID assessment

- **Single Responsibility:** Partly good. `Player` is focused, and `Game` coordinates the game. `Board` combines game state/rules with printing, so presentation could move to a `BoardPrinter` or UI layer if multiple interfaces are needed. `Game.play()` also combines orchestration and console input.
- **Open/Closed:** New player types, board sizes, or UIs require edits to current concrete logic. That is acceptable until those variations are real requirements. Interfaces can create extension points when needed.
- **Liskov Substitution:** No inheritance or subtype contracts exist to assess.
- **Interface Segregation:** There are no interfaces, so this principle is not directly exercised. If an interface is introduced, keep it small, such as an input source or board renderer, rather than making a broad “game services” interface.
- **Dependency Inversion:** `Game` directly creates a `Scanner` and calls `System.out`; it depends on console details. Injecting input/output abstractions would help reuse and testing, but would be extra structure for a short console exercise.

## 7. Design Patterns

No classic GoF design pattern is clearly implemented, and none is required to explain the design. `Game` is a coordinator, but that alone does not make this a formal pattern. `main` performs simple object construction; it is not a Factory because it does not encapsulate a reusable creation policy. The design does use ordinary object-oriented responsibility separation.

If the game later needs console, web, and GUI front ends, a small renderer/input interface could separate interaction from game rules. If multiple board rules become configurable, a strategy for win detection might become useful. Adding either pattern now would be premature because only one UI and one ruleset exist.

## 8. Class Relationships & UML

```mermaid
classDiagram
    class TicTacToe {
        +main(String[] args)
    }
    class Symbol {
        <<enumeration>>
        X
        O
    }
    class Player {
        -String name
        -Symbol symbol
        +getName() String
        +getSymbol() Symbol
    }
    class Board {
        -int SIZE
        -Symbol[][] board
        +makeMove(int row, int col, Symbol symbol) boolean
        -isValidPosition(int row, int col) boolean
        +hasWon(Symbol symbol) boolean
        +isFull() boolean
        +printBoard() void
    }
    class Game {
        -Board board
        -Player[] players
        -int currentPlayerIndex
        +play() void
        -switchTurn() void
    }
    TicTacToe ..> Player : creates
    TicTacToe ..> Game : creates and starts
    Player --> Symbol : has one
    Board --> Symbol : stores marks
    Game *-- Board : owns one
    Game o-- Player : keeps two
    Game ..> Board : calls board operations
```

`Game` composition with `Board` means the game constructs and owns its board in the constructor. The `Player` association is aggregation-like: the players are passed in and retained. Dependencies are method calls such as `Game` calling `Board.makeMove`. There is no inheritance relationship.

## 9. Execution Flow

1. The Java runtime calls `TicTacToe.main`.
2. `main` constructs `Player("Player 1", X)` and `Player("Player 2", O)`.
3. `main` constructs `Game`; its constructor creates an empty `Board`, stores both players, and sets the current index to `0`.
4. `main` calls `game.play()`. `play()` creates a `Scanner` for standard input.
5. Each loop iteration calls `board.printBoard()`, selects `players[currentPlayerIndex]`, and prompts for a row and column.
6. Input values are converted from user-facing 1–3 to internal 0–2 indexes. `board.makeMove` rejects out-of-bounds or occupied cells. An invalid move prints a message and repeats with the same player.
7. For a valid move, `board.hasWon(currentPlayer.getSymbol())` checks all eight winning lines. If true, the board is printed and the player wins.
8. If there is no win, `board.isFull()` checks for empty cells. If full, the board is printed and the game ends in a draw.
9. Otherwise `switchTurn()` flips index `0` to `1` or `1` to `0`, then the loop continues.
10. Once a win or draw breaks the loop, `play()` closes the scanner and returns; `main` completes.

## 10. Design Alternatives & Trade-offs

| Decision | Current choice | Alternative and trade-off |
| --- | --- | --- |
| Empty cell | `null` in `Symbol[][]` | Add `EMPTY` to the enum. This avoids null checks and makes every cell explicit, but mixes “mark” and “empty” in the same enum. A separate `CellState` enum is another option. |
| Board size | Constant `SIZE = 3` | Pass size to `Board`. This supports variants but requires generalized win detection and validation. |
| Two players | `Player[]` and `1 - index` | A list plus modular increment is more scalable; it also requires defining turn and win rules for more players. |
| Input | `Scanner` created inside `play()` | Inject a `Scanner`, `Reader`, or input interface. This makes input handling testable and avoids ownership surprises, at the cost of constructor/configuration complexity. |
| Rendering | `Board.printBoard()` | Return a string or use a renderer. This separates model from view and allows GUI/web output, but adds another class or API. |
| Win detection | Explicit loops and diagonal checks | Precomputed winning coordinates/generalized algorithm. The current implementation is direct and readable for 3x3; generalized logic is better for configurable dimensions. |

There is no universally best option. Keep the current direct design while the constraints remain fixed; introduce abstractions when a real variation needs to plug in.

## 11. Extensibility & Future Requirements

- **Add a feature such as replay:** Add a new-game/replay decision around the end of `play()` or introduce an application/session controller. Avoid making `Board` responsible for restarting a full match.
- **Support more players:** Replace the fixed two-element array and `1 - index` with an ordered collection and ` `. Define which lines count as a win and enforce unique symbols or use player IDs.
- **Add a database:** Keep persistence outside `Board` and `Game` rules. A repository could save/load a game snapshot, such as board cells, players, and active index. The current design has no persistence abstraction.
- **Support multiple games/rules:** Parameterize board dimensions and winning length, then extract a rules policy only if variants genuinely differ. For different game types, a common game interface may help a higher-level application select and run one.
- **Add a computer opponent:** Define a move-selection component that receives a board view and returns a move. `Game` can then ask the active participant/controller for a move; do not put AI search into `Board`.
- **Add a GUI:** Separate input and rendering from game state. The current `printBoard()` and `Scanner` inside `play()` are the main console dependencies to move.

## 12. Interview Perspective

### Why did you design it this way?

The implementation separates the board from the match coordinator. `Board` owns the grid and enforces cell-level move validity; `Game` owns turn order and match completion; `Player` groups a name with a symbol. This keeps the main loop understandable without building abstractions for requirements that do not exist.

### Why create these classes?

Each class represents a distinct concept with state or behavior. `Symbol` constrains marks, `Player` holds player identity, `Board` protects board invariants, and `Game` coordinates interactions. `main` is the entry point that creates the objects.

### What patterns did you use?

No formal GoF pattern is needed here. The design is a straightforward object-oriented decomposition. I would avoid labeling the coordinator as a pattern without a specific pattern structure and intent.

### What would you improve first?

I would make invalid input recoverable, then separate console I/O from game rules if the code needs automated tests or another UI. I would also validate constructor inputs so the game cannot start with null players or duplicate symbols. For the fixed 3x3 exercise, the explicit win checks are readable and easy to inspect.

### How would you handle changing requirements?

I would identify which assumption changed before generalizing. For example, more players changes turn storage and switching; a GUI changes input/output; configurable board size changes the board and win rules. I would introduce an abstraction at the changed boundary, rather than making every class generic in advance.

### Why store symbols on the board instead of players?

Win detection asks whether a mark occupies a complete line. Storing `Symbol` keeps the board focused on marks and avoids coupling it to names or player identity. If the game later allows multiple participants to share a symbol, the domain rules would need a stronger representation.

### Why check for a win before checking for a draw?

The final available cell can complete a winning line and make the board full at the same time. Checking victory first reports the actual outcome instead of incorrectly calling it a draw.

## 13. Code Improvements

These are suggestions, not descriptions of code already present.

### Validate player construction and game setup

The current `Player` constructor accepts a null name or symbol, and `Game` accepts null players or identical symbols. One small improvement is to reject invalid setup early:

```java
public Player(String name, Symbol symbol) {
    this.name = java.util.Objects.requireNonNull(name, "name");
    this.symbol = java.util.Objects.requireNonNull(symbol, "symbol");
}

public Game(Player player1, Player player2) {
    java.util.Objects.requireNonNull(player1, "player1");
    java.util.Objects.requireNonNull(player2, "player2");
    if (player1.getSymbol() == player2.getSymbol()) {
        throw new IllegalArgumentException("Players must use different symbols");
    }
    this.board = new Board();
    this.players = new Player[] { player1, player2 };
    this.currentPlayerIndex = 0;
}
```

### Make console input resilient

`nextInt()` is concise, but malformed input terminates the program with an exception. A resilient loop can read a full line and parse it, keeping the user on the same turn when parsing fails:

```java
private static int readCoordinate(Scanner scanner, String label) {
    while (true) {
        System.out.print(label + " (1-3): ");
        String input = scanner.nextLine();
        try {
            int value = Integer.parseInt(input.trim());
            if (value >= 1 && value <= 3) return value - 1;
        } catch (NumberFormatException ignored) {
            // Show the same retry message for non-numeric input.
        }
        System.out.println("Enter a number from 1 to 3.");
    }
}
```

If using `nextLine()` for both coordinates, collect and validate both before attempting the move. Also decide who owns the scanner: a caller-provided scanner should normally be closed by its creator, not by `Game`.

### Separate board rendering when the application grows

Currently `Board.printBoard()` both reads board state and writes to `System.out`. A minimal alternative is for `Board` to provide a textual representation and let the caller print it:

```java
public String toDisplayString() {
    // Build and return the rows and separators from board state.
}
```

Then `Game` or a dedicated renderer owns console output. This separation matters when a GUI or web view needs the same board state. It is not necessary to create a renderer class solely for this tiny console program.

### Make winning-line checks easier to generalize

The current row/column/diagonal checks are not duplicated in a harmful way at 3x3; they are explicit and easy to verify. If board dimensions or win length become configurable, use a helper that checks a direction from a starting cell, or model the winning coordinate sets. Do not generalize solely to reduce a few lines in the current fixed case.

### Design issues to keep in mind

- `Board` has a presentation responsibility in addition to board state and rules.
- `Game` directly depends on `Scanner` and `System.out`, making isolated testing and alternate UIs harder.
- The code assumes valid object setup and valid numeric input.
- `SIZE` is fixed, and the turn-switch expression only supports exactly two players.
- Nested package-private classes are fine for a compact exercise, but public top-level types in separate files may be easier to reuse as the project grows.

## 14. Key Learnings

- Find responsibilities by asking which object owns the state and which object has enough context to make a decision.
- Encapsulation is practical: `Board.makeMove` keeps callers from bypassing bounds and occupancy rules.
- A small enum is safer than free-form strings when the values are fixed.
- Keep orchestration (`Game`) distinct from the data/rules owner (`Board`).
- Rule ordering matters: validate a move, then check win, then draw, and switch only if the game continues.
- A direct design is often the best learning design. Add patterns and interfaces when requirements create a concrete need for them.
- Console I/O is a boundary. Mixing it with game logic is convenient at first, but it becomes a constraint when testing or adding another interface.
- Be explicit about assumptions: fixed size, two players, and human console input shape the current implementation.
