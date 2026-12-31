# Builder Logging: Design and Code Walkthrough

This guide explains [`BuilderLogging.java`](BuilderLogging.java). Its main design goal is to construct a logger with a readable, configurable sequence such as:

```java
Logger logger = Logger.createLogger()
        .setMinimumLevel(LogLevel.INFO)
        .setFormatter(FormaterType.COMPLEX)
        .inConsole()
        .inFile("application.log")
        .build();
```

The builder is helpful because a logger has several configuration choices. The code also contains formatter and appender abstractions, so we will distinguish those patterns instead of calling the whole design “Builder.”

## 1. Problem Understanding

A logging system accepts events with a severity and message, filters events below a configured threshold, formats accepted events, and sends them to one or more destinations such as console or a file.

The construction problem is how to configure a `Logger` without a long constructor call full of positional arguments. The runtime problem is how to keep event data, formatting, filtering, and output responsibilities reasonably separated.

### Requirements in this code

| Type | Requirement / assumption |
| --- | --- |
| Functional | Represent `DEBUG`, `INFO`, `WARN`, and `ERROR` levels. |
| Functional | Create a timestamped log message. |
| Functional | Ignore messages below the configured minimum level. |
| Functional | Format messages in simple, complex, or JSON style. |
| Functional | Send accepted messages to console and/or file appenders. |
| Functional | Configure a logger with a fluent builder. |
| Non-functional | Allow different formatter and destination implementations. |
| Non-functional | Keep multiple threads from interleaving writes inside one appender method. |
| Assumption | The logger is synchronous; appender calls happen on the caller’s thread. |

## 2. Requirement Analysis

The requirements point to these concepts:

1. A finite set of severity names and ordering → `LogLevel`.
2. One immutable event carrying level, text, and creation time → `LogMessage`.
3. Conversion from event to text → `LogFormatter` and implementations.
4. Output destination → `LogAppender` and implementations.
5. Filtering, log convenience methods, and fan-out to appenders → `Logger`.
6. Readable construction/configuration → nested `LoggerBuilder`.
7. Mapping a format choice to a formatter object → `FormatterFactory`.

When finding classes, separate the “what happened?” data (`LogMessage`) from “how should it look?” (`LogFormatter`) and “where should it go?” (`LogAppender`). This helps each concern vary without forcing changes to the others.

## 3. Design Thinking & Approach

Before implementing, ask:

- Which levels exist, and how are they ordered?
- Should each appender have its own formatter, or should all destinations use one common format?
- Is a logger configured once, or can its threshold change at runtime?
- Does constructing a file appender open a resource, and who closes it?
- Should writes be synchronous or asynchronous?
- What should JSON formatting do when a message contains quotes, newlines, or backslashes?
- Can the logger have zero appenders, or should that be invalid?

The current design chooses one formatter in the builder, then each `inConsole()` or `inFile()` call creates an appender that captures that formatter. This makes construction readable, but it means formatter configuration must happen **before** adding appenders. The code comments correctly point out that changing the builder’s formatter later does not change formatter references already captured by existing appenders.

The builder is useful when there are optional configuration choices. If configuration stayed tiny, a straightforward constructor could be simpler. Here, fluent calls make the setup sequence easy to read.

## 4. Class-by-Class Explanation

### `LogLevel`

An enum with `DEBUG`, `INFO`, `WARN`, and `ERROR`. Each level has an integer severity. `Logger.log` compares the message severity with the minimum threshold. Larger values mean more severe messages, so a `WARN` threshold accepts `WARN` and `ERROR`.

The enum prevents arbitrary severity strings and centralizes the ordering. `getSeverity()` is needed for filtering; the rest of the system can still display the enum name.

### `LogMessage`

An immutable log event containing `level`, `message`, and `timestamp`. The constructor captures `LocalDateTime.now()`. Fields are private and final; getters provide read-only access.

This object is useful because every formatter receives one coherent event instead of separate level/message/time arguments. It also ensures the timestamp is created once and shared by all appenders for that event.

### `LogFormatter`

An interface with `format(LogMessage)`. It defines the conversion contract but does not dictate a specific output representation.

### `SimpleLogFormatter`

Formats one line as `timestamp [LEVEL] message`, using `yyyy-MM-dd HH:mm:ss`. A static final formatter avoids recreating the date pattern for every call.

### `ComplexLogFormatter`

Formats the same basic data and appends the current thread name. It uses `Thread.currentThread().getName()` while formatting. The timestamp formatting pattern is the same as the simple formatter.

### `JSONLogFormatter`

Builds a JSON-looking string with timestamp, level, and message. However, the message is inserted without JSON escaping. Quotes, backslashes, or newline characters can produce invalid JSON. For production JSON, use a JSON library or correctly escape each string field.

### `FormaterType`

An enum naming the supported choices: `SIMPLE`, `COMPLEX`, `JSON`. The name is misspelled (`Formater`); correcting it to `FormatterType` would make the API easier to read. It is not a functional bug if all references use the current spelling.

### `FormatterFactory`

Static `GetFormater(type)` maps each enum value to a formatter instance. This keeps the `switch` out of the builder. The method name should follow Java camel case (`getFormatter`), and the class could be named `FormatterFactory` as it is.

This is a simple factory. The switch makes adding a new formatter require changing this method, which is reasonable for a small fixed set. A registry or dependency injection could be useful only if formatters are added dynamically.

### `LogAppender`

An interface with `append(LogMessage)`. An appender is an output destination. It receives the event and is responsible for delivering it; in this design, each appender also owns its formatter.

### `ConsoleAppender`

Stores a formatter. Its synchronized `append` formats the event and prints it. Synchronizing the method prevents concurrent calls to this same appender from interleaving their print operations at the method level.

### `FileAppender`

Stores a formatter and opens a `BufferedWriter` in append mode. `append` formats, writes a line, and flushes on each event. It converts `IOException` from writing into `RuntimeException`. `close()` closes the writer.

This class owns the writer resource and is therefore the right class to expose a close operation. The current `Logger` and builder do not expose or retain a lifecycle API for closing created file appenders, which is a resource-management gap.

### `Logger`

Stores a volatile `minimumLevel` and an immutable copy of the appender list. `debug`, `info`, `warn`, and `error` are convenience methods that call private `log` with the corresponding level.

`log` filters first. If the message is accepted, it creates exactly one `LogMessage`, then sends that same event to every appender. Each appender formats according to its captured formatter. `volatile` makes updates to the threshold visible across threads, though it does not make all logging behavior globally ordered.

The constructor is private, nudging callers to use `createLogger()` and the builder. This is controlled construction, not a Singleton: callers can still build multiple `Logger` objects.

### `LoggerBuilder`

A static nested class with mutable configuration:

- `minimumLevel` defaults to `INFO`.
- `formatter` defaults to `SimpleLogFormatter`.
- `appenders` starts empty.

Each setter/add method returns `this`, enabling chaining. `inConsole()` and `inFile()` immediately create appenders with the formatter currently selected. `build()` checks required settings and constructs `Logger`.

The logger copies the builder’s appender list using `List.copyOf`, so later edits to the builder list do not alter the logger’s list. The appenders themselves are shared objects; they are not cloned.

### `BuilderLogging.main`

Builds a logger with INFO threshold, complex formatting, console and file outputs. It then logs events, raises the threshold to ERROR, and logs again. DEBUG and post-change INFO are filtered out. The final ERROR is sent to both appenders.

The commented-out lines show the more manual construction approach that the builder replaces.

## 5. Code Explanation: Method-by-Method

### `Logger.log(level, message)`

1. Compare the event’s severity to `minimumLevel`.
2. Return immediately if it is below threshold.
3. Create a `LogMessage`, which captures a timestamp.
4. Loop over the appenders and call `append`.

The logger filters before constructing/formatting the event, avoiding unnecessary work for suppressed messages. The logger does not choose a formatter directly; formatters are already attached to appenders.

### Convenience methods

`debug`, `info`, `warn`, and `error` reduce caller mistakes by selecting the correct enum. They all funnel through one `log` implementation, preventing filtering and fan-out logic from being duplicated.

### Builder methods

- `createLogger()` returns a fresh builder. It is a named creation entry point.
- `setMinimumLevel(level)` sets the threshold and returns the builder.
- `setFormatter(type)` asks the factory for an instance and stores it.
- `inConsole()` creates a `ConsoleAppender` with the formatter as it exists at this moment.
- `inFile(fileName)` similarly creates a file appender. Its checked `IOException` is wrapped as a runtime exception.
- `build()` validates the minimum level, formatter, and that there is at least one appender, then invokes the private logger constructor.

Ordering matters. This works:

```java
setFormatter(COMPLEX).inConsole().inFile("application.log")
```

This is misleading:

```java
inConsole().setFormatter(COMPLEX).build()
```

The existing console appender still holds the formatter it received when it was created. Changing the builder field only affects appenders created afterward.

### Appender methods

Both appenders format at the destination and then write. `FileAppender.append` flushes each event, favoring immediate visibility over throughput. `close` is synchronized with writes on the same appender.

## 6. OOP Concepts & SOLID Principles

### OOP concepts

- **Encapsulation:** `LogMessage`, logger config, formatter references, and file writer are private. Callers configure via methods rather than direct field access.
- **Abstraction:** `LogFormatter` and `LogAppender` define contracts without tying `Logger` to console/file implementation details.
- **Inheritance:** No class inheritance is used. Formatter and appender classes implement interfaces.
- **Polymorphism:** The logger iterates `List<LogAppender>` and invokes each appender without knowing its concrete type. Appenders invoke their `LogFormatter` similarly.

### SOLID

- **Single Responsibility:** The code mostly separates event, formatting, output, filtering, and construction. An appender both formats and writes. That can still be a reasonable responsibility because output destinations often choose their encoding/format; the source comment notes this trade-off. If every appender must share one centrally chosen format or formatting is reused elsewhere, separate these concerns further.
- **Open/Closed:** New appender types can implement `LogAppender`; new formatters can implement `LogFormatter`. Adding a new `FormaterType` does require updating the factory switch.
- **Liskov Substitution:** Any formatter should accept every valid `LogMessage`; any appender should append it according to its destination contract. The interfaces are simple enough to support substitution.
- **Interface Segregation:** `LogFormatter` and `LogAppender` are small and focused.
- **Dependency Inversion:** Logger depends on `LogAppender`, and appenders depend on `LogFormatter` abstractions. The builder/factory intentionally chooses concrete implementations at the composition point.

## 7. Design Patterns

### Builder pattern

`LoggerBuilder` is the Builder pattern: it configures a complex object step by step and creates it with `build()`. Fluent methods improve readability and named options avoid a constructor with several unclear parameters. The builder also validates configuration before producing the logger.

### Factory

`FormatterFactory` is a simple factory that selects a formatter from `FormaterType`. It centralizes formatter construction.

### Strategy-like polymorphism

Formatter implementations are interchangeable algorithms selected through `LogFormatter`. This is Strategy-style use: the appender delegates formatting to a configured formatter. The destination implementation is similarly replaceable through `LogAppender`.

There is no Singleton pattern here. `createLogger()` returns a new builder, and `build()` can create multiple logger instances.

## 8. Class Relationships & UML

```mermaid
classDiagram
    class LogLevel {
        <<enumeration>>
        DEBUG
        INFO
        WARN
        ERROR
    }
    class LogMessage {
        -LogLevel level
        -String message
        -LocalDateTime timestamp
    }
    class LogFormatter {
        <<interface>>
        +format(LogMessage) String
    }
    class SimpleLogFormatter
    class ComplexLogFormatter
    class JSONLogFormatter
    class LogAppender {
        <<interface>>
        +append(LogMessage) void
    }
    class ConsoleAppender
    class FileAppender
    class Logger {
        -LogLevel minimumLevel
        -List~LogAppender~ appenders
        +debug(String) void
        +info(String) void
        +warn(String) void
        +error(String) void
        +createLogger() LoggerBuilder
    }
    class LoggerBuilder {
        -LogLevel minimumLevel
        -LogFormatter formatter
        -List~LogAppender~ appenders
        +setMinimumLevel(LogLevel) LoggerBuilder
        +setFormatter(FormaterType) LoggerBuilder
        +inConsole() LoggerBuilder
        +inFile(String) LoggerBuilder
        +build() Logger
    }
    class FormatterFactory
    LogMessage --> LogLevel : has level
    LogFormatter <|.. SimpleLogFormatter
    LogFormatter <|.. ComplexLogFormatter
    LogFormatter <|.. JSONLogFormatter
    LogAppender <|.. ConsoleAppender
    LogAppender <|.. FileAppender
    ConsoleAppender --> LogFormatter : uses
    FileAppender --> LogFormatter : uses
    Logger o-- LogAppender : fans out to
    Logger ..> LogMessage : creates
    Logger *-- LoggerBuilder : creates builder
    LoggerBuilder ..> FormatterFactory : selects formatter
    LoggerBuilder ..> Logger : builds
```

Formatters and appenders implement interfaces. Appenders hold formatter references. The logger holds a list of appenders. `LoggerBuilder` creates concrete appenders and produces a logger; it is a construction-time collaborator, not something used for every log call.

## 9. Execution Flow

1. `main` calls `Logger.createLogger()`, receiving a new builder with INFO threshold and a simple formatter by default.
2. `setMinimumLevel(INFO)` keeps the threshold at INFO.
3. `setFormatter(COMPLEX)` asks `FormatterFactory` for a `ComplexLogFormatter` and stores it.
4. `inConsole()` creates a console appender holding that formatter.
5. `inFile("application.log")` opens/creates the file and creates a file appender holding the same formatter.
6. `build()` validates configuration, then creates a logger. The logger copies the appender list.
7. `logger.debug(...)` is below INFO and returns without creating a message or writing.
8. INFO, WARN, and ERROR pass the filter. Each becomes one `LogMessage`, then both appenders format and output it.
9. `setMinimumLevel(ERROR)` changes the volatile threshold.
10. The next INFO is ignored. The ERROR passes and goes to both destinations.
11. `main` ends without closing the file appender. The writer lifecycle is therefore not explicit in this demo.

## 10. Design Alternatives & Trade-offs

| Decision | Current approach | Alternative and trade-off |
| --- | --- | --- |
| Logger construction | Fluent builder | Constructor/factory method is shorter for few options but gets hard to read as options grow. |
| Formatter selection | One formatter shared by all appenders created after selection | Let each appender choose its own formatter. This supports different output formats per destination but needs per-appender configuration in the builder. |
| Formatter creation | Enum plus switch factory | Pass a `LogFormatter` directly to builder. This removes the factory and makes custom formatters easier, but callers instantiate formatters themselves. |
| Output | Synchronous method calls | Async queue improves throughput and isolates slow I/O but requires shutdown/drain semantics and dropped-message policy. |
| File writer | Flush on every event | Batch flush can improve throughput but logs may be lost if the process exits abruptly. |
| JSON | Manual `String.format` | A JSON library handles escaping and structured fields correctly, at the cost of a dependency. |
| Threshold update | Mutable volatile field | Immutable logger config is simpler and predictable; runtime changes are useful but need null validation and clear visibility semantics. |

## 11. Extensibility & Future Requirements

- **Add a new destination:** Implement `LogAppender`, then add a builder method or allow a generic `addAppender` method.
- **Different formats per output:** Change builder configuration to pair each destination with a formatter, for example `inFile(name, formatterType)`.
- **Structured context:** Add fields/metadata to `LogMessage`, such as request id or component name, and format them consistently.
- **Asynchronous logging:** Add a queue-backed appender or asynchronous logger and define how shutdown flushes pending events.
- **Multiple files/rotation:** Replace basic `FileAppender` with a rotating appender; keep lifecycle and failure policy explicit.
- **Resource cleanup:** Make `Logger` `AutoCloseable` and close appenders that need cleanup, or have the builder return/own a lifecycle handle. The current logger has no path to close its file appender.
- **Custom formats:** Accept a `LogFormatter` instance in the builder in addition to the enum. Avoid relying on the factory switch if extensions must be registered externally.

## 12. Interview Perspective

### “Why use a builder for Logger?”

The logger has optional configuration (threshold, formatter, multiple appenders). A fluent builder names each choice and validates the final configuration, making call sites clearer than a long constructor with positional arguments. 

### “Why is the formatter attached to an appender?”

The appender knows its destination and formats before writing. This keeps `Logger` focused on threshold filtering and fan-out. A different design could format once in `Logger` and pass text to appenders, but then logger owns formatting policy and destinations cannot easily use different formats.

### “Is the builder inconsistent if formatter is changed after `inConsole()`?”

Yes, conceptually. `inConsole()` immediately creates an appender that captures the current formatter. Later changing the builder’s `formatter` field does not replace the formatter inside that appender. Call formatter selection before creating appenders, or redesign the builder to defer appender construction until `build()`.

### “Does this use the Singleton pattern?”

No. The logger constructor is private, but `Logger.createLogger()` creates a new builder each call and each `build()` can return a new logger. A private constructor alone does not make a class a Singleton.

### “What are the main improvements?”

Make formatter configuration order-safe, close file writers, use a JSON library, add constructor/method null validation, and decide whether each appender needs its own format. Keep the builder if logger configuration continues to have multiple options.

## 13. Code Improvements

Suggestions below are not applied to the Java source.

### Make formatter order impossible to get wrong

Current builder creates appenders immediately. One alternative is to store destination configuration and create appenders only in `build()`. A smaller API guard is to reject changing the formatter after the first appender:

```java
public LoggerBuilder setFormatter(FormaterType type) {
    if (!appenders.isEmpty()) {
        throw new IllegalStateException("Set formatter before adding appenders");
    }
    this.formatter = FormatterFactory.getFormatter(type);
    return this;
}
```

The source comments include this exact concern. Another reasonable design is to make formatter a per-appender argument, which is more flexible if console and file output should differ.

### Expose resource lifecycle

`FileAppender` is closeable, but `Logger` keeps it behind `LogAppender` and offers no close operation. A basic design is:

```java
class Logger implements AutoCloseable {
    @Override
    public void close() throws IOException {
        for (LogAppender appender : appenders) {
            if (appender instanceof FileAppender fileAppender) {
                fileAppender.close();
            }
        }
    }
}
```

For a larger system, add `close()` to a lifecycle interface implemented by resource-owning appenders, avoiding a concrete type check. The logger could then be used with try-with-resources.

### Validate inputs and use Java naming conventions

Validate null level, message, formatter type, formatter, filename, and appender arguments at the boundary. Rename `FormaterType` to `FormatterType` and `GetFormater` to `getFormatter`. Mark stable dependencies `private final` where they do not change. `minimumLevel` should remain mutable only because runtime threshold updates are an intended feature.

### Produce valid JSON

`JSONLogFormatter` currently interpolates raw message text. A message like `Payment failed: "declined"` breaks the JSON string. Use a JSON serializer or escape string values correctly; manual JSON construction is easy to get wrong.

### Consider builder reuse

The builder is mutable and can technically call `build()` more than once or continue adding appenders afterward. Because it creates file appenders immediately, repeated builds may share the same writer-bearing appender objects. Either document builders as single-use, reject method calls after `build()`, or defer concrete resource creation to `build()`.

## 14. Key Learnings

- Builder solves readable construction; it does not perform logging at runtime.
- `LogMessage` is the event, `LogFormatter` decides its text, and `LogAppender` sends it somewhere.
- The logger filters once and fans one event out to multiple destinations.
- An appender capturing a formatter explains why builder call order currently matters.
- Interfaces make formatter and destination implementations replaceable.
- A private constructor is not enough to make a Singleton.
- Resource-owning objects need a clear close/shutdown path.
- Valid JSON requires escaping; a string that looks JSON-like may still be invalid.
