# Design patterns in DeliverAid

Each entry gives the problem, the solution as built, where it is, and its consequences.

## Model-View-Controller (MVC)
- **Problem:** UI code, rules and data tangled together are hard to change and test.
- **Solution:** `DeliverAidModel` holds the data and enforces the rules; `DeliverAidView` builds the controls and exposes them only through getters; `DeliverAidController` wires events to the model and updates the view. `DeliverAidApp` creates the model, controller and view.
- **Where:** `deliveraid.app`
- **Consequences:** the view can be rebuilt (language switch) without touching data; the data layer is tested without a screen (`DaoTest`). The controller grows large because it coordinates everything.

## Façade
- **Problem:** the view should not know about DAOs, threads, the server or files.
- **Solution:** the controller offers one method per user action (`saveJob`, `assignDriver`, `advanceJob`, `endShift`, `exportReport`, `lookUpLocation`...) and hides the work behind it: background tasks, database calls, pushing changes to drivers.
- **Where:** `DeliverAidController`
- **Consequences:** one place to read what each button does; the façade must stay thin, delegating rules to the model.

## Observer
- **Problem:** several parts of the program must react when something changes, without the source knowing who listens.
- **Solution:** JavaFX `ObservableList` and `FilteredList` (tables refresh when the lists change); `textProperty()` listeners (form completeness); custom listener interfaces for network events: `DispatchListener`, `TelemetryListener`, `DriverConnection.Listener`, using `CopyOnWriteArrayList` so listeners may be added while events fire.
- **Where:** `DeliverAidModel`, `DeliverAidView`, `deliveraid.server`, `deliveraid.client`
- **Consequences:** loose coupling between server and UI; listeners run on the caller's thread, so UI listeners must hand work over with `Platform.runLater` / `EventQueue.invokeLater`.

## Data Access Object (DAO)
- **Problem:** SQL spread through the program ties it to one database and makes it hard to test.
- **Solution:** one interface per entity (`ClientDAO`, `LocationDAO`, `DriverDAO`, `JobDAO`, `CustodyEventDAO`, `TempReadingDAO`) with a JDBC implementation (`...DAOImpl`). The model and server depend on the interfaces.
- **Where:** `deliveraid.dao`
- **Consequences:** the database can change behind the interfaces; `DispatchServer` accepts DAOs in its constructor, so it can run on test data. More files per entity.

## Singleton
- **Problem:** every DAO needs the same database settings and the tables must be created once.
- **Solution:** `DBConnection.getInstance()` returns the one instance, which knows the URL, creates the six tables on first use, and opens connections with foreign keys and a busy timeout.
- **Where:** `DBConnection`
- **Consequences:** one place for database setup; global state, so tests switch it with `useDatabase(MEMORY_URL)` before first use.

## Producer/consumer
- **Problem:** readings arrive from many drivers at once; storing each one on the receiving thread would block the network.
- **Solution:** producers put readings in a queue; one consumer thread stores and checks them. Built twice: by hand as a monitor (`TelemetryBuffer`: `synchronized`, `wait`, `notifyAll`) and with `LinkedBlockingQueue` (`TelemetryProcessor`).
- **Where:** `deliveraid.demo`, `TelemetryProcessor`
- **Consequences:** network threads never wait on the database; the queue is bounded, so readings are dropped (not blocked) when it is full.

## Strategy
- **Problem:** UDP readings can be received with blocking or non-blocking I/O; the server should not care which.
- **Solution:** the `TelemetrySource` interface with two implementations, `TelemetryReceiver` (blocking `DatagramSocket`) and `NioTelemetryReceiver` (`DatagramChannel` + `Selector`), chosen at start-up by `-Ddeliveraid.telemetry`.
- **Where:** `deliveraid.server`
- **Consequences:** a new receiver needs no change to `DispatchServer`.

## Information Expert (GRASP)
- **Problem:** where should each rule live?
- **Solution:** with the data it needs: `JobStatus.canMoveTo` owns the status lifecycle; `RoutePlanner` orders stops and measures distances; `DriverMatcher` ranks drivers; `ReportWriter` decides "on time".
- **Where:** `deliveraid.model`, `ReportWriter`
- **Consequences:** rules are found and tested in one place; the server and the console apply the same `JobStatus` rules.

## Immutable value objects
- **Problem:** data passed between threads must not change underneath a reader.
- **Solution:** records: `Transition`, `DriverScore`, `DriverJob`, `RoutePlanner.Stop`, `DriverMatcher.Match`, `ReportWriter.ShiftSummary`, `DeliverAidModel.Snapshot`.
- **Consequences:** safe to share across threads without locks.

## Encapsulation
- **Problem:** fields changed from anywhere break rules silently.
- **Solution:** private fields with getters and setters in the model classes; the view exposes controls only through getters; rule violations raise `DeliverAidException` with a message key.
- **Consequences:** every change passes through code that can check it.
