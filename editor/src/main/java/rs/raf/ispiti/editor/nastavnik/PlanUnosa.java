package rs.raf.ispiti.editor.nastavnik;

import rs.raf.ispiti.editor.api.ApiGreska;
import rs.raf.ispiti.editor.api.Dto.GrupaDto;
import rs.raf.ispiti.editor.api.Dto.KorisnikDto;
import rs.raf.ispiti.editor.api.Dto.PrijavaStavka;
import rs.raf.ispiti.editor.api.Dto.Uloga;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record PlanUnosa(List<PrijavaStavka> stavke, List<SpisakCsv.Red> bezNaloga) {

    public static PlanUnosa napravi(List<SpisakCsv.Red> spisak, GrupaDto[] grupeTermina, KorisnikDto[] korisnici) {
        Map<String, Long> grupe = new HashMap<>();
        for (GrupaDto g : grupeTermina) grupe.put(g.naziv().toLowerCase(), g.id());
        Map<String, String> indeksi = new HashMap<>();
        Map<String, KorisnikDto> emailovi = new HashMap<>();
        for (KorisnikDto k : korisnici) {
            if (k.uloga() == Uloga.STUDENT) indeksi.put(SpisakCsv.normalizuj(k.brojIndeksa()), k.brojIndeksa());
            emailovi.put(k.email().toLowerCase(), k);
        }

        List<PrijavaStavka> stavke = new ArrayList<>();
        List<SpisakCsv.Red> bezNaloga = new ArrayList<>();
        List<String> greske = new ArrayList<>();
        for (SpisakCsv.Red red : spisak) {
            Long grupaId = grupe.get(red.grupa().toLowerCase());
            String indeks = indeksi.get(SpisakCsv.normalizuj(red.indeks()));
            if (grupaId == null) greske.add(red.indeks() + ": termin nema grupu \"" + red.grupa() + "\"");
            if (indeks == null) {
                KorisnikDto vlasnik = emailovi.get(red.email().toLowerCase());
                if (!red.imaPodatkeZaNalog()) {
                    greske.add(red.indeks() + ": nema nalog, potrebni su ime, prezime i email");
                } else if (vlasnik != null) {
                    greske.add(red.indeks() + ": email " + red.email() + " već koristi " + vlasnik.punoIme());
                }
                bezNaloga.add(red);
            }
            stavke.add(new PrijavaStavka(indeks == null ? red.indeks() : indeks, grupaId));
        }
        if (!greske.isEmpty()) throw new ApiGreska("Spisak nije unet:\n" + String.join("\n", greske));
        return new PlanUnosa(stavke, bezNaloga);
    }
}
