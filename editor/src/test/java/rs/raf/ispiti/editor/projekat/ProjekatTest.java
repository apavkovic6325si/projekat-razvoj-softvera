package rs.raf.ispiti.editor.projekat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProjekatTest {
    @TempDir
    Path temp;

    @Test
    void izmenaPreziviPakovanjeIRaspakivanje() throws IOException {
        Projekat p = Projekat.raspakuj(zip("README.md", "opis", "src/Main.java", "staro"), temp.resolve("a"));
        p.sacuvaj("src/Main.java", "čćžšđ");
        p.napravi("src/model/Knjiga.java");

        Projekat q = Projekat.raspakuj(p.spakuj(), temp.resolve("b"));
        assertEquals(List.of("README.md", "src/Main.java", "src/model/Knjiga.java"), q.fajlovi());
        assertEquals("čćžšđ", q.procitaj("src/Main.java"));
    }

    @Test
    void zipNeMozeDaPiseVanProjekta() throws IOException {
        byte[] zlonameran = zip("src/Main.java", "ok", "../../napad.txt", "x");
        assertThrows(IOException.class, () -> Projekat.raspakuj(zlonameran, temp.resolve("a/b")));
        assertFalse(Files.exists(temp.resolve("napad.txt")));
        assertFalse(Files.exists(temp.resolve("a/b")), "neuspelo raspakivanje ne sme da ostavi projekat");
    }

    @Test
    void binarniFajlSeNeOtvaraKaoTekst() throws IOException {
        Files.write(temp.resolve("slika.png"), new byte[]{(byte) 0x89, 'P', 'N', 'G', 0});
        assertNull(new Projekat(temp).procitaj("slika.png"));
    }

    private static byte[] zip(String... nazivISadrzaj) throws IOException {
        ByteArrayOutputStream bajtovi = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bajtovi)) {
            for (int i = 0; i < nazivISadrzaj.length; i += 2) {
                zip.putNextEntry(new ZipEntry(nazivISadrzaj[i]));
                zip.write(nazivISadrzaj[i + 1].getBytes());
                zip.closeEntry();
            }
        }
        return bajtovi.toByteArray();
    }
}
