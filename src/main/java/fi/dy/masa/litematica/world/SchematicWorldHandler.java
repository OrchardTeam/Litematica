package fi.dy.masa.litematica.world;

import javax.annotation.Nullable;
import fi.dy.masa.litematica.render.LitematicaRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldSettings.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

public class SchematicWorldHandler
{
    private static final WorldSettings SETTINGS = new WorldSettings(0L, GameType.CREATIVE, false, false, WorldType.FLAT);
    @Nullable
    private static WorldSchematic world;

    @Nullable
    public static WorldSchematic getSchematicWorld()
    {
        return world;
    }

    public static void recreateSchematicWorld(boolean remove)
    {
        if (remove)
        {
            world = null;
        }
        else
        {
            // Note: The dimension used here must have no skylight, because the custom Chunks don't have those arrays
            world = new WorldSchematic(null, SETTINGS, 1, EnumDifficulty.PEACEFUL);
            //this.world.addEventListener(LitematicaRenderer.getInstance().getRenderGlobal());
        }

        LitematicaRenderer.getInstance().onSchematicWorldChanged(world);
    }
}
