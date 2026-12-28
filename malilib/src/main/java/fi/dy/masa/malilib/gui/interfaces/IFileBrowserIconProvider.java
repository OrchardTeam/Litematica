package fi.dy.masa.malilib.gui.interfaces;

import fi.dy.masa.eagler.File;
import javax.annotation.Nullable;

public interface IFileBrowserIconProvider
{
    IGuiIcon getIconRoot();

    IGuiIcon getIconUp();

    IGuiIcon getIconCreateDirectory();

    IGuiIcon getIconSearch();

    IGuiIcon getIconDirectory();

    @Nullable
    IGuiIcon getIconForFile(File file);
}
