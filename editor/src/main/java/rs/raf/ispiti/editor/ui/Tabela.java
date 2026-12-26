package rs.raf.ispiti.editor.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.TableColumn;

import java.util.function.Function;

public final class Tabela {
    private Tabela() {
    }

    public static <S, T> TableColumn<S, T> kolona(String naziv, double sirina, Function<S, T> vrednost) {
        TableColumn<S, T> kolona = new TableColumn<>(naziv);
        kolona.setPrefWidth(sirina);
        kolona.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(vrednost.apply(c.getValue())));
        return kolona;
    }
}
