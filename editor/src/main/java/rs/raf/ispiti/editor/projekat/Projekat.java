package rs.raf.ispiti.editor.projekat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class Projekat {
    private static final int NAJVISE_STAVKI = 10_000;
    private static final int NAJVISE_BAJTOVA = 200 * 1024 * 1024;
    private static final int NAJVECI_TEKST = 1024 * 1024;

    private final Path koren;

    public Projekat(Path koren) {
        this.koren = koren.toAbsolutePath().normalize();
    }

    public static Projekat raspakuj(byte[] zip, Path folder) throws IOException {
        Path privremeni = folder.resolveSibling(folder.getFileName() + ".tmp");
        obrisiFolder(privremeni);
        try {
            Files.createDirectories(privremeni);
            new Projekat(privremeni).upisi(zip);
            Files.move(privremeni, folder);
        } catch (IOException e) {
            obrisiFolder(privremeni);
            throw e;
        }
        return new Projekat(folder);
    }

    private void upisi(byte[] zip) throws IOException {
        int stavki = 0;
        int bajtova = 0;
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                if (++stavki > NAJVISE_STAVKI) throw new IOException("ZIP arhiva ima više od " + NAJVISE_STAVKI + " fajlova");
                Path cilj = putanja(e.getName().replace('\\', '/'));
                if (e.isDirectory()) {
                    Files.createDirectories(cilj);
                } else {
                    Files.createDirectories(cilj.getParent());
                    byte[] sadrzaj = in.readNBytes(NAJVISE_BAJTOVA - bajtova + 1);
                    bajtova += sadrzaj.length;
                    if (bajtova > NAJVISE_BAJTOVA) throw new IOException("Raspakovan projekat je veći od 200 MB");
                    Files.write(cilj, sadrzaj);
                }
            }
        }
        if (stavki == 0) throw new IOException("ZIP arhiva je prazna ili neispravna");
    }

    public byte[] spakuj() throws IOException {
        ByteArrayOutputStream bajtovi = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bajtovi); Stream<Path> sve = Files.walk(koren)) {
            for (Path p : sve.sorted().toList()) {
                if (Files.isRegularFile(p)) {
                    zip.putNextEntry(new ZipEntry(relativna(p)));
                    Files.copy(p, zip);
                    zip.closeEntry();
                } else if (!p.equals(koren) && jePrazanFolder(p)) {
                    zip.putNextEntry(new ZipEntry(relativna(p) + "/"));
                    zip.closeEntry();
                }
            }
        }
        return bajtovi.toByteArray();
    }

    public List<String> fajlovi() throws IOException {
        try (Stream<Path> sve = Files.walk(koren)) {
            return sve.filter(Files::isRegularFile)
                    .map(this::relativna)
                    .sorted()
                    .toList();
        }
    }

    public String procitaj(String fajl) throws IOException {
        if (Files.size(putanja(fajl)) > NAJVECI_TEKST) return null;
        try {
            String tekst = Files.readString(putanja(fajl));
            return tekst.indexOf('\0') >= 0 ? null : tekst;
        } catch (CharacterCodingException e) {
            return null;
        }
    }

    public void sacuvaj(String fajl, String tekst) throws IOException {
        Path cilj = putanja(fajl);
        Path novi = koren.resolveSibling(koren.getFileName() + ".sacuvaj");
        try {
            Files.writeString(novi, tekst);
            Files.move(novi, cilj, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(novi);
        }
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

    private String relativna(Path p) {
        return koren.relativize(p).toString().replace('\\', '/');
    }

    private static boolean jePrazanFolder(Path p) throws IOException {
        if (!Files.isDirectory(p)) return false;
        try (Stream<Path> sadrzaj = Files.list(p)) {
            return sadrzaj.findAny().isEmpty();
        }
    }

    static void obrisiFolder(Path folder) throws IOException {
        if (!Files.exists(folder)) return;
        try (Stream<Path> sve = Files.walk(folder)) {
            for (Path p : sve.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }
}
