import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.Random;

public class MySnakeAndLadder {

    enum Color {
        RED, BLUE, GREEN, YELLOW
    }

    // Represents a player and their current position.
    static class Player {
        private final String name;
        private final Color color;
        private int position;

        public Player(String name, Color color) {
            if (name == null || name.isBlank() || color == null) {
                throw new IllegalArgumentException("Invalid player details");
            }

            this.name = name;
            this.color = color;
            this.position = 0;
        }

        public String getName() {
            return name;
        }

        public Color getColor() {
            return color;
        }

        public int getPosition() {
            return position;
        }

        public void setPosition(int position) {
            this.position = position;
        }
    }

    // Stores the board size and resolves snake/ladder destinations.
    static class Board {
        private final int size;
        private final Map<Integer, Integer> map;

        public Board(int size, Map<Integer, Integer> snakeLadders) {
            if (size < 2 || snakeLadders == null) {
                throw new IllegalArgumentException("Invalid board configuration");
            }

            this.size = size;
            this.map = new HashMap<>();

            for (Map.Entry<Integer, Integer> entry : snakeLadders.entrySet()) {
                int start = entry.getKey();
                int end = entry.getValue();

                if (start < 1 || start >= size
                        || end < 1 || end > size || start == end) {
                    throw new IllegalArgumentException(
                            "Invalid snake/ladder: " + start + " -> " + end);
                }

                this.map.put(start, end);
            }
        }

        // Returns the final destination after applying a snake or ladder.
        public int getDestination(int position) {
            return map.getOrDefault(position, position);
        }

        public int getSize() {
            return size;
        }

        public boolean hasWon(int position) {
            return position == size;
        }
    }

    // Controls turn order, dice rolls, movement, and winning.
    static class Game {
        private final Queue<Player> players;
        private final Board board;
        private final Random random = new Random();

        public Game(int size, Queue<Player> players,
                Map<Integer, Integer> snakeLadders) {
            if (players == null || players.isEmpty()) {
                throw new IllegalArgumentException("At least one player is required");
            }

            this.players = new LinkedList<>(players);
            this.board = new Board(size, snakeLadders);
        }

        // Returns a random integer from 1 to 6.
        int dice() {
            return random.nextInt(6) + 1;
        }

        Player whoseTurn() {
            return players.peek();
        }

        void shiftTurn() {
            Player current = players.remove();
            players.add(current);
        }

        public void play() {
            while (true) {
                Player currentPlayer = whoseTurn();
                int diceValue = dice();

                int currentPosition = currentPlayer.getPosition();
                int nextPosition = currentPosition + diceValue;

                System.out.println(
                        currentPlayer.getName() + " rolled " + diceValue);

                // Require an exact landing on the final square.
                if (nextPosition > board.getSize()) {
                    System.out.println("Move skipped. Player stays at "
                            + currentPosition);
                    shiftTurn();
                    continue;
                }

                // Apply a snake or ladder, if present.
                nextPosition = board.getDestination(nextPosition);
                currentPlayer.setPosition(nextPosition);

                System.out.println(currentPlayer.getName()
                        + " is now at " + nextPosition);

                if (board.hasWon(nextPosition)) {
                    System.out.println(currentPlayer.getName() + " wins!");
                    return;
                }

                shiftTurn();
            }
        }
    }

    public static void main(String[] args) {
        // Configure a standard 100-square board.
        Map<Integer, Integer> snakeLadders = new HashMap<>();

        // Ladders.
        snakeLadders.put(5, 15);
        snakeLadders.put(35, 60);
        snakeLadders.put(55, 70);
        snakeLadders.put(68, 85);

        // Snakes.
        snakeLadders.put(95, 27);
        snakeLadders.put(72, 43);
        snakeLadders.put(52, 16);
        snakeLadders.put(38, 7);

        Queue<Player> players = new LinkedList<>();
        players.add(new Player("Alice", Color.RED));
        players.add(new Player("Bob", Color.BLUE));
        players.add(new Player("Charlie", Color.GREEN));

        Game game = new Game(100, players, snakeLadders);
        game.play();
    }
}