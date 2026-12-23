package rs.raf.ispiti.editor.projekat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class Projekat {
    private final Path koren;

    public Projekat(Path koren) {
        this.koren = koren.toAbsolutePath().normalize();
    }

    public static Projekat raspakuj(byte[] zip, Path folder) throws IOException {
        Path privremeni = folder.resolveSibling(folder.getFileName() + ".tmp");
        obrisiFolder(privremeni);
        Files.createDirectories(privremeni);
        Projekat projekat = new Projekat(privremeni);
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                Path cilj = projekat.putanja(e.getName().replace('\\', '/'));
                if (e.isDirectory()) {
                    Files.createDirectories(cilj);
                } else {
                    Files.createDirectories(cilj.getParent());
                    Files.write(cilj, in.readAllBytes());
                }
            }
        }
        Files.move(privremeni, folder);
        return new Projekat(folder);
    }

    public byte[] spakuj() throws IOException {
        ByteArrayOutputStream bajtovi = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bajtovi)) {
            for (String fajl : fajlovi()) {
                zip.putNextEntry(new ZipEntry(fajl));
                Files.copy(putanja(fajl), zip);
                zip.closeEntry();
            }
        }
        return bajtovi.toByteArray();
    }

    public List<String> fajlovi() throws IOException {
        try (Stream<Path> sve = Files.walk(koren)) {
            return sve.filter(Files::isRegularFile)
                    .map(p -> koren.relativize(p).toString().replace('\\', '/'))
                    .sorted()
                    .toList();
        }
    }

    public String procitaj(String fajl) throws IOException {
        try {
            String tekst = Files.readString(putanja(fajl));
            return tekst.indexOf('\0') >= 0 ? null : tekst;
        } catch (CharacterCodingException e) {
            return null;
        }
    }

    public void sacuvaj(String fajl, String tekst) throws IOException {
        Files.writeString(putanja(fajl), tekst);
    }

    public void napravi(String fajl) throws IOException {
        Path p = putanja(fajl);
        Files.createDirectories(p.getParent());
        Files.createFile(p);
    }

    private Path putanja(String fajl) throws IOException {
        try {
            Path p = koren.resolve(fajl).normalize();
            if (p.startsWith(koren)) return p;
        } catch (InvalidPathException ignored) {
        }
        throw new IOException("Nedozvoljena putanja: " + fajl);
    }

    private static void obrisiFolder(Path folder) throws IOException {
        if (!Files.exists(folder)) return;
        try (Stream<Path> sve = Files.walk(folder)) {
            for (Path p : sve.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }
}
