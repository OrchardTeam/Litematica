package fi.dy.masa.eagler;

import java.io.IOException;
import fi.dy.masa.litematica.Litematica;
import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.lax1dude.eaglercraft.v1_8.internal.FileChooserResult;

public class Transfer {
    private static boolean waiting;

    public static void choose() {
        waiting = true;
        EagRuntime.displayFileChooser(null, null);
    }

    public static File receive(File directory) {
        if (!waiting || !EagRuntime.fileChooserHasResult()) {
            return null;
        }
        waiting = false;
        FileChooserResult result = EagRuntime.getFileChooserResult();
        if (result == null) {
            return null;
        }
        File file = new File(directory, result.fileName);
        file.write(result.fileData);
        return file;
    }

    public static void download(File file) {
        try {
            EagRuntime.downloadFileWithName(file.getName(), file.read());
        } catch (IOException e) {
            Litematica.logger.error("Could not download {}", file, e);
        }
    }
}
