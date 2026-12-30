package rs.raf.ispiti.editor.projekat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void pakovanjeCuvaBinarneFajloveIPrazneFoldere() throws IOException {
        byte[] slika = new byte[256];
        for (int i = 0; i < slika.length; i++) slika[i] = (byte) i;
        Projekat p = Projekat.raspakuj(zip("src/Main.java", "a\r\nb\n", "lib/", ""), temp.resolve("a"));
        Files.write(temp.resolve("a/slika.png"), slika);

        Projekat.raspakuj(p.spakuj(), temp.resolve("b"));
        assertArrayEquals(slika, Files.readAllBytes(temp.resolve("b/slika.png")));
        assertEquals("a\r\nb\n", Files.readString(temp.resolve("b/src/Main.java")));
        assertTrue(Files.isDirectory(temp.resolve("b/lib")));
    }

    @Test
    void neispravanZipNeOstavljaNista() throws IOException {
        byte[] ceo = zip("Main.java", "sadrzaj koji je dovoljno dugacak da arhiva moze da se prekine");
        for (byte[] zip : List.of(new byte[0], "nije zip".getBytes(), Arrays.copyOf(ceo, 50))) {
            assertThrows(IOException.class, () -> Projekat.raspakuj(zip, temp.resolve("a")));
        }
        assertEquals(0, temp.toFile().list().length);
    }

    @Test
    void neuspeloCuvanjeNeMenjaFajl() throws IOException {
        Files.writeString(temp.resolve("Main.java"), "staro");
        Projekat p = new Projekat(temp);
        assertThrows(IOException.class, () -> p.sacuvaj("Main.java", "novo\uD800"));
        assertEquals("staro", p.procitaj("Main.java"));
    }

    @Test
    void privremeneKopijeSeBrisuAStudentovRadOstaje() throws IOException {
        byte[] zip = zip("Main.java", "kod");
        Projekat rad = Projekat.raspakuj(zip, temp.resolve("rad"));
        Projekat pregled = PrivremeniProjekti.raspakuj(zip);
        assertEquals("kod", pregled.procitaj("Main.java"));

        PrivremeniProjekti.obrisi();
        assertThrows(IOException.class, () -> pregled.procitaj("Main.java"));
        assertEquals("kod", rad.procitaj("Main.java"));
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
