/*
 * File: Launcher.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import javafx.application.Application;

/**
 * Entry point for the DeliverAid console. Starts JavaFX with DeliverAidApp.
 * <p>
 * The main class is kept separate from the Application subclass so the console
 * also starts from a plain JAR on the class path, where JavaFX is not a named
 * module.
 *
 * @author James Lee
 */
public final class Launcher {

	private Launcher() {
	}

	/**
	 * Starts the console.
	 *
	 * @param args command-line arguments, passed on to JavaFX
	 */
	public static void main(String[] args) {
		Application.launch(DeliverAidApp.class, args);
	}
}
