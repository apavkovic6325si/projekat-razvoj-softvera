package rs.raf.ispiti.editor.nastavnik;

import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import rs.raf.ispiti.editor.EditorApp;

public class NastavnikEkran extends TabPane {
    public NastavnikEkran(EditorApp app) {
        setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);
        getTabs().add(new Tab("Priprema polaganja", new PripremaEkran(app)));
    }
}
