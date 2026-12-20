# Swing vs JavaFX in DeliverAid

DeliverAid has two desktop interfaces built with different toolkits: the dispatcher console in **JavaFX** (`deliveraid.app`) and the driver app in **Swing** (`deliveraid.client`). This note compares the two as they were actually used.

## At a glance

| | Swing (driver app) | JavaFX (console) |
|---|---|---|
| Ships with the JDK | Yes (`java.desktop`) | No: separate SDK, on the module path |
| Main window | `JFrame` | `Stage` + `Scene` |
| Layout | Layout managers set on containers: `BorderLayout`, `CardLayout`, `SpringLayout`, `GridLayout`, `FlowLayout` | Layout panes that are nodes: `BorderPane`, `TabPane`, `GridPane`, `AnchorPane`, `VBox`, `HBox` |
| Switching screens | `CardLayout.show(cards, name)` | `BorderPane.setCenter(node)` |
| Events | `ActionListener` with action commands, one `actionPerformed` switch | A lambda per control: `button.setOnAction(e -> ...)` |
| Data binding | None: values copied into components by hand | Properties and `ObservableList`: tables update when the list changes |
| Tables / lists | Not needed in the driver app (`JComboBox`) | `TableView` and `ListView` backed by `ObservableList` / `FilteredList` |
| Styling | Colours set in code (`applyColors`, recursive over components) | CSS files (`light.css`, `dark.css`, `deliveraid.css`) and Modena/Caspian user-agent stylesheets |
| Declarative UI | None | FXML (`drivers_form.fxml`) loaded with `FXMLLoader` |
| UI thread | Event Dispatch Thread | JavaFX Application Thread |
| Background work | `SwingWorker` (login), `EventQueue.invokeLater` (server messages) | `Task<T>` on an `ExecutorService` (database), `Platform.runLater` (server messages) |
| Timers | `javax.swing.Timer` (sensor readings every 5 s) | `Timeline` + `KeyFrame` (Time left countdown every 1 s) |
| Packaging | Plain runnable JAR, `java -jar` | Needs `--module-path` and `--add-modules`, or a jpackage image with JavaFX linked into its runtime |

## Same job, two toolkits

**A form with completeness feedback.** The driver login (Swing) uses `SpringLayout` with constraints between edges, and a `FocusAdapter` updates a `JProgressBar` when a field loses focus. The console forms (JavaFX) use `GridPane` with `ColumnConstraints`, and a `textProperty()` listener updates a `ProgressBar` on every keystroke. JavaFX properties make the live version shorter; Swing needed an explicit listener per field.

**Receiving data from a network thread.** Both apps receive server messages on a background thread. The driver app wraps each update in `EventQueue.invokeLater`; the console wraps each in `Platform.runLater`. The rule is the same in both: only the UI thread may change components.

**A slow operation.** Logging in may wait five seconds for the server, so the driver app runs it in a `SwingWorker` (`doInBackground` off the EDT, `done` back on it). The console runs every database call as a `Task<T>`, with `setOnSucceeded` and `setOnFailed` back on the JavaFX thread.

**Lists that change.** In the console, the Dispatch queue is a `FilteredList` over the jobs: when a job is delivered it disappears from the queue with no extra code. In the driver app, the job list is refilled by hand (`refreshJobList`) from a `LinkedHashMap` each time the server sends a change.

## Strengths and weaknesses seen in this project

**Swing**
- Strengths: always available, no extra libraries or VM arguments, a plain double-clickable JAR; layout managers give precise control (`SpringLayout`); mature and stable.
- Weaknesses: no binding, so more glue code; styling and dark mode by hand; dated default look.

**JavaFX**
- Strengths: properties, bindings and observable collections remove most update code; CSS theming; FXML separates layout from logic; `Timeline` and transitions for animation (splash screen, countdown); richer controls (`TableView`, `DatePicker`, `Spinner`).
- Weaknesses: a separate dependency since JDK 11, so every run and build needs the module path, and packaging needs the JavaFX jmods; slower first start (the startup lag noticed in testing).

## Why each app uses what it uses

The console is used all day by one dispatcher and shows changing tables, alerts and themes: JavaFX's binding and CSS pay off. The driver app is a small form plus a job list and must run anywhere with no setup: Swing's zero-dependency JAR fits. For a real product, the driver client would most likely be a mobile app instead; Swing was chosen here to show both toolkits.
