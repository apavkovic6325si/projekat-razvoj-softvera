package rs.raf.ispiti.editor.api;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiKlijentTest {
    @Test
    void upitPreskacePrazneKriterijumeIKodiraOstale() {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("predmetId", 3L);
        p.put("rokId", null);
        p.put("ucionica", " ");
        p.put("brojIndeksa", "RN 1/2024");
        assertEquals("?predmetId=3&brojIndeksa=RN+1%2F2024", ApiKlijent.upit(p));
        assertEquals("", ApiKlijent.upit(Map.of()));
    }
}
