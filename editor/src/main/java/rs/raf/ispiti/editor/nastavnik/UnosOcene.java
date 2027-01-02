package rs.raf.ispiti.editor.nastavnik;

import rs.raf.ispiti.editor.api.ApiGreska;

public final class UnosOcene {
    private static final int NAJDUZI_KOMENTAR = 2000;

    private UnosOcene() {
    }

    public static int poeni(String unos) {
        try {
            int poeni = Integer.parseInt(unos.strip());
            if (poeni >= 0 && poeni <= 100) return poeni;
        } catch (NumberFormatException e) {
        }
        throw new ApiGreska("Poeni moraju biti ceo broj od 0 do 100");
    }

    public static String komentar(String unos) {
        String tekst = unos.strip();
        if (tekst.isEmpty()) throw new ApiGreska("Upišite komentar");
        if (tekst.length() > NAJDUZI_KOMENTAR) {
            throw new ApiGreska("Komentar može imati najviše " + NAJDUZI_KOMENTAR + " znakova, a ima " + tekst.length());
        }
        return tekst;
    }
}
