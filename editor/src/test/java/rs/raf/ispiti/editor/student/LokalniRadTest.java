package rs.raf.ispiti.editor.student;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LokalniRadTest {
    private static final LocalDateTime V1 = LocalDateTime.of(2026, 12, 22, 10, 0, 0, 126_500);

    @TempDir
    Path temp;
    private LokalniRad rad;

    @BeforeEach
    void pripremi() {
        rad = new LokalniRad(temp, 1L, 2L, V1.minusHours(1));
    }

    @Test
    void novijaJeSamoPredajaKojuKopijaNeSadrzi() throws IOException {
        rad.raspakuj(zip("zadatak"), null);
        assertFalse(rad.serverImaNoviju(null), "jos nista nije predato");
        assertTrue(rad.serverImaNoviju(V1), "predato sa drugog racunara");

        rad.zapamtiPredaju(V1);
        assertFalse(rad.serverImaNoviju(V1.withNano(127_000)), "isto vreme, zaokruzeno u bazi");
        assertTrue(rad.serverImaNoviju(V1.plusMinutes(5)));
    }

    @Test
    void vremePredajeNijeDeoProjekta() throws IOException {
        rad.raspakuj(zip("zadatak"), V1);
        assertFalse(rad.serverImaNoviju(V1));
        assertEquals(List.of("Main.java"), rad.projekat().fajlovi());
    }

    @Test
    void verzijaSaServeraNeBriseLokalneIzmene() throws IOException {
        rad.raspakuj(zip("zadatak"), null);
        rad.projekat().sacuvaj("Main.java", "lokalna izmena");
        rad.raspakuj(zip("sa servera"), V1);

        assertEquals("sa servera", rad.projekat().procitaj("Main.java"));
        assertEquals(List.of("lokalna izmena", "sa servera"), sadrzajiSvihKopija());
    }

    @Test
    void neispravanZipOstavljaLokalnuKopijuNaMestu() throws IOException {
        rad.raspakuj(zip("zadatak"), null);
        rad.projekat().sacuvaj("Main.java", "lokalna izmena");
        assertThrows(IOException.class, () -> rad.raspakuj("nije zip".getBytes(), V1));

        assertEquals("lokalna izmena", rad.projekat().procitaj("Main.java"));
        assertEquals(List.of("lokalna izmena"), sadrzajiSvihKopija());
        assertTrue(rad.serverImaNoviju(V1));
    }

    private List<String> sadrzajiSvihKopija() throws IOException {
        try (Stream<Path> sve = Files.walk(temp)) {
            return sve.filter(p -> p.endsWith("Main.java")).map(p -> {
                try {
                    return Files.readString(p);
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            }).sorted().toList();
        }
    }

    private static byte[] zip(String sadrzaj) throws IOException {
        ByteArrayOutputStream bajtovi = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bajtovi)) {
            zip.putNextEntry(new ZipEntry("Main.java"));
            zip.write(sadrzaj.getBytes());
            zip.closeEntry();
        }
        return bajtovi.toByteArray();
    }
}
