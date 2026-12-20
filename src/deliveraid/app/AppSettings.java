/*
 * File: AppSettings.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;

import deliveraid.dao.DataFolder;

/**
 * The console's display choices, saved with Java serialization when the app
 * closes and restored when it starts.
 *
 * @author James Lee
 */
public class AppSettings implements Serializable {

	/**
	 * Version of this class's saved form. Change it only if a change to the fields
	 * makes older settings files unreadable.
	 */
	private static final long serialVersionUID = 1L;

	/** File the settings are saved in, in the {@link DataFolder}. */
	public static final Path FILE = DataFolder.file("deliveraid.settings");

	/** Language code: "en" or "fr". */
	private String language = "en";

	/** True for the dark theme. */
	private boolean dark;

	/** True for the Caspian look. */
	private boolean caspian;

	/** True when the toolbar is shown. */
	private boolean toolBarVisible = true;

	/** Window width in pixels. */
	private double width = 1100;

	/** Window height in pixels. */
	private double height = 700;

	/**
	 * Where these settings came from: the file, or defaults. Not saved, because
	 * it describes this run only.
	 */
	private transient String source = "defaults";

	/**
	 * Creates the default settings.
	 */
	public AppSettings() {
	}

	/**
	 * Loads the settings file. A missing, unreadable or corrupt file gives the
	 * default settings, so the app always starts.
	 *
	 * @param file the settings file
	 * @return the loaded or default settings
	 */
	public static AppSettings load(Path file) {
		if (!Files.exists(file)) {
			return new AppSettings();
		}
		try (InputStream in = Files.newInputStream(file); ObjectInputStream ois = new ObjectInputStream(in)) {
			AppSettings s = (AppSettings) ois.readObject();
			s.source = file.toString();
			return s;
		} catch (IOException | ClassNotFoundException | ClassCastException e) {
			System.err.println("Settings not loaded (" + e.getMessage() + "); using defaults.");
			return new AppSettings();
		}
	}

	/**
	 * Saves the settings. A failure is reported but does not stop the app
	 * closing.
	 *
	 * @param file the settings file
	 */
	public void save(Path file) {
		try (OutputStream out = Files.newOutputStream(file); ObjectOutputStream oos = new ObjectOutputStream(out)) {
			oos.writeObject(this);
		} catch (IOException e) {
			System.err.println("Settings not saved: " + e.getMessage());
		}
	}

	/**
	 * Returns the language code, "en" or "fr".
	 *
	 * @return the language code, "en" or "fr"
	 */
	public String getLanguage() {
		return language;
	}

	/**
	 * Sets the language.
	 *
	 * @param language the language code, "en" or "fr"
	 */
	public void setLanguage(String language) {
		this.language = language;
	}

	/**
	 * Returns true for the dark theme, false for the light one.
	 *
	 * @return true for the dark theme, false for the light one
	 */
	public boolean isDark() {
		return dark;
	}

	/**
	 * Sets the theme.
	 *
	 * @param dark true for the dark theme, false for the light one
	 */
	public void setDark(boolean dark) {
		this.dark = dark;
	}

	/**
	 * Returns true for the Caspian look, false for Modena.
	 *
	 * @return true for the Caspian look, false for Modena
	 */
	public boolean isCaspian() {
		return caspian;
	}

	/**
	 * Sets the look.
	 *
	 * @param caspian true for the Caspian look, false for Modena
	 */
	public void setCaspian(boolean caspian) {
		this.caspian = caspian;
	}

	/**
	 * Returns true if the toolbar is shown.
	 *
	 * @return true if the toolbar is shown
	 */
	public boolean isToolBarVisible() {
		return toolBarVisible;
	}

	/**
	 * Shows or hides the toolbar.
	 *
	 * @param toolBarVisible true to show the toolbar
	 */
	public void setToolBarVisible(boolean toolBarVisible) {
		this.toolBarVisible = toolBarVisible;
	}

	/**
	 * Returns the window width in pixels.
	 *
	 * @return the window width in pixels
	 */
	public double getWidth() {
		return width;
	}

	/**
	 * Sets the window width.
	 *
	 * @param width the window width in pixels
	 */
	public void setWidth(double width) {
		this.width = width;
	}

	/**
	 * Returns the window height in pixels.
	 *
	 * @return the window height in pixels
	 */
	public double getHeight() {
		return height;
	}

	/**
	 * Sets the window height.
	 *
	 * @param height the window height in pixels
	 */
	public void setHeight(double height) {
		this.height = height;
	}

	/**
	 * Returns "defaults", or the file the settings were loaded from.
	 *
	 * @return "defaults", or the file the settings were loaded from
	 */
	public String getSource() {
		return source == null ? "defaults" : source;
	}
}
