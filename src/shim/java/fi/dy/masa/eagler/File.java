package fi.dy.masa.eagler;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.lax1dude.eaglercraft.v1_8.Filesystem;
import net.lax1dude.eaglercraft.v1_8.internal.IEaglerFilesystem;
import net.lax1dude.eaglercraft.v1_8.internal.vfs2.VFile2;

public class File implements Comparable<File> {
    private static IEaglerFilesystem filesystem;

    private static final String MARKER = ".directory";

    private final String path;

    public File(String path) {
        this.path = VFile2.normalizePath(path);
    }

    public File(File parent, String name) {
        this(parent == null || parent.path.isEmpty() ? name : parent.path + "/" + name);
    }

    private static IEaglerFilesystem filesystem() {
        if (filesystem == null) {
            filesystem = Filesystem.getHandleFor("litematica");
        }
        return filesystem;
    }

    private VFile2 file() {
        return VFile2.create(filesystem(), path);
    }

    public String getPath() {
        return path;
    }

    public String getName() {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    public String getAbsolutePath() {
        return "/" + path;
    }

    public File getCanonicalFile() throws IOException {
        return this;
    }

    public String getCanonicalPath() throws IOException {
        return getAbsolutePath();
    }

    public File getAbsoluteFile() {
        return this;
    }

    public File getParentFile() {
        int end = path.lastIndexOf('/');
        return path.isEmpty() ? null : new File(end < 0 ? "" : path.substring(0, end));
    }

    public boolean isFile() {
        return !path.isEmpty() && file().exists();
    }

    public boolean isDirectory() {
        return path.isEmpty() || !isFile() && !names().isEmpty();
    }

    public boolean exists() {
        return isFile() || isDirectory();
    }

    public long length() {
        return isFile() ? file().length() : 0;
    }

    public boolean canRead() {
        return exists();
    }

    public boolean canWrite() {
        return true;
    }

    public boolean mkdir() {
        return mkdirs();
    }

    public boolean mkdirs() {
        if (exists()) {
            return false;
        }
        new File(this, MARKER).write(new byte[1]);
        return true;
    }

    public long lastModified() {
        return 0;
    }

    public boolean delete() {
        if (!isFile()) {
            if (listFiles().length > 0) {
                return false;
            }
            return new File(this, MARKER).file().delete();
        }
        return file().delete();
    }

    public boolean renameTo(File target) {
        return (target.getParentFile() != null) && file().renameTo(VFile2.create(filesystem(), target.path));
    }

    private Set<String> names() {
        Set<String> names = new LinkedHashSet<>();
        String prefix = path.isEmpty() ? "" : path + "/";
        for (String each : all()) {
            String name = each.startsWith(prefix) ? each.substring(prefix.length()) : each;
            int end = name.indexOf('/');
            names.add(end < 0 ? name : name.substring(0, end));
        }
        return names;
    }

    public File[] listFiles() {
        List<File> files = new ArrayList<>();
        for (String name : names()) {
            if (!name.equals(MARKER)) {
                files.add(new File(this, name));
            }
        }
        return files.toArray(new File[0]);
    }

    public File[] listFiles(FileFilter filter) {
        List<File> files = new ArrayList<>();
        for (File file : listFiles()) {
            if (filter == null || filter.accept(file)) {
                files.add(file);
            }
        }
        return files.toArray(new File[0]);
    }

    private List<String> all() {
        return file().listFilenames(true);
    }

    public byte[] read() throws IOException {
        byte[] data = file().getAllBytes();
        if (data == null) {
            throw new FileNotFoundException(path);
        }
        return data;
    }

    public void write(byte[] data) {
        file().setAllBytes(data);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof File && ((File) o).path.equals(path);
    }

    @Override
    public int compareTo(File other) {
        return path.compareTo(other.path);
    }

    @Override
    public int hashCode() {
        return path.hashCode();
    }

    @Override
    public String toString() {
        return getAbsolutePath();
    }
}
