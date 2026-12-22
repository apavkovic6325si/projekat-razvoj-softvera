package rs.raf.ispiti.editor.api;

public class ApiGreska extends RuntimeException {
    public ApiGreska(String poruka) {
        super(poruka);
    }
}
