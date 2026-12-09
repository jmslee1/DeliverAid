/*
 * File: DeliverAidView.java
 * Project: DeliverAid
 * Author: James Lee
 */

package deliveraid.app;

import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;

/**
 * Builds the DeliverAid console screens. Exposes controls through getters only.
 * @author James Lee
 */
public class DeliverAidView {

    /** Root layout of the main window. */
    private final BorderPane root = new BorderPane();

    /**
     * Creates the view. Temporary: shows a placeholder label.
     */
    public DeliverAidView() {
        root.setCenter(new Label("DeliverAid"));
    }

    /**
     * Returns the root node to place in the scene.
     * @return the root BorderPane
     */
    public BorderPane getRoot() {
        return root;
    }
}