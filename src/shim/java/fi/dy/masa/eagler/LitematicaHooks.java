package fi.dy.masa.eagler;

import java.util.List;
import fi.dy.masa.litematica.InitHandler;
import fi.dy.masa.litematica.config.Configs;
import fi.dy.masa.litematica.config.Hotkeys;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.event.RenderHandler;
import fi.dy.masa.litematica.render.LitematicaRenderer;
import fi.dy.masa.litematica.schematic.verifier.SchematicVerifier;
import fi.dy.masa.litematica.util.SchematicWorldRefresher;
import fi.dy.masa.litematica.util.WorldUtils;
import fi.dy.masa.malilib.MaLiLibInitHandler;
import fi.dy.masa.malilib.event.InitializationHandler;
import fi.dy.masa.malilib.event.InputEventHandler;
import fi.dy.masa.malilib.event.RenderEventHandler;
import fi.dy.masa.malilib.event.TickHandler;
import fi.dy.masa.malilib.event.WorldLoadHandler;
import fi.dy.masa.malilib.hotkeys.KeybindMulti;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCoordIntPair;

public class LitematicaHooks {
    private static final int SAVE_TICKS = 300;

    public static String worldName;
    private static boolean started;
    private static boolean on;
    private static int ticks;

    public static void setOn(boolean on) {
        LitematicaHooks.on = on && started;
    }

    public static void start() {
        if (started) {
            return;
        }
        started = true;
        InitializationHandler.getInstance().registerInitializationHandler(new MaLiLibInitHandler());
        InitializationHandler.getInstance().registerInitializationHandler(new InitHandler());
        ((InitializationHandler) InitializationHandler.getInstance()).onGameInitDone();
    }

    public static void tickStart() {
        DataManager.onClientTickStart();
    }

    public static void tickEnd(Minecraft mc) {
        if (!on) {
            return;
        }
        KeybindMulti.reCheckPressedKeys();
        TickHandler.getInstance().onClientTick(mc);
        if (mc.theWorld != null && ++ticks % SAVE_TICKS == 0) {
            DataManager.save(true);
        }
    }

    public static boolean keyInput() {
        if (!on) {
            return false;
        }
        boolean handled = input().onKeyInput();
        return handled || Keyboard.getEventKeyState() && Minecraft.getMinecraft().currentScreen == null
                && Hotkeys.OPEN_GUI_MAIN_MENU.getKeybind().getKeys().contains(Keyboard.getEventKey());
    }

    public static boolean mouseInput() {
        return on && input().onMouseInput();
    }

    private static InputEventHandler input() {
        return (InputEventHandler) InputEventHandler.getInputManager();
    }

    public static void worldPre(WorldClient before, WorldClient after, Minecraft mc) {
        if (started) {
            ((WorldLoadHandler) WorldLoadHandler.getInstance()).onWorldLoadPre(before, after, mc);
        }
    }

    public static void worldPost(WorldClient before, WorldClient after, Minecraft mc) {
        if (started) {
            ((WorldLoadHandler) WorldLoadHandler.getInstance()).onWorldLoadPost(before, after, mc);
        }
    }

    public static void prepare(float partialTicks) {
        if (on) {
            renderer().piecewisePrepareAndUpdate(partialTicks);
        }
    }

    public static void solid(float partialTicks) {
        if (on) {
            renderer().piecewiseRenderSolid(colliding(), partialTicks);
        }
    }

    public static void cutoutMipped(float partialTicks) {
        if (on) {
            renderer().piecewiseRenderCutoutMipped(colliding(), partialTicks);
        }
    }

    public static void cutout(float partialTicks) {
        if (on) {
            renderer().piecewiseRenderCutout(colliding(), partialTicks);
        }
    }

    public static void entities(float partialTicks) {
        if (on) {
            renderer().piecewiseRenderEntities(partialTicks);
        }
    }

    public static void translucent(float partialTicks) {
        if (on) {
            renderer().piecewiseRenderTranslucent(colliding(), partialTicks);
        }
    }

    public static void worldLast(float partialTicks) {
        if (on) {
            events().onRenderWorldLast(partialTicks);
        }
    }

    public static void overlay(float partialTicks) {
        if (on) {
            events().onRenderGameOverlayPost(partialTicks);
        }
    }

    public static void tooltip(ItemStack stack, int x, int y) {
        if (on) {
            events().onRenderTooltipLast(stack, x, y);
        }
    }

    public static void debug(List<String> left) {
        if (on) {
            RenderHandler.INSTANCE.onRenderDebugScreen(left);
        }
    }

    public static void reloadRenderers() {
        if (on) {
            renderer().loadRenderers();
        }
    }

    public static void blockChanged(BlockPos pos) {
        if (on) {
            SchematicVerifier.markVerifierBlockChanges(pos);
            if (rendering()) {
                SchematicWorldRefresher.markSchematicChunkForRenderUpdate(pos);
            }
        }
    }

    public static void chunkLoaded(int x, int z) {
        if (on && rendering()) {
            SchematicWorldRefresher.markSchematicChunksForRenderUpdate(new ChunkCoordIntPair(x, z));
        }
    }

    public static void chunkUnloaded(int x, int z) {
        if (started && !Configs.Generic.LOAD_ENTIRE_SCHEMATICS.getBooleanValue()) {
            DataManager.getSchematicPlacementManager().onClientChunkUnload(x, z);
        }
    }

    public static boolean stopsPlacing(Minecraft mc, EntityPlayer player) {
        return on && Configs.Generic.PLACEMENT_RESTRICTION.getBooleanValue() && player.getHeldItem() != null
                && WorldUtils.handlePlacementRestriction(mc);
    }

    public static void signOpened(TileEntitySign sign) {
        if (on && Configs.Generic.SIGN_TEXT_PASTE.getBooleanValue()) {
            WorldUtils.insertSignTextFromSchematic(sign);
        }
    }

    private static boolean rendering() {
        return Configs.Visuals.ENABLE_RENDERING.getBooleanValue() && Configs.Visuals.ENABLE_SCHEMATIC_RENDERING.getBooleanValue();
    }

    private static boolean colliding() {
        return Configs.Visuals.RENDER_COLLIDING_SCHEMATIC_BLOCKS.getBooleanValue();
    }

    private static LitematicaRenderer renderer() {
        return LitematicaRenderer.getInstance();
    }

    private static RenderEventHandler events() {
        return (RenderEventHandler) RenderEventHandler.getInstance();
    }
}
