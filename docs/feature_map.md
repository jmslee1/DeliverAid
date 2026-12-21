# DeliverAid: features and where they are

Each row points to the code, document or test for one feature. Paths are relative to the repository root; test IDs refer to `docs/test_plan.md`.

## Object-oriented design

| Evidence | Where |
|---|---|
| MVC: model, view, controller created by the app | `app/DeliverAidApp`, `DeliverAidModel`, `DeliverAidView`, `DeliverAidController` |
| Façade: one controller method per user action (`saveJob`, `assignDriver`, `advanceJob`, `endShift`...) | `app/DeliverAidController` |
| Singleton | `dao/DBConnection` |
| DAO interfaces and implementations | `dao/*DAO`, `dao/*DAOImpl` |
| Observer | `ObservableList`/`FilteredList` in `DeliverAidModel`; `server/DispatchListener`, `server/TelemetryListener`, `client/DriverConnection.Listener` |
| Producer/consumer | `demo/TelemetryBuffer`, `server/TelemetryProcessor` |
| Strategy | `server/TelemetrySource` with `TelemetryReceiver` and `NioTelemetryReceiver` |
| Rules in the model (information expert) | `model/JobStatus`, `model/RoutePlanner`, `model/DriverMatcher`, TDG check in `DeliverAidModel.storeJob` |
| Custom exception | `model/DeliverAidException` |
| Design-pattern note | `docs/patterns.md` |
| Javadoc on every public member, zero doclint warnings | `build\javadoc` from `scripts/build.bat` (test K-01, K-03) |

## User interfaces (JavaFX and Swing)

| Evidence | Where |
|---|---|
| JavaFX console: BorderPane root swapping Welcome, Setup and Dispatch; TabPane of TableViews; GridPane/AnchorPane forms with ColumnConstraints; ProgressBar driven by textProperty listeners | `app/DeliverAidView` (tests C-02, S-02) |
| Menus with RadioMenuItem, CheckMenuItem and accelerators; toolbar; splash screen | `DeliverAidView`, `app/SplashStage` (C-01, C-03) |
| CSS light/dark themes, Modena/Caspian looks | `resources/*.css`, `DeliverAidController` (C-04) |
| FXML form with a code fallback | `resources/drivers_form.fxml` |
| Swing driver app: JFrame + ActionListener, CardLayout screens, SpringLayout login, JSpinner, JComboBox, FocusAdapter + JProgressBar, GridLayout and FlowLayout panels, JMenuBar with radio and check items, JToolBar, close confirmation | `client/DriverClientFrame` (R-01 to R-07) |
| Swing vs JavaFX comparison | `docs/swing_vs_javafx.md` |
| Three runnable JARs, Javadoc and a jpackage image from a build script | `scripts/build.bat` (K-01 to K-04) |
| Written test plan with results | `docs/test_plan.md` |
| Demo video | link: https://drive.google.com/file/d/1tOubXnd2HaS_IyvFPVpewNWq1BQGbTXu/view?usp=sharing

## Concurrency

| Evidence | Where |
|---|---|
| A thread per driver connection from an ExecutorService | `server/DispatchServer` (cached pool), `server/ClientHandler` |
| Producer/consumer as a monitor: synchronized put/take, wait/notifyAll, Runnable producer, Thread consumer | `demo/TelemetryBuffer`, `SensorSimulator`, `ReadingWriter`, `ProducerConsumerDemo` (T-01) |
| Producer/consumer with LinkedBlockingQueue feeding a database writer thread | `server/TelemetryProcessor`, `demo/TelemetryDemo` (T-02) |
| Clean stops with a volatile flag and interrupt(); join() | `SensorSimulator`, `ReadingWriter`, `TelemetryReceiver`, `ProducerConsumerDemo` |
| Shared state: ConcurrentHashMap, CopyOnWriteArrayList, synchronized send | `DispatchServer`, `ClientHandler` |
| Named threads and priorities | `ProducerConsumerDemo`, `TelemetryProcessor`, `DispatchServer` |
| Live countdown on a JavaFX Timeline | `DeliverAidController`, `DeliverAidView.timeLeft` (D-02) |
| UI thread rules: Task<T>, Platform.runLater, SwingWorker, EventQueue.invokeLater, javax.swing.Timer | `DeliverAidController`, `DriverClientFrame` (T-03) |

## Networking

| Evidence | Where |
|---|---|
| ServerSocket accept loop; BufferedReader/PrintWriter streams | `server/DispatchServer`, `server/ClientHandler` |
| Client Socket with UnknownHostException, timeout and ConnectException handling | `client/DriverConnection`, `DriverClientFrame.connectError` (R-04, R-05) |
| UDP telemetry every 5 s with DatagramSocket/DatagramPacket | `client/DriverConnection.sendReading`, `server/TelemetryReceiver` (N-04) |
| Non-blocking DatagramChannel + Selector variant | `server/NioTelemetryReceiver` (N-10) |
| URL connection with getProtocol/getHost/getPort/getFile, offline fallback | `app/AddressLookup`, `DeliverAidController.lookUpLocation` (S-05, S-06) |
| Text protocol HELLO, ASSIGN, EVENT, ACK, TELEMETRY, ALERT, BYE, validated on arrival; server-pushed alerts | `server/Protocol`, `ClientHandler`, `DispatchServer.alertDriver` (N-05, N-08, N-11) |
| Sequence and deployment diagrams | `docs/uml/seq_driver_shift`, `docs/uml/deploy_deliveraid` |
| Server, console and three driver clients through a full job with an excursion alert | Tests N-01 to N-07 |

## Persistence

| Evidence | Where |
|---|---|
| SQLite through JDBC; Singleton creating six tables with foreign keys | `dao/DBConnection` |
| One DAO per entity: PreparedStatement, generated keys, try-with-resources, ResultSet mapping | `dao/*DAOImpl` |
| ISO 8601 dates, 0/1 booleans | `dao/DbTime`, `DriverDAOImpl` |
| Transactions: status change plus custody event, commit and rollback | `dao/JobDAOImpl.insert`, `advance` (P-03) |
| DAO calls off the UI thread in Task<T> | `DeliverAidController.inBackground` |
| GROUP BY ranking query; CSV run report | `JobDAOImpl.onTimeRanking`, `app/ReportWriter` (D-08, D-09) |
| DAO tests against in-memory SQLite | `demo/DaoTest` (P-01) |
| Second strategy: Java serialization of settings (Serializable, serialVersionUID, transient) with safe defaults | `app/AppSettings` (C-06) |

## UML documentation

| Evidence | Where |
|---|---|
| Use case diagram with system boundary, include/extend | `docs/uml/uc_deliveraid` |
| Salt wireframes: dispatch screen, setup form | `docs/uml/wf_dispatch`, `wf_manage_setup` |
| Class diagrams: domain model with multiplicities; MVC/DAO structure | `docs/uml/` class diagrams |
| Activity and state diagrams | `docs/uml/act_shift`, state diagram |
| Sequence and deployment diagrams | `docs/uml/seq_driver_shift`, `deploy_deliveraid` |
| Each diagram kept as .puml with its rendered .png | `docs/uml/` |

## User experience

| Evidence | Where |
|---|---|
| UX note: three most frequent tasks one click away; KISS; helpers suggest without taking control | `docs/ux_note.md`; Suggest driver (D-05) |
| English and French through resource bundles | `resources/messages_en.properties`, `messages_fr.properties` (C-05) |
| Theme, look and language saved between sessions | `AppSettings` (C-06) |
| Form-completeness feedback, validation, clear alerts | progress bars, rule messages (S-02 to S-09), ALERT line (N-05) |
| Keyboard accelerators; confirmation before delete and exit | `DeliverAidView`, `DeliverAidController` (C-03, C-07, S-10) |
