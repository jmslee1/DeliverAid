/*
 * File: DataFolder.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The folder DeliverAid keeps its database and settings in. By default it is
 * the DeliverAid folder in the user's home folder (on Windows,
 * C:\Users\name\DeliverAid), so an installed copy never writes inside its own
 * program folder. The system property {@value #PROPERTY} chooses another
 * folder, e.g. {@code -Ddeliveraid.data=.} for the working folder.
 *
 * @author James Lee
 */
public final class DataFolder {

	/** System property that overrides the folder. */
	public static final String PROPERTY = "deliveraid.data";

	private DataFolder() {
	}

	/**
	 * Returns the data folder, creating it if it does not exist yet.
	 *
	 * @return the folder
	 * @throws UncheckedIOException if the folder cannot be created
	 */
	public static Path get() {
		String chosen = System.getProperty(PROPERTY);
		Path folder = chosen != null ? Path.of(chosen) : Path.of(System.getProperty("user.home"), "DeliverAid");
		try {
			return Files.createDirectories(folder);
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot create the data folder " + folder, e);
		}
	}

	/**
	 * Returns a file in the data folder.
	 *
	 * @param name the file name
	 * @return its full path
	 */
	public static Path file(String name) {
		return get().resolve(name);
	}
}
