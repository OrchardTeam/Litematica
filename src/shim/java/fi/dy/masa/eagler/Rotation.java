package fi.dy.masa.eagler;

import net.minecraft.util.EnumFacing;

public enum Rotation {
    NONE,
    CLOCKWISE_90,
    CLOCKWISE_180,
    COUNTERCLOCKWISE_90;

    public Rotation add(Rotation other) {
        return values()[(ordinal() + other.ordinal()) & 3];
    }

    public EnumFacing rotate(EnumFacing facing) {
        if (facing.getAxis() == EnumFacing.Axis.Y) {
            return facing;
        }
        for (int i = 0; i < ordinal(); i++) {
            facing = facing.rotateY();
        }
        return facing;
    }

    public int rotate(int rotation, int count) {
        return (rotation + ordinal() * count / 4) % count;
    }
}
