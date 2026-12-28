package fi.dy.masa.eagler;

import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3i;

public class MutableBlockPos extends BlockPos {
    public MutableBlockPos() {
        super(0, 0, 0);
    }

    public MutableBlockPos(int x, int y, int z) {
        super(x, y, z);
    }

    public MutableBlockPos setPos(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    public MutableBlockPos setPos(Vec3i pos) {
        return setPos(pos.getX(), pos.getY(), pos.getZ());
    }

    public MutableBlockPos move(EnumFacing side) {
        return setPos(x + side.getFrontOffsetX(), y + side.getFrontOffsetY(), z + side.getFrontOffsetZ());
    }

    public MutableBlockPos move(EnumFacing side, int n) {
        return setPos(x + side.getFrontOffsetX() * n, y + side.getFrontOffsetY() * n, z + side.getFrontOffsetZ() * n);
    }

    public BlockPos toImmutable() {
        return new BlockPos(x, y, z);
    }
}
