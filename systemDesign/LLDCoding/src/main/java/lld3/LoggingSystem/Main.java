import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

// =========================================================
// LogLevel
// =========================================================
enum LogLevel {

    DEBUG(1),
    INFO(2),
    WARN(3),
    ERROR(4);

    private final int severity;

    LogLevel(int severity) {
        this.severity = severity;
    }

    public int getSeverity() {
        return severity;
    }
}

// =========================================================
// LogMessage
// =========================================================
class LogMessage {

    private final LogLevel level;
    private final String message;
    private final LocalDateTime timestamp;

    public LogMessage(LogLevel level, String message) {
        this.level = level;
        this.message = message;
        this.timestamp = LocalDateTime.now();
    }

    public LogLevel getLevel() {
        return level;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}

// =========================================================
// LogFormatter
// =========================================================
interface LogFormatter {

    String format(LogMessage logMessage);
}

// =========================================================
// SimpleLogFormatter
// =========================================================
class SimpleLogFormatter implements LogFormatter {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public String format(LogMessage logMessage) {
        return String.format(
                "%s [%s] %s",
                logMessage.getTimestamp().format(FORMATTER),
                logMessage.getLevel(),
                logMessage.getMessage());
    }
}

// =========================================================
// LogAppender
// =========================================================
interface LogAppender {

    void append(LogMessage logMessage);
}

// =========================================================
// ConsoleAppender
// =========================================================
class ConsoleAppender implements LogAppender {

    private final LogFormatter formatter;

    public ConsoleAppender(LogFormatter formatter) {
        this.formatter = formatter;
    }

    @Override
    public synchronized void append(ConsoleFormate logMessage) {
        System.out.println(formatter.format(logMessage));
    }
}

// =========================================================
// FileAppender
// =========================================================
class FileAppender implements LogAppender {

    private final LogFormatter formatter;
    private final BufferedWriter writer;

    public FileAppender(String fileName, LogFormatter formatter)
            throws IOException {
        this.formatter = formatter;
        this.writer = new BufferedWriter(new FileWriter(fileName, true));
    }

    @Override
    public synchronized void append(LogMessage logMessage) {
        try {
            writer.write(formatter.format(logMessage));
            writer.newLine();
            writer.flush();
        } catch (IOException e) {
            throw new RuntimeException("Failed to write log message", e);
        }
    }

    public synchronized void close() throws IOException {
        writer.close();
    }
}

// =========================================================
// Logger
// =========================================================
class Logger {

    // private volatile LogLevel minimumLevel;
    private final List<LogAppender> appenders;

    public Logger(LogLevel minimumLevel, List<LogAppender> appenders) {
        this.minimumLevel = minimumLevel;
        this.appenders = List.copyOf(appenders);
    }

    public void setMinimumLevel(LogLevel minimumLevel) {
        this.minimumLevel = minimumLevel;
    }

    public void debug(String message) {
        log(LogLevel.DEBUG, message);
    }

    public void info(String message) {
        log(LogLevel.INFO, message);
    }

    public void warn(String message) {
        log(LogLevel.WARN, message);
    }

    public void error(String message) {
        log(LogLevel.ERROR, message);
    }

    private void log(LogLevel level, String message) {
        if (level.getSeverity() < minimumLevel.getSeverity()) {
            return;
        }

        LogMessage logMessage = new LogMessage(level, message);

        for (LogAppender appender : appenders) {
            appender.append(logMessage);
        }
    }
}

// =========================================================
// Main
// =========================================================
public class Main {

    public static void main(String[] args) throws IOException {
        LogFormatter formatter = new SimpleLogFormatter();

        ConsoleAppender consoleAppender = new ConsoleAppender(formatter);

        FileAppender fileAppender = new FileAppender("application.log", formatter);

        Logger logger = new Logger(
                LogLevel.INFO,
                List.of(consoleAppender, fileAppender));

        logger.debug("This message will be ignored");
        logger.info("Application started");
        logger.warn("Disk space is running low");
        logger.error("Payment failed");

        // Change the minimum level at runtime.
        logger.setMinimumLevel(LogLevel.ERROR);

        logger.info("This message will also be ignored");
        logger.error("Critical application failure");

        fileAppender.close();
    }
}

// main.java appender is also formating the file, ist it violate SRP principle?
// Yes but why it is still acceptable
// In real logging libraries, formatting is often treated as part of the
// appender’s responsibility because:

// console appender writes in a console format
// file appender writes in a file format
// the format is tied to the destination
// So this is not “wrong” as a design choice.

// In other words:

// FileAppender writes to file
// formatter.format(logMessage) is just how it chooses how those bytes look
// That is still a reasonable abstraction.
