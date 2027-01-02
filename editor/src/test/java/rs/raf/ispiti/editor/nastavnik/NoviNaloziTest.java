package rs.raf.ispiti.editor.nastavnik;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rs.raf.ispiti.editor.api.ApiGreska;
import rs.raf.ispiti.editor.api.ApiKlijent;
import rs.raf.ispiti.editor.api.Dto.KorisnikZahtev;
import rs.raf.ispiti.editor.api.PrekinutaVeza;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoviNaloziTest {
    private static final List<SpisakCsv.Red> STUDENTI = List.of(
            new SpisakCsv.Red("RN 1/2024", "Grupa 1", "Ana", "Anić", "ana@raf.rs"),
            new SpisakCsv.Red("RN 2/2024", "Grupa 1", "Iva", "Ivić", "iva@raf.rs"),
            new SpisakCsv.Red("RN 3/2024", "Grupa 1", "Oto", "Otić", "oto@raf.rs"));

    @TempDir
    Path temp;

    private static class LazniServer extends ApiKlijent {
        final List<KorisnikZahtev> nalozi = new ArrayList<>();
        final String indeksSaGreskom;
        final ApiGreska greska;

        LazniServer(String indeksSaGreskom, ApiGreska greska) {
            this.indeksSaGreskom = indeksSaGreskom;
            this.greska = greska;
        }

        @Override
        public <T> T post(String putanja, Object telo, Class<T> tip) {
            KorisnikZahtev zahtev = (KorisnikZahtev) telo;
            if (zahtev.brojIndeksa().equals(indeksSaGreskom)) throw greska;
            nalozi.add(zahtev);
            return null;
        }
    }

    @Test
    void uFajluSuSviNaloziSaLozinkama() throws IOException {
        LazniServer server = new LazniServer(null, null);
        Path fajl = temp.resolve("nalozi.csv");
        new NoviNalozi(server).napravi(STUDENTI, fajl);
        assertEquals(server.nalozi.stream().map(n -> String.join(",", n.brojIndeksa(), n.ime(), n.prezime(), n.email(), n.lozinka())).toList(),
                Files.readAllLines(fajl));
    }

    @Test
    void posleOdbijenogNalogaFajlSadrziSamoNapravljene() throws IOException {
        LazniServer server = new LazniServer("RN 2/2024", new ApiGreska("Email je zauzet"));
        Path fajl = temp.resolve("nalozi.csv");
        String poruka = assertThrows(ApiGreska.class, () -> new NoviNalozi(server).napravi(STUDENTI, fajl)).getMessage();

        assertEquals(1, Files.readAllLines(fajl).size());
        assertTrue(Files.readString(fajl).startsWith("RN 1/2024,"));
        String nisuNapravljeni = poruka.substring(poruka.indexOf("nisu napravljeni"));
        assertTrue(poruka.contains("Email je zauzet"), poruka);
        assertFalse(nisuNapravljeni.contains("RN 1/2024"), poruka);
        assertTrue(nisuNapravljeni.contains("RN 2/2024") && nisuNapravljeni.contains("RN 3/2024"), poruka);
    }

    @Test
    void prekidVezeNeGubiLozinkuNalogaKojiJeMozdaNapravljen() throws IOException {
        LazniServer server = new LazniServer("RN 2/2024", new PrekinutaVeza());
        Path fajl = temp.resolve("nalozi.csv");
        String poruka = assertThrows(ApiGreska.class, () -> new NoviNalozi(server).napravi(STUDENTI, fajl)).getMessage();
        assertTrue(poruka.matches("(?s).*RN 2/2024 Iva Ivić.*lozinka je: \\w{10}\n.*"), poruka);
        assertEquals(1, Files.readAllLines(fajl).size());
    }

    @Test
    void akoFajlNeMozeDaSeUpiseNePraviSeNijedanNalog() {
        LazniServer server = new LazniServer(null, null);
        assertThrows(IOException.class, () -> new NoviNalozi(server).napravi(STUDENTI, temp.resolve("nema/nalozi.csv")));
        assertTrue(server.nalozi.isEmpty());
    }
}
