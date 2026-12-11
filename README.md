# Campus Computer Library

A schedule-based workstation booking system for a campus computer lab, built with **JavaFX** and a **custom hash table** (separate chaining with dynamic rehashing).

Students pick a date and a one-hour start time, and the system assigns the first free computer automatically. When all computers are taken for that hour, the student joins a first-come, first-served waiting line and is notified as soon as a PC frees up.

<!-- Add a screenshot: put the image in docs/ and uncomment the line below -->
<!-- ![Book screen](docs/screenshot.png) -->

## Features

- **Book a computer** by name, date and hour (8 AM to 5 PM start times, up to 7 days ahead).
- **Automatic assignment** of the first available PC out of 6.
- **Waiting line per time slot** (FIFO queue). If a booked student cancels, the first person in line gets the PC and sees a popup with a beep.
- **Duplicate protection:** the same name cannot book the same date and hour twice.
- **Past times are rejected.**
- **Live availability grid** showing which PC is free or booked, and who booked it.
- **Waiting tab** showing your queue number, assigned PC or position in line, with a cancel button.
- **Staff tab** (PIN protected) to view all bookings, cancel any booking by queue number, or reset everything.

## How It Works

### Data structures

| Structure | Used for |
|---|---|
| Custom `HashTable<K, V>` (separate chaining) | Look up a booking by queue number; duplicate check using a `name\|slot` key |
| `TreeMap<LocalDateTime, Slot>` | Keeps time slots in chronological order |
| `Queue<Booking>` (`LinkedList`) | FIFO waiting line for each slot |
| `Booking[]` per slot | The 6 computers for that hour |

### Custom hash table

Implemented from scratch in `ComputerScheduler.java`:

- **Collision handling:** separate chaining (a linked chain of nodes in each bucket).
- **Hash function:** bit-mixing of `hashCode()`, mapped to a bucket with modulo.
- **Dynamic rehashing:** the bucket array doubles when the load factor exceeds `0.75`, and every node is placed again.
- **Operations:** `put`, `get`, `containsKey`, `remove`, `clear`, with average O(1) time.
- The Staff tab shows live stats: entries, capacity, load factor, rehash count and collisions.

## Project Structure

```
src/main/java/com/template/
├── Main.java                 # JavaFX entry point (loads scheduler.fxml)
├── ComputerScheduler.java    # Booking logic: HashTable, Booking, Slot, Scheduler (no GUI code)
└── SchedulerController.java  # FXML controller: button handlers and screen updates

src/main/resources/com/template/
├── scheduler.fxml            # Book, Waiting and Staff screens
└── scheduler.css             # Look and feel (keep next to scheduler.fxml)
```

The booking logic is separate from the interface, so `Scheduler` can be tested without starting JavaFX.

## Requirements

- JDK 17 or newer
- JavaFX 17 or newer (modules `javafx.controls` and `javafx.fxml`)

Adjust these to match your own setup.

## Run

Run `com.template.Main` from your IDE or build tool.

With Maven and the JavaFX plugin:

```bash
mvn clean javafx:run
```

With the command line (replace the path with your JavaFX SDK `lib` folder):

```bash
javac --module-path /path/to/javafx-sdk/lib --add-modules javafx.controls,javafx.fxml -d out src/main/java/com/template/*.java
java  --module-path /path/to/javafx-sdk/lib --add-modules javafx.controls,javafx.fxml -cp out:src/main/resources com.template.Main
```

On Windows use `;` instead of `:` in the classpath.

> **Note:** `Main` loads `scheduler.fxml` from the same package folder (`com/template/`). The `main` method inside `ComputerScheduler.java` instead looks for `/scheduler.fxml` at the resource root, so use `Main` unless you move the FXML files.

## Usage

1. **Book tab:** enter your name, choose a date and time, and press **Book**.
2. **Waiting tab:** see your queue number and PC (or your place in line). Press **Cancel booking** to give up your spot.
3. **Staff tab:** enter the staff PIN to cancel a booking by queue number (for example `14`) or reset all bookings.

The default staff PIN is `1234` and is set by `STAFF_PIN` in `SchedulerController.java`. Change it before using the system for anything real.

## Configuration

| Setting | Where | Default |
|---|---|---|
| Number of computers | `new Scheduler(6)` in `SchedulerController` (and the 6 `pc` labels in `scheduler.fxml`) | 6 |
| Opening / last start hour | `OPEN_HOUR`, `LAST_HOUR` in `ComputerScheduler` | 8 / 17 |
| Days you can book ahead | `DAYS_AHEAD` in `ComputerScheduler` | 7 |
| Hash table load factor | `MAX_LOAD` in `HashTable` | 0.75 |
| Staff PIN | `STAFF_PIN` in `SchedulerController` | `1234` |

## Limitations

- Bookings are kept in memory only and are lost when the app closes.
- The staff PIN is stored in the source code and is not secure.
- One window, one user at a time (no network or multi-user support).

## Author

Your Name, Section, College of Information Technology
