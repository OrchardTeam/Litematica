package fi.dy.masa.malilib.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

public class WorldUtils
{
    public static int getDimensionId(World world)
    {
        return world.provider.getDimensionId();
    }

    public static World getBestWorld(Minecraft mc)
    {
        return mc.theWorld;
    }
}
