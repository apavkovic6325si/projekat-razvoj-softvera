package rs.raf.ispiti.editor.nastavnik;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import rs.raf.ispiti.editor.api.ApiGreska;
import rs.raf.ispiti.editor.api.ApiKlijent;
import rs.raf.ispiti.editor.api.Dto.GrupaDto;
import rs.raf.ispiti.editor.api.Dto.KorisnikDto;
import rs.raf.ispiti.editor.api.Dto.KorisnikZahtev;
import rs.raf.ispiti.editor.api.Dto.PrijavaDto;
import rs.raf.ispiti.editor.api.Dto.PrijavaStavka;
import rs.raf.ispiti.editor.api.Dto.TerminDto;
import rs.raf.ispiti.editor.api.Dto.Uloga;
import rs.raf.ispiti.editor.api.Dto.UnosSpiska;
import rs.raf.ispiti.editor.api.Dto.UnosSpiskaOdgovor;
import rs.raf.ispiti.editor.ui.Poruke;
import rs.raf.ispiti.editor.ui.Pozadina;
import rs.raf.ispiti.editor.ui.Tabela;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpisakPanel extends VBox {
    private static final String ZNAKOVI = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    record Plan(List<PrijavaStavka> stavke, List<SpisakCsv.Red> bezNaloga) {
    }

    private final ApiKlijent api;
    private final String putanjaTermina;
    private final TableView<PrijavaDto> tabela = new TableView<>();

    public SpisakPanel(ApiKlijent api, TerminDto termin) {
        this.api = api;
        putanjaTermina = "/api/nastavnik/termini/" + termin.id();
        getStyleClass().add("kartica");

        tabela.getColumns().add(Tabela.kolona("Indeks", 100, p -> p.student().brojIndeksa()));
        tabela.getColumns().add(Tabela.kolona("Student", 150, p -> p.student().punoIme()));
        tabela.getColumns().add(Tabela.kolona("Grupa", 100, p -> p.grupa().naziv()));
        tabela.setPlaceholder(new Label("Spisak je prazan"));
        VBox.setVgrow(tabela, Priority.ALWAYS);

        Label naslov = new Label("Spisak prijavljenih");
        naslov.getStyleClass().add("podnaslov");
        Label kolone = new Label("Kolone: indeks, grupa, ime, prezime, email");
        kolone.getStyleClass().add("sivo");
        Button ucitaj = new Button("Učitaj spisak (.csv)");
        ucitaj.setOnAction(e -> izaberiSpisak());
        getChildren().addAll(naslov, tabela, kolone, ucitaj);
        osvezi();
    }

    private void osvezi() {
        Pozadina.pokreni(this, () -> List.of(api.get(putanjaTermina + "/prijave", PrijavaDto[].class)),
                prijave -> tabela.getItems().setAll(prijave));
    }

    private void izaberiSpisak() {
        FileChooser izbor = new FileChooser();
        izbor.setTitle("Spisak prijavljenih");
        izbor.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv", "*.txt"));
        File fajl = izbor.showOpenDialog(getScene().getWindow());
        if (fajl == null) return;
        Pozadina.pokreni(this, () -> napraviPlan(Files.readAllBytes(fajl.toPath())), plan -> {
            Path nalozi = null;
            if (!plan.bezNaloga().isEmpty()) {
                nalozi = izaberiFajlZaNaloge(plan.bezNaloga().size());
                if (nalozi == null) return;
            }
            Path zaNaloge = nalozi;
            Pozadina.pokreni(this, () -> unesi(plan, zaNaloge), o -> {
                Poruke.info("Spisak je unet. Dodato: " + o.dodato() + ", premešteno: " + o.premesteno()
                        + ", bez promene: " + o.bezPromene()
                        + (zaNaloge == null ? "" : "\nLozinke novih naloga su u fajlu " + zaNaloge));
                osvezi();
            });
        });
    }

    private Path izaberiFajlZaNaloge(int broj) {
        if (!Poruke.potvrda("Broj studenata bez naloga: " + broj + ". Napraviti im naloge?\n"
                + "Izaberite fajl u koji se upisuju njihove početne lozinke. Lozinke se kasnije ne mogu videti.")) {
            return null;
        }
        FileChooser izbor = new FileChooser();
        izbor.setInitialFileName("nalozi.csv");
        File fajl = izbor.showSaveDialog(getScene().getWindow());
        return fajl == null ? null : fajl.toPath();
    }

    Plan napraviPlan(byte[] csv) {
        Map<String, Long> grupe = new HashMap<>();
        for (GrupaDto g : api.get(putanjaTermina + "/grupe", GrupaDto[].class)) {
            grupe.put(g.naziv().toLowerCase(), g.id());
        }
        Map<String, String> indeksi = new HashMap<>();
        for (KorisnikDto k : api.get("/api/nastavnik/korisnici?uloga=STUDENT", KorisnikDto[].class)) {
            indeksi.put(SpisakCsv.normalizuj(k.brojIndeksa()), k.brojIndeksa());
        }

        List<PrijavaStavka> stavke = new ArrayList<>();
        List<SpisakCsv.Red> bezNaloga = new ArrayList<>();
        List<String> greske = new ArrayList<>();
        for (SpisakCsv.Red red : SpisakCsv.procitaj(csv)) {
            Long grupaId = grupe.get(red.grupa().toLowerCase());
            String indeks = indeksi.get(SpisakCsv.normalizuj(red.indeks()));
            if (grupaId == null) greske.add(red.indeks() + ": termin nema grupu \"" + red.grupa() + "\"");
            if (indeks == null) {
                if (!red.imaPodatkeZaNalog()) greske.add(red.indeks() + ": nema nalog, potrebni su ime, prezime i email");
                bezNaloga.add(red);
            }
            stavke.add(new PrijavaStavka(indeks == null ? red.indeks() : indeks, grupaId));
        }
        if (!greske.isEmpty()) throw new ApiGreska("Spisak nije unet:\n" + String.join("\n", greske));
        return new Plan(stavke, bezNaloga);
    }

    UnosSpiskaOdgovor unesi(Plan plan, Path nalozi) throws IOException {
        for (SpisakCsv.Red r : plan.bezNaloga()) {
            String lozinka = novaLozinka();
            Files.writeString(nalozi, String.join(",", r.indeks(), r.ime(), r.prezime(), r.email(), lozinka) + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            api.post("/api/nastavnik/korisnici", new KorisnikZahtev(r.ime(), r.prezime(), r.email(), lozinka,
                    Uloga.STUDENT, r.indeks()), KorisnikDto.class);
        }
        return api.post(putanjaTermina + "/prijave", new UnosSpiska(plan.stavke()), UnosSpiskaOdgovor.class);
    }

    private static String novaLozinka() {
        StringBuilder lozinka = new StringBuilder();
        for (int i = 0; i < 10; i++) lozinka.append(ZNAKOVI.charAt(RANDOM.nextInt(ZNAKOVI.length())));
        return lozinka.toString();
    }
}
