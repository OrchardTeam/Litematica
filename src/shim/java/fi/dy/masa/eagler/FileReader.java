package fi.dy.masa.eagler;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class FileReader extends InputStreamReader {
    public FileReader(File file) throws IOException {
        super(new FileInputStream(file), StandardCharsets.UTF_8);
    }
}
