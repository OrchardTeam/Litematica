package fi.dy.masa.eagler;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class FileOutputStream extends ByteArrayOutputStream {
    private final File file;
    private boolean closed;

    public FileOutputStream(File file) {
        this.file = file;
    }

    @Override
    public void close() throws IOException {
        if (!closed) {
            closed = true;
            file.write(toByteArray());
        }
    }
}
