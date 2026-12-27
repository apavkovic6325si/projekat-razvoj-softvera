package rs.raf.ispiti.editor.nastavnik;

import org.junit.jupiter.api.Test;
import rs.raf.ispiti.editor.api.ApiGreska;
import rs.raf.ispiti.editor.nastavnik.SpisakCsv.Red;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpisakCsvTest {
    private static List<Red> procitaj(String csv) {
        return SpisakCsv.procitaj(csv.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void preskaceZaglavljeIPrimaZarezITackaZarez() {
        assertEquals(List.of(
                        new Red("RN 1/2024", "Grupa 1", "", "", ""),
                        new Red("RN 5/2024", "Grupa 2", "Mila", "Milić", "mila@raf.rs")),
                procitaj("\uFEFFindeks,grupa,ime,prezime,email\r\nRN 1/2024,Grupa 1\r\n\r\nRN 5/2024; Grupa 2;Mila;Milić;mila@raf.rs\r\n"));
    }

    @Test
    void citaFajlSacuvanIzExcela() {
        byte[] excel = "RN 5/2024;Grupa 1;Đorđe;Žikić;djordje@raf.rs".getBytes(Charset.forName("windows-1250"));
        assertEquals("Đorđe", SpisakCsv.procitaj(excel).getFirst().ime());
    }

    @Test
    void neispravanSpisakJeOdbijen() {
        assertThrows(ApiGreska.class, () -> procitaj("RN 1/2024"));
        assertThrows(ApiGreska.class, () -> procitaj("RN 1/2024,Grupa 1\nrn1/2024,Grupa 2"));
        assertThrows(ApiGreska.class, () -> procitaj("indeks,grupa\n"));
    }
}
