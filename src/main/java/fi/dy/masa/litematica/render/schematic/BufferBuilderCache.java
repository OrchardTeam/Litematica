package fi.dy.masa.litematica.render.schematic;

import net.lax1dude.eaglercraft.v1_8.opengl.WorldRenderer;
import net.minecraft.util.EnumWorldBlockLayer;
import fi.dy.masa.litematica.render.schematic.RenderChunkSchematicVbo.OverlayRenderType;

public class BufferBuilderCache
{
    private final WorldRenderer[] worldRenderers = new WorldRenderer[EnumWorldBlockLayer._VALUES.length];
    private final WorldRenderer[] overlayBufferBuilders = new WorldRenderer[OverlayRenderType.values().length];

    public BufferBuilderCache()
    {
        for (int i = 0; i < this.worldRenderers.length; ++i)
        {
            this.worldRenderers[i] = new WorldRenderer(131072);
        }

        for (int i = 0; i < this.overlayBufferBuilders.length; ++i)
        {
            this.overlayBufferBuilders[i] = new WorldRenderer(131072);
        }
    }

    public WorldRenderer getBuffer(EnumWorldBlockLayer layer)
    {
        return this.worldRenderers[layer.ordinal()];
    }

    public WorldRenderer getOverlayBuffer(OverlayRenderType type)
    {
        return this.overlayBufferBuilders[type.ordinal()];
    }
}
