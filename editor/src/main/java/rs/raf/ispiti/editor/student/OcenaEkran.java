package rs.raf.ispiti.editor.student;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import rs.raf.ispiti.editor.EditorApp;
import rs.raf.ispiti.editor.api.Dto.KomentarDto;
import rs.raf.ispiti.editor.api.Dto.ResenjeDto;
import rs.raf.ispiti.editor.projekat.PrivremeniProjekti;
import rs.raf.ispiti.editor.projekat.Projekat;
import rs.raf.ispiti.editor.ui.KomentariLista;
import rs.raf.ispiti.editor.ui.RadniProstor;

import java.util.List;

public class OcenaEkran extends BorderPane {
    public OcenaEkran(EditorApp app, ResenjeDto resenje, Projekat projekat, List<KomentarDto> komentari) {
        RadniProstor prostor = new RadniProstor(projekat, true);
        KomentariLista lista = new KomentariLista(prostor);
        lista.prikazi(komentari);

        Button nazad = new Button("Nazad");
        nazad.setOnAction(e -> {
            PrivremeniProjekti.obrisi();
            app.prikaziPocetnu();
        });
        Label naslov = new Label(resenje.nazivZadatka() + " (" + resenje.nazivGrupe() + ")");
        naslov.getStyleClass().add("podnaslov");
        setTop(new ToolBar(nazad, naslov));

        Label poeni = new Label(resenje.poeni() == null ? "Još nije ocenjeno" : "Poeni: " + resenje.poeni());
        poeni.getStyleClass().add("podnaslov");
        VBox panel = new VBox(10, poeni, new Label("Komentari nastavnika"), lista);
        panel.getStyleClass().add("panel");
        VBox.setVgrow(lista, Priority.ALWAYS);
        setCenter(prostor);
        setRight(panel);
    }
}
