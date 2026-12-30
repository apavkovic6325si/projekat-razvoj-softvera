package rs.raf.ispiti.editor;

import javafx.application.Application;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Stage;
import rs.raf.ispiti.editor.api.ApiKlijent;
import rs.raf.ispiti.editor.api.Dto.KorisnikDto;
import rs.raf.ispiti.editor.api.Dto.Uloga;
import rs.raf.ispiti.editor.nastavnik.NastavnikEkran;
import rs.raf.ispiti.editor.projekat.PrivremeniProjekti;
import rs.raf.ispiti.editor.student.StudentEkran;
import rs.raf.ispiti.editor.ui.Pozadina;
import rs.raf.ispiti.editor.ui.PrijavaEkran;

import java.util.function.BooleanSupplier;

public class EditorApp extends Application {
    private final ApiKlijent api = new ApiKlijent();
    private final BorderPane koren = new BorderPane();
    private final Label korisnikLabela = new Label();
    private final Button odjava = new Button("Odjava");

    private String adresaServera = "http://localhost:8080";
    private KorisnikDto korisnik;
    private BooleanSupplier smeDaNapusti = () -> true;

    @Override
    public void start(Stage prozor) {
        Label naslov = new Label("RAF ispiti");
        naslov.getStyleClass().add("naslov");
        Region razmak = new Region();
        HBox.setHgrow(razmak, Priority.ALWAYS);
        odjava.setOnAction(e -> odjavi());
        odjava.disableProperty().bind(Pozadina.uToku());
        odjava.setFocusTraversable(false);
        HBox zaglavlje = new HBox(naslov, razmak, korisnikLabela, odjava);
        zaglavlje.getStyleClass().add("zaglavlje");
        koren.setTop(zaglavlje);
        prikaziPrijavu();

        Rectangle2D ekran = Screen.getPrimary().getVisualBounds();
        Scene scena = new Scene(koren, Math.min(1200, ekran.getWidth() - 20), Math.min(780, ekran.getHeight() - 40));
        scena.getStylesheets().add(EditorApp.class.getResource("editor.css").toExternalForm());
        prozor.setTitle("RAF ispiti - editor");
        prozor.setScene(scena);
        prozor.setOnCloseRequest(e -> {
            if (!smeDaNapusti.getAsBoolean()) e.consume();
        });
        prozor.show();
    }

    @Override
    public void stop() {
        PrivremeniProjekti.obrisi();
    }

    public ApiKlijent api() {
        return api;
    }

    public KorisnikDto korisnik() {
        return korisnik;
    }

    public String adresaServera() {
        return adresaServera;
    }

    public void prikazi(Parent ekran) {
        prikazi(ekran, () -> true);
    }

    public void prikazi(Parent ekran, BooleanSupplier smeDaNapusti) {
        this.smeDaNapusti = smeDaNapusti;
        koren.setCenter(ekran);
    }

    public void prijavljen(KorisnikDto k, String adresa) {
        korisnik = k;
        adresaServera = adresa;
        korisnikLabela.setText(k.punoIme() + (k.uloga() == Uloga.STUDENT ? " (student)" : " (nastavnik)"));
        odjava.setVisible(true);
        prikaziPocetnu();
    }

    public void prikaziPocetnu() {
        prikazi(korisnik.uloga() == Uloga.STUDENT
                ? new StudentEkran(this)
                : new NastavnikEkran(this));
    }

    private void odjavi() {
        if (!smeDaNapusti.getAsBoolean()) return;
        api.odjava();
        PrivremeniProjekti.obrisi();
        korisnik = null;
        prikaziPrijavu();
    }

    private void prikaziPrijavu() {
        korisnikLabela.setText("");
        odjava.setVisible(false);
        prikazi(new PrijavaEkran(this));
    }
}
