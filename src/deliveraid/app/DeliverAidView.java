/*
 * File: DeliverAidView.java
 * Project: DeliverAid
 * Author: James Lee
 */

package deliveraid.app;

import deliveraid.model.Driver;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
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

	/** File > Exit: closes the application. */
	private MenuItem exitItem;

	/** Mode > Setup: shows the Setup screen. */
	private MenuItem setupItem;

	/** Mode > Dispatch: shows the Dispatch screen. */
	private MenuItem dispatchItem;

	/** Help > About: shows the About section. */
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

	/** Dispatch screen: job queue, details, actions. */
	private BorderPane dispatchPane;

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

	/** Clears the form. */
	private Button driverClearButton;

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

	/** Builds the File, Mode and Help menus. */
	private void buildMenuBar() {
		Menu fileMenu = new Menu("File");
		exitItem = new MenuItem("Exit");
		fileMenu.getItems().add(exitItem);

		Menu modeMenu = new Menu("Mode");
		setupItem = new MenuItem("Setup");
		dispatchItem = new MenuItem("Dispatch");
		modeMenu.getItems().addAll(setupItem, dispatchItem);

		Menu helpMenu = new Menu("Help");
		aboutItem = new MenuItem("About");
		helpMenu.getItems().add(aboutItem);

		menuBar = new MenuBar(fileMenu, modeMenu, helpMenu);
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
		Tab driversTab = new Tab("Drivers", buildDriversTab());
		setupPane = new TabPane(new Tab("Clients"), new Tab("Locations"), driversTab, new Tab("Jobs"));
		setupPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
		setupPane.getSelectionModel().select(driversTab);

		// Dispatch screen
		dispatchPane = new BorderPane(new Label("Dispatch mode"));
	}

	/**
	 * Builds the Drivers tab: driver table on the left, driver form on the right.
	 *
	 * @return the tab content
	 */
	private Node buildDriversTab() {
		// ---- Left: table ----
		driverTable = new TableView<>();
		TableColumn<Driver, Integer> idCol = new TableColumn<>("ID");
		idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
		TableColumn<Driver, String> nameCol = new TableColumn<>("Name");
		nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
		TableColumn<Driver, Boolean> activeCol = new TableColumn<>("Active");
		activeCol.setCellValueFactory(new PropertyValueFactory<>("active"));
		driverTable.getColumns().addAll(idCol, nameCol, activeCol);
		driverTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
		driverTable.setPlaceholder(new Label("No drivers yet"));

		// ---- Right: form ----
		driverProgress = new ProgressBar(0);
		driverProgress.setMaxWidth(Double.MAX_VALUE);

		driverNameField = new TextField();
		driverPinField = new PasswordField();
		driverActiveBox = new CheckBox();
		driverActiveBox.setSelected(true);

		GridPane form = new GridPane();
		form.setHgap(10);
		form.setVgap(8);
		ColumnConstraints labelCol = new ColumnConstraints(130);
		labelCol.setHalignment(HPos.RIGHT);
		ColumnConstraints fieldCol = new ColumnConstraints();
		fieldCol.setHgrow(Priority.ALWAYS);
		form.getColumnConstraints().addAll(labelCol, fieldCol);

		form.add(new Label("Name:"), 0, 0);
		form.add(driverNameField, 1, 0);
		form.add(new Label("PIN:"), 0, 1);
		form.add(driverPinField, 1, 1);
		form.add(new Label("Active:"), 0, 2);
		form.add(driverActiveBox, 1, 2);

		driverSaveButton = new Button("Save");
		driverDeleteButton = new Button("Delete");
		driverClearButton = new Button("Clear");
		HBox buttons = new HBox(10, driverSaveButton, driverDeleteButton, driverClearButton);

		VBox box = new VBox(12, new Label("Completeness"), driverProgress, form, buttons);
		AnchorPane formPane = new AnchorPane(box);
		AnchorPane.setTopAnchor(box, 10.0);
		AnchorPane.setBottomAnchor(box, 10.0);
		AnchorPane.setLeftAnchor(box, 10.0);
		AnchorPane.setRightAnchor(box, 10.0);

		SplitPane split = new SplitPane(driverTable, formPane);
		split.setDividerPositions(0.55);
		return split;
	}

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

	/**
	 * Returns the root node to place in the scene.
	 * 
	 * @return the root BorderPane
	 */
	public BorderPane getRoot() {
		return root;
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

}