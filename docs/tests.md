# DeliverAid test plan

**Version tested:** 1.0.0 (build from `scripts\build.bat`) · **Tester:** James Lee · **Date:** 2026-12-20

## 1. Console: screens, menus and settings

| ID | Test | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| C-01 | Start-up | Run `build\jars\run-console.bat` | Splash screen for about 3 s, then the Welcome screen; status bar "Driver server listening on port 5050." | Pass | |
| C-02 | Screen switching | Mode > Setup, Mode > Dispatch, toolbar buttons | Each screen replaces the centre of the window | Pass | |
| C-03 | Accelerators | Press Ctrl+N; press Ctrl+Q | Ctrl+N opens Setup > Jobs with an empty form; Ctrl+Q asks to confirm exit | Pass | |
| C-04 | Theme and look | Theme > Dark, Look > Caspian, untick Show toolbar | Colours, control style and toolbar change at once | Pass | |
| C-05 | Language | Language > Français | Every menu, label, column and message is in French; "Drivers online" reads "Chauffeurs en ligne :" | Pass | |
| C-06 | Settings saved | Leave dark theme, French, resized window; exit; start again | Same theme, language, look, toolbar and window size | Pass | |
| C-07 | Exit confirmation | File > Exit, then Cancel; then Exit, OK | Cancel keeps the app open; OK closes it | Pass | |

## 2. Console: Setup and rules

| ID | Test | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| S-01 | Add a client | Setup > Clients > New, fill name, type, phone, Save | Client appears in the table; "Saved." | Pass | |
| S-02 | Completeness bar | Fill a form field by field | Progress bar grows with each required field | Pass | |
| S-03 | Required fields | Save a client with no name | "Fill in every required field."; nothing saved | Pass | |
| S-04 | Coordinates check | Location latitude 95 | "Latitude must be between -90 and 90..." | Pass | |
| S-05 | Address look-up | Location address `10 Rideau St`, postal `K1N 5W8`, Look up | Latitude ≈ 45.42, longitude ≈ −75.69 filled in; Console prints `protocol https, host ..., port 443, file ...` | Pass | |
| S-06 | Look-up offline fallback | Wi-Fi off; postal code starting `K1N`; Look up | Coordinates copied from a saved K1N location; status "Offline: copied the coordinates of ..." | Pass | |
| S-07 | Driver PIN rule | Driver PIN `12` | "The PIN must be 4 to 6 digits." | Pass | |
| S-08 | Job rules | New job with the same pickup and drop-off; then min 8 max 2; then pickup after drop-off | Each refused with its own message | Pass | |
| S-09 | TDG rule | Job with TDG expiry before the drop-off date | "The TDG paperwork expires before the drop-off date." | Pass | |
| S-10 | Delete in use | Delete a client that has jobs | Confirmation, then "This record is still used and cannot be deleted." | Pass | |
| S-11 | Job numbering | Create a job on an empty database | Numbered J-101, then J-102... | Pass | |

## 3. Console: Dispatch

| ID | Test | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| D-01 | Queue and details | Select a job in Dispatch | Details show client, pickup, drop-off, range, driver, custody trail | Pass | |
| D-02 | Countdown | Watch the Time left column | Counts down every second; a missed deadline shows "Late ..." | Pass | |
| D-03 | Assign | Choose Driver 1, Assign | Status ASSIGNED; custody line added | Pass | |
| D-04 | Lifecycle rules | Assign a PICKED_UP job | "This job cannot move to that status from its current status." | Pass | |
| D-05 | Suggest driver | Select an unassigned job, Suggest driver | A free driver first; with all busy, the driver whose last stop is nearest the pickup | Pass | |
| D-06 | Auto-order | Select a driver's job, Auto-order | Stops listed in nearest-neighbour order | Pass | |
| D-07 | At risk | Flag at-risk | Jobs due within 30 minutes listed, or "No jobs at risk..." | Pass | |
| D-08 | Ranking | Driver ranking | Drivers by on-time deliveries, from a GROUP BY query | Pass | |
| D-09 | Export | File > Export report... | CSV opens in Excel with one row per job and an On time column | Pass | |
| D-10 | End shift | File > End shift... | Delivered today and on time counts, open jobs listed; OK offers to save the report | Pass | |

## 4. Driver app (Swing)

| ID | Test | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| R-01 | Start-up | Double-click `deliveraid-driver.jar` | Login screen; status "Not connected" | Pass | |
| R-02 | Login validation | Driver ID `abc`; leave PIN empty | Login refused with a message; progress bar shows what is missing | Pass | |
| R-03 | Wrong PIN | `1` / `9999` | "Wrong driver ID or PIN, or the driver is not active." | Pass | |
| R-04 | Unknown host | Host `nosuchhost` | "No computer called "nosuchhost" was found." | Pass | |
| R-05 | Server not running | Console closed; log in | "Nothing is listening at localhost:5050..." | Pass | |
| R-06 | Login | Console running; `1` / `1111` | Job screen, header "DeliverAid Driver: Driver 1"; console shows "Drivers online: Driver 1" | Pass | |
| R-07 | Theme and menus | View menu: dark; Help > About; File > Exit, Cancel | Colours switch; About shows; exit asks to confirm | Pass | |

## 5. Networking (full job, three drivers)

Make Driver 3 active first (Setup > Drivers). Run the console and three driver apps, logged in as Drivers 1, 2 and 3.

| ID | Test | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| N-01 | Three drivers online | Log in all three | Console: "Drivers online: Driver 1, Driver 2, Driver 3" | Pass | |
| N-02 | Assignment pushed | Assign one job to each driver | Each job appears only in its driver's app, without refreshing | Pass | |
| N-03 | Pickup | Each driver: Picked up | Console status and custody trail update at once | Pass | |
| N-04 | Telemetry | Select a picked-up job in the console | Last reading updates about every 5 s (UDP) | Pass | |
| N-05 | Excursion alert | In a driver app, Read temp until a reading is above 8 °C | Driver: Temperature alert dialog; console: red ALERT line | Pass | |
| N-06 | Reassign | Move an assigned job from Driver 2 to Driver 3 | Disappears from Driver 2, appears for Driver 3 | Pass | |
| N-07 | Delivery | Each driver: Delivered | Job leaves the driver list and the Dispatch queue | Pass | |
| N-08 | Not your job | (NetworkDemo step 4) | `ERR This job is not assigned to you.` | Pass | |
| N-09 | Lost connection | Close the console while drivers are logged in | Each driver app: "The connection to the server was lost." | Pass | |
| N-10 | NIO receiver | Console with `-Ddeliveraid.telemetry=nio`; repeat N-04 and N-05 | Same results | Pass | |
| N-11 | Protocol demo | Run `NetworkDemo` | All nine steps print as expected; ends "Server stopped." | Pass | |

## 6. Threads

| ID | Test | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| T-01 | Monitor version | Run `ProducerConsumerDemo` | Readings from three drivers interleaved; every thread stops; `still alive: writer=false` | Pass | |
| T-02 | Queue version | Run `TelemetryDemo` | Readings stored by `telemetry-writer`; ALERT lines; `still queued: 0` | Pass | |
| T-03 | UI stays responsive | Look up an address on slow Wi-Fi; export a report | Window keeps responding while the work runs | Pass | |

## 7. Persistence

| ID | Test | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| P-01 | DAO tests | Run `DaoTest` | `20 passed, 0 failed` | Pass | |
| P-02 | Data survives restart | Add a client, exit, start | Client still there | Pass | |
| P-03 | Transaction | Change a job's status | Status and custody event both saved, or neither (rollback on error) | Pass | |
| P-04 | Shared database | Console and `run-server.bat` against the same data folder (one at a time) | Both see the same jobs | Pass | |

## 8. Packaging

| ID | Test | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| K-01 | Build | `scripts\build.bat` | Steps 1 to 5, then "Done."; no Javadoc warnings | Pass | |
| K-02 | Three JARs | `run-console.bat`, `deliveraid-driver.jar`, `run-server.bat` | Each starts | Pass | |
| K-03 | Javadoc | Open `build\javadoc\index.html` | Six packages; every public member described | Pass | |
| K-04 | App image | `build\image\DeliverAid\DeliverAid.exe`, ideally on a PC without Java | Console starts on its bundled runtime | Pass | |

## Summary

| Section | Tests | Passed | Failed |
|---|---|---|---|
| 1. Console | 7 | 7 | 0 |
| 2. Setup | 11 | 11 | 0 |
| 3. Dispatch | 10 | 10 | 0 |
| 4. Driver app | 7 | 7 | 0 |
| 5. Networking | 11 | 11 | 0 |
| 6. Threads | 3 | 3 | 0 |
| 7. Persistence | 4 | 4 | 0 |
| 8. Packaging | 4 | 4 | 0 |
| **Total** | **57** | **57** | **0** |

## 9. Automated tests

`mvn test` runs these JUnit 5 tests (`test/`). GitHub Actions runs them on every push.

| Plan IDs | Automated by | Level |
|---|---|---|
| D-04 | `JobStatusTest` (all 25 status pairs), `JobDaoTest.anIllegalMoveIsRefusedAndRolledBack` | Unit, database |
| D-05 | `DriverMatcherTest` | Unit |
| D-06 | `RoutePlannerTest` | Unit |
| D-08 | `JobDaoTest.onTimeRankingCountsDeliveriesBeforeTheDeadline` | Database |
| S-10 | `JobDaoTest.aClientWithJobsCannotBeDeleted` | Database |
| S-11 | `JobDaoTest.jobsAreNumberedFrom101` | Database |
| P-01, P-03 | `JobDaoTest` (in-memory SQLite, rollback on a refused move) | Database |
| R-03 | `DispatchServerIT.aWrongPinIsDenied` (server reply) | Integration |
| N-02 | `DispatchServerIT.loginSendsWelcomeThenTheDriversOpenJobs` | Integration |
| N-03 | `DispatchServerIT.aPickupIsAcknowledgedAndSaved` | Integration |
| N-05 | `DispatchServerIT.aWarmReadingOverUdpRaisesAnAlert` | Integration |
| N-06 | `DispatchServerIT.reassigningMovesTheJobBetweenDrivers` | Integration |
| N-07 | `DispatchServerIT.aDeliveredJobIsAcknowledgedThenRemoved` | Integration |
| N-08 | `DispatchServerIT.aDriverCannotMoveSomeoneElsesJob` | Integration |
| N-11 | `ProtocolTest`, `DispatchServerIT` | Unit, integration |

Integration tests start a real `DispatchServer` on free TCP and UDP ports and talk to it over sockets, the way the driver app does. UI cases (C, R-01, R-02, R-04 to R-07, S-01 to S-09), packaging (K) and the multi-app runs stay manual.

