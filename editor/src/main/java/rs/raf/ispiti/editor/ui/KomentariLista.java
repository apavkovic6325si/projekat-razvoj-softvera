package rs.raf.ispiti.editor.ui;

import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;
import rs.raf.ispiti.editor.api.Dto.KomentarDto;

import java.util.List;

public class KomentariLista extends ListView<KomentarDto> {
    private final RadniProstor prostor;

    public KomentariLista(RadniProstor prostor) {
        this.prostor = prostor;
        setPlaceholder(new Label("Nema komentara"));
        setCellFactory(l -> new Celija());
        setOnMouseClicked(e -> otvoriIzabrani());
        setOnKeyReleased(e -> {
            if (e.getCode().isArrowKey()) otvoriIzabrani();
        });
    }

    public void prikazi(List<KomentarDto> komentari) {
        getItems().setAll(komentari);
        prostor.oznaciKomentare(komentari);
    }

    private void otvoriIzabrani() {
        KomentarDto k = getSelectionModel().getSelectedItem();
        if (k != null) prostor.otvori(k.fajl(), k.linija());
    }

    private class Celija extends ListCell<KomentarDto> {
        @Override
        protected void updateItem(KomentarDto k, boolean prazna) {
            super.updateItem(k, prazna);
            if (prazna || k == null) {
                setGraphic(null);
                return;
            }
            Label mesto = new Label(k.fajl() + ":" + k.linija() + " - " + k.nastavnik());
            mesto.getStyleClass().add("sivo");
            Label tekst = new Label(k.tekst());
            tekst.setWrapText(true);
            tekst.maxWidthProperty().bind(KomentariLista.this.widthProperty().subtract(40));
            setGraphic(new VBox(2, mesto, tekst));
        }
    }
}
