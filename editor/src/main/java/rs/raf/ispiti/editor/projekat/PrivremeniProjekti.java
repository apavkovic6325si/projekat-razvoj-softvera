package rs.raf.ispiti.editor.projekat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class PrivremeniProjekti {
    private static final Set<Path> FOLDERI = ConcurrentHashMap.newKeySet();

    private PrivremeniProjekti() {
    }

    public static Projekat raspakuj(byte[] zip) throws IOException {
        Path folder = Files.createTempDirectory("raf-pregled");
        FOLDERI.add(folder);
        try {
            return Projekat.raspakuj(zip, folder.resolve("projekat"));
        } catch (IOException e) {
            obrisi();
            throw e;
        }
    }

    public static void obrisi() {
        for (Path folder : FOLDERI) {
            try {
                Projekat.obrisiFolder(folder);
                FOLDERI.remove(folder);
            } catch (IOException | UncheckedIOException e) {
            }
        }
    }
}
