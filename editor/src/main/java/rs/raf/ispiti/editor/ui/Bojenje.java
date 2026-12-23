package rs.raf.ispiti.editor.ui;

import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;

import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Bojenje {
    private static final String TEKST = "(?<tekst>\"[^\"\\\\\\n]*+(?:\\\\.[^\"\\\\\\n]*+)*+\"?|'[^'\\\\\\n]*+(?:\\\\.[^'\\\\\\n]*+)*+'?)";
    private static final String BROJ = "(?<broj>\\b\\d[\\w.]*)";

    private static final Pattern C_JEZICI = Pattern.compile(
            "(?<komentar>//[^\\n]*|(?s:/\\*.*?(?:\\*/|\\z)))|" + TEKST + "|" + BROJ + "|(?<kljucna>\\b(?:"
                    + "abstract|assert|async|await|bool|boolean|break|byte|case|catch|char|class|const|continue|default|"
                    + "delete|do|double|else|enum|export|extends|false|final|finally|float|for|function|goto|if|implements|"
                    + "import|include|instanceof|int|interface|let|long|namespace|native|new|null|override|package|private|"
                    + "protected|public|record|return|sealed|short|signed|sizeof|static|string|struct|super|switch|"
                    + "synchronized|this|throw|throws|transient|true|try|typedef|undefined|union|unsigned|using|var|virtual|"
                    + "void|volatile|while|yield)\\b)");
    private static final Pattern PYTHON = Pattern.compile(
            "(?<komentar>#[^\\n]*)|" + TEKST + "|" + BROJ + "|(?<kljucna>\\b(?:"
                    + "and|as|assert|async|await|break|class|continue|def|del|elif|else|except|False|finally|for|from|global|"
                    + "if|import|in|is|lambda|None|nonlocal|not|or|pass|raise|return|self|True|try|while|with|yield)\\b)");

    private Bojenje() {
    }

    public static StyleSpans<Collection<String>> oboji(String kod, String fajl) {
        StyleSpansBuilder<Collection<String>> stilovi = new StyleSpansBuilder<>();
        Pattern jezik = jezik(fajl);
        int kraj = 0;
        if (jezik != null) {
            Matcher m = jezik.matcher(kod);
            while (m.find()) {
                stilovi.add(List.of(), m.start() - kraj);
                stilovi.add(List.of(vrsta(m)), m.end() - m.start());
                kraj = m.end();
            }
        }
        stilovi.add(List.of(), kod.length() - kraj);
        return stilovi.create();
    }

    private static String vrsta(Matcher m) {
        for (String v : List.of("komentar", "tekst", "broj")) {
            if (m.group(v) != null) return v;
        }
        return "kljucna";
    }

    private static Pattern jezik(String fajl) {
        return switch (fajl.substring(fajl.lastIndexOf('.') + 1).toLowerCase()) {
            case "java", "c", "h", "cpp", "hpp", "cs", "js", "ts", "kt" -> C_JEZICI;
            case "py" -> PYTHON;
            default -> null;
        };
    }
}
