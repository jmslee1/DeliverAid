/*
 * File: DeliverAidApp.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

/**
 * JavaFX application class for the DeliverAid console. Builds the window, wires
 * its menus and buttons, and keeps the language, look and theme choices.
 *
 * @author James Lee
 */
public class DeliverAidApp extends Application {

	/** Base name of the text bundles: messages_en.properties, messages_fr.properties. */
	private static final String BUNDLE_NAME = "messages";

	/** Shared styles, applied in both themes. */
	private static final String BASE_CSS = "/deliveraid.css";

	/** Light theme stylesheet. */
	private static final String LIGHT_CSS = "/light.css";

	/** Dark theme stylesheet. */
	private static final String DARK_CSS = "/dark.css";

	/** The main window. */
	private Stage stage;

	/** The main window's scene; its stylesheets set the theme. */
	private Scene scene;

	/** The current view; replaced when the language changes. */
	private DeliverAidView view;

	/** Current language. */
	private Locale locale = Locale.ENGLISH;

	/** True when the dark theme is on. */
	private boolean dark = false;

	/** True when the Caspian look is on. */
	private boolean caspian = false;

	/** True when the toolbar is shown. */
	private boolean toolBarVisible = true;

	@Override
	public void start(Stage stage) throws Exception {
		this.stage = stage;

		view = new DeliverAidView(loadBundle(locale));
		wire(view);

		scene = new Scene(view.getRoot(), 1100, 700);
		applyTheme();

		stage.setTitle(view.text("app.title"));
		stage.setScene(scene);
		stage.show();
	}

	/**
	 * Connects every menu item and button in the view to its action.
	 *
	 * @param v the view to wire
	 */
	private void wire(DeliverAidView v) {
		v.getSetupItem().setOnAction(e -> v.showSetup());
		v.getSetupButton().setOnAction(e -> v.showSetup());
		v.getWelcomeSetupButton().setOnAction(e -> v.showSetup());

		v.getDispatchItem().setOnAction(e -> v.showDispatch());
		v.getDispatchButton().setOnAction(e -> v.showDispatch());
		v.getWelcomeDispatchButton().setOnAction(e -> v.showDispatch());

		v.getNewJobItem().setOnAction(e -> v.showNewJob());
		v.getExitItem().setOnAction(e -> Platform.exit());

		v.getEnglishItem().setOnAction(e -> switchLanguage(Locale.ENGLISH));
		v.getFrenchItem().setOnAction(e -> switchLanguage(Locale.FRENCH));

		v.getModenaItem().setOnAction(e -> {
			caspian = false;
			Application.setUserAgentStylesheet(STYLESHEET_MODENA);
		});
		v.getCaspianItem().setOnAction(e -> {
			caspian = true;
			Application.setUserAgentStylesheet(STYLESHEET_CASPIAN);
		});

		v.getLightItem().setOnAction(e -> {
			dark = false;
			applyTheme();
		});
		v.getDarkItem().setOnAction(e -> {
			dark = true;
			applyTheme();
		});

		v.getShowToolbarItem().setOnAction(e -> {
			toolBarVisible = v.getShowToolbarItem().isSelected();
			v.setToolBarVisible(toolBarVisible);
		});

		v.getAboutItem().setOnAction(e -> {
			Alert about = new Alert(Alert.AlertType.INFORMATION);
			about.setTitle(v.text("about.title"));
			about.setHeaderText(v.text("about.header"));
			about.setContentText(v.text("about.content"));
			about.showAndWait();
		});
	}

	/**
	 * Rebuilds the view in another language and puts it in the window, keeping the
	 * current screen, look, theme and toolbar setting.
	 *
	 * @param newLocale the language to switch to
	 */
	private void switchLanguage(Locale newLocale) {
		if (newLocale.getLanguage().equals(locale.getLanguage())) {
			return;
		}
		locale = newLocale;
		DeliverAidView.Screen screen = view.getCurrentScreen();

		view = new DeliverAidView(loadBundle(locale));
		wire(view);
		syncMenus(view);
		view.show(screen);

		scene.setRoot(view.getRoot());
		stage.setTitle(view.text("app.title"));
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

	/**
	 * Loads the text bundle for a language, falling back to English if that
	 * language's file is missing.
	 *
	 * @param loc the language to load
	 * @return the text bundle
	 */
	private ResourceBundle loadBundle(Locale loc) {
		try {
			return ResourceBundle.getBundle(BUNDLE_NAME, loc);
		} catch (MissingResourceException e) {
			System.err.println("No text bundle for " + loc + "; using English.");
			return ResourceBundle.getBundle(BUNDLE_NAME, Locale.ENGLISH);
		}
	}

	/** Applies the shared stylesheet plus the light or dark theme to the scene. */
	private void applyTheme() {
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
