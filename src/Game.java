import java.util.*;
import java.io.*;


class GameManager {
    private Scanner scanner;
    private HangmanGame game;
    private WordManager wordManager;

    public GameManager() {
        scanner = new Scanner(System.in);
        wordManager = new WordManager();
    }

    public void startGame() {
        System.out.print("Enter Player Name: ");
        String name = scanner.nextLine();

        Player player = new Player(name);
        EventLogger logger = new EventLogger();
        ScoreManager scoreManager = new ScoreManager();

        boolean exit = false;

        while (!exit) {
            System.out.println("\n========= MAIN MENU =========");
            System.out.println("1. Start New Game");
            System.out.println("2. View Score");
            System.out.println("3. View Events");
            System.out.println("4. Exit");
            int choice = Utility.getIntInput("Choose option: ");

            switch (choice) {
                case 1 -> {
                    System.out.println("\nSelect Category:");
                    System.out.println("1. Animals");
                    System.out.println("2. Countries");
                    System.out.println("3. Programming");
                    System.out.println("4. Sports");
                    int category = Utility.getIntInput("Enter choice: ");

                    System.out.println("\nSelect Difficulty:");
                    System.out.println("1. Easy");
                    System.out.println("2. Medium");
                    System.out.println("3. Hard");
                    int level = Utility.getIntInput("Enter choice: ");

                    DifficultyManager difficulty = new DifficultyManager(level);
                    String word = wordManager.getRandomWord(category);

                    game = new HangmanGame(word, player, difficulty, logger, scoreManager);
                    game.play();
                }
                case 2 -> System.out.println("\nPlayer Score: " + player.getScore());
                case 3 -> logger.displayEvents();
                case 4 -> {
                    exit = true;
                    System.out.println("Exiting Game... Goodbye!");
                }
                default -> System.out.println("Invalid Choice!");
            }
        }
    }
}

// Hangman Game Logic
class HangmanGame {
    private String word;
    private char[] currentState;
    private HashSet<Character> guessedLetters;
    private Player player;
    private DifficultyManager difficulty;
    private EventLogger logger;
    private ScoreManager scoreManager;
    private GuessHistory history;
    private int attemptsLeft;

    public HangmanGame(String word, Player player, DifficultyManager difficulty,
                       EventLogger logger, ScoreManager scoreManager) {
        this.word = word.toLowerCase();
        this.player = player;
        this.difficulty = difficulty;
        this.logger = logger;
        this.scoreManager = scoreManager;
        this.attemptsLeft = difficulty.getMaxAttempts();
        this.guessedLetters = new HashSet<>();
        this.history = new GuessHistory();
        this.currentState = new char[word.length()];
        Arrays.fill(currentState, '_');
    }

    public void play() {
        System.out.println("\n===== HANGMAN GAME STARTED =====");
        System.out.println("Difficulty: " + difficulty.getDifficultyLevel());
        System.out.println("Attempts: " + attemptsLeft);

        while (attemptsLeft > 0) {
            printState();
            char guess = Utility.getCharInput("\nEnter a letter: ");

            if (guessedLetters.contains(guess)) {
                System.out.println("Already guessed!");
                continue;
            }

            guessedLetters.add(guess);
            history.addGuess(guess);

            boolean correct = false;
            for (int i = 0; i < word.length(); i++) {
                if (word.charAt(i) == guess) {
                    currentState[i] = guess;
                    correct = true;
                }
            }

            if (correct) {
                logger.logEvent("Correct guess: " + guess);
                System.out.println("Correct!");
            } else {
                attemptsLeft--;
                logger.logEvent("Wrong guess: " + guess);
                System.out.println("Wrong! Attempts left: " + attemptsLeft);
            }

            if (isWon()) {
                System.out.println("\n YOU WON! Word: " + word);
                int score = attemptsLeft * 10;
                player.addScore(score);
                scoreManager.updateScore(player.getPlayerName(), player.getScore());
                logger.logEvent("Player won the game");
                return;
            }
        }

        System.out.println("\n GAME OVER! Word was: " + word);
        logger.logEvent("Player lost the game");
    }

    private void printState() {
        System.out.print("\nWord: ");
        for (char c : currentState) System.out.print(c + " ");
        System.out.println("\nAttempts Left: " + attemptsLeft);
    }

    private boolean isWon() {
        for (char c : currentState) if (c == '_') return false;
        return true;
    }
}

// Word Manager
class WordManager {
    private ArrayList<String> animalWords, countryWords, programmingWords, sportWords;
    private Random random;

    public WordManager() {
        random = new Random();
        animalWords = new ArrayList<>(Arrays.asList("elephant","tiger","giraffe","rabbit","dolphin"));
        countryWords = new ArrayList<>(Arrays.asList("pakistan","canada","japan","germany","turkey"));
        programmingWords = new ArrayList<>(Arrays.asList("java","python","compiler","algorithm","variable"));
        sportWords = new ArrayList<>(Arrays.asList("cricket","football","hockey","tennis","badminton"));
    }

    public String getRandomWord(int categoryChoice) {
        ArrayList<String> selectedList = switch (categoryChoice) {
            case 1 -> animalWords;
            case 2 -> countryWords;
            case 3 -> programmingWords;
            case 4 -> sportWords;
            default -> animalWords;
        };
        return selectedList.get(random.nextInt(selectedList.size()));
    }
}

// Player
class Player {
    private String playerName;
    private int score;

    public Player(String playerName) {
        this.playerName = playerName;
        this.score = 0;
    }

    public String getPlayerName() { return playerName; }
    public int getScore() { return score; }
    public void addScore(int points) { score += points; }
}

// Score Manager
class ScoreManager {
    private HashMap<String, Integer> scores;
    private final String FILE_NAME = "scores.txt";

    public ScoreManager() {
        scores = new HashMap<>();
        loadScoresFromFile();
    }

    public void updateScore(String playerName, int score) {
        scores.put(playerName, score);
        saveScoresToFile();
    }

    private void saveScoresToFile() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(FILE_NAME))) {
            for (Map.Entry<String, Integer> entry : scores.entrySet()) {
                writer.write(entry.getKey() + "," + entry.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error saving scores: " + e.getMessage());
        }
    }

    private void loadScoresFromFile() {
        File file = new File(FILE_NAME);
        if (!file.exists()) return;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length == 2) scores.put(parts[0], Integer.parseInt(parts[1]));
            }
        } catch (IOException e) {
            System.out.println("Error loading scores: " + e.getMessage());
        }
    }
}

// Event Logger
class EventLogger {
    private Queue<String> eventQueue = new LinkedList<>();
    public void logEvent(String event) { eventQueue.offer(event); }
    public void displayEvents() {
        System.out.println("\n===== GAME EVENTS =====");
        if (eventQueue.isEmpty()) System.out.println("No events available.");
        else eventQueue.forEach(System.out::println);
    }
}

// Guess History
class GuessHistory {
    private Stack<Character> history = new Stack<>();
    public void addGuess(char guess) { history.push(guess); }
}

// Difficulty Manager
class DifficultyManager {
    private int maxAttempts;
    private String difficultyLevel;

    public DifficultyManager(int level) {
        switch (level) {
            case 1 -> { difficultyLevel = "EASY"; maxAttempts = 8; }
            case 2 -> { difficultyLevel = "MEDIUM"; maxAttempts = 6; }
            case 3 -> { difficultyLevel = "HARD"; maxAttempts = 4; }
            default -> { difficultyLevel = "EASY"; maxAttempts = 8; }
        }
    }
    public int getMaxAttempts() { return maxAttempts; }
    public String getDifficultyLevel() { return difficultyLevel; }
}

// Utility
class Utility {
    private static Scanner scanner = new Scanner(System.in);

    // Get integer input safely
    public static int getIntInput(String message) {
        while (true) {
            try {
                System.out.print(message);
                return Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                System.out.println("Invalid input! Please enter a number.");
            }
        }
    }

    // Get string input
    public static String getStringInput(String message) {
        System.out.print(message);
        return scanner.nextLine();
    }

    // Get random number in range
    public static int getRandomNumber(int min, int max) {
        return new Random().nextInt((max - min) + 1) + min;
    }

    // Print separator line
    public static void printLine() {
        System.out.println("----------------------------------");
    }

    
    // Pause execution
    public static void waitForEnter() {
        System.out.println("Press Enter to continue...");
        scanner.nextLine();
    }

    // Validate character input
    public static char getCharInput(String message) {
        while (true) {
            System.out.print(message);
            String input = scanner.nextLine().toLowerCase();

            if (input.length() == 1 && Character.isLetter(input.charAt(0))) {
                return input.charAt(0);
            }
            System.out.println("Invalid input! Enter a single letter.");
        }
    }
}
public class Game {
    public static void main(String[] args) {
        System.out.println("=================================");
        System.out.println("      SMART HANGMAN GAME");
        System.out.println("=================================");

        GameManager gameManager = new GameManager();
        gameManager.startGame();
    }
}