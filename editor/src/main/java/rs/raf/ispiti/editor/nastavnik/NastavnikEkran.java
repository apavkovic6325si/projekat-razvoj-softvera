package rs.raf.ispiti.editor.nastavnik;

import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import rs.raf.ispiti.editor.EditorApp;

public class NastavnikEkran extends TabPane {
    public NastavnikEkran(EditorApp app) {
        setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);
        ResenjaEkran resenja = new ResenjaEkran(app, this);
        Tab resenjaKartica = new Tab("Rešenja studenata", resenja);
        resenjaKartica.setOnSelectionChanged(e -> {
            if (resenjaKartica.isSelected()) resenja.osvezi();
        });
        getTabs().addAll(new Tab("Priprema polaganja", new PripremaEkran(app)), resenjaKartica);
    }
}
