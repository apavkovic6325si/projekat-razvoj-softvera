package rs.raf.ispiti.editor.nastavnik;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import rs.raf.ispiti.editor.EditorApp;
import rs.raf.ispiti.editor.api.ApiKlijent;
import rs.raf.ispiti.editor.api.Dto;
import rs.raf.ispiti.editor.api.Dto.PredmetDto;
import rs.raf.ispiti.editor.api.Dto.PredmetZahtev;
import rs.raf.ispiti.editor.api.Dto.RokDto;
import rs.raf.ispiti.editor.api.Dto.RokZahtev;
import rs.raf.ispiti.editor.api.Dto.TerminDto;
import rs.raf.ispiti.editor.api.Dto.TerminZahtev;
import rs.raf.ispiti.editor.api.Dto.TipProvere;
import rs.raf.ispiti.editor.ui.Poruke;
import rs.raf.ispiti.editor.ui.Pozadina;
import rs.raf.ispiti.editor.ui.Tabela;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class PripremaEkran extends BorderPane {
    private final ApiKlijent api;
    private final ComboBox<PredmetDto> predmet = new ComboBox<>();
    private final ComboBox<RokDto> rok = new ComboBox<>();
    private final TableView<TerminDto> termini = new TableView<>();

    public PripremaEkran(EditorApp app) {
        api = app.api();
        getStyleClass().add("strana");

        termini.getColumns().add(Tabela.kolona("Predmet", 80, t -> t.predmet().sifra()));
        termini.getColumns().add(Tabela.kolona("Rok", 170, t -> t.rok().toString()));
        termini.getColumns().add(Tabela.kolona("Tip", 90, TerminDto::tip));
        termini.getColumns().add(Tabela.kolona("Učionica", 80, TerminDto::ucionica));
        termini.getColumns().add(Tabela.kolona("Početak", 130, t -> Dto.vreme(t.pocetak())));
        termini.getColumns().add(Tabela.kolona("Kraj", 130, t -> Dto.vreme(t.kraj())));
        termini.setPlaceholder(new Label("Nema termina"));
        termini.setPrefHeight(260);

        Label naslov = new Label("Termini (izaberite termin za grupe i zadatke)");
        naslov.getStyleClass().add("podnaslov");
        VBox lista = new VBox(naslov, termini);
        lista.getStyleClass().add("kartica");
        VBox desno = new VBox(12, lista);
        VBox.setVgrow(lista, Priority.ALWAYS);
        termini.getSelectionModel().selectedItemProperty().addListener((o, staro, novo) -> {
            desno.getChildren().setAll(lista);
            if (novo == null) return;
            TerminPanel panel = new TerminPanel(api, novo);
            VBox.setVgrow(panel, Priority.ALWAYS);
            desno.getChildren().add(panel);
        });

        ScrollPane levo = new ScrollPane(new VBox(12, formaPredmeta(), formaRoka(), formaTermina()));
        levo.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        levo.setMinWidth(310);
        levo.getStyleClass().add("edge-to-edge");
        setLeft(levo);
        setCenter(desno);
        BorderPane.setMargin(desno, new Insets(0, 0, 0, 12));
        osvezi(null);
    }

    private record Podaci(List<PredmetDto> predmeti, List<RokDto> rokovi, List<TerminDto> termini) {
    }

    private void osvezi(TerminDto izaberi) {
        Pozadina.pokreni(this, () -> new Podaci(
                List.of(api.get("/api/nastavnik/predmeti", PredmetDto[].class)),
                List.of(api.get("/api/nastavnik/rokovi", RokDto[].class)),
                List.of(api.get("/api/nastavnik/termini", TerminDto[].class))), p -> {
            predmet.getItems().setAll(p.predmeti());
            predmet.getSelectionModel().selectLast();
            rok.getItems().setAll(p.rokovi());
            rok.getSelectionModel().selectLast();
            termini.getItems().setAll(p.termini());
            if (izaberi != null) termini.getSelectionModel().select(izaberi);
        });
    }

    private GridPane formaPredmeta() {
        TextField sifra = new TextField();
        TextField naziv = new TextField();
        Button dodaj = new Button("Dodaj predmet");
        dodaj.setOnAction(e -> {
            PredmetZahtev zahtev = new PredmetZahtev(sifra.getText(), naziv.getText());
            Pozadina.pokreni(this, () -> api.post("/api/nastavnik/predmeti", zahtev, PredmetDto.class), p -> {
                sifra.clear();
                naziv.clear();
                osvezi(null);
            });
        });
        GridPane forma = forma("Predmet");
        forma.addRow(1, new Label("Šifra"), sifra);
        forma.addRow(2, new Label("Naziv"), naziv);
        forma.add(dodaj, 1, 3);
        return forma;
    }

    private GridPane formaRoka() {
        TextField naziv = new TextField();
        TextField godina = new TextField();
        godina.setPromptText("2026/2027");
        Button dodaj = new Button("Dodaj rok");
        dodaj.setOnAction(e -> {
            RokZahtev zahtev = new RokZahtev(naziv.getText(), godina.getText());
            Pozadina.pokreni(this, () -> api.post("/api/nastavnik/rokovi", zahtev, RokDto.class), r -> {
                naziv.clear();
                godina.clear();
                osvezi(null);
            });
        });
        GridPane forma = forma("Ispitni rok");
        forma.addRow(1, new Label("Naziv"), naziv);
        forma.addRow(2, new Label("Školska godina"), godina);
        forma.add(dodaj, 1, 3);
        return forma;
    }

    private GridPane formaTermina() {
        ComboBox<TipProvere> tip = new ComboBox<>();
        tip.getItems().setAll(TipProvere.values());
        tip.getSelectionModel().selectFirst();
        TextField ucionica = new TextField();
        DatePicker datum = new DatePicker(LocalDate.now());
        TextField od = new TextField("10:00");
        TextField doVreme = new TextField("12:00");
        Button dodaj = new Button("Napravi termin");
        dodaj.getStyleClass().add("glavno");
        dodaj.setOnAction(e -> {
            if (predmet.getValue() == null || rok.getValue() == null || datum.getValue() == null) {
                Poruke.greska("Izaberite predmet, rok i datum");
                return;
            }
            TerminZahtev zahtev;
            try {
                zahtev = new TerminZahtev(predmet.getValue().id(), rok.getValue().id(), tip.getValue(), ucionica.getText(),
                        datum.getValue().atTime(vreme(od)), datum.getValue().atTime(vreme(doVreme)));
            } catch (DateTimeParseException ex) {
                Poruke.greska("Vreme mora biti u obliku 10:00");
                return;
            }
            Pozadina.pokreni(this, () -> api.post("/api/nastavnik/termini", zahtev, TerminDto.class), this::osvezi);
        });
        GridPane forma = forma("Novi termin");
        forma.addRow(1, new Label("Predmet"), predmet);
        forma.addRow(2, new Label("Rok"), rok);
        forma.addRow(3, new Label("Tip"), tip);
        forma.addRow(4, new Label("Učionica"), ucionica);
        forma.addRow(5, new Label("Datum"), datum);
        forma.addRow(6, new Label("Od"), od);
        forma.addRow(7, new Label("Do"), doVreme);
        forma.add(dodaj, 1, 8);
        predmet.setPrefWidth(200);
        rok.setPrefWidth(200);
        return forma;
    }

    private static LocalTime vreme(TextField polje) {
        return LocalTime.parse(polje.getText().strip(), DateTimeFormatter.ofPattern("H:mm"));
    }

    private static GridPane forma(String naziv) {
        Label naslov = new Label(naziv);
        naslov.getStyleClass().add("podnaslov");
        GridPane forma = new GridPane(8, 6);
        forma.getStyleClass().add("kartica");
        forma.add(naslov, 0, 0, 2, 1);
        return forma;
    }
}
