import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

// Functional requirements

// Log levels
// Typically DEBUG, INFO, WARN, and ERROR.
// Each level has an increasing severity.

// Create log messages
// Include:
// Timestamp
// Level
// Message
// Optional thread, source class, or application name.

// Minimum log level
// If the minimum level is WARN, ignore DEBUG and INFO.
// Messages at WARN or ERROR should be processed.

// Multiple destinations
// Console
// File
// Possibly database or remote service.

// Formatting
// Support different formats, such as:
// [2026-12-31 10:00:00] [INFO] Application started
// JSON
// Custom formats.

// Runtime configuration
// Change the minimum level during application execution.
// Choose appender and format at startup or runtime.

// Thread safety
// Multiple threads must log safely.
// Shared console/file output must not corrupt messages.

// =========================================================
// LogLevel
// =========================================================
enum LogLevel {

    DEBUG(1), // it is like DEBUG = new LogLevel(1);
    INFO(2), // it is like INFO = new LogLevel(2);
    WARN(3),
    ERROR(4);

    // we can also have more than one argument -

    // WARN(3,'new argument')
    // private final int severity;
    // private final String arg;

    // LogLevel(int severity, String newArg) {
    // this.severity = severity;
    // this.arg = newArg;
    // }

    private final int severity;

    // enum constructor are private by default
    LogLevel(int severity) {
        this.severity = severity;
    }

    public int getSeverity() {
        return severity;
    }

    // The enum can still be printed as DEBUG, INFO, WARN, or ERROR; the number is
    // used only for severity comparisons.
    // LogLevel level = LogLevel.WARN;
    // System.out.println(level); // WARN
    // System.out.println(level.getSeverity()); // 3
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
// JSONLogFormatter
// =========================================================
class JSONLogFormatter implements LogFormatter {

    @Override
    public String format(LogMessage logMessage) {
        return String.format(
                "{\"timestamp\": \"%s\", \"level\": \"%s\", \"message\": \"%s\"}",
                logMessage.getTimestamp(),
                logMessage.getLevel(),
                logMessage.getMessage());
    }
}

// =========================================================
// ComplexLogFormatter
// =========================================================
class ComplexLogFormatter implements LogFormatter {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public String format(LogMessage logMessage) {
        return String.format(
                "%s [%s] %s [Thread=%s]",
                logMessage.getTimestamp().format(FORMATTER),
                logMessage.getLevel(),
                logMessage.getMessage(),
                Thread.currentThread().getName());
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
    public synchronized void append(LogMessage logMessage) {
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

// The manager class, using will call this for logging
// Logger filters and dispatches messages.
class Logger {

    // private volatile LogLevel minimumLevel;
    private volatile LogLevel minimumLevel;
    private final List<LogAppender> appenders;

    public Logger(LogLevel minimumLevel, List<LogAppender> appenders) {
        this.minimumLevel = minimumLevel;
        this.appenders = List.copyOf(appenders);
    }

    // to set minimum level at runtime by the client
    public void setMinimumLevel(LogLevel minimumLevel) {
        this.minimumLevel = minimumLevel;
    }

    // user will call this method, it clearly define the level of msg, ge can call
    // the log directly also like Logger.log() but in that case he have to pass the
    // level of msg also that's why these methods are made explicitly for each level
    // so that he call the resective level method instead for passing level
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
public class WithoutBuilder {

    public static void main(String[] args) throws IOException {
        LogFormatter formatter = new SimpleLogFormatter();

        ConsoleAppender consoleAppender = new ConsoleAppender(formatter);

        FileAppender fileAppender = new FileAppender("application.log", formatter);

        Logger logger = new Logger(
                LogLevel.DEBUG,
                List.of(consoleAppender, fileAppender));

        logger.debug("This message will be ignored");
        // instead we cal also call this (but that method are made private because
        // respective level method exist in Logger class)
        // logger.log(LogLevel.DEBUG, "This message will be ignored");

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
