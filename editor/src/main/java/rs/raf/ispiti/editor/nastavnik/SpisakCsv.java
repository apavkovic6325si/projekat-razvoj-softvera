package rs.raf.ispiti.editor.nastavnik;

import rs.raf.ispiti.editor.api.ApiGreska;
import rs.raf.ispiti.editor.api.Dto.KorisnikDto;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public final class SpisakCsv {
    public record Red(String indeks, String grupa, String ime, String prezime, String email) {
        public boolean imaPodatkeZaNalog() {
            return !ime.isEmpty() && !prezime.isEmpty() && !email.isEmpty();
        }
    }

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)+");

    private SpisakCsv() {
    }

    public static List<Red> procitaj(byte[] sadrzaj) {
        List<Red> redovi = new ArrayList<>();
        Set<String> indeksi = new HashSet<>();
        Set<String> emailovi = new HashSet<>();
        int broj = 0;
        for (String linija : tekst(sadrzaj).split("\\R")) {
            broj++;
            if (linija.isBlank() || (redovi.isEmpty() && linija.toLowerCase().startsWith("indeks"))) continue;
            String[] k = Arrays.stream(Arrays.copyOf(linija.split("[;,]"), 5))
                    .map(s -> s == null ? "" : s.strip()).toArray(String[]::new);
            if (k[0].isEmpty() || k[1].isEmpty()) {
                throw new ApiGreska("Red " + broj + " mora imati bar indeks i grupu: " + linija);
            }
            if (!indeksi.add(normalizuj(k[0]))) {
                throw new ApiGreska("Indeks " + k[0] + " se ponavlja u redu " + broj);
            }
            if (!k[4].isEmpty() && !EMAIL.matcher(k[4]).matches()) {
                throw new ApiGreska("Email u redu " + broj + " nije ispravan: " + k[4]);
            }
            if (!k[4].isEmpty() && !emailovi.add(k[4].toLowerCase())) {
                throw new ApiGreska("Email " + k[4] + " se ponavlja u redu " + broj);
            }
            redovi.add(new Red(k[0], k[1], k[2], k[3], k[4]));
        }
        if (redovi.isEmpty()) throw new ApiGreska("Spisak je prazan");
        return redovi;
    }

    public static String normalizuj(String indeks) {
        return indeks.replaceAll("\\s+", "").toUpperCase();
    }

    public static String stvarniIndeks(String unet, KorisnikDto[] studenti) {
        for (KorisnikDto s : studenti) {
            if (s.brojIndeksa() != null && normalizuj(s.brojIndeksa()).equals(normalizuj(unet))) return s.brojIndeksa();
        }
        return unet;
    }

    private static String tekst(byte[] sadrzaj) {
        try {
            String s = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(sadrzaj)).toString();
            return s.startsWith("\uFEFF") ? s.substring(1) : s;
        } catch (CharacterCodingException e) {
            return new String(sadrzaj, Charset.forName("windows-1250"));
        }
    }
}
