package rs.raf.ispiti.editor.nastavnik;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import rs.raf.ispiti.editor.api.ApiGreska;
import rs.raf.ispiti.editor.api.ApiKlijent;
import rs.raf.ispiti.editor.api.Dto;
import rs.raf.ispiti.editor.api.Dto.KomentarDto;
import rs.raf.ispiti.editor.api.Dto.KomentarZahtev;
import rs.raf.ispiti.editor.api.Dto.PoeniZahtev;
import rs.raf.ispiti.editor.api.Dto.ResenjeDto;
import rs.raf.ispiti.editor.projekat.Projekat;
import rs.raf.ispiti.editor.ui.KomentariLista;
import rs.raf.ispiti.editor.ui.Poruke;
import rs.raf.ispiti.editor.ui.Pozadina;
import rs.raf.ispiti.editor.ui.RadniProstor;

import java.util.List;

public class PregledEkran extends BorderPane {
    private final ApiKlijent api;
    private final ResenjeDto resenje;
    private final String putanja;
    private final RadniProstor prostor;
    private final KomentariLista komentari;
    private final TextArea tekst = new TextArea();
    private final TextField poeni = new TextField();

    public PregledEkran(ApiKlijent api, ResenjeDto resenje, Projekat projekat, Runnable nazad) {
        this.api = api;
        this.resenje = resenje;
        putanja = "/api/nastavnik/resenja/" + resenje.id();
        prostor = new RadniProstor(projekat, true);
        komentari = new KomentariLista(prostor);

        Button dugmeNazad = new Button("Nazad");
        dugmeNazad.setOnAction(e -> nazad.run());
        Label naslov = new Label(resenje.student().brojIndeksa() + " " + resenje.student().punoIme()
                + " - " + resenje.nazivZadatka() + " (" + resenje.nazivGrupe() + ")");
        naslov.getStyleClass().add("podnaslov");
        setTop(new ToolBar(dugmeNazad, naslov));

        poeni.setText(resenje.poeni() == null ? "" : resenje.poeni().toString());
        poeni.setPromptText("0-100");
        poeni.setPrefWidth(80);
        Button sacuvajPoene = new Button("Sačuvaj poene");
        sacuvajPoene.getStyleClass().add("glavno");
        sacuvajPoene.setOnAction(e -> sacuvajPoene());

        Label mesto = new Label();
        mesto.textProperty().bind(prostor.mestoKursora());
        mesto.getStyleClass().add("sivo");
        tekst.setPromptText("Kliknite na liniju koda, pa upišite komentar");
        tekst.setWrapText(true);
        tekst.setPrefRowCount(3);
        Button dodaj = new Button("Dodaj komentar");
        dodaj.setOnAction(e -> dodajKomentar());
        Button obrisi = new Button("Obriši izabrani komentar");
        obrisi.disableProperty().bind(komentari.getSelectionModel().selectedItemProperty().isNull());
        obrisi.setOnAction(e -> obrisiKomentar());

        VBox panel = new VBox(10, podnaslov("Poeni"), new HBox(8, poeni, sacuvajPoene),
                podnaslov("Novi komentar"), mesto, tekst, dodaj, podnaslov("Komentari"), komentari, obrisi);
        panel.getStyleClass().add("panel");
        VBox.setVgrow(komentari, Priority.ALWAYS);
        setCenter(prostor);
        setRight(panel);
        ucitajKomentare();
    }

    private void ucitajKomentare() {
        Pozadina.pokreni(komentari, () -> List.of(api.get(putanja + "/komentari", KomentarDto[].class)),
                komentari::prikazi);
    }

    private void sacuvajPoene() {
        int broj;
        try {
            broj = UnosOcene.poeni(poeni.getText());
        } catch (ApiGreska e) {
            Poruke.greska(e.getMessage());
            return;
        }
        Pozadina.pokreni(this, () -> {
            proveriDaNijePonovoPredato();
            return api.put(putanja + "/poeni", new PoeniZahtev(broj), ResenjeDto.class);
        }, r -> Poruke.info("Sačuvano poena: " + r.poeni()));
    }

    private void dodajKomentar() {
        if (!prostor.mozeKomentar()) {
            Poruke.greska("Izaberite liniju koda. Fajl čiji se sadržaj ne prikazuje ne može da se komentariše.");
            return;
        }
        KomentarZahtev zahtev;
        try {
            zahtev = new KomentarZahtev(prostor.otvoren(), prostor.linijaKursora(), UnosOcene.komentar(tekst.getText()));
        } catch (ApiGreska e) {
            Poruke.greska(e.getMessage());
            return;
        }
        Pozadina.pokreni(this, () -> {
            proveriDaNijePonovoPredato();
            return api.post(putanja + "/komentari", zahtev, KomentarDto.class);
        }, k -> {
            tekst.clear();
            ucitajKomentare();
        });
    }

    private void proveriDaNijePonovoPredato() {
        ResenjeDto trenutno = api.get(putanja, ResenjeDto.class);
        if (!resenje.predato().equals(trenutno.predato())) {
            throw new ApiGreska("Student je u međuvremenu ponovo predao rešenje (" + Dto.vreme(trenutno.predato()) + "), "
                    + "a vi gledate stariju verziju. Vratite se na spisak i ponovo otvorite rešenje.");
        }
    }

    private void obrisiKomentar() {
        KomentarDto k = komentari.getSelectionModel().getSelectedItem();
        if (!Poruke.potvrda("Obrisati komentar na " + k.fajl() + ":" + k.linija() + "?")) return;
        Pozadina.pokreni(this, () -> {
            api.obrisi("/api/nastavnik/komentari/" + k.id());
            return null;
        }, r -> ucitajKomentare());
    }

    private static Label podnaslov(String naziv) {
        Label l = new Label(naziv);
        l.getStyleClass().add("podnaslov");
        return l;
    }
}
