package rs.raf.ispiti.editor.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import rs.raf.ispiti.editor.EditorApp;

public class PrijavaEkran extends StackPane {
    public PrijavaEkran(EditorApp app) {
        TextField server = new TextField(app.adresaServera());
        TextField email = new TextField();
        email.setPromptText("ime.prezime@raf.rs");
        PasswordField lozinka = new PasswordField();
        Button prijava = new Button("Prijavi se");
        prijava.getStyleClass().add("glavno");
        prijava.setDefaultButton(true);
        prijava.setMaxWidth(Double.MAX_VALUE);
        prijava.setOnAction(e -> {
            if (email.getText().isBlank() || lozinka.getText().isEmpty()) {
                Poruke.greska("Unesite email i lozinku");
                return;
            }
            String adresa = server.getText();
            String unetEmail = email.getText();
            String unetaLozinka = lozinka.getText();
            Pozadina.pokreni(this,
                    () -> app.api().prijava(adresa, unetEmail, unetaLozinka),
                    korisnik -> app.prijavljen(korisnik, adresa));
        });

        Label naslov = new Label("Prijava");
        naslov.getStyleClass().add("podnaslov");
        VBox forma = new VBox(naslov, new Label("Server"), server, new Label("Email"), email,
                new Label("Lozinka"), lozinka, prijava);
        forma.getStyleClass().add("kartica");
        forma.setMaxSize(360, USE_PREF_SIZE);
        setAlignment(Pos.CENTER);
        getChildren().add(forma);
    }
}
