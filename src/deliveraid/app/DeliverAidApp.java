/*
 * File: DeliverAidApp.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

/**
 * JavaFX application class for the DeliverAid console. Builds the window and
 * shows it.
 *
 * @author James Lee
 */
public class DeliverAidApp extends Application {

	/** Shared styles, applied in both themes. */
	private static final String BASE_CSS = "/deliveraid.css";

	/** Light theme stylesheet. */
	private static final String LIGHT_CSS = "/light.css";

	/** Dark theme stylesheet. */
	private static final String DARK_CSS = "/dark.css";

	/** The main window's scene; its stylesheets set the theme. */
	private Scene scene;

	@Override
	public void start(Stage stage) throws Exception {
		DeliverAidView view = new DeliverAidView();

		view.getSetupItem().setOnAction(e -> view.showSetup());
		view.getSetupButton().setOnAction(e -> view.showSetup());
		view.getWelcomeSetupButton().setOnAction(e -> view.showSetup());

		view.getDispatchItem().setOnAction(e -> view.showDispatch());
		view.getDispatchButton().setOnAction(e -> view.showDispatch());
		view.getWelcomeDispatchButton().setOnAction(e -> view.showDispatch());

		view.getNewJobItem().setOnAction(e -> view.showNewJob());
		view.getExitItem().setOnAction(e -> Platform.exit());

		view.getShowToolbarItem()
				.setOnAction(e -> view.setToolBarVisible(view.getShowToolbarItem().isSelected()));

		view.getModenaItem().setOnAction(e -> Application.setUserAgentStylesheet(STYLESHEET_MODENA));
		view.getCaspianItem().setOnAction(e -> Application.setUserAgentStylesheet(STYLESHEET_CASPIAN));

		view.getLightItem().setOnAction(e -> applyTheme(false));
		view.getDarkItem().setOnAction(e -> applyTheme(true));

		view.getAboutItem().setOnAction(e -> {
			Alert about = new Alert(Alert.AlertType.INFORMATION);
			about.setTitle("About DeliverAid");
			about.setHeaderText("DeliverAid");
			about.setContentText("Courier manager prototype by James Lee");
			about.showAndWait();
		});

		scene = new Scene(view.getRoot(), 1100, 700);
		applyTheme(false);

		stage.setTitle("DeliverAid");
		stage.setScene(scene);
		stage.show();
	}

	/**
	 * Applies the shared stylesheet plus the light or dark theme to the scene.
	 *
	 * @param dark true for the dark theme, false for the light theme
	 */
	private void applyTheme(boolean dark) {
		List<String> sheets = new ArrayList<>();
		addStylesheet(sheets, BASE_CSS);
		addStylesheet(sheets, dark ? DARK_CSS : LIGHT_CSS);
		scene.getStylesheets().setAll(sheets);
	}

	/**
	 * Adds a stylesheet to the list if it exists on the classpath. A missing
	 * stylesheet is reported and skipped so the app still runs with its default
	 * look.
	 *
	 * @param sheets list of stylesheet URLs to add to
	 * @param name   classpath location, e.g. "/dark.css"
	 */
	private void addStylesheet(List<String> sheets, String name) {
		URL url = getClass().getResource(name);
		if (url == null) {
			System.err.println("Stylesheet not found: " + name);
			return;
		}
		sheets.add(url.toExternalForm());
	}

}