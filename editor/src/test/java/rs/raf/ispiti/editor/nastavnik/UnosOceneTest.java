package rs.raf.ispiti.editor.nastavnik;

import org.junit.jupiter.api.Test;
import rs.raf.ispiti.editor.api.ApiGreska;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UnosOceneTest {
    @Test
    void poeniSuCeoBrojOd0Do100() {
        assertEquals(0, UnosOcene.poeni("0"));
        assertEquals(100, UnosOcene.poeni(" 100 "));
        for (String unos : List.of("", "-1", "101", "18.5", "osam", "99999999999")) {
            assertThrows(ApiGreska.class, () -> UnosOcene.poeni(unos), unos);
        }
    }

    @Test
    void komentarNijePrazanNiDuziNegoStoServerPrima() {
        assertEquals("dobro", UnosOcene.komentar(" dobro\n"));
        assertEquals(2000, UnosOcene.komentar("a".repeat(2000)).length());
        assertThrows(ApiGreska.class, () -> UnosOcene.komentar("  "));
        assertThrows(ApiGreska.class, () -> UnosOcene.komentar("a".repeat(2001)));
    }
}
