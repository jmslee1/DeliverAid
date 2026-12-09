package deliveraid.demo;

import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
public class HelloFX extends Application {
 @Override
 public void start(Stage stage) {
 // Create a simple label
 Label label = new Label("JavaFX is working!");
 label.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
 // Wrap in a VBox layout
 VBox root = new VBox(label);
 root.setAlignment(Pos.CENTER);
 // Set scene size and show
 stage.setScene(new Scene(root, 350, 180));
 stage.setTitle("Hello JavaFX");
 stage.show();
 }
 // launch(args) starts the JavaFX runtime and calls start()
 public static void main(String[] args) {
 launch(args);
 }
}
