package rs.raf.ispiti.editor.ui;

import javafx.concurrent.Task;
import javafx.scene.Node;
import rs.raf.ispiti.editor.api.ApiGreska;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class Pozadina {
    private Pozadina() {
    }

    public static <T> void pokreni(Node ekran, Callable<T> posao, Consumer<T> uspeh) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return posao.call();
            }
        };
        ekran.setDisable(true);
        task.setOnSucceeded(e -> {
            ekran.setDisable(false);
            uspeh.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            ekran.setDisable(false);
            Throwable greska = task.getException();
            if (!(greska instanceof ApiGreska)) greska.printStackTrace();
            Poruke.greska(greska instanceof ApiGreska ? greska.getMessage() : "Neočekivana greška: " + greska);
        });
        new Thread(task, "pozadina").start();
    }
}
