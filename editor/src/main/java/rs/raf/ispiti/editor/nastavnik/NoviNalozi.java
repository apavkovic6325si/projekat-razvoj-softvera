package rs.raf.ispiti.editor.nastavnik;

import rs.raf.ispiti.editor.api.ApiGreska;
import rs.raf.ispiti.editor.api.ApiKlijent;
import rs.raf.ispiti.editor.api.Dto.KorisnikDto;
import rs.raf.ispiti.editor.api.Dto.KorisnikZahtev;
import rs.raf.ispiti.editor.api.Dto.Uloga;
import rs.raf.ispiti.editor.api.PrekinutaVeza;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.List;
import java.util.stream.Collectors;

public class NoviNalozi {
    private static final String ZNAKOVI = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ApiKlijent api;

    public NoviNalozi(ApiKlijent api) {
        this.api = api;
    }

    public void napravi(List<SpisakCsv.Red> studenti, Path fajl) throws IOException {
        upisi(fajl, "");
        for (int i = 0; i < studenti.size(); i++) {
            SpisakCsv.Red s = studenti.get(i);
            String lozinka = novaLozinka();
            try {
                api.post("/api/nastavnik/korisnici", new KorisnikZahtev(s.ime(), s.prezime(), s.email(), lozinka,
                        Uloga.STUDENT, s.indeks()), KorisnikDto.class);
            } catch (PrekinutaVeza e) {
                throw izvestaj(studenti, i, i + 1, fajl, "Veza je prekinuta dok se pravio nalog za " + opis(s)
                        + ". Ako je nalog ipak napravljen, lozinka je: " + lozinka);
            } catch (ApiGreska e) {
                throw izvestaj(studenti, i, i, fajl, "Nalog za " + opis(s) + " nije napravljen. " + e.getMessage());
            }
            try {
                upisi(fajl, String.join(",", s.indeks(), s.ime(), s.prezime(), s.email(), lozinka) + "\n");
            } catch (IOException e) {
                throw izvestaj(studenti, i, i + 1, fajl, "Nalog za " + opis(s)
                        + " je napravljen, ali nije upisan u fajl. Zapišite lozinku: " + lozinka);
            }
        }
    }

    private static ApiGreska izvestaj(List<SpisakCsv.Red> studenti, int upisano, int prviBezNaloga, Path fajl, String razlog) {
        return new ApiGreska("Spisak nije unet.\n" + razlog
                + "\n\nNapravljeni nalozi, upisani u " + fajl + ":\n" + opisi(studenti.subList(0, upisano))
                + "\n\nNalozi koji nisu napravljeni:\n" + opisi(studenti.subList(prviBezNaloga, studenti.size()))
                + "\n\nKada otklonite grešku, učitajte ceo spisak ponovo. Postojeći nalozi se ne prave drugi put.");
    }

    private static String opisi(List<SpisakCsv.Red> studenti) {
        return studenti.isEmpty() ? "nema" : studenti.stream().map(NoviNalozi::opis).collect(Collectors.joining("\n"));
    }

    private static String opis(SpisakCsv.Red s) {
        return s.indeks() + " " + s.ime() + " " + s.prezime();
    }

    private static void upisi(Path fajl, String tekst) throws IOException {
        Files.writeString(fajl, tekst, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private static String novaLozinka() {
        StringBuilder lozinka = new StringBuilder();
        for (int i = 0; i < 10; i++) lozinka.append(ZNAKOVI.charAt(RANDOM.nextInt(ZNAKOVI.length())));
        return lozinka.toString();
    }
}
