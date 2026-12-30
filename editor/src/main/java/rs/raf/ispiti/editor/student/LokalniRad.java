package rs.raf.ispiti.editor.student;

import rs.raf.ispiti.editor.projekat.Projekat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class LokalniRad {
    private static final DateTimeFormatter U_NAZIVU = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final Path folder;
    private final Path vremePredaje;

    public LokalniRad(Path koren, Long studentId, Long zadatakId, LocalDateTime preuzeto) {
        String naziv = "zadatak-" + zadatakId + "-" + preuzeto.format(U_NAZIVU);
        folder = koren.resolve("student-" + studentId).resolve(naziv);
        vremePredaje = folder.resolveSibling(naziv + ".predaja");
    }

    public boolean postoji() {
        return Files.exists(folder);
    }

    public Projekat projekat() {
        return new Projekat(folder);
    }

    public boolean serverImaNoviju(LocalDateTime predato) {
        if (predato == null) return false;
        LocalDateTime poznato = poznataPredaja();
        return poznato == null || predato.isAfter(poznato.plusSeconds(1));
    }

    public void raspakuj(byte[] zip, LocalDateTime predato) throws IOException {
        Path stara = null;
        if (postoji()) {
            stara = folder.resolveSibling(folder.getFileName() + "-stara-" + LocalDateTime.now().format(U_NAZIVU));
            Files.move(folder, stara);
        }
        try {
            Projekat.raspakuj(zip, folder);
        } catch (IOException e) {
            if (stara != null) Files.move(stara, folder);
            throw e;
        }
        if (predato != null) zapamtiPredaju(predato);
    }

    public void zapamtiPredaju(LocalDateTime predato) {
        try {
            Files.writeString(vremePredaje, predato.toString());
        } catch (IOException e) {
        }
    }

    private LocalDateTime poznataPredaja() {
        try {
            return LocalDateTime.parse(Files.readString(vremePredaje));
        } catch (IOException | DateTimeParseException e) {
            return null;
        }
    }
}
