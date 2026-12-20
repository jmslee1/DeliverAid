/*
 * File: SplashStage.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

/**
 * Borderless start-up window showing the app name and author for a few seconds
 * before the main window opens.
 *
 * @author James Lee
 */
public class SplashStage {

	/** How long the splash screen stays up. */
	private static final Duration SHOW_FOR = Duration.seconds(3);

	/**
	 * Creates the splash screen; {@link #show} displays it.
	 */
	public SplashStage() {
	}

	/**
	 * Shows the splash screen, then closes it and runs the next step.
	 *
	 * @param onFinished what to run when the splash screen closes
	 */
	public void show(Runnable onFinished) {
		Label title = new Label("DeliverAid");
		title.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: #1e5b99;");
		Label subtitle = new Label("Courier dispatch");
		Label author = new Label("James Lee");
		ProgressIndicator spinner = new ProgressIndicator();
		spinner.setPrefSize(36, 36);

		VBox box = new VBox(12, title, subtitle, spinner, author);
		box.setAlignment(Pos.CENTER);
		box.setPadding(new Insets(30));
		box.setStyle("-fx-background-color: white; -fx-border-color: #1e5b99; -fx-border-width: 2;");

		Stage splash = new Stage(StageStyle.UNDECORATED);
		splash.setScene(new Scene(box, 360, 240));
		splash.centerOnScreen();
		splash.show();

		PauseTransition pause = new PauseTransition(SHOW_FOR);
		pause.setOnFinished(e -> {
			splash.close();
			onFinished.run();
		});
		pause.play();
	}
}
