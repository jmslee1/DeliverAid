
/*
 * File: DeliverAidApp.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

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

		view.getShowToolbarItem().setOnAction(e -> view.setToolBarVisible(view.getShowToolbarItem().isSelected()));

		view.getAboutItem().setOnAction(e -> {
			Alert about = new Alert(Alert.AlertType.INFORMATION);
			about.setTitle("About DeliverAid");
			about.setHeaderText("DeliverAid");
			about.setContentText("Courier manager prototype by James Lee");
			about.showAndWait();
		});

		Scene scene = new Scene(view.getRoot(), 1100, 700);
		stage.setTitle("DeliverAid");
		stage.setScene(scene);
		stage.show();
	}

}