package rs.raf.ispiti.editor.ui;

import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.concurrent.Task;
import javafx.scene.Node;
import rs.raf.ispiti.editor.api.ApiGreska;

import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class Pozadina {
    private static final IntegerProperty POSLOVA = new SimpleIntegerProperty();

    private Pozadina() {
    }

    public static BooleanBinding uToku() {
        return POSLOVA.greaterThan(0);
    }

    public static <T> void pokreni(Node ekran, Callable<T> posao, Consumer<T> uspeh) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return posao.call();
            }
        };
        ekran.setDisable(true);
        POSLOVA.set(POSLOVA.get() + 1);
        task.setOnSucceeded(e -> {
            zavrsen(ekran);
            uspeh.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            zavrsen(ekran);
            Throwable greska = task.getException();
            if (!(greska instanceof ApiGreska)) greska.printStackTrace();
            Poruke.greska(switch (greska) {
                case ApiGreska g -> g.getMessage();
                case IOException g -> "Greška pri radu sa fajlovima: " + g.getMessage();
                default -> "Neočekivana greška: " + greska;
            });
        });
        new Thread(task, "pozadina").start();
    }

    private static void zavrsen(Node ekran) {
        ekran.setDisable(false);
        POSLOVA.set(POSLOVA.get() - 1);
    }
}
