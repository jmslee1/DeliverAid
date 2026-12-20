/*
 * File: DeliverAidView.java
 * Project: DeliverAid
 * Author: James Lee
 */

package deliveraid.app;

import java.io.IOException;
import java.net.URL;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import deliveraid.model.Client;
import deliveraid.model.CustodyEvent;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;
import deliveraid.model.Location;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXMLLoader;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Spinner;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.ToolBar;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Builds the DeliverAid console screens. Exposes controls through getters only.
 * All visible text comes from a resource bundle, so the view can be built in
 * any supported language.
 *
 * @author James Lee
 */
public class DeliverAidView {

	/** The screens the main window can show. */
	public enum Screen {
		/** Start screen with the two mode buttons. */
		WELCOME,
		/** Setup screen with the record tabs. */
		SETUP,
		/** Dispatch screen with the job queue. */
		DISPATCH
	}

	/** Text for every label, menu, button and message, in the chosen language. */
	private final ResourceBundle bundle;

	/** Root layout of the main window. */
	private final BorderPane root = new BorderPane();

	/** Screen currently shown in the centre of the window. */
	private Screen currentScreen;

	// --- Menu Bar --- //

	/** Menu bar at the top of the window. */
	private MenuBar menuBar;

	/** File > New job: opens an empty job form. Shortcut Ctrl+N. */
	private MenuItem newJobItem;

	/** File > Export report: saves all jobs to a CSV file. */
	private MenuItem exportItem;

	/** File > End shift: summarizes the day and offers to save the report. */
	private MenuItem endShiftItem;

	/** File > Exit: closes the application. Shortcut Ctrl+Q. */
	private MenuItem exitItem;

	/** Mode > Setup: shows the Setup screen. */
	private MenuItem setupItem;

	/** Mode > Dispatch: shows the Dispatch screen. */
	private MenuItem dispatchItem;

	/** Language > English. */
	private RadioMenuItem englishItem;

	/** Language > Français. */
	private RadioMenuItem frenchItem;

	/** Look > Modena: the default JavaFX look. */
	private RadioMenuItem modenaItem;

	/** Look > Caspian: the older JavaFX look. */
	private RadioMenuItem caspianItem;

	/** Theme > Light. */
	private RadioMenuItem lightItem;

	/** Theme > Dark. */
	private RadioMenuItem darkItem;

	/** Theme > Show toolbar: shows or hides the toolbar. */
	private CheckMenuItem showToolbarItem;

	/** Help > About: shows the About dialog. */
	private MenuItem aboutItem;

	// --- Toolbar --- //

	/** Toolbar under the menu bar. */
	private ToolBar toolBar;

	/** Toolbar button that shows the Setup screen. */
	private Button setupButton;

	/** Toolbar button that shows the Dispatch screen. */
	private Button dispatchButton;

	// --- Status bar --- //

	/** Status text at the bottom of the window. */
	private Label statusLabel;

	// --- Screens --- //

	/** Welcome screen shown at startup. */
	private VBox welcomePane;

	/** Welcome screen button that opens the Setup screen. */
	private Button welcomeSetupButton;

	/** Welcome screen button that opens the Dispatch screen. */
	private Button welcomeDispatchButton;

	/** Setup screen: Clients, Locations, Drivers and Jobs tabs. */
	private TabPane setupPane;

	/** Jobs tab of the Setup screen. */
	private Tab jobsTab;

	/** Dispatch screen: job queue, details and actions. */
	private BorderPane dispatchPane;

	// --- Clients tab --- //

	/** Table listing all clients. */
	private TableView<Client> clientTable;

	/** Shows how much of the client form is filled in (0.0 to 1.0). */
	private ProgressBar clientProgress;

	/** Client name input. */
	private TextField clientNameField;

	/** Client type choice: Clinic, Lab or Pharmacy. */
	private ComboBox<String> clientTypeBox;

	/** Client phone number input. */
	private TextField clientPhoneField;

	/** Saves the client in the form. */
	private Button clientSaveButton;

	/** Deletes the selected client. */
	private Button clientDeleteButton;

	/** Empties the client form, ready to add a new client. */
	private Button clientClearButton;

	// --- Locations tab --- //

	/** Table listing all locations. */
	private TableView<Location> locationTable;

	/** Shows how much of the location form is filled in (0.0 to 1.0). */
	private ProgressBar locationProgress;

	/** Client that owns the location. */
	private ComboBox<Client> locationClientBox;

	/** Short name for the location, e.g. "Main lab". */
	private TextField locationLabelField;

	/** Street address input. */
	private TextField locationAddressField;

	/** Postal code input. */
	private TextField locationPostalField;

	/** Latitude input, used for route planning. */
	private TextField locationLatField;

	/** Longitude input, used for route planning. */
	private TextField locationLonField;

	/** Saves the location in the form. */
	private Button locationSaveButton;

	/** Deletes the selected location. */
	private Button locationDeleteButton;

	/** Empties the location form, ready to add a new location. */
	private Button locationClearButton;

	/** Fills in the latitude and longitude from the address. */
	private Button locationLookupButton;

	// --- Drivers tab --- //

	/** Table listing all drivers. */
	private TableView<Driver> driverTable;

	/** Shows how much of the driver form is filled in (0.0 to 1.0). */
	private ProgressBar driverProgress;

	/** Driver name input. */
	private TextField driverNameField;

	/** Driver login PIN input; characters are hidden. */
	private PasswordField driverPinField;

	/** Ticked when the driver is available for jobs. */
	private CheckBox driverActiveBox;

	/** Saves the driver in the form. */
	private Button driverSaveButton;

	/** Deletes the selected driver. */
	private Button driverDeleteButton;

	/** Empties the driver form, ready to add a new driver. */
	private Button driverClearButton;

	// --- Jobs tab --- //

	/** Table listing all jobs. */
	private TableView<Job> jobTable;

	/** Shows how much of the job form is filled in (0.0 to 1.0). */
	private ProgressBar jobProgress;

	/** Client the job is for. */
	private ComboBox<Client> jobClientBox;

	/** Pickup location. */
	private ComboBox<Location> jobPickupBox;

	/** Drop-off location. */
	private ComboBox<Location> jobDropoffBox;

	/** Pickup deadline date. */
	private DatePicker jobPickupDate;

	/** Pickup deadline time (HH:mm). */
	private TextField jobPickupTime;

	/** Drop-off deadline date. */
	private DatePicker jobDropoffDate;

	/** Drop-off deadline time (HH:mm). */
	private TextField jobDropoffTime;

	/** Lowest allowed temperature in degrees Celsius. */
	private Spinner<Integer> jobTempMinSpinner;

	/** Highest allowed temperature in degrees Celsius. */
	private Spinner<Integer> jobTempMaxSpinner;

	/** Expiry date of the dangerous-goods (TDG) paperwork. */
	private DatePicker jobTdgExpiry;

	/** Saves the job in the form. */
	private Button jobSaveButton;

	/** Deletes the selected job. */
	private Button jobDeleteButton;

	/** Empties the job form, ready to add a new job. */
	private Button jobClearButton;

	// --- Dispatch screen --- //

	/** Job queue: jobs waiting for or in delivery. */
	private TableView<Job> dispatchJobTable;

	/** Selected job's client. */
	private Label detailClientLabel;

	/** Selected job's pickup location. */
	private Label detailPickupLabel;

	/** Selected job's drop-off location. */
	private Label detailDropoffLabel;

	/** Selected job's allowed temperature range. */
	private Label detailTempRangeLabel;

	/** Most recent temperature reading for the selected job. */
	private Label detailLastReadingLabel;

	/** Driver assigned to the selected job. */
	private Label detailDriverLabel;

	/** Active drivers that can be assigned. */
	private ComboBox<Driver> assignDriverBox;

	/** Assigns the chosen driver to the selected job. */
	private Button assignButton;

	/** Names the drivers connected to the dispatch server. */
	private Label onlineLabel;

	/** Selected job's chain-of-custody events, oldest first. */
	private ListView<CustodyEvent> custodyList;

	/** Helper: orders the selected driver's stops into a route. */
	private Button autoOrderButton;

	/** Helper: suggests the nearest available driver. */
	private Button suggestDriverButton;

	/** Helper: highlights jobs at risk of missing their deadline. */
	private Button flagAtRiskButton;

	/** Helper: ranks drivers by on-time deliveries. */
	private Button rankingButton;

	/** Marks the selected job as picked up. */
	private Button pickedUpButton;

	/** Marks the selected job as delivered. */
	private Button deliveredButton;

	/** Reports a problem with the selected job. */
	private Button exceptionButton;

	/** Shows the latest alert, such as a temperature excursion. */
	private Label alertLabel;

	/**
	 * Creates the view and builds every screen in the bundle's language.
	 *
	 * @param bundle text for every visible string
	 */
	public DeliverAidView(ResourceBundle bundle) {
		this.bundle = bundle;
		buildMenuBar();
		buildToolBar();
		buildStatusBar();
		buildPanes();
		root.setTop(new VBox(menuBar, toolBar));
		showWelcome();
	}

	/**
	 * Returns the text for a key in the current language. A missing key shows as
	 * !key! so it is easy to spot on screen instead of crashing the view.
	 *
	 * @param key bundle key, e.g. "menu.file"
	 * @return the translated text
	 */
	public String text(String key) {
		try {
			return bundle.getString(key);
		} catch (MissingResourceException e) {
			System.err.println("Missing text for key: " + key);
			return "!" + key + "!";
		}
	}

	/** Builds the File, Mode, Language, Look, Theme and Help menus. */
	private void buildMenuBar() {
		Menu fileMenu = new Menu(text("menu.file"));
		newJobItem = new MenuItem(text("menu.file.newJob"));
		newJobItem.setAccelerator(KeyCombination.keyCombination("Shortcut+N"));
		exportItem = new MenuItem(text("menu.file.export"));
		exitItem = new MenuItem(text("menu.file.exit"));
		exitItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Q"));
		endShiftItem = new MenuItem(text("menu.file.endShift"));
		fileMenu.getItems().addAll(newJobItem, exportItem, endShiftItem, new SeparatorMenuItem(), exitItem);

		Menu modeMenu = new Menu(text("menu.mode"));
		setupItem = new MenuItem(text("mode.setup"));
		dispatchItem = new MenuItem(text("mode.dispatch"));
		modeMenu.getItems().addAll(setupItem, dispatchItem);

		Menu languageMenu = new Menu(text("menu.language"));
		ToggleGroup languageGroup = new ToggleGroup();
		englishItem = new RadioMenuItem(text("menu.language.english"));
		frenchItem = new RadioMenuItem(text("menu.language.french"));
		englishItem.setToggleGroup(languageGroup);
		frenchItem.setToggleGroup(languageGroup);
		englishItem.setSelected(true);
		languageMenu.getItems().addAll(englishItem, frenchItem);

		Menu lookMenu = new Menu(text("menu.look"));
		ToggleGroup lookGroup = new ToggleGroup();
		modenaItem = new RadioMenuItem(text("menu.look.modena"));
		caspianItem = new RadioMenuItem(text("menu.look.caspian"));
		modenaItem.setToggleGroup(lookGroup);
		caspianItem.setToggleGroup(lookGroup);
		modenaItem.setSelected(true);
		lookMenu.getItems().addAll(modenaItem, caspianItem);

		Menu themeMenu = new Menu(text("menu.theme"));
		ToggleGroup themeGroup = new ToggleGroup();
		lightItem = new RadioMenuItem(text("menu.theme.light"));
		darkItem = new RadioMenuItem(text("menu.theme.dark"));
		lightItem.setToggleGroup(themeGroup);
		darkItem.setToggleGroup(themeGroup);
		lightItem.setSelected(true);
		showToolbarItem = new CheckMenuItem(text("menu.theme.showToolbar"));
		showToolbarItem.setSelected(true);
		themeMenu.getItems().addAll(lightItem, darkItem, new SeparatorMenuItem(), showToolbarItem);

		Menu helpMenu = new Menu(text("menu.help"));
		aboutItem = new MenuItem(text("menu.help.about"));
		helpMenu.getItems().add(aboutItem);

		menuBar = new MenuBar(fileMenu, modeMenu, languageMenu, lookMenu, themeMenu, helpMenu);
	}

	/** Builds the toolbar with the Setup and Dispatch buttons. */
	private void buildToolBar() {
		setupButton = new Button(text("mode.setup"));
		dispatchButton = new Button(text("mode.dispatch"));
		toolBar = new ToolBar(setupButton, dispatchButton);
	}

	/** Builds the status bar and places it at the bottom of the window. */
	private void buildStatusBar() {
		statusLabel = new Label(text("status.ready"));
		HBox statusBar = new HBox(statusLabel);
		statusBar.setPadding(new Insets(4, 8, 4, 8));
		root.setBottom(statusBar);
	}

	/** Builds the Welcome, Setup and Dispatch screens. */
	private void buildPanes() {
		// Welcome screen
		Label title = new Label(text("app.title"));
		title.getStyleClass().add("title");
		Label subtitle = new Label(text("welcome.subtitle"));

		welcomeSetupButton = new Button(text("mode.setup"));
		welcomeSetupButton.setPrefWidth(200);
		welcomeDispatchButton = new Button(text("mode.dispatch"));
		welcomeDispatchButton.setPrefWidth(200);

		welcomePane = new VBox(20, title, subtitle, welcomeSetupButton, welcomeDispatchButton);
		welcomePane.setAlignment(Pos.CENTER);

		// Setup screen
		jobsTab = new Tab(text("tab.jobs"), buildJobsTab());
		setupPane = new TabPane(
				new Tab(text("tab.clients"), buildClientsTab()),
				new Tab(text("tab.locations"), buildLocationsTab()),
				new Tab(text("tab.drivers"), buildDriversTab()),
				jobsTab);
		setupPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

		// Dispatch screen
		dispatchPane = buildDispatchPane();
	}

	// ======================= Setup tabs ======================= //

	/**
	 * Builds the Clients tab: client table on the left, client form on the right.
	 *
	 * @return the tab content
	 */
	@SuppressWarnings("unchecked")
	private Node buildClientsTab() {
		clientTable = new TableView<>();
		clientTable.getColumns().addAll(column(text("col.name"), "name"), column(text("col.type"), "type"),
				column(text("col.phone"), "phone"));
		setUpTable(clientTable, text("placeholder.clients"));

		clientProgress = new ProgressBar(0);
		clientNameField = new TextField();
		clientTypeBox = new ComboBox<>();
		clientTypeBox.getItems().addAll("Clinic", "Lab", "Pharmacy");
		clientTypeBox.setMaxWidth(Double.MAX_VALUE);
		clientPhoneField = new TextField();

		GridPane form = newFormGrid();
		addRow(form, 0, text("field.name"), clientNameField);
		addRow(form, 1, text("field.type"), clientTypeBox);
		addRow(form, 2, text("field.phone"), clientPhoneField);

		clientSaveButton = new Button(text("button.save"));
		clientDeleteButton = new Button(text("button.delete"));
		clientClearButton = new Button(text("button.clear"));

		trackCompleteness(clientProgress, clientNameField, clientTypeBox, clientPhoneField);

		return tableAndForm(clientTable,
				buildFormPanel(clientProgress, form, clientSaveButton, clientDeleteButton, clientClearButton));
	}

	/**
	 * Builds the Locations tab: location table on the left, location form on the
	 * right.
	 *
	 * @return the tab content
	 */
	@SuppressWarnings("unchecked")
	private Node buildLocationsTab() {
		locationTable = new TableView<>();
		locationTable.getColumns().addAll(column(text("col.label"), "label"),
				column(text("col.address"), "address"), column(text("col.postalCode"), "postalCode"));
		setUpTable(locationTable, text("placeholder.locations"));

		locationProgress = new ProgressBar(0);
		locationClientBox = new ComboBox<>();
		locationClientBox.setMaxWidth(Double.MAX_VALUE);
		locationClientBox.setPromptText(text("prompt.chooseClient"));
		locationLabelField = new TextField();
		locationLabelField.setPromptText(text("prompt.locationLabel"));
		locationAddressField = new TextField();
		locationPostalField = new TextField();
		locationPostalField.setPromptText(text("prompt.postalCode"));
		locationLatField = new TextField();
		locationLatField.setPromptText(text("prompt.latitude"));
		locationLonField = new TextField();
		locationLonField.setPromptText(text("prompt.longitude"));

		GridPane form = newFormGrid();
		addRow(form, 0, text("field.client"), locationClientBox);
		addRow(form, 1, text("field.label"), locationLabelField);
		locationLookupButton = new Button(text("button.lookUp"));
		HBox.setHgrow(locationAddressField, Priority.ALWAYS);
		addRow(form, 2, text("field.address"), new HBox(8, locationAddressField, locationLookupButton));
		addRow(form, 3, text("field.postalCode"), locationPostalField);
		addRow(form, 4, text("field.latitude"), locationLatField);
		addRow(form, 5, text("field.longitude"), locationLonField);

		locationSaveButton = new Button(text("button.save"));
		locationDeleteButton = new Button(text("button.delete"));
		locationClearButton = new Button(text("button.clear"));

		trackCompleteness(locationProgress, locationClientBox, locationLabelField, locationAddressField,
				locationPostalField, locationLatField, locationLonField);

		return tableAndForm(locationTable, buildFormPanel(locationProgress, form, locationSaveButton,
				locationDeleteButton, locationClearButton));
	}

	/**
	 * Builds the Drivers tab: driver table on the left, driver form on the right.
	 *
	 * @return the tab content
	 */
	@SuppressWarnings("unchecked")
	private Node buildDriversTab() {
		driverTable = new TableView<>();
		driverTable.getColumns().addAll(column(text("col.id"), "id"), column(text("col.name"), "name"),
				column(text("col.active"), "active"));
		setUpTable(driverTable, text("placeholder.drivers"));

		driverProgress = new ProgressBar(0);

		GridPane form = loadDriversForm();
		if (form == null) {
			form = buildDriversForm();
		}

		driverSaveButton = new Button(text("button.save"));
		driverDeleteButton = new Button(text("button.delete"));
		driverClearButton = new Button(text("button.clear"));

		trackCompleteness(driverProgress, driverNameField, driverPinField);

		return tableAndForm(driverTable,
				buildFormPanel(driverProgress, form, driverSaveButton, driverDeleteButton, driverClearButton));
	}

	/**
	 * Loads the Drivers form from drivers_form.fxml and picks out its input
	 * controls by their fx:id. Labels in the FXML use %key references, which the
	 * loader fills in from the bundle.
	 *
	 * @return the loaded form, or null if the file is missing or invalid
	 */
	private GridPane loadDriversForm() {
		URL url = getClass().getResource("/drivers_form.fxml");
		if (url == null) {
			System.err.println("drivers_form.fxml not found; building the Drivers form in code.");
			return null;
		}
		FXMLLoader loader = new FXMLLoader(url, bundle);
		try {
			GridPane form = loader.load();
			driverNameField = (TextField) loader.getNamespace().get("driverNameField");
			driverPinField = (PasswordField) loader.getNamespace().get("driverPinField");
			driverActiveBox = (CheckBox) loader.getNamespace().get("driverActiveBox");
			if (driverNameField == null || driverPinField == null || driverActiveBox == null) {
				System.err.println("drivers_form.fxml is missing a control; building the Drivers form in code.");
				return null;
			}
			return form;
		} catch (IOException | ClassCastException e) {
			System.err.println("Could not load drivers_form.fxml: " + e.getMessage());
			return null;
		}
	}

	/**
	 * Builds the Drivers form in code. Used when drivers_form.fxml cannot be
	 * loaded.
	 *
	 * @return the form grid
	 */
	private GridPane buildDriversForm() {
		driverNameField = new TextField();
		driverPinField = new PasswordField();
		driverActiveBox = new CheckBox();
		driverActiveBox.setSelected(true);

		GridPane form = newFormGrid();
		addRow(form, 0, text("field.name"), driverNameField);
		addRow(form, 1, text("field.pin"), driverPinField);
		addRow(form, 2, text("field.active"), driverActiveBox);
		return form;
	}

	/**
	 * Builds the Jobs tab: job table on the left, job form on the right.
	 *
	 * @return the tab content
	 */
	@SuppressWarnings("unchecked")
	private Node buildJobsTab() {
		jobTable = new TableView<>();
		jobTable.getColumns().addAll(column(text("col.id"), "id"), column(text("col.pickupBy"), "pickupBy"),
				column(text("col.dropoffBy"), "dropoffBy"), column(text("col.status"), "status"));
		setUpTable(jobTable, text("placeholder.jobs"));

		jobProgress = new ProgressBar(0);

		jobClientBox = new ComboBox<>();
		jobClientBox.setMaxWidth(Double.MAX_VALUE);
		jobClientBox.setPromptText(text("prompt.chooseClient"));
		jobPickupBox = new ComboBox<>();
		jobPickupBox.setMaxWidth(Double.MAX_VALUE);
		jobPickupBox.setPromptText(text("prompt.chooseLocation"));
		jobDropoffBox = new ComboBox<>();
		jobDropoffBox.setMaxWidth(Double.MAX_VALUE);
		jobDropoffBox.setPromptText(text("prompt.chooseLocation"));

		jobPickupDate = new DatePicker();
		jobPickupTime = new TextField();
		jobPickupTime.setPromptText(text("prompt.time"));
		jobPickupTime.setPrefColumnCount(5);
		jobDropoffDate = new DatePicker();
		jobDropoffTime = new TextField();
		jobDropoffTime.setPromptText(text("prompt.time"));
		jobDropoffTime.setPrefColumnCount(5);

		jobTempMinSpinner = new Spinner<>(-30, 30, 2);
		jobTempMinSpinner.setEditable(true);
		jobTempMaxSpinner = new Spinner<>(-30, 30, 8);
		jobTempMaxSpinner.setEditable(true);

		jobTdgExpiry = new DatePicker();

		GridPane form = newFormGrid();
		addRow(form, 0, text("field.client"), jobClientBox);
		addRow(form, 1, text("field.pickupLocation"), jobPickupBox);
		addRow(form, 2, text("field.dropoffLocation"), jobDropoffBox);
		addRow(form, 3, text("field.pickupBy"), new HBox(8, jobPickupDate, jobPickupTime));
		addRow(form, 4, text("field.dropoffBy"), new HBox(8, jobDropoffDate, jobDropoffTime));
		addRow(form, 5, text("field.tempMin"), jobTempMinSpinner);
		addRow(form, 6, text("field.tempMax"), jobTempMaxSpinner);
		addRow(form, 7, text("field.tdgExpiry"), jobTdgExpiry);

		jobSaveButton = new Button(text("button.save"));
		jobDeleteButton = new Button(text("button.delete"));
		jobClearButton = new Button(text("button.clear"));

		trackCompleteness(jobProgress, jobClientBox, jobPickupBox, jobDropoffBox, jobPickupDate,
				jobPickupTime, jobDropoffDate, jobDropoffTime);

		return tableAndForm(jobTable,
				buildFormPanel(jobProgress, form, jobSaveButton, jobDeleteButton, jobClearButton));
	}

	// ===================== Dispatch screen ===================== //

	/**
	 * Builds the Dispatch screen: job queue (left), job details, driver assignment
	 * and custody trail (centre), helper buttons (right), status buttons and alert
	 * (bottom).
	 *
	 * @return the Dispatch screen
	 */
	@SuppressWarnings("unchecked")
	private BorderPane buildDispatchPane() {
		// ---- Left: job queue ----
		dispatchJobTable = new TableView<>();
		TableColumn<Job, String> timeLeftCol = new TableColumn<>(text("col.timeLeft"));
		timeLeftCol.setCellValueFactory(row -> new SimpleStringProperty(timeLeft(row.getValue())));
		dispatchJobTable.getColumns().addAll(column(text("col.job"), "id"), column(text("col.status"), "status"),
				column(text("col.pickupBy"), "pickupBy"), timeLeftCol);
		setUpTable(dispatchJobTable, text("placeholder.openJobs"));
		VBox.setVgrow(dispatchJobTable, Priority.ALWAYS);

		VBox left = new VBox(8, heading(text("heading.jobQueue")), dispatchJobTable);
		left.setPadding(new Insets(10));
		left.setPrefWidth(420);

		// ---- Centre: details, assignment, custody trail ----
		detailClientLabel = new Label("-");
		detailPickupLabel = new Label("-");
		detailDropoffLabel = new Label("-");
		detailTempRangeLabel = new Label("-");
		detailLastReadingLabel = new Label("-");
		detailDriverLabel = new Label("-");

		GridPane details = newFormGrid();
		addRow(details, 0, text("field.client"), detailClientLabel);
		addRow(details, 1, text("field.pickup"), detailPickupLabel);
		addRow(details, 2, text("field.dropoff"), detailDropoffLabel);
		addRow(details, 3, text("field.tempRange"), detailTempRangeLabel);
		addRow(details, 4, text("field.lastReading"), detailLastReadingLabel);
		addRow(details, 5, text("field.driver"), detailDriverLabel);

		assignDriverBox = new ComboBox<>();
		assignDriverBox.setPromptText(text("prompt.chooseDriver"));
		assignDriverBox.setMaxWidth(Double.MAX_VALUE);
		HBox.setHgrow(assignDriverBox, Priority.ALWAYS);
		assignButton = new Button(text("button.assign"));
		HBox assignRow = new HBox(8, assignDriverBox, assignButton);
		onlineLabel = new Label(text("label.online") + " " + text("label.nobody"));

		custodyList = new ListView<>();
		custodyList.setPlaceholder(new Label(text("placeholder.custody")));
		VBox.setVgrow(custodyList, Priority.ALWAYS);

		VBox centre = new VBox(10, heading(text("heading.jobDetails")), details,
				heading(text("heading.assignDriver")), assignRow, onlineLabel, heading(text("heading.custody")),
				custodyList);
		centre.setPadding(new Insets(10));

		// ---- Right: helper buttons ----
		autoOrderButton = new Button(text("button.autoOrder"));
		suggestDriverButton = new Button(text("button.suggestDriver"));
		flagAtRiskButton = new Button(text("button.flagAtRisk"));
		rankingButton = new Button(text("button.ranking"));
		autoOrderButton.setMaxWidth(Double.MAX_VALUE);
		suggestDriverButton.setMaxWidth(Double.MAX_VALUE);
		flagAtRiskButton.setMaxWidth(Double.MAX_VALUE);
		rankingButton.setMaxWidth(Double.MAX_VALUE);

		VBox right = new VBox(8, heading(text("heading.helpers")), autoOrderButton, suggestDriverButton,
				flagAtRiskButton, rankingButton);
		right.setPadding(new Insets(10));
		right.setPrefWidth(180);

		// ---- Bottom: status buttons and alert ----
		pickedUpButton = new Button(text("button.pickedUp"));
		deliveredButton = new Button(text("button.delivered"));
		exceptionButton = new Button(text("button.reportException"));

		alertLabel = new Label("");
		alertLabel.getStyleClass().add("alert-label");

		Region spacer = new Region();
		HBox.setHgrow(spacer, Priority.ALWAYS);

		HBox bottom = new HBox(10, pickedUpButton, deliveredButton, exceptionButton, spacer, alertLabel);
		bottom.setPadding(new Insets(10));
		bottom.setAlignment(Pos.CENTER_LEFT);

		// ---- Assemble ----
		BorderPane pane = new BorderPane();
		pane.setLeft(left);
		pane.setCenter(centre);
		pane.setRight(right);
		pane.setBottom(bottom);
		return pane;
	}

	/**
	 * Returns the time left until a job's next deadline: the pickup time until it
	 * is picked up, then the drop-off time. Under an hour shows minutes and
	 * seconds (12:05); an hour or more shows hours and minutes (1h 05m); a missed
	 * deadline shows how late it is.
	 *
	 * @param job the job
	 * @return the time left, or "" if the job has no deadline
	 */
	private String timeLeft(Job job) {
		LocalDateTime deadline = job.getStatus() == JobStatus.PICKED_UP ? job.getDropoffBy() : job.getPickupBy();
		if (deadline == null) {
			return "";
		}
		long seconds = Duration.between(LocalDateTime.now(), deadline).getSeconds();
		boolean late = seconds < 0;
		long s = Math.abs(seconds);
		String amount = s >= 3600 ? String.format("%dh %02dm", s / 3600, (s % 3600) / 60)
				: String.format("%d:%02d", s / 60, s % 60);
		return late ? text("time.late") + " " + amount : amount;
	}

	/**
	 * Creates a bold section heading.
	 *
	 * @param text heading text
	 * @return the heading label
	 */
	private Label heading(String text) {
		Label label = new Label(text);
		label.getStyleClass().add("heading");
		return label;
	}

	// ===================== Layout helpers ===================== //

	/**
	 * Creates a table column that reads its value from a getter on each row.
	 *
	 * @param <S>      row type
	 * @param <T>      value type shown in the column
	 * @param title    column heading
	 * @param property property name; "name" is getName() or isName()
	 * @return the configured column
	 */
	private <S, T> TableColumn<S, T> column(String title, String property) {
		TableColumn<S, T> col = new TableColumn<>(title);
		col.setCellValueFactory(new PropertyValueFactory<>(property));
		return col;
	}

	/**
	 * Applies the settings shared by every table.
	 *
	 * @param table       the table to set up
	 * @param placeholder text shown while the table is empty
	 */
	private void setUpTable(TableView<?> table, String placeholder) {
		table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
		table.setPlaceholder(new Label(placeholder));
	}

	/**
	 * Creates a two-column form grid: 130px right-aligned labels and a field column
	 * that takes the remaining width.
	 *
	 * @return the empty form grid
	 */
	private GridPane newFormGrid() {
		GridPane form = new GridPane();
		form.setHgap(10);
		form.setVgap(8);
		ColumnConstraints labelCol = new ColumnConstraints(130);
		labelCol.setHalignment(HPos.RIGHT);
		ColumnConstraints fieldCol = new ColumnConstraints();
		fieldCol.setHgrow(Priority.ALWAYS);
		form.getColumnConstraints().addAll(labelCol, fieldCol);
		return form;
	}

	/**
	 * Adds one label and field pair to a form grid.
	 *
	 * @param form  the form grid
	 * @param row   row index, starting at 0
	 * @param label label text
	 * @param field the input control
	 */
	private void addRow(GridPane form, int row, String label, Node field) {
		form.add(new Label(label), 0, row);
		form.add(field, 1, row);
	}

	/**
	 * Builds the right-hand form panel: completeness bar, form and buttons in a
	 * VBox pinned to all four edges of an AnchorPane.
	 *
	 * @param progress the completeness bar
	 * @param form     the form grid
	 * @param buttons  the action buttons
	 * @return the panel
	 */
	private AnchorPane buildFormPanel(ProgressBar progress, GridPane form, Button... buttons) {
		progress.setMaxWidth(Double.MAX_VALUE);
		HBox buttonRow = new HBox(10, buttons);
		VBox box = new VBox(12, new Label(text("form.completeness")), progress, form, buttonRow);

		AnchorPane panel = new AnchorPane(box);
		AnchorPane.setTopAnchor(box, 10.0);
		AnchorPane.setBottomAnchor(box, 10.0);
		AnchorPane.setLeftAnchor(box, 10.0);
		AnchorPane.setRightAnchor(box, 10.0);
		return panel;
	}

	/**
	 * Places a table and a form panel side by side with a draggable divider.
	 *
	 * @param table left table
	 * @param form  right-side form panel
	 * @return the split pane
	 */
	private SplitPane tableAndForm(TableView<?> table, AnchorPane form) {
		SplitPane split = new SplitPane(table, form);
		split.setDividerPositions(0.5);
		return split;
	}

	/**
	 * Makes a progress bar show how many of the given required fields are filled
	 * in. Updates on every change to any of them.
	 *
	 * @param bar    the completeness bar to update
	 * @param fields the required fields
	 */
	private void trackCompleteness(ProgressBar bar, Control... fields) {
		Runnable update = () -> {
			int filled = 0;
			for (Control field : fields) {
				if (isFilled(field)) {
					filled++;
				}
			}
			bar.setProgress(filled / (double) fields.length);
		};

		for (Control field : fields) {
			if (field instanceof TextInputControl text) {
				text.textProperty().addListener((obs, oldValue, newValue) -> update.run());
			} else if (field instanceof ComboBoxBase<?> box) {
				box.valueProperty().addListener((obs, oldValue, newValue) -> update.run());
			}
		}
		update.run();
	}

	/**
	 * Returns whether a required field has a value.
	 *
	 * @param field a text field, password field, combo box or date picker
	 * @return true if the field is filled in
	 */
	private boolean isFilled(Control field) {
		if (field instanceof TextInputControl text) {
			return !text.getText().isBlank();
		}
		if (field instanceof ComboBoxBase<?> box) {
			return box.getValue() != null;
		}
		return false;
	}

	// ======================= Show screens ======================= //

	/**
	 * Lays out the Setup and Dispatch screens once, out of sight, so their
	 * controls are fully built before the user first opens them. Without this,
	 * JavaFX builds every table, date picker and spinner on first display, which
	 * causes a short delay. Call once the view's root is in a scene.
	 */
	public void prepareScreens() {
		for (Node pane : new Node[] { setupPane, dispatchPane }) {
			root.setCenter(pane);
			root.applyCss();
			root.layout();
		}
		showWelcome();
	}

	/** Shows the Welcome screen. */
	public void showWelcome() {
		root.setCenter(welcomePane);
		statusLabel.setText(text("status.ready"));
		currentScreen = Screen.WELCOME;
	}

	/** Shows the Setup screen. */
	public void showSetup() {
		root.setCenter(setupPane);
		statusLabel.setText(text("status.setup"));
		currentScreen = Screen.SETUP;
	}

	/** Shows the Dispatch screen. */
	public void showDispatch() {
		root.setCenter(dispatchPane);
		statusLabel.setText(text("status.dispatch"));
		currentScreen = Screen.DISPATCH;
	}

	/**
	 * Shows the given screen.
	 *
	 * @param screen the screen to show
	 */
	public void show(Screen screen) {
		switch (screen) {
		case SETUP -> showSetup();
		case DISPATCH -> showDispatch();
		default -> showWelcome();
		}
	}

	/**
	 * Shows a message in the status bar.
	 *
	 * @param text the message
	 */
	public void setStatus(String text) {
		statusLabel.setText(text);
	}

	/** Shows the Setup screen on the Jobs tab, ready for a new job. */
	public void showNewJob() {
		showSetup();
		setupPane.getSelectionModel().select(jobsTab);
		jobClientBox.requestFocus();
	}

	/**
	 * Shows or hides the toolbar. A hidden toolbar also gives up its space.
	 *
	 * @param visible true to show the toolbar
	 */
	public void setToolBarVisible(boolean visible) {
		toolBar.setVisible(visible);
		toolBar.setManaged(visible);
	}

	// ========================= Getters ========================= //

	/**
	 * Returns the root node to place in the scene.
	 *
	 * @return the root BorderPane
	 */
	public BorderPane getRoot() {
		return root;
	}

	/**
	 * Returns the screen currently shown.
	 *
	 * @return the current screen
	 */
	public Screen getCurrentScreen() {
		return currentScreen;
	}

	/**
	 * File > New job: opens an empty job form. Shortcut Ctrl+N.
	 *
	 * @return the new job item
	 */
	public MenuItem getNewJobItem() {
		return newJobItem;
	}

	/**
	 * File > Export report: saves all jobs to a CSV file.
	 *
	 * @return the export item
	 */
	public MenuItem getExportItem() {
		return exportItem;
	}

	/**
	 * File > End shift: summarizes the day and offers to save the report.
	 *
	 * @return the end shift item
	 */
	public MenuItem getEndShiftItem() {
		return endShiftItem;
	}

	/**
	 * File > Exit: closes the application. Shortcut Ctrl+Q.
	 *
	 * @return the exit item
	 */
	public MenuItem getExitItem() {
		return exitItem;
	}

	/**
	 * Mode > Setup: shows the Setup screen.
	 *
	 * @return the setup item
	 */
	public MenuItem getSetupItem() {
		return setupItem;
	}

	/**
	 * Mode > Dispatch: shows the Dispatch screen.
	 *
	 * @return the dispatch item
	 */
	public MenuItem getDispatchItem() {
		return dispatchItem;
	}

	/**
	 * Language > English.
	 *
	 * @return the english item
	 */
	public RadioMenuItem getEnglishItem() {
		return englishItem;
	}

	/**
	 * Language > Français.
	 *
	 * @return the french item
	 */
	public RadioMenuItem getFrenchItem() {
		return frenchItem;
	}

	/**
	 * Look > Modena: the default JavaFX look.
	 *
	 * @return the modena item
	 */
	public RadioMenuItem getModenaItem() {
		return modenaItem;
	}

	/**
	 * Look > Caspian: the older JavaFX look.
	 *
	 * @return the caspian item
	 */
	public RadioMenuItem getCaspianItem() {
		return caspianItem;
	}

	/**
	 * Theme > Light.
	 *
	 * @return the light item
	 */
	public RadioMenuItem getLightItem() {
		return lightItem;
	}

	/**
	 * Theme > Dark.
	 *
	 * @return the dark item
	 */
	public RadioMenuItem getDarkItem() {
		return darkItem;
	}

	/**
	 * Theme > Show toolbar: shows or hides the toolbar.
	 *
	 * @return the show toolbar item
	 */
	public CheckMenuItem getShowToolbarItem() {
		return showToolbarItem;
	}

	/**
	 * Help > About: shows the About dialog.
	 *
	 * @return the about item
	 */
	public MenuItem getAboutItem() {
		return aboutItem;
	}

	/**
	 * Toolbar button that shows the Setup screen.
	 *
	 * @return the setup button
	 */
	public Button getSetupButton() {
		return setupButton;
	}

	/**
	 * Toolbar button that shows the Dispatch screen.
	 *
	 * @return the dispatch button
	 */
	public Button getDispatchButton() {
		return dispatchButton;
	}

	/**
	 * Welcome screen button that opens the Setup screen.
	 *
	 * @return the welcome setup button
	 */
	public Button getWelcomeSetupButton() {
		return welcomeSetupButton;
	}

	/**
	 * Welcome screen button that opens the Dispatch screen.
	 *
	 * @return the welcome dispatch button
	 */
	public Button getWelcomeDispatchButton() {
		return welcomeDispatchButton;
	}

	// Clients tab

	/**
	 * Table listing all clients.
	 *
	 * @return the client table
	 */
	public TableView<Client> getClientTable() {
		return clientTable;
	}

	/**
	 * Shows how much of the client form is filled in (0.0 to 1.0).
	 *
	 * @return the client progress
	 */
	public ProgressBar getClientProgress() {
		return clientProgress;
	}

	/**
	 * Client name input.
	 *
	 * @return the client name field
	 */
	public TextField getClientNameField() {
		return clientNameField;
	}

	/**
	 * Client type choice: Clinic, Lab or Pharmacy.
	 *
	 * @return the client type box
	 */
	public ComboBox<String> getClientTypeBox() {
		return clientTypeBox;
	}

	/**
	 * Client phone number input.
	 *
	 * @return the client phone field
	 */
	public TextField getClientPhoneField() {
		return clientPhoneField;
	}

	/**
	 * Saves the client in the form.
	 *
	 * @return the client save button
	 */
	public Button getClientSaveButton() {
		return clientSaveButton;
	}

	/**
	 * Deletes the selected client.
	 *
	 * @return the client delete button
	 */
	public Button getClientDeleteButton() {
		return clientDeleteButton;
	}

	/**
	 * Empties the client form, ready to add a new client.
	 *
	 * @return the client clear button
	 */
	public Button getClientClearButton() {
		return clientClearButton;
	}

	// Locations tab

	/**
	 * Table listing all locations.
	 *
	 * @return the location table
	 */
	public TableView<Location> getLocationTable() {
		return locationTable;
	}

	/**
	 * Shows how much of the location form is filled in (0.0 to 1.0).
	 *
	 * @return the location progress
	 */
	public ProgressBar getLocationProgress() {
		return locationProgress;
	}

	/**
	 * Client that owns the location.
	 *
	 * @return the location client box
	 */
	public ComboBox<Client> getLocationClientBox() {
		return locationClientBox;
	}

	/**
	 * Short name for the location, e.g. "Main lab".
	 *
	 * @return the location label field
	 */
	public TextField getLocationLabelField() {
		return locationLabelField;
	}

	/**
	 * Street address input.
	 *
	 * @return the location address field
	 */
	public TextField getLocationAddressField() {
		return locationAddressField;
	}

	/**
	 * Postal code input.
	 *
	 * @return the location postal field
	 */
	public TextField getLocationPostalField() {
		return locationPostalField;
	}

	/**
	 * Latitude input, used for route planning.
	 *
	 * @return the location lat field
	 */
	public TextField getLocationLatField() {
		return locationLatField;
	}

	/**
	 * Longitude input, used for route planning.
	 *
	 * @return the location lon field
	 */
	public TextField getLocationLonField() {
		return locationLonField;
	}

	/**
	 * Saves the location in the form.
	 *
	 * @return the location save button
	 */
	public Button getLocationSaveButton() {
		return locationSaveButton;
	}

	/**
	 * Deletes the selected location.
	 *
	 * @return the location delete button
	 */
	public Button getLocationDeleteButton() {
		return locationDeleteButton;
	}

	/**
	 * Empties the location form, ready to add a new location.
	 *
	 * @return the location clear button
	 */
	public Button getLocationClearButton() {
		return locationClearButton;
	}

	/**
	 * Fills in the latitude and longitude from the address.
	 *
	 * @return the location lookup button
	 */
	public Button getLocationLookupButton() {
		return locationLookupButton;
	}

	// Drivers tab

	/**
	 * Table listing all drivers.
	 *
	 * @return the driver table
	 */
	public TableView<Driver> getDriverTable() {
		return driverTable;
	}

	/**
	 * Shows how much of the driver form is filled in (0.0 to 1.0).
	 *
	 * @return the driver progress
	 */
	public ProgressBar getDriverProgress() {
		return driverProgress;
	}

	/**
	 * Driver name input.
	 *
	 * @return the driver name field
	 */
	public TextField getDriverNameField() {
		return driverNameField;
	}

	/**
	 * Driver login PIN input; characters are hidden.
	 *
	 * @return the driver pin field
	 */
	public PasswordField getDriverPinField() {
		return driverPinField;
	}

	/**
	 * Ticked when the driver is available for jobs.
	 *
	 * @return the driver active box
	 */
	public CheckBox getDriverActiveBox() {
		return driverActiveBox;
	}

	/**
	 * Saves the driver in the form.
	 *
	 * @return the driver save button
	 */
	public Button getDriverSaveButton() {
		return driverSaveButton;
	}

	/**
	 * Deletes the selected driver.
	 *
	 * @return the driver delete button
	 */
	public Button getDriverDeleteButton() {
		return driverDeleteButton;
	}

	/**
	 * Empties the driver form, ready to add a new driver.
	 *
	 * @return the driver clear button
	 */
	public Button getDriverClearButton() {
		return driverClearButton;
	}

	// Jobs tab

	/**
	 * Table listing all jobs.
	 *
	 * @return the job table
	 */
	public TableView<Job> getJobTable() {
		return jobTable;
	}

	/**
	 * Shows how much of the job form is filled in (0.0 to 1.0).
	 *
	 * @return the job progress
	 */
	public ProgressBar getJobProgress() {
		return jobProgress;
	}

	/**
	 * Client the job is for.
	 *
	 * @return the job client box
	 */
	public ComboBox<Client> getJobClientBox() {
		return jobClientBox;
	}

	/**
	 * Pickup location.
	 *
	 * @return the job pickup box
	 */
	public ComboBox<Location> getJobPickupBox() {
		return jobPickupBox;
	}

	/**
	 * Drop-off location.
	 *
	 * @return the job dropoff box
	 */
	public ComboBox<Location> getJobDropoffBox() {
		return jobDropoffBox;
	}

	/**
	 * Pickup deadline date.
	 *
	 * @return the job pickup date
	 */
	public DatePicker getJobPickupDate() {
		return jobPickupDate;
	}

	/**
	 * Pickup deadline time (HH:mm).
	 *
	 * @return the job pickup time
	 */
	public TextField getJobPickupTime() {
		return jobPickupTime;
	}

	/**
	 * Drop-off deadline date.
	 *
	 * @return the job dropoff date
	 */
	public DatePicker getJobDropoffDate() {
		return jobDropoffDate;
	}

	/**
	 * Drop-off deadline time (HH:mm).
	 *
	 * @return the job dropoff time
	 */
	public TextField getJobDropoffTime() {
		return jobDropoffTime;
	}

	/**
	 * Lowest allowed temperature in degrees Celsius.
	 *
	 * @return the job temp min spinner
	 */
	public Spinner<Integer> getJobTempMinSpinner() {
		return jobTempMinSpinner;
	}

	/**
	 * Highest allowed temperature in degrees Celsius.
	 *
	 * @return the job temp max spinner
	 */
	public Spinner<Integer> getJobTempMaxSpinner() {
		return jobTempMaxSpinner;
	}

	/**
	 * Expiry date of the dangerous-goods (TDG) paperwork.
	 *
	 * @return the job tdg expiry
	 */
	public DatePicker getJobTdgExpiry() {
		return jobTdgExpiry;
	}

	/**
	 * Saves the job in the form.
	 *
	 * @return the job save button
	 */
	public Button getJobSaveButton() {
		return jobSaveButton;
	}

	/**
	 * Deletes the selected job.
	 *
	 * @return the job delete button
	 */
	public Button getJobDeleteButton() {
		return jobDeleteButton;
	}

	/**
	 * Empties the job form, ready to add a new job.
	 *
	 * @return the job clear button
	 */
	public Button getJobClearButton() {
		return jobClearButton;
	}

	// Dispatch screen

	/**
	 * Job queue: jobs waiting for or in delivery.
	 *
	 * @return the dispatch job table
	 */
	public TableView<Job> getDispatchJobTable() {
		return dispatchJobTable;
	}

	/**
	 * Selected job's client.
	 *
	 * @return the detail client label
	 */
	public Label getDetailClientLabel() {
		return detailClientLabel;
	}

	/**
	 * Selected job's pickup location.
	 *
	 * @return the detail pickup label
	 */
	public Label getDetailPickupLabel() {
		return detailPickupLabel;
	}

	/**
	 * Selected job's drop-off location.
	 *
	 * @return the detail dropoff label
	 */
	public Label getDetailDropoffLabel() {
		return detailDropoffLabel;
	}

	/**
	 * Selected job's allowed temperature range.
	 *
	 * @return the detail temp range label
	 */
	public Label getDetailTempRangeLabel() {
		return detailTempRangeLabel;
	}

	/**
	 * Most recent temperature reading for the selected job.
	 *
	 * @return the detail last reading label
	 */
	public Label getDetailLastReadingLabel() {
		return detailLastReadingLabel;
	}

	/**
	 * Driver assigned to the selected job.
	 *
	 * @return the detail driver label
	 */
	public Label getDetailDriverLabel() {
		return detailDriverLabel;
	}

	/**
	 * Active drivers that can be assigned.
	 *
	 * @return the assign driver box
	 */
	public ComboBox<Driver> getAssignDriverBox() {
		return assignDriverBox;
	}

	/**
	 * Assigns the chosen driver to the selected job.
	 *
	 * @return the assign button
	 */
	public Button getAssignButton() {
		return assignButton;
	}

	/**
	 * Selected job's chain-of-custody events, oldest first.
	 *
	 * @return the custody list
	 */
	public ListView<CustodyEvent> getCustodyList() {
		return custodyList;
	}

	/**
	 * Helper: orders the selected driver's stops into a route.
	 *
	 * @return the auto order button
	 */
	public Button getAutoOrderButton() {
		return autoOrderButton;
	}

	/**
	 * Helper: suggests the nearest available driver.
	 *
	 * @return the suggest driver button
	 */
	public Button getSuggestDriverButton() {
		return suggestDriverButton;
	}

	/**
	 * Helper: highlights jobs at risk of missing their deadline.
	 *
	 * @return the flag at risk button
	 */
	public Button getFlagAtRiskButton() {
		return flagAtRiskButton;
	}

	/**
	 * Helper: ranks drivers by on-time deliveries.
	 *
	 * @return the ranking button
	 */
	public Button getRankingButton() {
		return rankingButton;
	}

	/**
	 * Marks the selected job as picked up.
	 *
	 * @return the picked up button
	 */
	public Button getPickedUpButton() {
		return pickedUpButton;
	}

	/**
	 * Marks the selected job as delivered.
	 *
	 * @return the delivered button
	 */
	public Button getDeliveredButton() {
		return deliveredButton;
	}

	/**
	 * Reports a problem with the selected job.
	 *
	 * @return the exception button
	 */
	public Button getExceptionButton() {
		return exceptionButton;
	}

	/**
	 * Shows the latest alert, such as a temperature excursion.
	 *
	 * @return the alert label
	 */
	public Label getAlertLabel() {
		return alertLabel;
	}

	/**
	 * Names the drivers connected to the dispatch server.
	 *
	 * @return the online label
	 */
	public Label getOnlineLabel() {
		return onlineLabel;
	}
}
