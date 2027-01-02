package rs.raf.ispiti.editor.nastavnik;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import rs.raf.ispiti.editor.api.ApiKlijent;
import rs.raf.ispiti.editor.api.Dto.GrupaDto;
import rs.raf.ispiti.editor.api.Dto.GrupaZahtev;
import rs.raf.ispiti.editor.api.Dto.TerminDto;
import rs.raf.ispiti.editor.api.Dto.ZadatakDto;
import rs.raf.ispiti.editor.ui.Poruke;
import rs.raf.ispiti.editor.ui.Pozadina;
import rs.raf.ispiti.editor.ui.Tabela;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class TerminPanel extends HBox {
    private record Red(GrupaDto grupa, ZadatakDto zadatak) {
    }

    private final ApiKlijent api;
    private final TerminDto termin;
    private final TableView<Red> grupe = new TableView<>();

    public TerminPanel(ApiKlijent api, TerminDto termin) {
        super(12);
        this.api = api;
        this.termin = termin;
        setPrefHeight(340);
        VBox zadaci = karticaGrupa();
        HBox.setHgrow(zadaci, Priority.ALWAYS);
        getChildren().addAll(zadaci, new SpisakPanel(api, termin));
        osvezi();
    }

    private void osvezi() {
        String putanja = "/api/nastavnik/termini/" + termin.id();
        Pozadina.pokreni(this, () -> {
            Map<Long, ZadatakDto> zadaci = Arrays.stream(api.get(putanja + "/zadaci", ZadatakDto[].class))
                    .collect(Collectors.toMap(ZadatakDto::grupaId, Function.identity()));
            return Arrays.stream(api.get(putanja + "/grupe", GrupaDto[].class))
                    .map(g -> new Red(g, zadaci.get(g.id()))).toList();
        }, (List<Red> redovi) -> {
            grupe.getItems().setAll(redovi);
            grupe.getSelectionModel().selectFirst();
        });
    }

    private VBox karticaGrupa() {
        grupe.getColumns().add(Tabela.kolona("Grupa", 100, r -> r.grupa().naziv()));
        grupe.getColumns().add(Tabela.kolona("Zadatak", 160, r -> r.zadatak() == null ? "nije postavljen" : r.zadatak().naziv()));
        grupe.getColumns().add(Tabela.kolona("Projekat", 150, r -> r.zadatak() == null ? "" : r.zadatak().nazivFajla()));
        grupe.setPlaceholder(new Label("Termin još nema grupe"));
        VBox.setVgrow(grupe, Priority.ALWAYS);

        TextField nazivGrupe = new TextField();
        nazivGrupe.setPromptText("Nova grupa");
        Button dodaj = new Button("Dodaj grupu");
        dodaj.setMinWidth(USE_PREF_SIZE);
        dodaj.setOnAction(e -> {
            GrupaZahtev zahtev = new GrupaZahtev(nazivGrupe.getText());
            Pozadina.pokreni(this, () -> api.post("/api/nastavnik/termini/" + termin.id() + "/grupe", zahtev, GrupaDto.class), g -> {
                nazivGrupe.clear();
                osvezi();
            });
        });

        TextField naziv = new TextField();
        naziv.setPromptText("Naziv zadatka");
        TextField opis = new TextField();
        opis.setPromptText("Opis zadatka");
        HBox.setHgrow(opis, Priority.ALWAYS);
        Button postavi = new Button("Postavi zadatak (.zip)");
        postavi.getStyleClass().add("glavno");
        postavi.setOnAction(e -> postaviZadatak(naziv, opis));

        Label naslov = new Label("Grupe i zadaci");
        naslov.getStyleClass().add("podnaslov");
        VBox kartica = new VBox(naslov, grupe, new HBox(8, nazivGrupe, dodaj),
                new HBox(8, naziv, opis), postavi);
        kartica.getStyleClass().add("kartica");
        return kartica;
    }

    private void postaviZadatak(TextField naziv, TextField opis) {
        Red red = grupe.getSelectionModel().getSelectedItem();
        if (red == null || naziv.getText().isBlank()) {
            Poruke.greska("Izaberite grupu i unesite naziv zadatka");
            return;
        }
        FileChooser izbor = new FileChooser();
        izbor.setTitle("Projekat za " + red.grupa().naziv());
        izbor.getExtensionFilters().add(new FileChooser.ExtensionFilter("ZIP arhiva", "*.zip"));
        File fajl = izbor.showOpenDialog(getScene().getWindow());
        if (fajl == null) return;
        Map<String, String> polja = Map.of("naziv", naziv.getText().strip(), "opis", opis.getText().strip());
        Pozadina.pokreni(this,
                () -> api.posaljiZip("/api/nastavnik/grupe/" + red.grupa().id() + "/zadatak", polja,
                        fajl.getName(), Files.readAllBytes(fajl.toPath()), ZadatakDto.class),
                z -> {
                    naziv.clear();
                    opis.clear();
                    osvezi();
                });
    }
}
