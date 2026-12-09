/*
 * File: DeliverAidApp.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX application class for the DeliverAid console. Builds the window and shows it.
 * @author James Lee
 */
public class DeliverAidApp extends Application {

	@Override
    public void start(Stage stage) throws Exception {
        DeliverAidView view = new DeliverAidView();
        Scene scene = new Scene(view.getRoot(), 1100, 700);
        stage.setTitle("DeliverAid");
        stage.setScene(scene);
        stage.show();
    }

}
