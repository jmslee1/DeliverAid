/*
 * File: DeliverAidView.java
 * Project: DeliverAid
 * Author: James Lee
 */

package deliveraid.app;

import deliveraid.model.Client;
import deliveraid.model.CustodyEvent;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.Location;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.CheckBox;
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
 *
 * @author James Lee
 */
public class DeliverAidView {

	/** Root layout of the main window. */
	private final BorderPane root = new BorderPane();

	// --- Menu Bar --- //

	/** Menu bar at the top of the window. */
	private MenuBar menuBar;

	/** File > New job: opens an empty job form. Shortcut Ctrl+N. */
	private MenuItem newJobItem;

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

	/** Clears the client form. */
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

	/** Clears the location form. */
	private Button locationClearButton;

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

	/** Clears the driver form. */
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

	/** Clears the job form. */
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

	/** Selected job's chain-of-custody events, oldest first. */
	private ListView<CustodyEvent> custodyList;

	/** Helper: orders the selected driver's stops into a route. */
	private Button autoOrderButton;

	/** Helper: suggests the nearest available driver. */
	private Button suggestDriverButton;

	/** Helper: highlights jobs at risk of missing their deadline. */
	private Button flagAtRiskButton;

	/** Marks the selected job as picked up. */
	private Button pickedUpButton;

	/** Marks the selected job as delivered. */
	private Button deliveredButton;

	/** Reports a problem with the selected job. */
	private Button exceptionButton;

	/** Shows the latest alert, such as a temperature excursion. */
	private Label alertLabel;

	/**
	 * Creates the view and builds every screen.
	 */
	public DeliverAidView() {
		buildMenuBar();
		buildToolBar();
		buildStatusBar();
		buildPanes();
		root.setTop(new VBox(menuBar, toolBar));
		showWelcome();
	}

	/** Builds the File, Mode, Language, Look, Theme and Help menus. */
	private void buildMenuBar() {
		Menu fileMenu = new Menu("File");
		newJobItem = new MenuItem("New job");
		newJobItem.setAccelerator(KeyCombination.keyCombination("Shortcut+N"));
		exitItem = new MenuItem("Exit");
		exitItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Q"));
		fileMenu.getItems().addAll(newJobItem, new SeparatorMenuItem(), exitItem);

		Menu modeMenu = new Menu("Mode");
		setupItem = new MenuItem("Setup");
		dispatchItem = new MenuItem("Dispatch");
		modeMenu.getItems().addAll(setupItem, dispatchItem);

		Menu languageMenu = new Menu("Language");
		ToggleGroup languageGroup = new ToggleGroup();
		englishItem = new RadioMenuItem("English");
		frenchItem = new RadioMenuItem("Français");
		englishItem.setToggleGroup(languageGroup);
		frenchItem.setToggleGroup(languageGroup);
		englishItem.setSelected(true);
		languageMenu.getItems().addAll(englishItem, frenchItem);

		Menu lookMenu = new Menu("Look");
		ToggleGroup lookGroup = new ToggleGroup();
		modenaItem = new RadioMenuItem("Modena");
		caspianItem = new RadioMenuItem("Caspian");
		modenaItem.setToggleGroup(lookGroup);
		caspianItem.setToggleGroup(lookGroup);
		modenaItem.setSelected(true);
		lookMenu.getItems().addAll(modenaItem, caspianItem);

		Menu themeMenu = new Menu("Theme");
		ToggleGroup themeGroup = new ToggleGroup();
		lightItem = new RadioMenuItem("Light");
		darkItem = new RadioMenuItem("Dark");
		lightItem.setToggleGroup(themeGroup);
		darkItem.setToggleGroup(themeGroup);
		lightItem.setSelected(true);
		showToolbarItem = new CheckMenuItem("Show toolbar");
		showToolbarItem.setSelected(true);
		themeMenu.getItems().addAll(lightItem, darkItem, new SeparatorMenuItem(), showToolbarItem);

		Menu helpMenu = new Menu("Help");
		aboutItem = new MenuItem("About");
		helpMenu.getItems().add(aboutItem);

		menuBar = new MenuBar(fileMenu, modeMenu, languageMenu, lookMenu, themeMenu, helpMenu);
	}

	/** Builds the toolbar with the Setup and Dispatch buttons. */
	private void buildToolBar() {
		setupButton = new Button("Setup");
		dispatchButton = new Button("Dispatch");
		toolBar = new ToolBar(setupButton, dispatchButton);
	}

	/** Builds the status bar and places it at the bottom of the window. */
	private void buildStatusBar() {
		statusLabel = new Label("Ready");
		HBox statusBar = new HBox(statusLabel);
		statusBar.setPadding(new Insets(4, 8, 4, 8));
		root.setBottom(statusBar);
	}

	/** Builds the Welcome, Setup and Dispatch screens. */
	private void buildPanes() {
		// Welcome screen
		Label title = new Label("DeliverAid");
		title.setStyle("-fx-font-size: 28px;");
		Label subtitle = new Label("Choose a mode to begin");

		welcomeSetupButton = new Button("Setup");
		welcomeSetupButton.setPrefWidth(200);
		welcomeDispatchButton = new Button("Dispatch");
		welcomeDispatchButton.setPrefWidth(200);

		welcomePane = new VBox(20, title, subtitle, welcomeSetupButton, welcomeDispatchButton);
		welcomePane.setAlignment(Pos.CENTER);

		// Setup screen
		jobsTab = new Tab("Jobs", buildJobsTab());
		setupPane = new TabPane(new Tab("Clients", buildClientsTab()), new Tab("Locations", buildLocationsTab()),
				new Tab("Drivers", buildDriversTab()), jobsTab);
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
		clientTable.getColumns().addAll(column("Name", "name"), column("Type", "type"), column("Phone", "phone"));
		setUpTable(clientTable, "No clients yet");

		clientProgress = new ProgressBar(0);
		clientNameField = new TextField();
		clientTypeBox = new ComboBox<>();
		clientTypeBox.getItems().addAll("Clinic", "Lab", "Pharmacy");
		clientTypeBox.setMaxWidth(Double.MAX_VALUE);
		clientPhoneField = new TextField();

		GridPane form = newFormGrid();
		addRow(form, 0, "Name:", clientNameField);
		addRow(form, 1, "Type:", clientTypeBox);
		addRow(form, 2, "Phone:", clientPhoneField);

		clientSaveButton = new Button("Save");
		clientDeleteButton = new Button("Delete");
		clientClearButton = new Button("Clear");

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
		locationTable.getColumns().addAll(column("Label", "label"), column("Address", "address"),
				column("Postal code", "postalCode"));
		setUpTable(locationTable, "No locations yet");

		locationProgress = new ProgressBar(0);
		locationClientBox = new ComboBox<>();
		locationClientBox.setMaxWidth(Double.MAX_VALUE);
		locationClientBox.setPromptText("Choose a client");
		locationLabelField = new TextField();
		locationLabelField.setPromptText("e.g. Main lab");
		locationAddressField = new TextField();
		locationPostalField = new TextField();
		locationPostalField.setPromptText("e.g. K1A 0B1");
		locationLatField = new TextField();
		locationLatField.setPromptText("e.g. 45.4215");
		locationLonField = new TextField();
		locationLonField.setPromptText("e.g. -75.6972");

		GridPane form = newFormGrid();
		addRow(form, 0, "Client:", locationClientBox);
		addRow(form, 1, "Label:", locationLabelField);
		addRow(form, 2, "Address:", locationAddressField);
		addRow(form, 3, "Postal code:", locationPostalField);
		addRow(form, 4, "Latitude:", locationLatField);
		addRow(form, 5, "Longitude:", locationLonField);

		locationSaveButton = new Button("Save");
		locationDeleteButton = new Button("Delete");
		locationClearButton = new Button("Clear");

		trackCompleteness(locationProgress, locationClientBox, locationLabelField, locationAddressField,
				locationPostalField, locationLatField, locationLonField);

		return tableAndForm(locationTable,
				buildFormPanel(locationProgress, form, locationSaveButton, locationDeleteButton, locationClearButton));
	}

	/**
	 * Builds the Drivers tab: driver table on the left, driver form on the right.
	 *
	 * @return the tab content
	 */
	@SuppressWarnings("unchecked")
	private Node buildDriversTab() {
		driverTable = new TableView<>();
		driverTable.getColumns().addAll(column("ID", "id"), column("Name", "name"), column("Active", "active"));
		setUpTable(driverTable, "No drivers yet");

		driverProgress = new ProgressBar(0);
		driverNameField = new TextField();
		driverPinField = new PasswordField();
		driverActiveBox = new CheckBox();
		driverActiveBox.setSelected(true);

		GridPane form = newFormGrid();
		addRow(form, 0, "Name:", driverNameField);
		addRow(form, 1, "PIN:", driverPinField);
		addRow(form, 2, "Active:", driverActiveBox);

		driverSaveButton = new Button("Save");
		driverDeleteButton = new Button("Delete");
		driverClearButton = new Button("Clear");

		trackCompleteness(driverProgress, driverNameField, driverPinField);

		return tableAndForm(driverTable,
				buildFormPanel(driverProgress, form, driverSaveButton, driverDeleteButton, driverClearButton));
	}

	/**
	 * Builds the Jobs tab: job table on the left, job form on the right.
	 *
	 * @return the tab content
	 */
	@SuppressWarnings("unchecked")
	private Node buildJobsTab() {
		jobTable = new TableView<>();
		jobTable.getColumns().addAll(column("ID", "id"), column("Pickup by", "pickupBy"),
				column("Drop-off by", "dropoffBy"), column("Status", "status"));
		setUpTable(jobTable, "No jobs yet");

		jobProgress = new ProgressBar(0);

		jobClientBox = new ComboBox<>();
		jobClientBox.setMaxWidth(Double.MAX_VALUE);
		jobClientBox.setPromptText("Choose a client");
		jobPickupBox = new ComboBox<>();
		jobPickupBox.setMaxWidth(Double.MAX_VALUE);
		jobPickupBox.setPromptText("Choose a location");
		jobDropoffBox = new ComboBox<>();
		jobDropoffBox.setMaxWidth(Double.MAX_VALUE);
		jobDropoffBox.setPromptText("Choose a location");

		jobPickupDate = new DatePicker();
		jobPickupTime = new TextField();
		jobPickupTime.setPromptText("HH:mm");
		jobPickupTime.setPrefColumnCount(5);
		jobDropoffDate = new DatePicker();
		jobDropoffTime = new TextField();
		jobDropoffTime.setPromptText("HH:mm");
		jobDropoffTime.setPrefColumnCount(5);

		jobTempMinSpinner = new Spinner<>(-30, 30, 2);
		jobTempMinSpinner.setEditable(true);
		jobTempMaxSpinner = new Spinner<>(-30, 30, 8);
		jobTempMaxSpinner.setEditable(true);

		jobTdgExpiry = new DatePicker();

		GridPane form = newFormGrid();
		addRow(form, 0, "Client:", jobClientBox);
		addRow(form, 1, "Pickup location:", jobPickupBox);
		addRow(form, 2, "Drop-off location:", jobDropoffBox);
		addRow(form, 3, "Pickup by:", new HBox(8, jobPickupDate, jobPickupTime));
		addRow(form, 4, "Drop-off by:", new HBox(8, jobDropoffDate, jobDropoffTime));
		addRow(form, 5, "Temp min (C):", jobTempMinSpinner);
		addRow(form, 6, "Temp max (C):", jobTempMaxSpinner);
		addRow(form, 7, "TDG expiry:", jobTdgExpiry);

		jobSaveButton = new Button("Save");
		jobDeleteButton = new Button("Delete");
		jobClearButton = new Button("Clear");

		trackCompleteness(jobProgress, jobClientBox, jobPickupBox, jobDropoffBox, jobPickupDate, jobPickupTime,
				jobDropoffDate, jobDropoffTime);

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
		dispatchJobTable.getColumns().addAll(column("Job", "id"), column("Status", "status"),
				column("Pickup by", "pickupBy"));
		setUpTable(dispatchJobTable, "No open jobs");
		VBox.setVgrow(dispatchJobTable, Priority.ALWAYS);

		VBox left = new VBox(8, heading("Job queue"), dispatchJobTable);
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
		addRow(details, 0, "Client:", detailClientLabel);
		addRow(details, 1, "Pickup:", detailPickupLabel);
		addRow(details, 2, "Drop-off:", detailDropoffLabel);
		addRow(details, 3, "Temp range:", detailTempRangeLabel);
		addRow(details, 4, "Last reading:", detailLastReadingLabel);
		addRow(details, 5, "Driver:", detailDriverLabel);

		assignDriverBox = new ComboBox<>();
		assignDriverBox.setPromptText("Choose a driver");
		assignDriverBox.setMaxWidth(Double.MAX_VALUE);
		HBox.setHgrow(assignDriverBox, Priority.ALWAYS);
		assignButton = new Button("Assign");
		HBox assignRow = new HBox(8, assignDriverBox, assignButton);

		custodyList = new ListView<>();
		custodyList.setPlaceholder(new Label("Select a job to see its custody trail"));
		VBox.setVgrow(custodyList, Priority.ALWAYS);

		VBox centre = new VBox(10, heading("Job details"), details, heading("Assign driver"), assignRow,
				heading("Custody trail"), custodyList);
		centre.setPadding(new Insets(10));

		// ---- Right: helper buttons ----
		autoOrderButton = new Button("Auto-order stops");
		suggestDriverButton = new Button("Suggest driver");
		flagAtRiskButton = new Button("Flag at-risk");
		autoOrderButton.setMaxWidth(Double.MAX_VALUE);
		suggestDriverButton.setMaxWidth(Double.MAX_VALUE);
		flagAtRiskButton.setMaxWidth(Double.MAX_VALUE);

		VBox right = new VBox(8, heading("Helpers"), autoOrderButton, suggestDriverButton, flagAtRiskButton);
		right.setPadding(new Insets(10));
		right.setPrefWidth(180);

		// ---- Bottom: status buttons and alert ----
		pickedUpButton = new Button("Picked up");
		deliveredButton = new Button("Delivered");
		exceptionButton = new Button("Report exception");

		alertLabel = new Label("");
		alertLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");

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
	 * Creates a bold section heading.
	 *
	 * @param text heading text
	 * @return the heading label
	 */
	private Label heading(String text) {
		Label label = new Label(text);
		label.setStyle("-fx-font-weight: bold;");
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
		VBox box = new VBox(12, new Label("Completeness"), progress, form, buttonRow);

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

	/** Shows the Welcome screen. */
	public void showWelcome() {
		root.setCenter(welcomePane);
		statusLabel.setText("Ready");
	}

	/** Shows the Setup screen. */
	public void showSetup() {
		root.setCenter(setupPane);
		statusLabel.setText("Setup mode");
	}

	/** Shows the Dispatch screen. */
	public void showDispatch() {
		root.setCenter(dispatchPane);
		statusLabel.setText("Dispatch mode");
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

	public MenuItem getNewJobItem() {
		return newJobItem;
	}

	public MenuItem getExitItem() {
		return exitItem;
	}

	public MenuItem getSetupItem() {
		return setupItem;
	}

	public MenuItem getDispatchItem() {
		return dispatchItem;
	}

	public RadioMenuItem getEnglishItem() {
		return englishItem;
	}

	public RadioMenuItem getFrenchItem() {
		return frenchItem;
	}

	public RadioMenuItem getModenaItem() {
		return modenaItem;
	}

	public RadioMenuItem getCaspianItem() {
		return caspianItem;
	}

	public RadioMenuItem getLightItem() {
		return lightItem;
	}

	public RadioMenuItem getDarkItem() {
		return darkItem;
	}

	public CheckMenuItem getShowToolbarItem() {
		return showToolbarItem;
	}

	public MenuItem getAboutItem() {
		return aboutItem;
	}

	public Button getSetupButton() {
		return setupButton;
	}

	public Button getDispatchButton() {
		return dispatchButton;
	}

	public Button getWelcomeSetupButton() {
		return welcomeSetupButton;
	}

	public Button getWelcomeDispatchButton() {
		return welcomeDispatchButton;
	}

	// Clients tab

	public TableView<Client> getClientTable() {
		return clientTable;
	}

	public ProgressBar getClientProgress() {
		return clientProgress;
	}

	public TextField getClientNameField() {
		return clientNameField;
	}

	public ComboBox<String> getClientTypeBox() {
		return clientTypeBox;
	}

	public TextField getClientPhoneField() {
		return clientPhoneField;
	}

	public Button getClientSaveButton() {
		return clientSaveButton;
	}

	public Button getClientDeleteButton() {
		return clientDeleteButton;
	}

	public Button getClientClearButton() {
		return clientClearButton;
	}

	// Locations tab

	public TableView<Location> getLocationTable() {
		return locationTable;
	}

	public ProgressBar getLocationProgress() {
		return locationProgress;
	}

	public ComboBox<Client> getLocationClientBox() {
		return locationClientBox;
	}

	public TextField getLocationLabelField() {
		return locationLabelField;
	}

	public TextField getLocationAddressField() {
		return locationAddressField;
	}

	public TextField getLocationPostalField() {
		return locationPostalField;
	}

	public TextField getLocationLatField() {
		return locationLatField;
	}

	public TextField getLocationLonField() {
		return locationLonField;
	}

	public Button getLocationSaveButton() {
		return locationSaveButton;
	}

	public Button getLocationDeleteButton() {
		return locationDeleteButton;
	}

	public Button getLocationClearButton() {
		return locationClearButton;
	}

	// Drivers tab

	public TableView<Driver> getDriverTable() {
		return driverTable;
	}

	public ProgressBar getDriverProgress() {
		return driverProgress;
	}

	public TextField getDriverNameField() {
		return driverNameField;
	}

	public PasswordField getDriverPinField() {
		return driverPinField;
	}

	public CheckBox getDriverActiveBox() {
		return driverActiveBox;
	}

	public Button getDriverSaveButton() {
		return driverSaveButton;
	}

	public Button getDriverDeleteButton() {
		return driverDeleteButton;
	}

	public Button getDriverClearButton() {
		return driverClearButton;
	}

	// Jobs tab

	public TableView<Job> getJobTable() {
		return jobTable;
	}

	public ProgressBar getJobProgress() {
		return jobProgress;
	}

	public ComboBox<Client> getJobClientBox() {
		return jobClientBox;
	}

	public ComboBox<Location> getJobPickupBox() {
		return jobPickupBox;
	}

	public ComboBox<Location> getJobDropoffBox() {
		return jobDropoffBox;
	}

	public DatePicker getJobPickupDate() {
		return jobPickupDate;
	}

	public TextField getJobPickupTime() {
		return jobPickupTime;
	}

	public DatePicker getJobDropoffDate() {
		return jobDropoffDate;
	}

	public TextField getJobDropoffTime() {
		return jobDropoffTime;
	}

	public Spinner<Integer> getJobTempMinSpinner() {
		return jobTempMinSpinner;
	}

	public Spinner<Integer> getJobTempMaxSpinner() {
		return jobTempMaxSpinner;
	}

	public DatePicker getJobTdgExpiry() {
		return jobTdgExpiry;
	}

	public Button getJobSaveButton() {
		return jobSaveButton;
	}

	public Button getJobDeleteButton() {
		return jobDeleteButton;
	}

	public Button getJobClearButton() {
		return jobClearButton;
	}

	// Dispatch screen

	public TableView<Job> getDispatchJobTable() {
		return dispatchJobTable;
	}

	public Label getDetailClientLabel() {
		return detailClientLabel;
	}

	public Label getDetailPickupLabel() {
		return detailPickupLabel;
	}

	public Label getDetailDropoffLabel() {
		return detailDropoffLabel;
	}

	public Label getDetailTempRangeLabel() {
		return detailTempRangeLabel;
	}

	public Label getDetailLastReadingLabel() {
		return detailLastReadingLabel;
	}

	public Label getDetailDriverLabel() {
		return detailDriverLabel;
	}

	public ComboBox<Driver> getAssignDriverBox() {
		return assignDriverBox;
	}

	public Button getAssignButton() {
		return assignButton;
	}

	public ListView<CustodyEvent> getCustodyList() {
		return custodyList;
	}

	public Button getAutoOrderButton() {
		return autoOrderButton;
	}

	public Button getSuggestDriverButton() {
		return suggestDriverButton;
	}

	public Button getFlagAtRiskButton() {
		return flagAtRiskButton;
	}

	public Button getPickedUpButton() {
		return pickedUpButton;
	}

	public Button getDeliveredButton() {
		return deliveredButton;
	}

	public Button getExceptionButton() {
		return exceptionButton;
	}

	public Label getAlertLabel() {
		return alertLabel;
	}
}