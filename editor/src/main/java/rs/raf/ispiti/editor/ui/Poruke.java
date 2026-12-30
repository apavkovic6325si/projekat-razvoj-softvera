package rs.raf.ispiti.editor.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextArea;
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

    public static Boolean izbor(String tekst, String prva, String druga) {
        ButtonType prvo = new ButtonType(prva, ButtonData.YES);
        ButtonType drugo = new ButtonType(druga, ButtonData.NO);
        ButtonType izabrano = prikazi(AlertType.CONFIRMATION, "Izbor", tekst,
                prvo, drugo, new ButtonType("Otkaži", ButtonData.CANCEL_CLOSE));
        return izabrano == prvo ? Boolean.TRUE : izabrano == drugo ? Boolean.FALSE : null;
    }

    private static ButtonType prikazi(AlertType tip, String naslov, String tekst, ButtonType... dugmad) {
        Alert alert = new Alert(tip, tekst, dugmad);
        alert.setTitle(naslov);
        alert.setHeaderText(null);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        if (tekst.lines().count() > 10) {
            TextArea polje = new TextArea(tekst);
            polje.setEditable(false);
            polje.setWrapText(true);
            alert.getDialogPane().setContent(polje);
        }
        return alert.showAndWait().orElse(ButtonType.CANCEL);
    }
}
