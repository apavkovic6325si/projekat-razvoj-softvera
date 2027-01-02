package rs.raf.ispiti.editor.nastavnik;

import org.junit.jupiter.api.Test;
import rs.raf.ispiti.editor.api.ApiGreska;
import rs.raf.ispiti.editor.api.Dto.KorisnikDto;
import rs.raf.ispiti.editor.api.Dto.Uloga;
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

    @Test
    void neispravanIliPonovljenEmailJeOdbijen() {
        for (String email : List.of("mila", "mila@raf", "mila@@raf.rs", "mila @raf.rs", "mila@raf..rs", "@raf.rs")) {
            assertThrows(ApiGreska.class, () -> procitaj("RN 5/2024,Grupa 1,Mila,Milić," + email), email);
        }
        assertThrows(ApiGreska.class,
                () -> procitaj("RN 5/2024,Grupa 1,Mila,Milić,mila@raf.rs\nRN 6/2024,Grupa 1,Iva,Ivić,MILA@raf.rs"));
    }

    @Test
    void indeksSePronalaziBezObziraNaRazmakeIVelicinuSlova() {
        KorisnikDto[] studenti = {new KorisnikDto(1L, "Ana", "Anić", "ana@raf.rs", Uloga.STUDENT, "RN 1/2024")};
        for (String unet : List.of("RN 1/2024", "RN1/2024", "rn 1/2024", "rn1/2024")) {
            assertEquals("RN 1/2024", SpisakCsv.stvarniIndeks(unet, studenti));
        }
        assertEquals("RN 11/2024", SpisakCsv.stvarniIndeks("RN 11/2024", studenti), "nepoznat indeks ostaje kriterijum");
    }
}
