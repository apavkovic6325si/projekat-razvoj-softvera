# projekat-razvoj-softvera
Projekat iz razvoja softvera - Aleksa Pavković, Ognjen Aleksandar Jevtić

## Pokretanje
Potreban je JDK 21 za pokretanje.

### Server

Pokrenuti `RafIspitiApplication` iz IntelliJ-a. Lozinka za MySQL je zadata promenljivom `DB_PASSWORD`.
Bez MySQL-a server radi sa bazom `h2` (*Active profiles: h2*). Adresa servera je http://localhost:8080.

### Editor (JavaFX i RichTextFX)

Editor je poseban Maven projekat u folderu `editor/` i sa serverom komunicira samo preko REST API-ja.

- IntelliJ: desni klik na `editor/pom.xml` → *Add as Maven Project*, pa pokrenuti klasu `Pokretac`.
- Terminal, ako je Maven instaliran: `mvn -f editor/pom.xml javafx:run`
- Testovi: `mvn -f editor/pom.xml test`

Probni nalozi koje server napravi u praznoj bazi:

| Email | Lozinka | Uloga |
|---|---|---|
| `nastavnik@raf.rs` | `nastavnik123` | nastavnik |
| `student1@raf.rs` | `student123` | student, RN 1/2024, Grupa 1 |
| `student2@raf.rs` | `student123` | student, RN 2/2024, Grupa 2 |
| `student3@raf.rs` | `student123` | student koji nije na spisku |

Probni termin traje 3 sata od prvog pokretanja servera. Posle toga nastavnik u editoru pravi novi termin.

### Spisak prijavljenih

CSV fajl sa kolonama `indeks, grupa, ime, prezime, email`. Za studente koji već imaju nalog dovoljni su indeks i grupa.
Ostalima editor pravi nalog, a njihove početne lozinke upisuje u fajl koji nastavnik izabere.

```
indeks,grupa,ime,prezime,email
RN 1/2024,Grupa 1
RN 9/2024,Grupa 2,Mila,Milić,mila@raf.rs
```

Studentski rad se čuva lokalno u folderu `raf-ispiti` u korisničkom folderu, pa se posle prekida nastavlja gde je stao.
