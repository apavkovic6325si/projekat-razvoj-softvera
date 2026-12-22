package rs.raf.ispiti.editor.api;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class Dto {
    private static final DateTimeFormatter VREME = DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");

    private Dto() {
    }

    public static String vreme(LocalDateTime v) {
        return v == null ? "—" : v.format(VREME);
    }

    public enum Uloga { STUDENT, NASTAVNIK }

    public enum TipProvere { KOLOKVIJUM, ISPIT }

    public enum Stanje { NIJE_POCEO, U_TOKU, ZAVRSEN }

    public record LoginZahtev(String email, String lozinka) {
    }

    public record LoginOdgovor(String token, KorisnikDto korisnik) {
    }

    public record KorisnikDto(Long id, String ime, String prezime, String email, Uloga uloga, String brojIndeksa) {
        public String punoIme() {
            return ime + " " + prezime;
        }
    }

    public record PredmetDto(Long id, String sifra, String naziv) {
        @Override
        public String toString() {
            return sifra + " - " + naziv;
        }
    }

    public record RokDto(Long id, String naziv, String skolskaGodina) {
        @Override
        public String toString() {
            return naziv + " " + skolskaGodina;
        }
    }

    public record TerminDto(Long id, PredmetDto predmet, RokDto rok, TipProvere tip, String ucionica,
                            LocalDateTime pocetak, LocalDateTime kraj) {
        @Override
        public String toString() {
            return predmet.sifra() + ", " + rok.naziv() + ", " + ucionica + ", " + vreme(pocetak);
        }
    }

    public record GrupaDto(Long id, Long terminId, String naziv) {
        @Override
        public String toString() {
            return naziv;
        }
    }

    public record PrijavaDto(Long id, KorisnikDto student, TerminDto termin, GrupaDto grupa) {
    }

    public record PolaganjeZahtev(Long terminId, Long grupaId, String brojIndeksa) {
    }

    public record PolaganjeInfo(TerminDto termin, GrupaDto grupa, Long zadatakId, String nazivZadatka,
                                String opisZadatka, Stanje stanje, LocalDateTime preuzeto, LocalDateTime predato) {
    }

    public record ResenjeDto(Long id, KorisnikDto student, Long zadatakId, String nazivZadatka, String nazivGrupe,
                             TerminDto termin, LocalDateTime preuzeto, LocalDateTime predato, Long trajanjeMinuta,
                             Integer poeni) {
    }

    public record KomentarDto(Long id, String fajl, int linija, String tekst, String nastavnik) {
    }

    public record PredmetZahtev(String sifra, String naziv) {
    }

    public record RokZahtev(String naziv, String skolskaGodina) {
    }

    public record TerminZahtev(Long predmetId, Long rokId, TipProvere tip, String ucionica,
                               LocalDateTime pocetak, LocalDateTime kraj) {
    }

    public record GrupaZahtev(String naziv) {
    }

    public record ZadatakDto(Long id, Long grupaId, String naziv, String opis, String nazivFajla) {
    }

    public record KorisnikZahtev(String ime, String prezime, String email, String lozinka, Uloga uloga,
                                 String brojIndeksa) {
    }

    public record PrijavaStavka(String brojIndeksa, Long grupaId) {
    }

    public record UnosSpiska(List<PrijavaStavka> stavke) {
    }

    public record UnosSpiskaOdgovor(int dodato, int premesteno, int bezPromene) {
    }

    public record KomentarZahtev(String fajl, int linija, String tekst) {
    }

    public record PoeniZahtev(int poeni) {
    }
}
