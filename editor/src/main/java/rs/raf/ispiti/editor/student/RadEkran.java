package rs.raf.ispiti.editor.student;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import rs.raf.ispiti.editor.EditorApp;
import rs.raf.ispiti.editor.api.Dto;
import rs.raf.ispiti.editor.api.Dto.PolaganjeInfo;
import rs.raf.ispiti.editor.api.Dto.ResenjeDto;
import rs.raf.ispiti.editor.ui.Poruke;
import rs.raf.ispiti.editor.ui.Pozadina;
import rs.raf.ispiti.editor.ui.RadniProstor;

import java.time.LocalDateTime;
import java.util.Map;

public class RadEkran extends BorderPane {
    private final EditorApp app;
    private final PolaganjeInfo info;
    private final LokalniRad rad;
    private final RadniProstor prostor;

    public RadEkran(EditorApp app, PolaganjeInfo info, LokalniRad rad) {
        this.app = app;
        this.info = info;
        this.rad = rad;
        prostor = new RadniProstor(rad.projekat(), false);

        Label naslov = new Label(info.nazivZadatka() + " (" + info.grupa() + ")");
        naslov.getStyleClass().add("podnaslov");
        Label rok = new Label("Predaja do " + Dto.vreme(info.termin().kraj()));
        rok.getStyleClass().add("sivo");
        Button noviFajl = new Button("Novi fajl");
        noviFajl.setOnAction(e -> prostor.noviFajl());
        Button sacuvaj = new Button("Sačuvaj (Ctrl+S)");
        sacuvaj.setOnAction(e -> prostor.sacuvaj());
        Button predaj = new Button("Predaj rešenje");
        predaj.getStyleClass().add("glavno");
        predaj.setOnAction(e -> predaj());
        Button nazad = new Button("Nazad");
        nazad.setOnAction(e -> {
            if (prostor.sacuvaj()) app.prikaziPocetnu();
        });

        Label opis = new Label(info.opisZadatka());
        opis.setWrapText(true);
        opis.setStyle("-fx-padding: 8 12;");
        setTop(new VBox(new ToolBar(nazad, naslov, rok, noviFajl, sacuvaj, predaj), opis));
        setCenter(prostor);
    }

    private void predaj() {
        if (!prostor.sacuvaj()) return;
        Pozadina.pokreni(this, this::poslednjaPredaja, predato -> {
            String pitanje = rad.serverImaNoviju(predato)
                    ? "Na serveru je predaja od " + Dto.vreme(predato) + " koju ova kopija ne sadrži, npr. sa drugog računara.\n"
                    + "Ako nastavite, zamenićete je ovom verzijom. Predati rešenje?"
                    : "Predati rešenje? Do kraja termina možete da ga predate ponovo, a nova predaja zamenjuje prethodnu.";
            if (Poruke.potvrda(pitanje)) posalji();
        });
    }

    private LocalDateTime poslednjaPredaja() {
        for (ResenjeDto r : app.api().get("/api/student/resenja", ResenjeDto[].class)) {
            if (r.zadatakId().equals(info.zadatakId())) return r.predato();
        }
        return null;
    }

    private void posalji() {
        String naziv = app.korisnik().brojIndeksa().replaceAll("[^A-Za-z0-9]+", "_") + ".zip";
        Pozadina.pokreni(this, () -> {
                    ResenjeDto resenje = app.api().posaljiZip("/api/student/polaganje/predaja",
                            Map.of("zadatakId", info.zadatakId().toString()), naziv, rad.projekat().spakuj(), ResenjeDto.class);
                    rad.zapamtiPredaju(resenje.predato());
                    return resenje;
                },
                resenje -> Poruke.info("Rešenje je uspešno predato " + Dto.vreme(resenje.predato())));
    }

    public boolean sacuvaj() {
        return prostor.sacuvaj();
    }
}
