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

	/** File the settings are saved in, in the working folder. */
	public static final Path FILE = Path.of("deliveraid.settings");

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

	public String getLanguage() {
		return language;
	}

	public void setLanguage(String language) {
		this.language = language;
	}

	public boolean isDark() {
		return dark;
	}

	public void setDark(boolean dark) {
		this.dark = dark;
	}

	public boolean isCaspian() {
		return caspian;
	}

	public void setCaspian(boolean caspian) {
		this.caspian = caspian;
	}

	public boolean isToolBarVisible() {
		return toolBarVisible;
	}

	public void setToolBarVisible(boolean toolBarVisible) {
		this.toolBarVisible = toolBarVisible;
	}

	public double getWidth() {
		return width;
	}

	public void setWidth(double width) {
		this.width = width;
	}

	public double getHeight() {
		return height;
	}

	public void setHeight(double height) {
		this.height = height;
	}

	/** @return "defaults", or the file the settings were loaded from */
	public String getSource() {
		return source == null ? "defaults" : source;
	}
}