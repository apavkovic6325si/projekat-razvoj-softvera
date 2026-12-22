package rs.raf.ispiti.editor.api;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import rs.raf.ispiti.editor.api.Dto.KorisnikDto;
import rs.raf.ispiti.editor.api.Dto.LoginOdgovor;
import rs.raf.ispiti.editor.api.Dto.LoginZahtev;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.StringJoiner;
import java.util.UUID;

public class ApiKlijent {
    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ObjectMapper json = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private volatile String server;
    private volatile String token;

    public KorisnikDto prijava(String adresa, String email, String lozinka) {
        server = adresa.strip().replaceAll("/+$", "");
        token = null;
        LoginOdgovor odgovor = post("/api/auth/login", new LoginZahtev(email.strip(), lozinka), LoginOdgovor.class);
        token = odgovor.token();
        return odgovor.korisnik();
    }

    public void odjava() {
        token = null;
    }

    public <T> T get(String putanja, Class<T> tip) {
        return procitaj(posalji(zahtev(putanja).GET()), tip);
    }

    public <T> T post(String putanja, Object telo, Class<T> tip) {
        return procitaj(posalji(saJsonom(putanja, "POST", telo)), tip);
    }

    public <T> T put(String putanja, Object telo, Class<T> tip) {
        return procitaj(posalji(saJsonom(putanja, "PUT", telo)), tip);
    }

    public void obrisi(String putanja) {
        posalji(zahtev(putanja).DELETE());
    }

    public byte[] preuzmi(String putanja) {
        return posalji(zahtev(putanja).GET());
    }

    public byte[] preuzmi(String putanja, Object telo) {
        return posalji(saJsonom(putanja, "POST", telo));
    }

    public <T> T posaljiZip(String putanja, Map<String, String> polja, String nazivFajla, byte[] zip, Class<T> tip) {
        String granica = "raf-" + UUID.randomUUID();
        ByteArrayOutputStream telo = new ByteArrayOutputStream();
        polja.forEach((naziv, vrednost) -> telo.writeBytes(("--" + granica + "\r\n"
                + "Content-Disposition: form-data; name=\"" + naziv + "\"\r\n"
                + "Content-Type: text/plain; charset=UTF-8\r\n\r\n"
                + vrednost + "\r\n").getBytes(StandardCharsets.UTF_8)));
        telo.writeBytes(("--" + granica + "\r\n"
                + "Content-Disposition: form-data; name=\"fajl\"; filename=\"" + nazivFajla.replace("\"", "_") + "\"\r\n"
                + "Content-Type: application/zip\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        telo.writeBytes(zip);
        telo.writeBytes(("\r\n--" + granica + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return procitaj(posalji(zahtev(putanja)
                .header("Content-Type", "multipart/form-data; boundary=" + granica)
                .POST(BodyPublishers.ofByteArray(telo.toByteArray()))), tip);
    }

    public static String upit(Map<String, ?> parametri) {
        StringJoiner upit = new StringJoiner("&", "?", "").setEmptyValue("");
        parametri.forEach((naziv, vrednost) -> {
            if (vrednost != null && !vrednost.toString().isBlank()) {
                upit.add(naziv + "=" + URLEncoder.encode(vrednost.toString().strip(), StandardCharsets.UTF_8));
            }
        });
        return upit.toString();
    }

    private HttpRequest.Builder zahtev(String putanja) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(server + putanja)).timeout(Duration.ofMinutes(2));
            return token == null ? b : b.header("Authorization", "Bearer " + token);
        } catch (IllegalArgumentException e) {
            throw new ApiGreska("Adresa servera nije ispravna: " + server);
        }
    }

    private HttpRequest.Builder saJsonom(String putanja, String metod, Object telo) {
        try {
            return zahtev(putanja).header("Content-Type", "application/json")
                    .method(metod, BodyPublishers.ofByteArray(json.writeValueAsBytes(telo)));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private byte[] posalji(HttpRequest.Builder zahtev) {
        try {
            HttpResponse<byte[]> odgovor = http.send(zahtev.build(), HttpResponse.BodyHandlers.ofByteArray());
            if (odgovor.statusCode() / 100 != 2) {
                throw new ApiGreska(porukaGreske(odgovor));
            }
            return odgovor.body();
        } catch (ConnectException | HttpConnectTimeoutException e) {
            throw new ApiGreska("Server nije dostupan: " + server);
        } catch (IOException e) {
            throw new ApiGreska("Prekinuta je veza sa serverom. Pokušajte ponovo.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiGreska("Zahtev je prekinut");
        }
    }

    private <T> T procitaj(byte[] telo, Class<T> tip) {
        try {
            return json.readValue(telo, tip);
        } catch (IOException e) {
            throw new ApiGreska("Server je poslao neočekivan odgovor. Proverite adresu servera.");
        }
    }

    private String porukaGreske(HttpResponse<byte[]> odgovor) {
        try {
            JsonNode telo = json.readTree(odgovor.body());
            if (telo.hasNonNull("detail")) {
                StringBuilder poruka = new StringBuilder(telo.get("detail").asText());
                telo.path("polja").fields().forEachRemaining(p ->
                        poruka.append("\n").append(p.getKey()).append(": ").append(p.getValue().asText()));
                return poruka.toString();
            }
        } catch (IOException ignored) {
        }
        return switch (odgovor.statusCode()) {
            case 401 -> "Prijava je istekla. Odjavite se i prijavite ponovo.";
            case 403 -> "Nemate pravo na ovu akciju";
            default -> "Greška na serveru (" + odgovor.statusCode() + ")";
        };
    }
}
