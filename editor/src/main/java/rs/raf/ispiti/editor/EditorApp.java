package rs.raf.ispiti.editor;

import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

public class EditorApp extends Application {
    private final BorderPane koren = new BorderPane();

    @Override
    public void start(Stage prozor) {
        Label naslov = new Label("RAF ispiti");
        naslov.getStyleClass().add("naslov");
        HBox zaglavlje = new HBox(naslov);
        zaglavlje.getStyleClass().add("zaglavlje");
        koren.setTop(zaglavlje);

        Scene scena = new Scene(koren, 1200, 780);
        scena.getStylesheets().add(EditorApp.class.getResource("editor.css").toExternalForm());
        prozor.setTitle("RAF ispiti - editor");
        prozor.setScene(scena);
        prozor.show();
    }

    public void prikazi(Parent ekran) {
        koren.setCenter(ekran);
    }
}
