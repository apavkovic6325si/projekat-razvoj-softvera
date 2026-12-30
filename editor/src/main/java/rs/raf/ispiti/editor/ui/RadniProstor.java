package rs.raf.ispiti.editor.ui;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.LineNumberFactory;
import rs.raf.ispiti.editor.api.Dto.KomentarDto;
import rs.raf.ispiti.editor.projekat.Projekat;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

public class RadniProstor extends BorderPane {
    private record Cvor(String naziv, String putanja) {
        @Override
        public String toString() {
            return naziv;
        }
    }

    private final Projekat projekat;
    private final boolean samoCitanje;
    private final TreeView<Cvor> stablo = new TreeView<>();
    private final Map<String, TreeItem<Cvor>> stavke = new HashMap<>();
    private final CodeArea kod = new CodeArea();
    private final Label status = new Label();

    private String otvoren;
    private boolean tekstualan;
    private boolean windowsRedovi;
    private boolean izmenjen;
    private List<KomentarDto> komentari = List.of();

    public RadniProstor(Projekat projekat, boolean samoCitanje) {
        this.projekat = projekat;
        this.samoCitanje = samoCitanje;

        kod.setEditable(false);
        kod.plainTextChanges().subscribe(p -> {
            izmenjen = true;
            prikaziStatus();
        });
        kod.multiPlainChanges().successionEnds(Duration.ofMillis(150)).subscribe(p -> oboji());
        KeyCombination ctrlS = new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN);
        kod.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (ctrlS.match(e)) {
                sacuvaj();
                e.consume();
            }
        });

        stablo.setShowRoot(false);
        stablo.getSelectionModel().selectedItemProperty().addListener((o, staro, novo) -> {
            if (novo != null && novo.getValue().putanja() != null) otvori(novo.getValue().putanja());
        });

        SplitPane podela = new SplitPane(stablo, new VirtualizedScrollPane<>(kod));
        podela.setDividerPositions(0.22);
        SplitPane.setResizableWithParent(stablo, false);
        status.getStyleClass().add("status");
        setCenter(podela);
        setBottom(status);

        ucitajStablo();
        stavke.keySet().stream().sorted().findFirst().ifPresent(this::otvori);
    }

    public void otvori(String fajl) {
        if (fajl.equals(otvoren)) return;
        if (!sacuvaj()) {
            vratiIzbor();
            return;
        }
        try {
            String tekst = projekat.procitaj(fajl);
            tekstualan = tekst != null;
            windowsRedovi = tekst != null && tekst.contains("\r\n");
            kod.replaceText(tekst == null ? "Ovaj fajl nije tekst ili je prevelik, pa ne može da se prikaže." : tekst);
            kod.getUndoManager().forgetHistory();
            kod.setEditable(!samoCitanje && tekst != null);
            kod.moveTo(0);
            kod.requestFollowCaret();
            otvoren = fajl;
            izmenjen = false;
            oboji();
            prikaziKomentare();
            prikaziStatus();
            stablo.getSelectionModel().select(stavke.get(fajl));
        } catch (IOException e) {
            Poruke.greska("Fajl ne može da se otvori: " + e.getMessage());
            vratiIzbor();
        }
    }

    private void vratiIzbor() {
        Platform.runLater(() -> {
            if (otvoren == null) stablo.getSelectionModel().clearSelection();
            else stablo.getSelectionModel().select(stavke.get(otvoren));
        });
    }

    public void otvori(String fajl, int linija) {
        if (!stavke.containsKey(fajl)) {
            Poruke.greska("Fajl " + fajl + " ne postoji u ovom rešenju");
            return;
        }
        otvori(fajl);
        if (!fajl.equals(otvoren)) return;
        if (linija > kod.getParagraphs().size()) {
            Poruke.greska("Fajl " + fajl + " nema liniju " + linija);
            return;
        }
        kod.moveTo(linija - 1, 0);
        kod.requestFollowCaret();
    }

    public String otvoren() {
        return otvoren;
    }

    public boolean mozeKomentar() {
        return otvoren != null && tekstualan;
    }

    public int linijaKursora() {
        return kod.getCurrentParagraph() + 1;
    }

    public StringBinding mestoKursora() {
        return Bindings.createStringBinding(
                () -> otvoren == null ? "" : mozeKomentar() ? otvoren + ", linija " + linijaKursora()
                        : otvoren + " ne može da se komentariše",
                kod.currentParagraphProperty(), status.textProperty());
    }

    public void oznaciKomentare(List<KomentarDto> komentari) {
        this.komentari = komentari;
        prikaziKomentare();
    }

    public boolean sacuvaj() {
        if (!izmenjen) return true;
        try {
            projekat.sacuvaj(otvoren, windowsRedovi ? kod.getText().replace("\n", "\r\n") : kod.getText());
            izmenjen = false;
            prikaziStatus();
            return true;
        } catch (IOException e) {
            Poruke.greska("Fajl nije sačuvan: " + e.getMessage());
            return false;
        }
    }

    public void noviFajl() {
        TextInputDialog dijalog = new TextInputDialog(
                otvoren == null ? "" : otvoren.substring(0, otvoren.lastIndexOf('/') + 1));
        dijalog.setTitle("Novi fajl");
        dijalog.setHeaderText(null);
        dijalog.setContentText("Putanja (npr. src/Knjiga.java):");
        dijalog.showAndWait().map(s -> s.strip().replace('\\', '/')).filter(s -> !s.isEmpty()).ifPresent(fajl -> {
            try {
                projekat.napravi(fajl);
                ucitajStablo();
                otvori(fajl);
            } catch (FileAlreadyExistsException e) {
                Poruke.greska("Fajl već postoji: " + fajl);
            } catch (IOException e) {
                Poruke.greska("Fajl nije napravljen: " + e.getMessage());
            }
        });
    }

    private void ucitajStablo() {
        TreeItem<Cvor> koren = new TreeItem<>();
        Map<String, TreeItem<Cvor>> folderi = new HashMap<>(Map.of("", koren));
        stavke.clear();
        try {
            for (String fajl : projekat.fajlovi()) {
                TreeItem<Cvor> stavka = new TreeItem<>(new Cvor(fajl.substring(fajl.lastIndexOf('/') + 1), fajl));
                folder(fajl, folderi).getChildren().add(stavka);
                stavke.put(fajl, stavka);
            }
        } catch (IOException e) {
            Poruke.greska("Projekat ne može da se pročita: " + e.getMessage());
        }
        stablo.setRoot(koren);
    }

    private static TreeItem<Cvor> folder(String putanja, Map<String, TreeItem<Cvor>> folderi) {
        String folder = putanja.contains("/") ? putanja.substring(0, putanja.lastIndexOf('/')) : "";
        TreeItem<Cvor> postojeci = folderi.get(folder);
        if (postojeci != null) return postojeci;
        TreeItem<Cvor> novi = new TreeItem<>(new Cvor(folder.substring(folder.lastIndexOf('/') + 1), null));
        novi.setExpanded(true);
        folder(folder, folderi).getChildren().add(novi);
        folderi.put(folder, novi);
        return novi;
    }

    private void oboji() {
        if (otvoren != null && kod.getLength() > 0) kod.setStyleSpans(0, Bojenje.oboji(kod.getText(), otvoren));
    }

    private void prikaziKomentare() {
        for (int i = 0; i < kod.getParagraphs().size(); i++) {
            kod.setParagraphStyle(i, komentarNaLiniji(i + 1).isEmpty() ? List.of() : List.of("linija-sa-komentarom"));
        }
        IntFunction<Node> brojevi = LineNumberFactory.get(kod);
        kod.setParagraphGraphicFactory(i -> {
            String tekst = komentarNaLiniji(i + 1);
            Label znak = new Label(tekst.isEmpty() ? "" : "●");
            znak.getStyleClass().add("znak-komentara");
            if (!tekst.isEmpty()) znak.setTooltip(new Tooltip(tekst));
            return new HBox(znak, brojevi.apply(i));
        });
    }

    private String komentarNaLiniji(int linija) {
        return komentari.stream()
                .filter(k -> k.fajl().equals(otvoren) && k.linija() == linija)
                .map(KomentarDto::tekst)
                .collect(Collectors.joining("\n"));
    }

    private void prikaziStatus() {
        status.setText(otvoren == null ? "" : otvoren + (samoCitanje ? " (samo za čitanje)" : izmenjen ? " *" : " - sačuvano"));
    }
}
