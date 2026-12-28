package fi.dy.masa.eagler;

import net.minecraft.util.EnumFacing;

public enum Mirror {
    NONE,
    LEFT_RIGHT,
    FRONT_BACK;

    public int mirrorRotation(int rotation, int count) {
        int half = count / 2;
        int signed = rotation > half ? rotation - count : rotation;
        switch (this) {
            case FRONT_BACK:
                return (count - signed) % count;
            case LEFT_RIGHT:
                return (half - signed + count) % count;
            default:
                return rotation;
        }
    }

    public Rotation toRotation(EnumFacing facing) {
        EnumFacing.Axis axis = facing.getAxis();
        return this == LEFT_RIGHT && axis == EnumFacing.Axis.Z || this == FRONT_BACK && axis == EnumFacing.Axis.X ? Rotation.CLOCKWISE_180 : Rotation.NONE;
    }

    public EnumFacing mirror(EnumFacing facing) {
        return toRotation(facing) == Rotation.CLOCKWISE_180 ? facing.getOpposite() : facing;
    }
}
