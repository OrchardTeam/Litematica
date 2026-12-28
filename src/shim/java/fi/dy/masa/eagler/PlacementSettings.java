package fi.dy.masa.eagler;

import net.minecraft.block.Block;
import net.minecraft.util.BlockPos;

public class PlacementSettings {
    private Mirror mirror = Mirror.NONE;
    private Rotation rotation = Rotation.NONE;
    private boolean ignoreEntities;
    private Block replacedBlock;

    public Mirror getMirror() {
        return mirror;
    }

    public PlacementSettings setMirror(Mirror mirror) {
        this.mirror = mirror;
        return this;
    }

    public Rotation getRotation() {
        return rotation;
    }

    public PlacementSettings setRotation(Rotation rotation) {
        this.rotation = rotation;
        return this;
    }

    public boolean getIgnoreEntities() {
        return ignoreEntities;
    }

    public PlacementSettings setIgnoreEntities(boolean ignoreEntities) {
        this.ignoreEntities = ignoreEntities;
        return this;
    }

    public Block getReplacedBlock() {
        return replacedBlock;
    }

    public PlacementSettings setReplacedBlock(Block replacedBlock) {
        this.replacedBlock = replacedBlock;
        return this;
    }

    public static BlockPos transformedBlockPos(PlacementSettings settings, BlockPos pos) {
        int x = settings.mirror == Mirror.FRONT_BACK ? -pos.getX() : pos.getX();
        int z = settings.mirror == Mirror.LEFT_RIGHT ? -pos.getZ() : pos.getZ();
        switch (settings.rotation) {
            case CLOCKWISE_90:
                return new BlockPos(-z, pos.getY(), x);
            case CLOCKWISE_180:
                return new BlockPos(-x, pos.getY(), -z);
            case COUNTERCLOCKWISE_90:
                return new BlockPos(z, pos.getY(), -x);
            default:
                return new BlockPos(x, pos.getY(), z);
        }
    }
}
