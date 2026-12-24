package rs.raf.ispiti.editor.student;

import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import rs.raf.ispiti.editor.EditorApp;
import rs.raf.ispiti.editor.api.Dto;
import rs.raf.ispiti.editor.api.Dto.GrupaDto;
import rs.raf.ispiti.editor.api.Dto.PolaganjeInfo;
import rs.raf.ispiti.editor.api.Dto.PolaganjeZahtev;
import rs.raf.ispiti.editor.api.Dto.PrijavaDto;
import rs.raf.ispiti.editor.api.Dto.TerminDto;
import rs.raf.ispiti.editor.ui.Poruke;
import rs.raf.ispiti.editor.ui.Pozadina;

import java.util.List;

public class StudentEkran extends VBox {
    private final EditorApp app;
    private final ComboBox<TerminDto> termin = new ComboBox<>();
    private final ComboBox<GrupaDto> grupa = new ComboBox<>();
    private final TextField indeks = new TextField();

    public StudentEkran(EditorApp app) {
        this.app = app;
        getStyleClass().add("strana");
        Pozadina.pokreni(this,
                () -> List.of(app.api().get("/api/student/prijave", PrijavaDto[].class)),
                prijave -> getChildren().add(0, formaPrijave(prijave)));
    }

    private VBox formaPrijave(List<PrijavaDto> prijave) {
        Label naslov = new Label("Prijava na polaganje");
        naslov.getStyleClass().add("podnaslov");
        VBox kartica = new VBox(naslov);
        kartica.getStyleClass().add("kartica");
        if (prijave.isEmpty()) {
            Label poruka = new Label("Niste na spisku prijavljenih ni za jedno polaganje. Obratite se nastavniku.");
            poruka.getStyleClass().add("greska");
            kartica.getChildren().add(poruka);
            return kartica;
        }

        termin.getItems().setAll(prijave.stream().map(PrijavaDto::termin).toList());
        termin.valueProperty().addListener((o, staro, novo) -> {
            grupa.getItems().setAll(prijave.stream()
                    .filter(p -> p.termin().equals(novo)).map(PrijavaDto::grupa).toList());
            grupa.getSelectionModel().selectFirst();
        });
        termin.getSelectionModel().selectFirst();
        indeks.setPromptText("npr. RN 1/2024");

        Button dugme = new Button("Prijavi se na polaganje");
        dugme.getStyleClass().add("glavno");
        dugme.setDefaultButton(true);
        dugme.setOnAction(e -> prijaviSe());

        GridPane forma = new GridPane(10, 10);
        forma.addRow(0, new Label("Termin"), termin);
        forma.addRow(1, new Label("Grupa"), grupa);
        forma.addRow(2, new Label("Student"), new Label(app.korisnik().punoIme()));
        forma.addRow(3, new Label("Broj indeksa"), indeks);
        forma.add(dugme, 1, 4);
        kartica.getChildren().add(forma);
        return kartica;
    }

    private void prijaviSe() {
        if (indeks.getText().isBlank()) {
            Poruke.greska("Unesite broj indeksa");
            return;
        }
        PolaganjeZahtev zahtev = new PolaganjeZahtev(
                termin.getValue().id(), grupa.getValue().id(), indeks.getText().strip());
        Pozadina.pokreni(this,
                () -> app.api().post("/api/student/polaganje/provera", zahtev, PolaganjeInfo.class),
                info -> {
                    if (mozeDaRadi(info)) Poruke.info("Na spisku ste. Zadatak: " + info.nazivZadatka());
                });
    }

    private static boolean mozeDaRadi(PolaganjeInfo info) {
        String razlog = switch (info.stanje()) {
            case NIJE_POCEO -> "Polaganje još nije počelo. Počinje " + Dto.vreme(info.termin().pocetak());
            case ZAVRSEN -> "Polaganje je završeno " + Dto.vreme(info.termin().kraj());
            case U_TOKU -> info.zadatakId() == null ? "Nastavnik još nije postavio zadatak za vašu grupu" : null;
        };
        if (razlog != null) Poruke.greska(razlog);
        return razlog == null;
    }
}
