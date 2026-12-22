package rs.raf.ispiti.editor;

import javafx.application.Application;

import java.util.Locale;

public class Pokretac {
    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("sr-Latn-RS"));
        Application.launch(EditorApp.class, args);
    }
}
