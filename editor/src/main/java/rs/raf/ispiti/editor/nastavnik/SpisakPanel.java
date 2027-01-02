package rs.raf.ispiti.editor.nastavnik;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import rs.raf.ispiti.editor.api.ApiGreska;
import rs.raf.ispiti.editor.api.ApiKlijent;
import rs.raf.ispiti.editor.api.Dto.GrupaDto;
import rs.raf.ispiti.editor.api.Dto.KorisnikDto;
import rs.raf.ispiti.editor.api.Dto.PrijavaDto;
import rs.raf.ispiti.editor.api.Dto.TerminDto;
import rs.raf.ispiti.editor.api.Dto.UnosSpiska;
import rs.raf.ispiti.editor.api.Dto.UnosSpiskaOdgovor;
import rs.raf.ispiti.editor.ui.Poruke;
import rs.raf.ispiti.editor.ui.Pozadina;
import rs.raf.ispiti.editor.ui.Tabela;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class SpisakPanel extends VBox {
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
        Window prozor = getScene().getWindow();
        File fajl = izbor.showOpenDialog(prozor);
        if (fajl == null) return;
        Pozadina.pokreni(this, () -> napraviPlan(Files.readAllBytes(fajl.toPath())), plan -> {
            Path nalozi = null;
            if (!plan.bezNaloga().isEmpty()) {
                nalozi = izaberiFajlZaNaloge(prozor, plan.bezNaloga().size());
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

    private Path izaberiFajlZaNaloge(Window prozor, int broj) {
        if (!Poruke.potvrda("Broj studenata bez naloga: " + broj + ". Napraviti im naloge?\n"
                + "Izaberite fajl u koji se upisuju njihove početne lozinke. Lozinke se kasnije ne mogu videti.")) {
            return null;
        }
        FileChooser izbor = new FileChooser();
        izbor.setInitialFileName("nalozi.csv");
        File fajl = izbor.showSaveDialog(prozor);
        return fajl == null ? null : fajl.toPath();
    }

    PlanUnosa napraviPlan(byte[] csv) {
        return PlanUnosa.napravi(SpisakCsv.procitaj(csv),
                api.get(putanjaTermina + "/grupe", GrupaDto[].class),
                api.get("/api/nastavnik/korisnici", KorisnikDto[].class));
    }

    UnosSpiskaOdgovor unesi(PlanUnosa plan, Path nalozi) throws IOException {
        if (!plan.bezNaloga().isEmpty()) new NoviNalozi(api).napravi(plan.bezNaloga(), nalozi);
        try {
            return api.post(putanjaTermina + "/prijave", new UnosSpiska(plan.stavke()), UnosSpiskaOdgovor.class);
        } catch (ApiGreska e) {
            if (plan.bezNaloga().isEmpty()) throw e;
            throw new ApiGreska("Nalozi su napravljeni i upisani u " + nalozi + ", ali spisak nije unet:\n" + e.getMessage()
                    + "\n\nKada otklonite grešku, učitajte ceo spisak ponovo. Postojeći nalozi se ne prave drugi put.");
        }
    }
}
