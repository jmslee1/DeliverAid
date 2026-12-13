/*
 * File: DeliverAidView.java
 * Project: DeliverAid
 * Author: James Lee
 */

package deliveraid.app;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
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
		title.setStyle("-fx-font-size: 28px;"); // moves to CSS in Step 8
		Label subtitle = new Label("Choose a mode to begin");

		welcomeSetupButton = new Button("Setup");
		welcomeSetupButton.setPrefWidth(200);
		welcomeDispatchButton = new Button("Dispatch");
		welcomeDispatchButton.setPrefWidth(200);

		welcomePane = new VBox(20, title, subtitle, welcomeSetupButton, welcomeDispatchButton);
		welcomePane.setAlignment(Pos.CENTER);

		// Setup screen: tabs are added in Step 3
		setupPane = new TabPane();

		// Dispatch screen: layout is built in Step 6
		dispatchPane = new BorderPane(new Label("Dispatch mode"));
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

}