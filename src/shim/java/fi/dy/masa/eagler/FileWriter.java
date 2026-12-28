package fi.dy.masa.eagler;

import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

public class FileWriter extends OutputStreamWriter {
    public FileWriter(File file) {
        super(new FileOutputStream(file), StandardCharsets.UTF_8);
    }
}
