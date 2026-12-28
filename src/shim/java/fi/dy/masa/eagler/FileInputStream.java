package fi.dy.masa.eagler;

import java.io.ByteArrayInputStream;
import java.io.IOException;

public class FileInputStream extends ByteArrayInputStream {
    public FileInputStream(File file) throws IOException {
        super(file.read());
    }
}
