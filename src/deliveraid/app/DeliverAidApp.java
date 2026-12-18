/*
 * File: DeliverAidApp.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import javafx.application.Application;
import javafx.stage.Stage;

/**
 * JavaFX application class for the DeliverAid console. Creates the model and
 * controller, shows the splash screen, then hands the main window to the
 * controller.
 *
 * @author James Lee
 */
public class DeliverAidApp extends Application {

	@Override
	public void start(Stage stage) {
		DeliverAidModel model = new DeliverAidModel();
		model.loadSampleData();
		DeliverAidController controller = new DeliverAidController(model);
		new SplashStage().show(() -> controller.start(stage));
	}
}
