package fi.dy.masa.eagler;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySkull;

public class TileTransform {
    public static void rotate(TileEntity tile, Rotation rotation) {
        if (tile instanceof TileEntitySkull) {
            TileEntitySkull skull = (TileEntitySkull) tile;
            skull.setSkullRotation(rotation.rotate(skull.getSkullRotation(), 16));
        }
    }

    public static void mirror(TileEntity tile, Mirror mirror) {
        if (tile instanceof TileEntitySkull) {
            TileEntitySkull skull = (TileEntitySkull) tile;
            skull.setSkullRotation(mirror.mirrorRotation(skull.getSkullRotation(), 16));
        }
    }

    public static float mirroredYaw(float yaw, Mirror mirror) {
        switch (mirror) {
            case LEFT_RIGHT:
                return 180 - yaw;
            case FRONT_BACK:
                return -yaw;
            default:
                return yaw;
        }
    }

    public static float rotatedYaw(float yaw, Rotation rotation) {
        return yaw + rotation.ordinal() * 90;
    }
}
