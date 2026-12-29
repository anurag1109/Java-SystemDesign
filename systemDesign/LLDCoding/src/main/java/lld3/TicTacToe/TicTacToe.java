package main.java.lld3.TicTacToe;

import java.util.Scanner;

public class TicTacToe {

    // =========================================================
    // Symbol
    // =========================================================
    // Represents what a player puts on the board.
    // Use an enum when the possible values are fixed and predefined, like X and O.
    // Use a class when you need to create objects with their own data/state or
    // behavior, like Player.
    enum Symbol {
        X,
        O
    }

    // =========================================================
    // Player
    // =========================================================
    // Represents one player in the game.
    static class Player {

        private final String name;
        private final Symbol symbol;

        public Player(String name, Symbol symbol) {
            this.name = name;
            this.symbol = symbol;
        }

        public String getName() {
            return name;
        }

        public Symbol getSymbol() {
            return symbol;
        }
    }

    // =========================================================
    // Board
    // =========================================================
    // Responsible only for maintaining and manipulating
    // the 3x3 game board.
    static class Board {

        private final int SIZE = 3;

        private final Symbol[][] board; // symbol type not player type

        public Board() {
            board = new Symbol[SIZE][SIZE];
        }

        // Places a symbol at the given position.
        // Returns true if the move was valid.
        // Returns false if:
        // 1. Position is outside the board
        // 2. Cell is already occupied
        public boolean makeMove(int row, int col, Symbol symbol) {

            if (!isValidPosition(row, col)) {
                return false;
            }

            if (board[row][col] != null) {
                return false;
            }

            board[row][col] = symbol;
            return true;
        }

        // Checks whether the position is inside the board.
        private boolean isValidPosition(int row, int col) {
            return row >= 0 &&
                    row < SIZE &&
                    col >= 0 &&
                    col < SIZE;
        }

        // Checks whether the given symbol has won.
        public boolean hasWon(Symbol symbol) {

            // Check rows
            for (int row = 0; row < SIZE; row++) {

                if (board[row][0] == symbol &&
                        board[row][1] == symbol &&
                        board[row][2] == symbol) {

                    return true;
                }
            }

            // Check columns
            for (int col = 0; col < SIZE; col++) {

                if (board[0][col] == symbol &&
                        board[1][col] == symbol &&
                        board[2][col] == symbol) {

                    return true;
                }
            }

            // Check main diagonal
            if (board[0][0] == symbol &&
                    board[1][1] == symbol &&
                    board[2][2] == symbol) {

                return true;
            }

            // Check other diagonal
            if (board[0][2] == symbol &&
                    board[1][1] == symbol &&
                    board[2][0] == symbol) {

                return true;
            }

            return false;
        }

        // Checks whether there are no empty cells.
        public boolean isFull() {

            for (int row = 0; row < SIZE; row++) {
                for (int col = 0; col < SIZE; col++) {

                    if (board[row][col] == null) {
                        return false;
                    }
                }
            }

            return true;
        }

        // Prints the current board.
        public void printBoard() {

            System.out.println();

            for (int row = 0; row < SIZE; row++) {

                for (int col = 0; col < SIZE; col++) {

                    if (board[row][col] == null) {
                        System.out.print("   ");
                    } else {
                        System.out.print(" " + board[row][col] + " ");
                    }

                    if (col < SIZE - 1) {
                        System.out.print("|");
                    }
                }

                System.out.println();

                if (row < SIZE - 1) {
                    System.out.println("---+---+---");
                }
            }

            System.out.println();
        }
    }

    // =========================================================
    // Game
    // =========================================================
    // Responsible for controlling the game flow.
    //
    // It knows:
    // - Which players are playing
    // - Whose turn it is
    // - When the game ends
    static class Game {

        private final Board board;
        private final Player[] players;

        private int currentPlayerIndex;

        public Game(Player player1, Player player2) {

            this.board = new Board();

            this.players = new Player[] {
                    player1,
                    player2
            };

            // Player 1 starts
            this.currentPlayerIndex = 0;
        }

        // Starts the game.
        public void play() {

            Scanner scanner = new Scanner(System.in);

            while (true) {

                board.printBoard();

                Player currentPlayer = players[currentPlayerIndex];

                System.out.println(
                        currentPlayer.getName() +
                                " (" +
                                currentPlayer.getSymbol() +
                                "), enter row and column (1-3):");

                int row = scanner.nextInt() - 1;
                int col = scanner.nextInt() - 1;

                // Try to make the move.
                if (!board.makeMove(
                        row,
                        col,
                        currentPlayer.getSymbol())) {

                    System.out.println("Invalid move. Try again.");
                    continue;
                }

                // Check winner after every valid move.
                if (board.hasWon(currentPlayer.getSymbol())) {

                    board.printBoard();

                    System.out.println(
                            currentPlayer.getName() + " wins!");

                    break;
                }

                // If nobody won and board is full -> draw.
                if (board.isFull()) {

                    board.printBoard();

                    System.out.println("Game is a draw.");

                    break;
                }

                // Switch player.
                switchTurn();
            }

            scanner.close();
        }

        // Switches between player 1 and player 2.
        private void switchTurn() {
            currentPlayerIndex = 1 - currentPlayerIndex;
            // currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
            // more generalised, will work for all board size
        }
    }

    // =========================================================
    // Main
    // =========================================================
    public static void main(String[] args) {

        Player player1 = new Player("Player 1", Symbol.X);

        Player player2 = new Player("Player 2", Symbol.O);

        Game game = new Game(player1, player2);

        game.play();
    }
}

// Player 1 participates in the turn, but Game controls the turn.
// That's why turn belongs to Game.
