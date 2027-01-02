package rs.raf.ispiti.editor.nastavnik;

import org.junit.jupiter.api.Test;
import rs.raf.ispiti.editor.api.ApiGreska;
import rs.raf.ispiti.editor.api.Dto.GrupaDto;
import rs.raf.ispiti.editor.api.Dto.KorisnikDto;
import rs.raf.ispiti.editor.api.Dto.PrijavaStavka;
import rs.raf.ispiti.editor.api.Dto.Uloga;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanUnosaTest {
    private static final GrupaDto[] GRUPE = {new GrupaDto(7L, 1L, "Grupa 1")};
    private static final KorisnikDto[] KORISNICI = {
            new KorisnikDto(1L, "Petar", "Petrović", "nastavnik@raf.rs", Uloga.NASTAVNIK, null),
            new KorisnikDto(2L, "Ana", "Anić", "ana@raf.rs", Uloga.STUDENT, "RN 1/2024")};

    private static PlanUnosa plan(String csv) {
        return PlanUnosa.napravi(SpisakCsv.procitaj(csv.getBytes(StandardCharsets.UTF_8)), GRUPE, KORISNICI);
    }

    @Test
    void nalogSePraviSamoStudentuKojiGaNema() {
        PlanUnosa plan = plan("rn1/2024,grupa 1\nRN 5/2024,Grupa 1,Mila,Milić,mila@raf.rs");
        assertEquals(List.of(new PrijavaStavka("RN 1/2024", 7L), new PrijavaStavka("RN 5/2024", 7L)), plan.stavke());
        assertEquals(List.of("RN 5/2024"), plan.bezNaloga().stream().map(SpisakCsv.Red::indeks).toList());
    }

    @Test
    void sveGreskeSePrijavljujuOdjednom() {
        String poruka = assertThrows(ApiGreska.class, () -> plan("""
                RN 1/2024,Grupa 9
                RN 5/2024,Grupa 1,Mila
                RN 6/2024,Grupa 1,Iva,Ivić,ANA@raf.rs
                """)).getMessage();
        assertTrue(poruka.contains("RN 1/2024: termin nema grupu"), poruka);
        assertTrue(poruka.contains("RN 5/2024: nema nalog"), poruka);
        assertTrue(poruka.contains("RN 6/2024: email ANA@raf.rs već koristi Ana Anić"), poruka);
    }
}
