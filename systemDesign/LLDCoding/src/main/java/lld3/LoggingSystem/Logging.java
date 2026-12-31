package main.java.lld3.LoggingSystem;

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

    String formats(LogMessage logMessage);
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
// ComplexLogFormatter
// =========================================================
class ComplexLogFormatter implements LogFormatter {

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

enum LogFormatType {
    SIMPLE,
    COMPLEX,
    JSON
}

class LogFormatterFactory {

    public static LogFormatter getFormatter(LogFormatType type) {
        switch (type) {
            case SIMPLE:
                return new SimpleLogFormatter();
            case COMPLEX:
                return new ComplexLogFormatter();
            case JSON:
                return new JSONLogFormatter();
            default:
                throw new IllegalArgumentException("Unknown formatter type: " + type);
        }
    }
}

// =========================================================
// LogAppender
// =========================================================
interface LogAppender {

    void append(String formatedLogMessage);
}

// =========================================================
// ConsoleAppender
// =========================================================
class ConsoleAppender implements LogAppender {

    @Override
    public synchronized void append(String formatedLogMessage) {
        System.out.println(formatedLogMessage);
    }
}

// =========================================================
// FileAppender
// =========================================================
class FileAppender implements LogAppender {

    private final BufferedWriter writer;

    public FileAppender(String fileName)
            throws IOException {
        this.writer = new BufferedWriter(new FileWriter(fileName, true));
    }

    @Override
    public synchronized void append(String formatedLogMessage) {
        try {
            writer.write(formatedLogMessage);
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

    private volatile LogLevel minimumLevel;
    private final List<LogAppender> appenders;

    public Logger(LogLevel minimumLevel, List<LogAppender> appenders) {
        this.minimumLevel = minimumLevel;
        this.appenders = List.copyOf(appenders);
    }

    public void setMinimumLevel(LogLevel minimumLevel) {
        this.minimumLevel = minimumLevel;
    }

    public void log(LogLevel level, String message, LogFormatType formatType) {
        if (level.getSeverity() < minimumLevel.getSeverity()) {
            return;
        }

        LogMessage logMessage = new LogMessage(level, message);
        // LogFormatter formatter = LogFormatterFactory.getFormatter(formatType);
        // String formattedMessage = formatter.format(logMessage);

        for (LogAppender appender : appenders) {
            appender.append(LogFormatterFactory.getFormatter(formatType).formats(logMessage));
        }
    }

    // public void debug(String message) {
    // log(LogLevel.DEBUG, message);
    // }

    // public void info(String message) {
    // log(LogLevel.INFO, message);
    // }

    // public void warn(String message) {
    // log(LogLevel.WARN, message);
    // }

    // public void error(String message) {
    // log(LogLevel.ERROR, message);
    // }

    // private void log(LogLevel level, String message) {
    // if (level.getSeverity() < minimumLevel.getSeverity()) {
    // return;
    // }

    // LogMessage logMessage = new LogMessage(level, message);

    // for (LogAppender appender : appenders) {
    // appender.append(logMessage);
    // }
    // }
}

// =========================================================
// Main
// =========================================================
public class Logging {

    public static void main(String[] args) throws IOException {
        // LogFormatter formatter = new SimpleLogFormatter();

        ConsoleAppender consoleAppender = new ConsoleAppender();
        FileAppender fileAppender = new FileAppender("application.log");

        Logger logger = new Logger(
                LogLevel.INFO,
                List.of(consoleAppender, fileAppender));

        logger.log(LogLevel.INFO, "This message will be ignored", LogFormatType.SIMPLE);
        logger.log(LogLevel.INFO, "Application started", LogFormatType.COMPLEX);
        logger.log(LogLevel.WARN, "Disk space is running low", LogFormatType.JSON);
        logger.log(LogLevel.ERROR, "Payment failed", LogFormatType.SIMPLE);

        // Change the minimum level at runtime.
        logger.setMinimumLevel(LogLevel.ERROR);

        logger.log(LogLevel.INFO, "This message will also be ignored", LogFormatType.SIMPLE);
        logger.log(LogLevel.ERROR, "Critical application failure", LogFormatType.SIMPLE);

        fileAppender.close();
    }
}

// logging.java tries to be more extensible by adding:

// LogFormatType
// LogFormatterFactory
// multiple formatter classes
// That is good thinking, but the design has a core issue:

// LogAppender is defined as:
// void append(LogFormatter formatedLogMessage);
// But the logger is passing a formatted String, not a LogMessage
// So the appender is not actually receiving the log event; it is receiving a
// formatter object / string after formatting
// This breaks the abstraction:

// The appender should receive the log event and decide how to write it
// Or the formatter should be part of the appender, not the logger

// Weaknesses in Logging.java
// Inconsistent abstraction
// Logger is doing too much orchestration
// Appender contract is not aligned with actual use
// It mixes formatting and output responsibility awkwardly