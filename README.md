# DeliverAid: Courier manager prototype

Demo video: https://drive.google.com/file/d/1tOubXnd2HaS_IyvFPVpewNWq1BQGbTXu/view?usp=sharing

## Requirements

| Component | Version |
|---|---|
| JDK | 26.0.1 |
| JavaFX SDK | 27.0.1.1 |
| sqlite-jdbc | 3.54.1.0 (included in `lib/`) |
| IDE | Eclipse |

## VM arguments

JavaFX console (uses JavaFX and SQLite):

    --module-path "C:\javafx-sdk-27.0.1.1\lib" --add-modules javafx.controls,javafx.fxml,javafx.graphics --enable-native-access=javafx.graphics,ALL-UNNAMED

Server and database-only programs:

    --enable-native-access=ALL-UNNAMED

Replace the SDK path with your own.

## Eclipse setup

1. Create a User Library named `JavaFX` with all JARs from your JavaFX SDK `lib` folder, and add it to the project's **Modulepath**.
2. Add `lib/sqlite-jdbc-3.54.1.0.jar` to the project's **Classpath**.
3. Set the project's JRE System Library and compiler compliance to JDK 26.

## Project structure

- `src/deliveraid/app`: JavaFX dispatcher console
- `src/deliveraid/model`: entities and `JobStatus`
- `src/deliveraid/dao`: database access
- `src/deliveraid/server`: dispatch server
- `src/deliveraid/client`: Swing driver client
- `src/deliveraid/demo`: setup checks and pattern demos
- `resources`: properties, CSS, images
- `lib`: third-party JARs
- `docs/uml`: PlantUML diagrams
- `scripts`: build scripts

## Automated tests

Requires JDK 21 or later and Maven.

    mvn test

This builds the model, database, server and driver client packages and runs the JUnit 5 tests in `test/`:

- `JobStatusTest`, `RoutePlannerTest`, `DriverMatcherTest`: lifecycle rules, route order and driver suggestion
- `ProtocolTest`: message encoding
- `JobDaoTest`: DAOs against in-memory SQLite, including transaction rollback
- `DispatchServerIT`: a live dispatch server on free ports, driven over TCP and UDP

The JavaFX console is not built by Maven; use `scripts/build.bat` or Eclipse as above. See `docs/tests.md` section 9 for which test plan cases are automated.

