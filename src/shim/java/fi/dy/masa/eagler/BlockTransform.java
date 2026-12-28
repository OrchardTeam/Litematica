package fi.dy.masa.eagler;

import java.util.function.IntUnaryOperator;
import java.util.function.UnaryOperator;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBanner;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockHugeMushroom;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockQuartz;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockStandingSign;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;

@SuppressWarnings({"unchecked", "rawtypes"})
public class BlockTransform {
    private static final EnumFacing[] SIDES = {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST};

    public static IBlockState rotate(IBlockState state, Rotation rotation) {
        if (rotation == Rotation.NONE) {
            return state;
        }
        return change(state, rotation::rotate, r -> rotation.rotate(r, 16));
    }

    public static IBlockState mirror(IBlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return state;
        }
        Block block = state.getBlock();
        IBlockState changed = change(state, mirror::mirror, r -> mirror.mirrorRotation(r, 16));
        if (block instanceof BlockDoor) {
            BlockDoor.EnumHingePosition hinge = state.getValue(BlockDoor.HINGE);
            return changed.withProperty(BlockDoor.HINGE, hinge == BlockDoor.EnumHingePosition.LEFT ? BlockDoor.EnumHingePosition.RIGHT : BlockDoor.EnumHingePosition.LEFT);
        }
        if (block instanceof BlockStairs) {
            switch (state.getValue(BlockStairs.SHAPE)) {
                case INNER_LEFT:
                    return changed.withProperty(BlockStairs.SHAPE, BlockStairs.EnumShape.INNER_RIGHT);
                case INNER_RIGHT:
                    return changed.withProperty(BlockStairs.SHAPE, BlockStairs.EnumShape.INNER_LEFT);
                case OUTER_LEFT:
                    return changed.withProperty(BlockStairs.SHAPE, BlockStairs.EnumShape.OUTER_RIGHT);
                case OUTER_RIGHT:
                    return changed.withProperty(BlockStairs.SHAPE, BlockStairs.EnumShape.OUTER_LEFT);
                default:
            }
        }
        return changed;
    }

    private static IBlockState change(IBlockState state, UnaryOperator<EnumFacing> turn, IntUnaryOperator angle) {
        IBlockState changed = state;
        EnumFacing x = turn.apply(EnumFacing.EAST);
        boolean swapped = x.getAxis() == EnumFacing.Axis.Z;
        for (Object each : state.getProperties().keySet()) {
            IProperty property = (IProperty) each;
            Comparable value = state.getValue(property);
            if (value instanceof EnumFacing) {
                changed = with(changed, property, turn.apply((EnumFacing) value));
            } else if (value instanceof EnumFacing.Axis) {
                if (swapped && value != EnumFacing.Axis.Y) {
                    changed = with(changed, property, value == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
                }
            } else if (property == BlockStandingSign.ROTATION || property == BlockBanner.ROTATION) {
                changed = with(changed, property, angle.applyAsInt((Integer) value) & 15);
            } else if (value instanceof BlockRailBase.EnumRailDirection || value instanceof BlockHugeMushroom.EnumType) {
                changed = with(changed, property, byName(property, value, turn));
            } else if (value instanceof BlockLever.EnumOrientation) {
                changed = with(changed, property, lever((BlockLever.EnumOrientation) value, turn));
            } else if (value instanceof BlockLog.EnumAxis) {
                if (swapped && value == BlockLog.EnumAxis.X) {
                    changed = with(changed, property, BlockLog.EnumAxis.Z);
                } else if (swapped && value == BlockLog.EnumAxis.Z) {
                    changed = with(changed, property, BlockLog.EnumAxis.X);
                }
            } else if (value instanceof BlockQuartz.EnumType) {
                if (swapped && value == BlockQuartz.EnumType.LINES_X) {
                    changed = with(changed, property, BlockQuartz.EnumType.LINES_Z);
                } else if (swapped && value == BlockQuartz.EnumType.LINES_Z) {
                    changed = with(changed, property, BlockQuartz.EnumType.LINES_X);
                }
            } else {
                EnumFacing side = side(property.getName());
                if (side != null) {
                    IProperty target = find(state, turn.apply(side).getName());
                    if (target != null) {
                        changed = with(changed, target, value);
                    }
                }
            }
        }
        return changed;
    }

    private static Comparable byName(IProperty property, Comparable value, UnaryOperator<EnumFacing> turn) {
        String name = ((IStringSerializable) value).getName();
        String north = null;
        String east = null;
        String up = null;
        boolean other = false;
        for (String part : name.split("_")) {
            EnumFacing side = side(part);
            if (side != null) {
                EnumFacing turned = turn.apply(side);
                if (turned.getAxis() == EnumFacing.Axis.Z) {
                    if (north != null) {
                        east = null;
                        north = "north_south";
                    } else {
                        north = turned.getName();
                    }
                } else if (east != null) {
                    east = "east_west";
                } else {
                    east = turned.getName();
                }
            } else if (part.equals("ascending")) {
                up = part;
            } else {
                other = true;
            }
        }
        if (other) {
            return value;
        }
        String wanted = (up == null ? "" : up + "_") + (north == null ? east : east == null ? north : north + "_" + east);
        for (Object each : property.getAllowedValues()) {
            if (((IStringSerializable) each).getName().equals(wanted)) {
                return (Comparable) each;
            }
        }
        return value;
    }

    private static BlockLever.EnumOrientation lever(BlockLever.EnumOrientation value, UnaryOperator<EnumFacing> turn) {
        boolean swapped = turn.apply(EnumFacing.EAST).getAxis() == EnumFacing.Axis.Z;
        switch (value) {
            case UP_X:
                return swapped ? BlockLever.EnumOrientation.UP_Z : value;
            case UP_Z:
                return swapped ? BlockLever.EnumOrientation.UP_X : value;
            case DOWN_X:
                return swapped ? BlockLever.EnumOrientation.DOWN_Z : value;
            case DOWN_Z:
                return swapped ? BlockLever.EnumOrientation.DOWN_X : value;
            default:
                return BlockLever.EnumOrientation.forFacings(turn.apply(value.getFacing()), EnumFacing.NORTH);
        }
    }

    private static EnumFacing side(String name) {
        for (EnumFacing side : SIDES) {
            if (side.getName().equals(name)) {
                return side;
            }
        }
        return null;
    }

    private static IProperty find(IBlockState state, String name) {
        for (Object each : state.getProperties().keySet()) {
            if (((IProperty) each).getName().equals(name)) {
                return (IProperty) each;
            }
        }
        return null;
    }

    private static IBlockState with(IBlockState state, IProperty property, Comparable value) {
        return property.getAllowedValues().contains(value) ? state.withProperty(property, value) : state;
    }
}
