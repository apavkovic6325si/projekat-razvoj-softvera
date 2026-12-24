package rs.raf.ispiti.editor.student;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import rs.raf.ispiti.editor.EditorApp;
import rs.raf.ispiti.editor.api.Dto;
import rs.raf.ispiti.editor.api.Dto.PolaganjeInfo;
import rs.raf.ispiti.editor.projekat.Projekat;
import rs.raf.ispiti.editor.ui.RadniProstor;

public class RadEkran extends BorderPane {
    private final RadniProstor prostor;

    public RadEkran(EditorApp app, PolaganjeInfo info, Projekat projekat) {
        prostor = new RadniProstor(projekat, false);

        Label naslov = new Label(info.nazivZadatka() + " (" + info.grupa() + ")");
        naslov.getStyleClass().add("podnaslov");
        Label rok = new Label("Predaja do " + Dto.vreme(info.termin().kraj()));
        rok.getStyleClass().add("sivo");
        Button noviFajl = new Button("Novi fajl");
        noviFajl.setOnAction(e -> prostor.noviFajl());
        Button sacuvaj = new Button("Sačuvaj (Ctrl+S)");
        sacuvaj.setOnAction(e -> prostor.sacuvaj());
        Button nazad = new Button("Nazad");
        nazad.setOnAction(e -> {
            if (prostor.sacuvaj()) app.prikaziPocetnu();
        });

        Label opis = new Label(info.opisZadatka());
        opis.setWrapText(true);
        opis.setStyle("-fx-padding: 8 12;");
        setTop(new VBox(new ToolBar(nazad, naslov, rok, noviFajl, sacuvaj), opis));
        setCenter(prostor);
    }

    public boolean sacuvaj() {
        return prostor.sacuvaj();
    }
}
