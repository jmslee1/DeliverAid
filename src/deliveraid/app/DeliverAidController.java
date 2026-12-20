/*
 * File: DeliverAidController.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import deliveraid.dao.DriverScore;
import deliveraid.dao.Transition;
import deliveraid.model.Client;
import deliveraid.model.DeliverAidException;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;
import deliveraid.model.Location;
import deliveraid.model.RoutePlanner;
import deliveraid.model.TempReading;
import deliveraid.server.DispatchListener;
import deliveraid.server.DispatchServer;
import deliveraid.server.TelemetryListener;
import javafx.application.Application;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * The console's controller and the single entry point for every user action
 * (Facade). It builds the view, binds it to the model's lists, and turns clicks
 * into model calls. Every database call runs as a {@link Task} on a single
 * background thread, so the window never freezes and database calls never
 * overlap; the result is applied to the lists back on the JavaFX thread. It also
 * keeps the language, look and theme choices, saves them on exit, and rebuilds
 * the view when the language changes.
 *
 * @author James Lee
 */
public class DeliverAidController {

	/** Base name of the text bundles: messages_en.properties, messages_fr.properties. */
	private static final String BUNDLE_NAME = "messages";

	/** Shared styles, applied in both themes. */
	private static final String BASE_CSS = "/deliveraid.css";

	/** Light theme stylesheet. */
	private static final String LIGHT_CSS = "/light.css";

	/** Dark theme stylesheet. */
	private static final String DARK_CSS = "/dark.css";

	/** How far ahead "Flag at-risk" looks for deadlines, in minutes. */
	private static final int AT_RISK_MINUTES = 30;

	/** Time format used in the job form. */
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

	/** The data and rules. */
	private final DeliverAidModel model;

	/** Display choices, loaded at start and saved on exit. */
	private final AppSettings settings;

	/**
	 * Runs database tasks one at a time on a background thread named "database".
	 * It is a daemon thread, so it never keeps the app running after the window
	 * closes.
	 */
	private final ExecutorService database = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "database");
		t.setDaemon(true);
		return t;
	});

	/**
	 * The server driver apps connect to. Its listeners are called on network
	 * threads, so each hands its work to the JavaFX thread with
	 * Platform.runLater.
	 */
	private final DispatchServer server = new DispatchServer();

	/**
	 * Redraws the Dispatch queue once a second so its Time left column counts
	 * down. A Timeline runs its frames on the JavaFX thread itself, so it may
	 * update the screen directly, with no Platform.runLater.
	 */
	private final Timeline countdown = new Timeline(
			new KeyFrame(Duration.seconds(1), e -> this.view.getDispatchJobTable().refresh()));

	/** Names of the drivers connected now, by driver ID. JavaFX thread only. */
	private final Map<Integer, String> onlineDrivers = new TreeMap<>();

	/** The main window. */
	private Stage stage;

	/** The main window's scene; its stylesheets set the theme. */
	private Scene scene;

	/** The current view; replaced when the language changes. */
	private DeliverAidView view;

	/** Current language. */
	private Locale locale;

	/** True when the dark theme is on. */
	private boolean dark;

	/** True when the Caspian look is on. */
	private boolean caspian;

	/** True when the toolbar is shown. */
	private boolean toolBarVisible;

	/**
	 * Creates the controller for a model.
	 *
	 * @param model the console's data
	 */
	public DeliverAidController(DeliverAidModel model) {
		this.model = model;
		this.settings = AppSettings.load(AppSettings.FILE);
		this.locale = Locale.forLanguageTag(settings.getLanguage());
		this.dark = settings.isDark();
		this.caspian = settings.isCaspian();
		this.toolBarVisible = settings.isToolBarVisible();
	}

	/**
	 * Builds the view, shows the window, then loads the data from the database in
	 * the background.
	 *
	 * @param stage the main window
	 */
	public void start(Stage stage) {
		this.stage = stage;
		if (caspian) {
			Application.setUserAgentStylesheet(Application.STYLESHEET_CASPIAN);
		}
		view = buildView();
		scene = new Scene(view.getRoot(), settings.getWidth(), settings.getHeight());
		applyTheme();
		view.prepareScreens();

		stage.setTitle(view.text("app.title"));
		stage.setScene(scene);
		stage.setOnCloseRequest(e -> {
			e.consume();
			confirmExit();
		});
		stage.show();

		countdown.setCycleCount(Timeline.INDEFINITE);
		countdown.play();

		view.setStatus(view.text("msg.loading"));
		inBackground(model::loadAll, snapshot -> {
			model.apply(snapshot);
			view.setStatus(view.text("status.ready"));
			startServer();
		});
	}

	// ======================= Dispatch server ======================= //

	/**
	 * Starts the dispatch server and connects its events to the screen. If a port
	 * is taken, for example by another copy of the server, the console still
	 * works but drivers cannot connect.
	 */
	private void startServer() {
		server.addListener(new DispatchListener() {
			@Override
			public void driverOnline(Driver driver) {
				Platform.runLater(() -> {
					onlineDrivers.put(driver.getId(), driver.getName());
					showOnlineDrivers();
					view.setStatus(format("msg.driverOnline", driver.getName()));
				});
			}

			@Override
			public void driverOffline(Driver driver) {
				Platform.runLater(() -> {
					onlineDrivers.remove(driver.getId());
					showOnlineDrivers();
					view.setStatus(format("msg.driverOffline", driver.getName()));
				});
			}

			@Override
			public void jobChanged(Transition t) {
				Platform.runLater(() -> {
					Job selected = selectedDispatchJob();
					model.applyTransition(t);
					if (selected != null) {
						reselect(selected.getId());
					}
					view.setStatus(format("msg.driverEvent", t.event().getActor(), t.job(), t.job().getStatus()));
				});
			}
		});
		server.getTelemetry().addListener(new TelemetryListener() {
			@Override
			public void onReading(TempReading reading) {
				Platform.runLater(() -> showReading(reading.getJobId(), reading));
			}

			@Override
			public void onExcursion(Job job, TempReading reading) {
				Platform.runLater(() -> {
					String text = format("msg.excursion", job, String.format("%.1f", reading.getCelsius()),
							String.format("%.0f", job.getTempMin()), String.format("%.0f", job.getTempMax()));
					view.getAlertLabel().setText(text);
					view.setStatus(text);
				});
			}
		});
		try {
			server.start();
			view.setStatus(format("msg.serverOn", String.valueOf(server.getPort())));
		} catch (IOException e) {
			view.setStatus(format("msg.serverOff", e.getMessage()));
		}
	}

	/** Lists the connected drivers under the Assign drop-down. */
	private void showOnlineDrivers() {
		String names = onlineDrivers.isEmpty() ? view.text("label.nobody")
				: String.join(", ", onlineDrivers.values());
		view.getOnlineLabel().setText(view.text("label.online") + " " + names);
	}

	// ======================= View setup ======================= //

	/**
	 * Creates a view in the current language, binds it to the model and wires
	 * every control.
	 *
	 * @return the ready view
	 */
	private DeliverAidView buildView() {
		DeliverAidView v = new DeliverAidView(loadBundle(locale));
		bind(v);
		wireWindow(v);
		wireSetup(v);
		wireDispatch(v);
		syncMenus(v);
		return v;
	}

	/**
	 * Connects tables and drop-downs to the model's lists. They refresh
	 * themselves whenever the lists change.
	 *
	 * @param v the view
	 */
	private void bind(DeliverAidView v) {
		v.getClientTable().setItems(model.getClients());
		v.getLocationTable().setItems(model.getLocations());
		v.getDriverTable().setItems(model.getDrivers());
		v.getJobTable().setItems(model.getJobs());
		v.getDispatchJobTable().setItems(model.getOpenJobs());

		v.getLocationClientBox().setItems(model.getClients());
		v.getJobClientBox().setItems(model.getClients());
		v.getJobPickupBox().setItems(model.getLocations());
		v.getJobDropoffBox().setItems(model.getLocations());
		v.getAssignDriverBox().setItems(model.getActiveDrivers());
	}

	/**
	 * Wires the menus, toolbar and Welcome screen.
	 *
	 * @param v the view
	 */
	private void wireWindow(DeliverAidView v) {
		v.getSetupItem().setOnAction(e -> v.showSetup());
		v.getSetupButton().setOnAction(e -> v.showSetup());
		v.getWelcomeSetupButton().setOnAction(e -> v.showSetup());

		v.getDispatchItem().setOnAction(e -> v.showDispatch());
		v.getDispatchButton().setOnAction(e -> v.showDispatch());
		v.getWelcomeDispatchButton().setOnAction(e -> v.showDispatch());

		v.getNewJobItem().setOnAction(e -> newJob());
		v.getExportItem().setOnAction(e -> exportReport());
		v.getEndShiftItem().setOnAction(e -> endShift());
		v.getExitItem().setOnAction(e -> confirmExit());

		v.getEnglishItem().setOnAction(e -> switchLanguage(Locale.ENGLISH));
		v.getFrenchItem().setOnAction(e -> switchLanguage(Locale.FRENCH));
		v.getModenaItem().setOnAction(e -> switchLook(false));
		v.getCaspianItem().setOnAction(e -> switchLook(true));
		v.getLightItem().setOnAction(e -> switchTheme(false));
		v.getDarkItem().setOnAction(e -> switchTheme(true));
		v.getShowToolbarItem().setOnAction(e -> {
			toolBarVisible = v.getShowToolbarItem().isSelected();
			settings.setToolBarVisible(toolBarVisible);
			v.setToolBarVisible(toolBarVisible);
		});
		v.getAboutItem().setOnAction(e -> showAbout());
	}

	/**
	 * Wires the four Setup tabs: Save, Delete, Clear, and filling each form when
	 * a table row is selected.
	 *
	 * @param v the view
	 */
	private void wireSetup(DeliverAidView v) {
		v.getClientTable().getSelectionModel().selectedItemProperty()
				.addListener((obs, oldValue, client) -> fillClientForm(client));
		v.getClientSaveButton().setOnAction(e -> saveClient());
		v.getClientDeleteButton().setOnAction(e -> deleteClient());
		v.getClientClearButton().setOnAction(e -> clearClientForm());

		v.getLocationTable().getSelectionModel().selectedItemProperty()
				.addListener((obs, oldValue, location) -> fillLocationForm(location));
		v.getLocationSaveButton().setOnAction(e -> saveLocation());
		v.getLocationDeleteButton().setOnAction(e -> deleteLocation());
		v.getLocationClearButton().setOnAction(e -> clearLocationForm());
		v.getLocationLookupButton().setOnAction(e -> lookUpLocation());

		v.getDriverTable().getSelectionModel().selectedItemProperty()
				.addListener((obs, oldValue, driver) -> fillDriverForm(driver));
		v.getDriverSaveButton().setOnAction(e -> saveDriver());
		v.getDriverDeleteButton().setOnAction(e -> deleteDriver());
		v.getDriverClearButton().setOnAction(e -> clearDriverForm());

		v.getJobTable().getSelectionModel().selectedItemProperty()
				.addListener((obs, oldValue, job) -> fillJobForm(job));
		v.getJobSaveButton().setOnAction(e -> saveJob());
		v.getJobDeleteButton().setOnAction(e -> deleteJob());
		v.getJobClearButton().setOnAction(e -> clearJobForm());
	}

	/**
	 * Wires the Dispatch screen: job selection, Assign, the status buttons and
	 * the helpers.
	 *
	 * @param v the view
	 */
	private void wireDispatch(DeliverAidView v) {
		v.getDispatchJobTable().getSelectionModel().selectedItemProperty()
				.addListener((obs, oldValue, job) -> showJobDetails(job));
		v.getAssignButton().setOnAction(e -> assignDriver());
		v.getPickedUpButton().setOnAction(e -> advanceJob(JobStatus.PICKED_UP, null));
		v.getDeliveredButton().setOnAction(e -> advanceJob(JobStatus.DELIVERED, null));
		v.getExceptionButton().setOnAction(e -> reportException());
		v.getSuggestDriverButton().setOnAction(e -> suggestDriver());
		v.getFlagAtRiskButton().setOnAction(e -> flagAtRisk());
		v.getAutoOrderButton().setOnAction(e -> autoOrderStops());
		v.getRankingButton().setOnAction(e -> showRanking());
	}

	// ======================= Clients ======================= //

	private void fillClientForm(Client c) {
		if (c == null) {
			return;
		}
		view.getClientNameField().setText(c.getName());
		view.getClientTypeBox().setValue(c.getType());
		view.getClientPhoneField().setText(c.getPhone());
	}

	private void saveClient() {
		Client selected = view.getClientTable().getSelectionModel().getSelectedItem();
		Client c = new Client();
		c.setId(selected == null ? 0 : selected.getId());
		c.setName(view.getClientNameField().getText().trim());
		c.setType(view.getClientTypeBox().getValue());
		c.setPhone(view.getClientPhoneField().getText().trim());
		inBackground(() -> model.storeClient(c), saved -> {
			model.putClient(saved);
			clearClientForm();
			status("msg.saved");
		});
	}

	private void deleteClient() {
		Client selected = view.getClientTable().getSelectionModel().getSelectedItem();
		if (selected != null && confirmDelete(selected.toString())) {
			runInBackground(() -> model.removeClient(selected), () -> {
				model.dropClient(selected.getId());
				clearClientForm();
				status("msg.deleted");
			});
		}
	}

	private void clearClientForm() {
		view.getClientTable().getSelectionModel().clearSelection();
		view.getClientNameField().clear();
		view.getClientTypeBox().setValue(null);
		view.getClientPhoneField().clear();
	}

	// ======================= Locations ======================= //

	private void fillLocationForm(Location l) {
		if (l == null) {
			return;
		}
		view.getLocationClientBox().setValue(model.findClient(l.getClientId()));
		view.getLocationLabelField().setText(l.getLabel());
		view.getLocationAddressField().setText(l.getAddress());
		view.getLocationPostalField().setText(l.getPostalCode());
		view.getLocationLatField().setText(String.valueOf(l.getLat()));
		view.getLocationLonField().setText(String.valueOf(l.getLon()));
	}

	private void saveLocation() {
		Location selected = view.getLocationTable().getSelectionModel().getSelectedItem();
		Client client = view.getLocationClientBox().getValue();
		Double lat = parseDouble(view.getLocationLatField().getText());
		Double lon = parseDouble(view.getLocationLonField().getText());
		if (lat == null || lon == null) {
			error("err.number");
			return;
		}
		Location l = new Location();
		l.setId(selected == null ? 0 : selected.getId());
		l.setClientId(client == null ? 0 : client.getId());
		l.setLabel(view.getLocationLabelField().getText().trim());
		l.setAddress(view.getLocationAddressField().getText().trim());
		l.setPostalCode(view.getLocationPostalField().getText().trim().toUpperCase());
		l.setLat(lat);
		l.setLon(lon);
		inBackground(() -> model.storeLocation(l), saved -> {
			model.putLocation(saved);
			clearLocationForm();
			status("msg.saved");
		});
	}

	/**
	 * Coordinates found for an address.
	 *
	 * @param lat        latitude
	 * @param lon        longitude
	 * @param borrowedFrom the saved location they were copied from when the
	 *                   lookup service could not be reached, or null
	 */
	private record Coordinates(double lat, double lon, Location borrowedFrom) {
	}

	/**
	 * Fills in the location's latitude and longitude from its address and postal
	 * code, looked up on the web in the background. Offline, it falls back to the
	 * coordinates of a saved location with a similar postal code.
	 */
	private void lookUpLocation() {
		String address = view.getLocationAddressField().getText().trim();
		String postal = view.getLocationPostalField().getText().trim();
		if (address.isEmpty()) {
			error("err.addressNeeded");
			return;
		}
		String query = postal.isEmpty() ? address : address + ", " + postal;
		Location similar = model.findSimilarLocation(postal);
		status("msg.lookingUp");
		inBackground(() -> {
			double[] found;
			try {
				found = AddressLookup.find(query);
			} catch (IOException e) {
				System.err.println("Address lookup failed: " + e);
				if (similar != null) {
					return new Coordinates(similar.getLat(), similar.getLon(), similar);
				}
				throw new DeliverAidException("err.lookupFailed", AddressLookup.LOOKUP_FAILED);
			}
			if (found == null) {
				throw new DeliverAidException("err.addressNotFound", AddressLookup.LOOKUP_FAILED);
			}
			return new Coordinates(found[0], found[1], null);
		}, c -> {
			view.getLocationLatField().setText(String.format(Locale.ROOT, "%.5f", c.lat()));
			view.getLocationLonField().setText(String.format(Locale.ROOT, "%.5f", c.lon()));
			if (c.borrowedFrom() == null) {
				status("msg.lookedUp");
			} else {
				view.setStatus(format("msg.lookupFallback", c.borrowedFrom().getLabel()));
			}
		});
	}

	private void deleteLocation() {
		Location selected = view.getLocationTable().getSelectionModel().getSelectedItem();
		if (selected != null && confirmDelete(selected.toString())) {
			runInBackground(() -> model.removeLocation(selected), () -> {
				model.dropLocation(selected.getId());
				clearLocationForm();
				status("msg.deleted");
			});
		}
	}

	private void clearLocationForm() {
		view.getLocationTable().getSelectionModel().clearSelection();
		view.getLocationClientBox().setValue(null);
		view.getLocationLabelField().clear();
		view.getLocationAddressField().clear();
		view.getLocationPostalField().clear();
		view.getLocationLatField().clear();
		view.getLocationLonField().clear();
	}

	// ======================= Drivers ======================= //

	private void fillDriverForm(Driver d) {
		if (d == null) {
			return;
		}
		view.getDriverNameField().setText(d.getName());
		view.getDriverPinField().setText(d.getPin());
		view.getDriverActiveBox().setSelected(d.isActive());
	}

	private void saveDriver() {
		Driver selected = view.getDriverTable().getSelectionModel().getSelectedItem();
		Driver d = new Driver();
		d.setId(selected == null ? 0 : selected.getId());
		d.setName(view.getDriverNameField().getText().trim());
		d.setPin(view.getDriverPinField().getText().trim());
		d.setActive(view.getDriverActiveBox().isSelected());
		inBackground(() -> model.storeDriver(d), saved -> {
			model.putDriver(saved);
			clearDriverForm();
			status("msg.saved");
		});
	}

	private void deleteDriver() {
		Driver selected = view.getDriverTable().getSelectionModel().getSelectedItem();
		if (selected != null && confirmDelete(selected.toString())) {
			runInBackground(() -> model.removeDriver(selected), () -> {
				model.dropDriver(selected.getId());
				clearDriverForm();
				status("msg.deleted");
			});
		}
	}

	private void clearDriverForm() {
		view.getDriverTable().getSelectionModel().clearSelection();
		view.getDriverNameField().clear();
		view.getDriverPinField().clear();
		view.getDriverActiveBox().setSelected(true);
	}

	// ======================= Jobs ======================= //

	private void fillJobForm(Job j) {
		if (j == null) {
			return;
		}
		view.getJobClientBox().setValue(model.findClient(j.getClientId()));
		view.getJobPickupBox().setValue(model.findLocation(j.getPickupLocationId()));
		view.getJobDropoffBox().setValue(model.findLocation(j.getDropoffLocationId()));
		view.getJobPickupDate().setValue(j.getPickupBy().toLocalDate());
		view.getJobPickupTime().setText(j.getPickupBy().format(TIME));
		view.getJobDropoffDate().setValue(j.getDropoffBy().toLocalDate());
		view.getJobDropoffTime().setText(j.getDropoffBy().format(TIME));
		view.getJobTempMinSpinner().getValueFactory().setValue((int) j.getTempMin());
		view.getJobTempMaxSpinner().getValueFactory().setValue((int) j.getTempMax());
		view.getJobTdgExpiry().setValue(j.getTdgExpiry());
	}

	private void saveJob() {
		LocalDateTime pickupBy = dateTime(view.getJobPickupDate().getValue(), view.getJobPickupTime().getText());
		LocalDateTime dropoffBy = dateTime(view.getJobDropoffDate().getValue(),
				view.getJobDropoffTime().getText());
		if (pickupBy == null || dropoffBy == null) {
			error("err.time");
			return;
		}
		Job selected = view.getJobTable().getSelectionModel().getSelectedItem();
		Client client = view.getJobClientBox().getValue();
		Location pickup = view.getJobPickupBox().getValue();
		Location dropoff = view.getJobDropoffBox().getValue();

		Job j = new Job();
		j.setId(selected == null ? 0 : selected.getId());
		j.setClientId(client == null ? 0 : client.getId());
		j.setPickupLocationId(pickup == null ? 0 : pickup.getId());
		j.setDropoffLocationId(dropoff == null ? 0 : dropoff.getId());
		j.setPickupBy(pickupBy);
		j.setDropoffBy(dropoffBy);
		j.setTempMin(view.getJobTempMinSpinner().getValue());
		j.setTempMax(view.getJobTempMaxSpinner().getValue());
		j.setTdgExpiry(view.getJobTdgExpiry().getValue());
		inBackground(() -> {
			Transition saved = model.storeJob(j);
			if (saved.job().getDriverId() != null) {
				server.pushJob(saved.job(), saved.job().getDriverId());
			}
			return saved;
		}, saved -> {
			model.applyTransition(saved);
			clearJobForm();
			status("msg.saved");
		});
	}

	private void deleteJob() {
		Job selected = view.getJobTable().getSelectionModel().getSelectedItem();
		if (selected != null && confirmDelete(selected.toString())) {
			runInBackground(() -> {
				model.removeJob(selected);
				server.removeJob(selected.getId(), selected.getDriverId());
			}, () -> {
				model.dropJob(selected.getId());
				clearJobForm();
				status("msg.deleted");
			});
		}
	}

	private void clearJobForm() {
		view.getJobTable().getSelectionModel().clearSelection();
		view.getJobClientBox().setValue(null);
		view.getJobPickupBox().setValue(null);
		view.getJobDropoffBox().setValue(null);
		view.getJobPickupDate().setValue(null);
		view.getJobPickupTime().clear();
		view.getJobDropoffDate().setValue(null);
		view.getJobDropoffTime().clear();
		view.getJobTempMinSpinner().getValueFactory().setValue(2);
		view.getJobTempMaxSpinner().getValueFactory().setValue(8);
		view.getJobTdgExpiry().setValue(null);
	}

	/** Opens an empty job form on the Setup screen. */
	private void newJob() {
		clearJobForm();
		view.showNewJob();
	}

	// ======================= Dispatch ======================= //

	/**
	 * Shows a job's details and custody trail on the Dispatch screen.
	 *
	 * @param job the selected job, or null to clear
	 */
	private void showJobDetails(Job job) {
		if (job == null) {
			view.getDetailClientLabel().setText("-");
			view.getDetailPickupLabel().setText("-");
			view.getDetailDropoffLabel().setText("-");
			view.getDetailTempRangeLabel().setText("-");
			view.getDetailLastReadingLabel().setText("-");
			view.getDetailDriverLabel().setText("-");
			view.getCustodyList().setItems(null);
			return;
		}
		Client client = model.findClient(job.getClientId());
		Location pickup = model.findLocation(job.getPickupLocationId());
		Location dropoff = model.findLocation(job.getDropoffLocationId());
		Driver driver = model.findDriver(job.getDriverId());

		view.getDetailClientLabel().setText(client == null ? "-" : client.getName());
		view.getDetailPickupLabel().setText(place(pickup) + "  (" + job.getPickupBy().format(TIME) + ")");
		view.getDetailDropoffLabel().setText(place(dropoff) + "  (" + job.getDropoffBy().format(TIME) + ")");
		view.getDetailTempRangeLabel()
				.setText((int) job.getTempMin() + " - " + (int) job.getTempMax() + " \u00B0C");
		view.getDetailLastReadingLabel().setText("-");
		view.getDetailDriverLabel().setText(driver == null ? "-" : driver.getName());
		view.getCustodyList().setItems(model.getCustody(job.getId()));

		int jobId = job.getId();
		inBackground(() -> model.loadLatestReading(jobId), reading -> showReading(jobId, reading));
	}

	/**
	 * Shows a job's latest temperature reading, if that job is still selected.
	 *
	 * @param jobId   the job the reading was loaded for
	 * @param reading the reading, or null if the job has none
	 */
	private void showReading(int jobId, TempReading reading) {
		Job selected = selectedDispatchJob();
		if (selected == null || selected.getId() != jobId) {
			return;
		}
		view.getDetailLastReadingLabel().setText(reading == null ? "-"
				: String.format("%.1f \u00B0C  (%s)", reading.getCelsius(), reading.getTime().format(TIME)));
	}

	private void assignDriver() {
		Job job = selectedDispatchJob();
		Driver driver = view.getAssignDriverBox().getValue();
		if (job == null) {
			error("err.selectJob");
			return;
		}
		if (driver == null) {
			error("err.selectDriver");
			return;
		}
		Integer previous = job.getDriverId();
		inBackground(() -> {
			Transition t = model.storeAssign(job.getId(), driver);
			server.pushJob(t.job(), previous);
			return t;
		}, t -> {
			model.applyTransition(t);
			reselect(job.getId());
			status("msg.assigned");
		});
	}

	/**
	 * Moves the selected job to a new status.
	 *
	 * @param next the new status
	 * @param note optional note for the custody trail
	 */
	private void advanceJob(JobStatus next, String note) {
		Job job = selectedDispatchJob();
		if (job == null) {
			error("err.selectJob");
			return;
		}
		Integer previous = job.getDriverId();
		inBackground(() -> {
			Transition t = model.storeAdvance(job.getId(), next, DeliverAidModel.DISPATCHER, note);
			server.pushJob(t.job(), previous);
			return t;
		}, t -> {
			model.applyTransition(t);
			reselect(job.getId());
			view.getAlertLabel().setText("");
			status("msg.statusChanged");
		});
	}

	/** Asks for a short note, then marks the selected job as an exception. */
	private void reportException() {
		if (selectedDispatchJob() == null) {
			error("err.selectJob");
			return;
		}
		TextInputDialog dialog = new TextInputDialog();
		dialog.setTitle(view.text("button.reportException"));
		dialog.setHeaderText(view.text("msg.exceptionNote"));
		Optional<String> note = dialog.showAndWait();
		note.ifPresent(text -> advanceJob(JobStatus.EXCEPTION, text.trim()));
	}

	/** Picks the active driver with the fewest open jobs in the Assign drop-down. */
	private void suggestDriver() {
		Driver d = model.suggestDriver(selectedDispatchJob());
		if (d == null) {
			error("err.noActiveDriver");
			return;
		}
		view.getAssignDriverBox().setValue(d);
		view.setStatus(view.text("msg.suggested") + " " + d.getName());
	}

	/** Lists open jobs whose next deadline is within the next 30 minutes. */
	private void flagAtRisk() {
		List<Job> atRisk = model.atRiskJobs(LocalDateTime.now(), AT_RISK_MINUTES);
		if (atRisk.isEmpty()) {
			view.getAlertLabel().setText(view.text("msg.noneAtRisk"));
		} else {
			String ids = atRisk.stream().map(Job::toString).collect(Collectors.joining(", "));
			view.getAlertLabel().setText(view.text("msg.atRisk") + " " + ids);
		}
	}

	/** Shows the best visiting order for the selected job's driver. */
	private void autoOrderStops() {
		Job job = selectedDispatchJob();
		Driver driver = job == null ? null : model.findDriver(job.getDriverId());
		if (driver == null) {
			error("err.selectAssignedJob");
			return;
		}
		List<RoutePlanner.Stop> route = model.routeFor(driver.getId());
		List<String> lines = new ArrayList<>();
		int n = 1;
		for (RoutePlanner.Stop stop : route) {
			String kind = view.text(stop.pickup() ? "field.pickup" : "field.dropoff");
			lines.add(n++ + ". " + stop.job() + "  " + kind + " " + stop.location().getLabel());
		}
		Alert alert = new Alert(Alert.AlertType.INFORMATION);
		alert.setTitle(view.text("button.autoOrder"));
		alert.setHeaderText(driver.getName());
		alert.setContentText(lines.isEmpty() ? view.text("msg.noStops") : String.join("\n", lines));
		alert.showAndWait();
	}

	/** Shows drivers ranked by on-time deliveries, from the database. */
	private void showRanking() {
		inBackground(model::loadRanking, ranking -> {
			List<String> lines = new ArrayList<>();
			int rank = 1;
			for (DriverScore s : ranking) {
				lines.add(MessageFormat.format(view.text("ranking.line"), rank++, s.name(), s.onTimeDeliveries(),
						s.totalDeliveries()));
			}
			Alert alert = new Alert(Alert.AlertType.INFORMATION);
			alert.setTitle(view.text("button.ranking"));
			alert.setHeaderText(view.text("button.ranking"));
			alert.setContentText(lines.isEmpty() ? view.text("msg.rankingEmpty") : String.join("\n", lines));
			alert.showAndWait();
		});
	}

	/** Asks where to save, then writes every job to a CSV report. */
	private void exportReport() {
		FileChooser chooser = new FileChooser();
		chooser.setTitle(view.text("menu.file.export"));
		chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
		chooser.setInitialFileName("deliveraid-report-" + LocalDate.now() + ".csv");
		File file = chooser.showSaveDialog(stage);
		if (file == null) {
			return;
		}
		List<String> lines = ReportWriter.lines(model);
		inBackground(() -> {
			ReportWriter.write(file.toPath(), lines);
			return file;
		}, saved -> view.setStatus(view.text("msg.exported") + " " + saved.getName()));
	}

	/**
	 * Ends the dispatcher's shift: shows how many jobs were delivered today and
	 * on time, lists the jobs still open, and offers to save the run report.
	 */
	private void endShift() {
		ReportWriter.ShiftSummary s = ReportWriter.summary(model, LocalDate.now());
		String open = s.open().isEmpty() ? view.text("label.nobody")
				: s.open().stream().map(Job::toString).collect(Collectors.joining(", "));
		Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
		alert.setTitle(view.text("menu.file.endShift"));
		alert.setHeaderText(view.text("msg.shiftSummary"));
		alert.setContentText(format("msg.shiftDetails", String.valueOf(s.delivered()), String.valueOf(s.onTime()),
				String.valueOf(s.open().size()), open));
		if (alert.showAndWait().filter(b -> b == ButtonType.OK).isPresent()) {
			exportReport();
		}
	}

	private Job selectedDispatchJob() {
		return view.getDispatchJobTable().getSelectionModel().getSelectedItem();
	}

	/**
	 * Selects a job in the Dispatch table again after the model replaced it, and
	 * refreshes its details. A delivered job has left the table, so the details
	 * clear.
	 *
	 * @param jobId the job to select
	 */
	private void reselect(int jobId) {
		Job job = model.findJob(jobId);
		if (job != null && job.getStatus().isOpen()) {
			view.getDispatchJobTable().getSelectionModel().select(job);
		} else {
			view.getDispatchJobTable().getSelectionModel().clearSelection();
		}
		showJobDetails(selectedDispatchJob());
	}

	// ======================= Language, look, theme ======================= //

	/**
	 * Rebuilds the view in another language, keeping the current screen and
	 * every display choice. The data stays, because it lives in the model.
	 *
	 * @param newLocale the language to switch to
	 */
	private void switchLanguage(Locale newLocale) {
		if (newLocale.getLanguage().equals(locale.getLanguage())) {
			return;
		}
		locale = newLocale;
		settings.setLanguage(newLocale.getLanguage());
		DeliverAidView.Screen screen = view.getCurrentScreen();
		view = buildView();
		scene.setRoot(view.getRoot());
		view.prepareScreens();
		view.show(screen);
		showOnlineDrivers();
		stage.setTitle(view.text("app.title"));
	}

	private void switchLook(boolean useCaspian) {
		caspian = useCaspian;
		settings.setCaspian(useCaspian);
		Application.setUserAgentStylesheet(caspian ? Application.STYLESHEET_CASPIAN : Application.STYLESHEET_MODENA);
	}

	private void switchTheme(boolean useDark) {
		dark = useDark;
		settings.setDark(useDark);
		applyTheme();
	}

	/**
	 * Makes a newly built view's menus and toolbar match the current choices.
	 *
	 * @param v the new view
	 */
	private void syncMenus(DeliverAidView v) {
		boolean french = locale.getLanguage().equals(Locale.FRENCH.getLanguage());
		v.getFrenchItem().setSelected(french);
		v.getEnglishItem().setSelected(!french);
		v.getCaspianItem().setSelected(caspian);
		v.getModenaItem().setSelected(!caspian);
		v.getDarkItem().setSelected(dark);
		v.getLightItem().setSelected(!dark);
		v.getShowToolbarItem().setSelected(toolBarVisible);
		v.setToolBarVisible(toolBarVisible);
	}

	/** Applies the shared stylesheet plus the light or dark theme to the scene. */
	private void applyTheme() {
		List<String> sheets = new ArrayList<>();
		addStylesheet(sheets, BASE_CSS);
		addStylesheet(sheets, dark ? DARK_CSS : LIGHT_CSS);
		scene.getStylesheets().setAll(sheets);
	}

	private void addStylesheet(List<String> sheets, String name) {
		URL url = getClass().getResource(name);
		if (url == null) {
			System.err.println("Stylesheet not found: " + name);
			return;
		}
		sheets.add(url.toExternalForm());
	}

	private ResourceBundle loadBundle(Locale loc) {
		try {
			return ResourceBundle.getBundle(BUNDLE_NAME, loc);
		} catch (MissingResourceException e) {
			System.err.println("No text bundle for " + loc + "; using English.");
			return ResourceBundle.getBundle(BUNDLE_NAME, Locale.ENGLISH);
		}
	}

	// ======================= Dialogs and messages ======================= //

	/**
	 * Work that returns a result and may throw.
	 *
	 * @param <T> the result type
	 */
	@FunctionalInterface
	private interface Work<T> {
		T call() throws Exception;
	}

	/** Work with no result that may throw. */
	@FunctionalInterface
	private interface VoidWork {
		void run() throws Exception;
	}

	/**
	 * Runs work on the database thread as a Task. When it succeeds, its result is
	 * passed to {@code onSuccess} on the JavaFX thread; when it fails, the error
	 * is shown.
	 *
	 * @param <T>       the result type
	 * @param work      the database work; must not touch the screen or the lists
	 * @param onSuccess what to do with the result; may update the screen
	 */
	private <T> void inBackground(Work<T> work, Consumer<T> onSuccess) {
		Task<T> task = new Task<>() {
			@Override
			protected T call() throws Exception {
				return work.call();
			}
		};
		task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
		task.setOnFailed(e -> showFailure(task.getException()));
		database.execute(task);
	}

	/**
	 * Runs work with no result on the database thread, then {@code onSuccess} on
	 * the JavaFX thread.
	 *
	 * @param work      the database work
	 * @param onSuccess what to do afterwards
	 */
	private void runInBackground(VoidWork work, Runnable onSuccess) {
		Work<Boolean> asWork = () -> {
			work.run();
			return Boolean.TRUE;
		};
		inBackground(asWork, done -> onSuccess.run());
	}

	/**
	 * Shows why background work failed: a rule's message, or a general database
	 * message with the details printed to the console.
	 *
	 * @param ex the exception the work threw
	 */
	private void showFailure(Throwable ex) {
		if (ex instanceof DeliverAidException rule) {
			error(rule.getMessage());
		} else {
			System.err.println("Background task failed: " + ex);
			ex.printStackTrace();
			error("err.database");
		}
	}

	/**
	 * Shows an error in an Alert.
	 *
	 * @param key bundle key of the message
	 */
	private void error(String key) {
		Alert alert = new Alert(Alert.AlertType.WARNING);
		alert.setTitle(view.text("app.title"));
		alert.setHeaderText(null);
		alert.setContentText(view.text(key));
		alert.showAndWait();
	}

	/**
	 * Asks the dispatcher to confirm a deletion.
	 *
	 * @param name what will be deleted
	 * @return true if confirmed
	 */
	private boolean confirmDelete(String name) {
		Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
		alert.setTitle(view.text("button.delete"));
		alert.setHeaderText(null);
		alert.setContentText(view.text("msg.confirmDelete") + " " + name + "?");
		return alert.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
	}

	/** Asks for confirmation, then closes the app. */
	private void confirmExit() {
		Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
		alert.setTitle(view.text("app.title"));
		alert.setHeaderText(null);
		alert.setContentText(view.text("msg.confirmExit"));
		if (alert.showAndWait().filter(b -> b == ButtonType.OK).isPresent()) {
			settings.setWidth(stage.getWidth());
			settings.setHeight(stage.getHeight());
			settings.save(AppSettings.FILE);
			countdown.stop();
			try {
				server.stop();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			database.shutdown();
			Platform.exit();
		}
	}

	private void showAbout() {
		Alert about = new Alert(Alert.AlertType.INFORMATION);
		about.setTitle(view.text("about.title"));
		about.setHeaderText(view.text("about.header"));
		about.setContentText(view.text("about.content"));
		about.showAndWait();
	}

	private void status(String key) {
		view.setStatus(view.text(key));
	}

	/**
	 * Fills a bundle message's {0}, {1}... placeholders. Pass numbers as text so
	 * they are not reformatted, e.g. 5050 as "5,050".
	 *
	 * @param key  bundle key of the message
	 * @param args the values
	 * @return the finished message
	 */
	private String format(String key, Object... args) {
		return MessageFormat.format(view.text(key), args);
	}

	// ======================= Parsing ======================= //

	/**
	 * Combines a date and an HH:mm time.
	 *
	 * @param date the date, may be null
	 * @param time the time text
	 * @return the date and time, or null if either is missing or invalid
	 */
	private static LocalDateTime dateTime(LocalDate date, String time) {
		if (date == null || time == null || time.isBlank()) {
			return null;
		}
		try {
			return LocalDateTime.of(date, LocalTime.parse(time.trim(), TIME));
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	/**
	 * @param text a decimal number, e.g. "45.4215"
	 * @return the number, or null if the text is not a number
	 */
	private static Double parseDouble(String text) {
		try {
			return Double.valueOf(text.trim());
		} catch (NumberFormatException | NullPointerException e) {
			return null;
		}
	}

	/**
	 * @param l a location, may be null
	 * @return its label and address, or "-"
	 */
	private static String place(Location l) {
		return l == null ? "-" : l.getLabel() + ", " + l.getAddress();
	}
}
