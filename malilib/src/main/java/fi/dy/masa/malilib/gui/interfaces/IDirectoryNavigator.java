package fi.dy.masa.malilib.gui.interfaces;

import fi.dy.masa.eagler.File;

public interface IDirectoryNavigator
{
    File getCurrentDirectory();

    void switchToDirectory(File dir);

    void switchToParentDirectory();

    void switchToRootDirectory();
}
