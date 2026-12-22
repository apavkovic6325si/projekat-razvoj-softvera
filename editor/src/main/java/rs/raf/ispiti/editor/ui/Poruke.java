package rs.raf.ispiti.editor.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.Region;

public final class Poruke {
    private Poruke() {
    }

    public static void greska(String tekst) {
        prikazi(AlertType.ERROR, "Greška", tekst);
    }

    public static void info(String tekst) {
        prikazi(AlertType.INFORMATION, "Obaveštenje", tekst);
    }

    public static boolean potvrda(String tekst) {
        return prikazi(AlertType.CONFIRMATION, "Potvrda", tekst) == ButtonType.OK;
    }

    private static ButtonType prikazi(AlertType tip, String naslov, String tekst) {
        Alert alert = new Alert(tip, tekst);
        alert.setTitle(naslov);
        alert.setHeaderText(null);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return alert.showAndWait().orElse(ButtonType.CANCEL);
    }
}
