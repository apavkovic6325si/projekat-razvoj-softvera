package rs.raf.ispiti.editor.nastavnik;

import javafx.beans.binding.Bindings;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import rs.raf.ispiti.editor.EditorApp;
import rs.raf.ispiti.editor.api.ApiKlijent;
import rs.raf.ispiti.editor.api.Dto;
import rs.raf.ispiti.editor.api.Dto.GrupaDto;
import rs.raf.ispiti.editor.api.Dto.KorisnikDto;
import rs.raf.ispiti.editor.api.Dto.PredmetDto;
import rs.raf.ispiti.editor.api.Dto.ResenjeDto;
import rs.raf.ispiti.editor.api.Dto.RokDto;
import rs.raf.ispiti.editor.api.Dto.TerminDto;
import rs.raf.ispiti.editor.projekat.PrivremeniProjekti;
import rs.raf.ispiti.editor.projekat.Projekat;
import rs.raf.ispiti.editor.ui.Poruke;
import rs.raf.ispiti.editor.ui.Pozadina;
import rs.raf.ispiti.editor.ui.Tabela;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResenjaEkran extends VBox {
    private final ApiKlijent api;
    private final ComboBox<PredmetDto> predmet = new ComboBox<>();
    private final ComboBox<RokDto> rok = new ComboBox<>();
    private final ComboBox<TerminDto> termin = new ComboBox<>();
    private final ComboBox<GrupaDto> grupa = new ComboBox<>();
    private final TextField ucionica = new TextField();
    private final TextField indeks = new TextField();
    private final TableView<ResenjeDto> tabela = new TableView<>();
    private List<TerminDto> sviTermini = List.of();

    public ResenjaEkran(EditorApp app, Parent roditelj) {
        api = app.api();
        getStyleClass().add("strana");

        predmet.valueProperty().addListener((o, staro, novo) -> osveziTermine());
        rok.valueProperty().addListener((o, staro, novo) -> osveziTermine());
        termin.valueProperty().addListener((o, staro, novo) -> {
            grupa.getItems().clear();
            if (novo == null) return;
            Pozadina.pokreni(this, () -> api.get("/api/nastavnik/termini/" + novo.id() + "/grupe", GrupaDto[].class),
                    grupe -> grupa.getItems().setAll(grupe));
        });

        Button prikazi = new Button("Prikaži");
        prikazi.getStyleClass().add("glavno");
        prikazi.setOnAction(e -> prikazi());
        Button ponisti = new Button("Poništi kriterijume");
        ponisti.setOnAction(e -> {
            for (ComboBox<?> c : List.of(predmet, rok, termin, grupa)) c.setValue(null);
            ucionica.clear();
            indeks.clear();
            prikazi();
        });
        Button preuzmi = new Button("Preuzmi predata rešenja (.zip)");
        preuzmi.setOnAction(e -> preuzmi());

        predmet.setPrefWidth(200);
        rok.setPrefWidth(180);
        termin.setPrefWidth(320);
        grupa.setPrefWidth(110);
        ucionica.setPrefWidth(90);
        indeks.setPrefWidth(110);
        Label naslov = new Label("Kriterijumi");
        naslov.getStyleClass().add("podnaslov");
        VBox kriterijumi = new VBox(naslov, new HBox(10, polje("Predmet", predmet), polje("Ispitni rok", rok),
                polje("Termin", termin), polje("Grupa", grupa), polje("Učionica", ucionica), polje("Indeks", indeks)),
                new HBox(10, prikazi, ponisti, preuzmi));
        kriterijumi.getStyleClass().add("kartica");

        tabela.getColumns().add(Tabela.kolona("Indeks", 100, r -> r.student().brojIndeksa()));
        tabela.getColumns().add(Tabela.kolona("Student", 160, r -> r.student().punoIme()));
        tabela.getColumns().add(Tabela.kolona("Predmet", 80, r -> r.termin().predmet().sifra()));
        tabela.getColumns().add(Tabela.kolona("Grupa", 100, ResenjeDto::nazivGrupe));
        tabela.getColumns().add(Tabela.kolona("Učionica", 80, r -> r.termin().ucionica()));
        tabela.getColumns().add(Tabela.kolona("Zadatak", 150, ResenjeDto::nazivZadatka));
        tabela.getColumns().add(Tabela.kolona("Preuzeto", 130, r -> Dto.vreme(r.preuzeto())));
        tabela.getColumns().add(Tabela.kolona("Predato", 130, r -> r.predato() == null ? "u izradi" : Dto.vreme(r.predato())));
        tabela.getColumns().add(Tabela.kolona("Minuta", 70, ResenjeDto::trajanjeMinuta));
        tabela.getColumns().add(Tabela.kolona("Poeni", 70, ResenjeDto::poeni));
        tabela.setPlaceholder(new Label("Nema rešenja za izabrane kriterijume"));
        Button pregledaj = new Button("Pregledaj i oceni");
        pregledaj.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            ResenjeDto r = tabela.getSelectionModel().getSelectedItem();
            return r == null || r.predato() == null;
        }, tabela.getSelectionModel().selectedItemProperty()));
        pregledaj.setOnAction(e -> pregledaj(app, roditelj, tabela.getSelectionModel().getSelectedItem()));
        VBox lista = new VBox(tabela, pregledaj);
        lista.getStyleClass().add("kartica");
        VBox.setVgrow(tabela, Priority.ALWAYS);
        VBox.setVgrow(lista, Priority.ALWAYS);
        getChildren().addAll(kriterijumi, lista);
    }

    private record Podaci(PredmetDto[] predmeti, RokDto[] rokovi, TerminDto[] termini, ResenjeDto[] resenja) {
    }

    public void osvezi() {
        Map<String, Object> kriterijumi = kriterijumi();
        Pozadina.pokreni(this, () -> new Podaci(
                api.get("/api/nastavnik/predmeti", PredmetDto[].class),
                api.get("/api/nastavnik/rokovi", RokDto[].class),
                api.get("/api/nastavnik/termini", TerminDto[].class),
                api.get("/api/nastavnik/resenja" + upit(kriterijumi), ResenjeDto[].class)), p -> {
            dopuni(predmet, List.of(p.predmeti()));
            dopuni(rok, List.of(p.rokovi()));
            sviTermini = List.of(p.termini());
            osveziTermine();
            tabela.getItems().setAll(p.resenja());
        });
    }

    private static <T> void dopuni(ComboBox<T> lista, List<T> stavke) {
        for (T s : stavke) {
            if (!lista.getItems().contains(s)) lista.getItems().add(s);
        }
    }

    private void osveziTermine() {
        List<TerminDto> odgovaraju = sviTermini.stream()
                .filter(t -> predmet.getValue() == null || predmet.getValue().equals(t.predmet()))
                .filter(t -> rok.getValue() == null || rok.getValue().equals(t.rok()))
                .toList();
        if (!odgovaraju.contains(termin.getValue())) termin.setValue(null);
        termin.getItems().retainAll(odgovaraju);
        dopuni(termin, odgovaraju);
    }

    private void prikazi() {
        Map<String, Object> kriterijumi = kriterijumi();
        Pozadina.pokreni(this, () -> api.get("/api/nastavnik/resenja" + upit(kriterijumi), ResenjeDto[].class),
                resenja -> tabela.getItems().setAll(resenja));
    }

    private void preuzmi() {
        Window prozor = getScene().getWindow();
        Map<String, Object> kriterijumi = kriterijumi();
        Pozadina.pokreni(this, () -> api.preuzmi("/api/nastavnik/resenja/arhiva" + upit(kriterijumi)), zip -> {
            FileChooser izbor = new FileChooser();
            izbor.setInitialFileName("resenja.zip");
            File fajl = izbor.showSaveDialog(prozor);
            if (fajl == null) return;
            Pozadina.pokreni(this, () -> Files.write(fajl.toPath(), zip),
                    putanja -> Poruke.info("Rešenja su sačuvana u " + putanja));
        });
    }

    private void pregledaj(EditorApp app, Parent roditelj, ResenjeDto resenje) {
        Pozadina.pokreni(roditelj, () -> {
            String putanja = "/api/nastavnik/resenja/" + resenje.id();
            ResenjeDto trenutno = api.get(putanja, ResenjeDto.class);
            return new ZaPregled(trenutno, PrivremeniProjekti.raspakuj(api.preuzmi(putanja + "/fajl")));
        }, z -> app.prikazi(new PregledEkran(api, z.resenje(), z.projekat(), () -> {
            PrivremeniProjekti.obrisi();
            app.prikazi(roditelj);
            prikazi();
        })));
    }

    private record ZaPregled(ResenjeDto resenje, Projekat projekat) {
    }

    private Map<String, Object> kriterijumi() {
        Map<String, Object> p = new HashMap<>();
        p.put("predmetId", predmet.getValue() == null ? null : predmet.getValue().id());
        p.put("rokId", rok.getValue() == null ? null : rok.getValue().id());
        p.put("terminId", termin.getValue() == null ? null : termin.getValue().id());
        p.put("grupaId", grupa.getValue() == null ? null : grupa.getValue().id());
        p.put("ucionica", ucionica.getText());
        p.put("brojIndeksa", indeks.getText().strip());
        return p;
    }

    private String upit(Map<String, Object> kriterijumi) {
        String unet = (String) kriterijumi.get("brojIndeksa");
        if (!unet.isEmpty()) {
            KorisnikDto[] studenti = api.get("/api/nastavnik/korisnici?uloga=STUDENT", KorisnikDto[].class);
            kriterijumi.put("brojIndeksa", SpisakCsv.stvarniIndeks(unet, studenti));
        }
        return ApiKlijent.upit(kriterijumi);
    }

    private static VBox polje(String naziv, Node unos) {
        return new VBox(4, new Label(naziv), unos);
    }
}
