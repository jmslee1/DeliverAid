/*
 * File: HelloFX.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.demo;

import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Checks that JavaFX is set up: shows a small window with one label.
 *
 * @author James Lee
 */
public class HelloFX extends Application {

	/**
	 * Creates the application. JavaFX calls this, then {@link #start}.
	 */
	public HelloFX() {
	}

	@Override
	public void start(Stage stage) {
		Label label = new Label("JavaFX is working!");
		label.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

		VBox root = new VBox(label);
		root.setAlignment(Pos.CENTER);

		stage.setScene(new Scene(root, 350, 180));
		stage.setTitle("Hello JavaFX");
		stage.show();
	}

	/**
	 * Starts JavaFX, which then calls {@link #start}.
	 *
	 * @param args command-line arguments, passed on to JavaFX
	 */
	public static void main(String[] args) {
		launch(args);
	}
}
