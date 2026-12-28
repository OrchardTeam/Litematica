package fi.dy.masa.malilib.gui.interfaces;

import fi.dy.masa.eagler.File;
import javax.annotation.Nullable;

public interface IDirectoryCache
{
    @Nullable
    File getCurrentDirectoryForContext(String context);

    void setCurrentDirectoryForContext(String context, File dir);
}
