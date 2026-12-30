package rs.raf.ispiti.editor.student;

import javafx.beans.binding.Bindings;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import rs.raf.ispiti.editor.EditorApp;
import rs.raf.ispiti.editor.api.ApiGreska;
import rs.raf.ispiti.editor.api.Dto;
import rs.raf.ispiti.editor.api.Dto.GrupaDto;
import rs.raf.ispiti.editor.api.Dto.KomentarDto;
import rs.raf.ispiti.editor.api.Dto.PolaganjeInfo;
import rs.raf.ispiti.editor.api.Dto.PolaganjeZahtev;
import rs.raf.ispiti.editor.api.Dto.PrijavaDto;
import rs.raf.ispiti.editor.api.Dto.ResenjeDto;
import rs.raf.ispiti.editor.api.Dto.TerminDto;
import rs.raf.ispiti.editor.projekat.PrivremeniProjekti;
import rs.raf.ispiti.editor.projekat.Projekat;
import rs.raf.ispiti.editor.ui.Poruke;
import rs.raf.ispiti.editor.ui.Pozadina;
import rs.raf.ispiti.editor.ui.Tabela;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class StudentEkran extends VBox {
    private static final Path RADOVI = Path.of(System.getProperty("user.home"), "raf-ispiti");

    private final EditorApp app;
    private final ComboBox<TerminDto> termin = new ComboBox<>();
    private final ComboBox<GrupaDto> grupa = new ComboBox<>();
    private final TextField indeks = new TextField();

    public StudentEkran(EditorApp app) {
        this.app = app;
        getStyleClass().add("strana");
        Pozadina.pokreni(this,
                () -> new Pocetni(
                        List.of(app.api().get("/api/student/prijave", PrijavaDto[].class)),
                        List.of(app.api().get("/api/student/resenja", ResenjeDto[].class))),
                p -> getChildren().setAll(formaPrijave(p.prijave()), mojaResenja(p.resenja())));
    }

    private record Pocetni(List<PrijavaDto> prijave, List<ResenjeDto> resenja) {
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
        Label napomena = new Label("Prikazani su samo termini i grupe za koje ste na spisku prijavljenih.");
        napomena.getStyleClass().add("sivo");
        kartica.getChildren().addAll(napomena, forma);
        return kartica;
    }

    private void prijaviSe() {
        if (indeks.getText().isBlank()) {
            Poruke.greska("Unesite broj indeksa");
            return;
        }
        PolaganjeZahtev zahtev = new PolaganjeZahtev(
                termin.getValue().id(), grupa.getValue().id(), indeks.getText().strip());
        Pozadina.pokreni(this, () -> proveri(zahtev), info -> {
            if (mozeDaRadi(info)) otvoriRad(zahtev, info);
        });
    }

    private void otvoriRad(PolaganjeZahtev zahtev, PolaganjeInfo info) {
        LokalniRad lokalni = info.preuzeto() == null ? null : lokalniRad(info);
        if (lokalni != null && lokalni.postoji()) {
            Boolean saServera = lokalni.serverImaNoviju(info.predato()) ? izaberiVerziju(info) : Boolean.FALSE;
            if (saServera == null) return;
            if (!saServera) {
                prikaziRad(info, lokalni);
                return;
            }
        }
        Pozadina.pokreni(this, () -> preuzmiRad(zahtev, info), rad -> prikaziRad(info, rad));
    }

    private static Boolean izaberiVerziju(PolaganjeInfo info) {
        return Poruke.izbor("Na serveru je rešenje predato " + Dto.vreme(info.predato())
                        + ", a kopija na ovom računaru ne sadrži tu predaju.\n"
                        + "Koju verziju želite da otvorite?\n\n"
                        + "Ako izaberete verziju sa servera, kopija sa ovog računara ostaje sačuvana u folderu " + RADOVI + ".",
                "Verzija sa servera", "Kopija sa ovog računara");
    }

    private void prikaziRad(PolaganjeInfo info, LokalniRad rad) {
        RadEkran ekran = new RadEkran(app, info, rad);
        app.prikazi(ekran, ekran::sacuvaj);
    }

    private PolaganjeInfo proveri(PolaganjeZahtev zahtev) {
        return app.api().post("/api/student/polaganje/provera", zahtev, PolaganjeInfo.class);
    }

    private LokalniRad preuzmiRad(PolaganjeZahtev zahtev, PolaganjeInfo info) throws IOException {
        byte[] zip = info.predato() != null
                ? predatoResenje(info.zadatakId())
                : app.api().preuzmi("/api/student/polaganje/preuzimanje", zahtev);
        LokalniRad rad = lokalniRad(info.preuzeto() != null ? info : proveri(zahtev));
        rad.raspakuj(zip, info.predato());
        return rad;
    }

    private byte[] predatoResenje(Long zadatakId) {
        for (ResenjeDto r : app.api().get("/api/student/resenja", ResenjeDto[].class)) {
            if (r.zadatakId().equals(zadatakId)) return app.api().preuzmi("/api/student/resenja/" + r.id() + "/fajl");
        }
        throw new ApiGreska("Predato rešenje nije pronađeno na serveru");
    }

    private LokalniRad lokalniRad(PolaganjeInfo info) {
        return new LokalniRad(RADOVI, app.korisnik().id(), info.zadatakId(), info.preuzeto());
    }

    private VBox mojaResenja(List<ResenjeDto> resenja) {
        Label naslov = new Label("Moja rešenja");
        naslov.getStyleClass().add("podnaslov");
        TableView<ResenjeDto> tabela = new TableView<>();
        tabela.getItems().setAll(resenja);
        tabela.setPlaceholder(new Label("Još nemate rešenja"));
        tabela.getColumns().add(Tabela.kolona("Predmet", 260, r -> r.termin().predmet().naziv()));
        tabela.getColumns().add(Tabela.kolona("Zadatak", 180, ResenjeDto::nazivZadatka));
        tabela.getColumns().add(Tabela.kolona("Grupa", 100, ResenjeDto::nazivGrupe));
        tabela.getColumns().add(Tabela.kolona("Preuzeto", 140, r -> Dto.vreme(r.preuzeto())));
        tabela.getColumns().add(Tabela.kolona("Predato", 140, r -> Dto.vreme(r.predato())));
        tabela.getColumns().add(Tabela.kolona("Poeni", 70, ResenjeDto::poeni));

        Button dugme = new Button("Pogledaj komentare i poene");
        dugme.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            ResenjeDto r = tabela.getSelectionModel().getSelectedItem();
            return r == null || r.predato() == null;
        }, tabela.getSelectionModel().selectedItemProperty()));
        dugme.setOnAction(e -> pogledaj(tabela.getSelectionModel().getSelectedItem()));

        VBox kartica = new VBox(naslov, tabela, dugme);
        kartica.getStyleClass().add("kartica");
        VBox.setVgrow(tabela, Priority.ALWAYS);
        VBox.setVgrow(kartica, Priority.ALWAYS);
        return kartica;
    }

    private void pogledaj(ResenjeDto resenje) {
        String putanja = "/api/student/resenja/" + resenje.id();
        Pozadina.pokreni(this, () -> {
            List<KomentarDto> komentari = List.of(app.api().get(putanja + "/komentari", KomentarDto[].class));
            Projekat projekat = PrivremeniProjekti.raspakuj(app.api().preuzmi(putanja + "/fajl"));
            return new Ocenjeno(projekat, komentari);
        }, o -> app.prikazi(new OcenaEkran(app, resenje, o.projekat(), o.komentari())));
    }

    private record Ocenjeno(Projekat projekat, List<KomentarDto> komentari) {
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
