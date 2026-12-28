package fi.dy.masa.litematica.util;

import fi.dy.masa.eagler.States;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import fi.dy.masa.litematica.config.Configs;
import fi.dy.masa.litematica.config.Hotkeys;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SubRegionPlacement.RequiredEnabled;
import fi.dy.masa.litematica.schematic.verifier.SchematicVerifier;
import fi.dy.masa.litematica.selection.AreaSelection;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.litematica.util.PositionUtils.Corner;
import fi.dy.masa.litematica.util.RayTraceUtils.RayTraceWrapper.HitType;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.malilib.util.LayerRange;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public class RayTraceUtils
{
    private static RayTraceWrapper closestBox;
    private static RayTraceWrapper closestCorner;
    private static RayTraceWrapper closestOrigin;
    private static double closestBoxDistance;
    private static double closestCornerDistance;
    private static double closestOriginDistance;
    private static HitType originType;

    @Nullable
    public static BlockPos getTargetedPosition(World world, EntityPlayer player, double maxDistance, boolean sneakToOffset)
    {
        MovingObjectPosition trace = getRayTraceFromEntity(world, player, false, maxDistance);

        if (trace.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK)
        {
            return null;
        }

        BlockPos pos = trace.getBlockPos();

        // Sneaking puts the position adjacent the targeted block face, not sneaking puts it inside the targeted block
        if (sneakToOffset == player.isSneaking())
        {
            pos = pos.offset(trace.sideHit);
        }

        return pos;
    }

    @Nonnull
    public static RayTraceWrapper getWrappedRayTraceFromEntity(World world, Entity entity, double range)
    {
        Vec3 eyesPos = entity.getPositionEyes(1f);
        Vec3 rangedLookRot = States.scale(entity.getLook(1f), range);
        Vec3 lookEndPos = eyesPos.add(rangedLookRot);

        MovingObjectPosition result = getRayTraceFromEntity(world, entity, false, range);
        double closestVanilla = result.typeOfHit != MovingObjectPosition.MovingObjectType.MISS ? result.hitVec.distanceTo(eyesPos) : -1D;

        AreaSelection area = DataManager.getSelectionManager().getCurrentSelection();
        RayTraceWrapper wrapper = null;

        clearTraceVars();

        if (DataManager.getToolMode().getUsesSchematic() == false && area != null)
        {
            for (Box box : area.getAllSubRegionBoxes())
            {
                boolean hitCorner = false;
                hitCorner |= traceToSelectionBoxCorner(box, Corner.CORNER_1, eyesPos, lookEndPos);
                hitCorner |= traceToSelectionBoxCorner(box, Corner.CORNER_2, eyesPos, lookEndPos);

                if (hitCorner == false)
                {
                    traceToSelectionBoxBody(box, eyesPos, lookEndPos);
                }
            }

            BlockPos origin = area.getExplicitOrigin();

            if (origin != null)
            {
                traceToOrigin(origin, eyesPos, lookEndPos, HitType.SELECTION_ORIGIN, null);
            }
        }

        if (DataManager.getToolMode().getUsesSchematic())
        {
            for (SchematicPlacement placement : DataManager.getSchematicPlacementManager().getAllSchematicsPlacements())
            {
                if (placement.isEnabled())
                {
                    traceToPlacementBox(placement, eyesPos, lookEndPos);
                    traceToOrigin(placement.getOrigin(), eyesPos, lookEndPos, HitType.PLACEMENT_ORIGIN, placement);
                }
            }
        }

        double closestDistance = closestVanilla;

        if (closestBoxDistance >= 0 && (closestVanilla < 0 || closestBoxDistance <= closestVanilla))
        {
            closestDistance = closestBoxDistance;
            wrapper = closestBox;
        }

        // Corners are preferred over box body hits, thus this being after the box check
        if (closestCornerDistance >= 0 && (closestVanilla < 0 || closestCornerDistance <= closestVanilla))
        {
            closestDistance = closestCornerDistance;
            wrapper = closestCorner;
        }

        // Origins are preferred over everything else
        if (closestOriginDistance >= 0 && (closestVanilla < 0 || closestOriginDistance <= closestVanilla))
        {
            closestDistance = closestOriginDistance;

            if (originType == HitType.PLACEMENT_ORIGIN)
            {
                wrapper = closestOrigin;
            }
            else
            {
                wrapper = new RayTraceWrapper(RayTraceWrapper.HitType.SELECTION_ORIGIN);
            }
        }

        clearTraceVars();

        if (wrapper == null || closestDistance < 0)
        {
            wrapper = new RayTraceWrapper();
        }

        return wrapper;
    }

    private static void clearTraceVars()
    {
        closestBox = null;
        closestCorner = null;
        closestOrigin = null;
        closestBoxDistance = -1D;
        closestCornerDistance = -1D;
        closestOriginDistance = -1D;
    }

    private static boolean traceToSelectionBoxCorner(Box box, Corner corner, Vec3 start, Vec3 end)
    {
        BlockPos pos = (corner == Corner.CORNER_1) ? box.getPos1() : (corner == Corner.CORNER_2) ? box.getPos2() : null;

        if (pos != null)
        {
            AxisAlignedBB bb = PositionUtils.createAABBForPosition(pos);
            MovingObjectPosition hit = bb.calculateIntercept(start, end);

            if (hit != null)
            {
                double dist = hit.hitVec.distanceTo(start);

                if (closestCornerDistance < 0 || dist < closestCornerDistance)
                {
                    closestCornerDistance = dist;
                    closestCorner = new RayTraceWrapper(box, corner, hit.hitVec);
                }

                return true;
            }
        }

        return false;
    }

    private static boolean traceToSelectionBoxBody(Box box, Vec3 start, Vec3 end)
    {
        if (box.getPos1() != null && box.getPos2() != null)
        {
            AxisAlignedBB bb = PositionUtils.createEnclosingAABB(box.getPos1(), box.getPos2());
            MovingObjectPosition hit = bb.calculateIntercept(start, end);

            if (hit != null)
            {
                double dist = hit.hitVec.distanceTo(start);

                if (closestBoxDistance < 0 || dist < closestBoxDistance)
                {
                    closestBoxDistance = dist;
                    closestBox = new RayTraceWrapper(box, Corner.NONE, hit.hitVec);
                }

                return true;
            }
        }

        return false;
    }

    private static boolean traceToPlacementBox(SchematicPlacement placement, Vec3 start, Vec3 end)
    {
        ImmutableMap<String, Box> boxes = placement.getSubRegionBoxes(RequiredEnabled.PLACEMENT_ENABLED);
        boolean hitSomething = false;

        for (Map.Entry<String, Box> entry : boxes.entrySet())
        {
            String boxName = entry.getKey();
            Box box = entry.getValue();

            if (box.getPos1() != null && box.getPos2() != null)
            {
                AxisAlignedBB bb = PositionUtils.createEnclosingAABB(box.getPos1(), box.getPos2());
                MovingObjectPosition trace = bb.calculateIntercept(start, end);

                if (trace != null)
                {
                    double dist = trace.hitVec.distanceTo(start);

                    if (closestBoxDistance < 0 || dist < closestBoxDistance)
                    {
                        closestBoxDistance = dist;
                        closestBox = new RayTraceWrapper(placement, trace.hitVec, boxName);
                        hitSomething = true;
                    }
                }
            }
        }

        return hitSomething;
    }

    private static boolean traceToOrigin(BlockPos pos, Vec3 start, Vec3 end, HitType type, @Nullable SchematicPlacement placement)
    {
        if (pos != null)
        {
            AxisAlignedBB bb = PositionUtils.createAABBForPosition(pos);
            MovingObjectPosition trace = bb.calculateIntercept(start, end);

            if (trace != null)
            {
                double dist = trace.hitVec.distanceTo(start);

                if (closestOriginDistance < 0 || dist < closestOriginDistance)
                {
                    closestOriginDistance = dist;
                    originType = type;

                    if (type == HitType.PLACEMENT_ORIGIN)
                    {
                        closestOrigin = new RayTraceWrapper(placement, trace.hitVec, null);
                    }

                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Ray traces to the closest position on the given list
     * @param posList
     * @param entity
     * @param range
     * @return
     */
    @Nullable
    public static MovingObjectPosition traceToPositions(List<BlockPos> posList, Entity entity, double range)
    {
        if (posList.isEmpty())
        {
            return null;
        }

        Vec3 eyesPos = entity.getPositionEyes(1f);
        Vec3 rangedLookRot = States.scale(entity.getLook(1f), range);
        Vec3 lookEndPos = eyesPos.add(rangedLookRot);

        double closest = -1D;
        MovingObjectPosition trace = null;

        for (BlockPos pos : posList)
        {
            if (pos != null)
            {
                AxisAlignedBB bb = PositionUtils.createAABBForPosition(pos);
                MovingObjectPosition hit = bb.calculateIntercept(eyesPos, lookEndPos);

                if (hit != null)
                {
                    double dist = hit.hitVec.distanceTo(eyesPos);

                    if (closest < 0 || dist < closest)
                    {
                        trace = new MovingObjectPosition(MovingObjectPosition.MovingObjectType.BLOCK, hit.hitVec, hit.sideHit, pos);
                        closest = dist;
                    }
                }
            }
        }

        return trace;
    }

    @Nullable
    public static MovingObjectPosition traceToSchematicWorld(Entity entity, double range, boolean respectRenderRange)
    {
        boolean invert = Hotkeys.INVERT_GHOST_BLOCK_RENDER_STATE.getKeybind().isKeybindHeld();

        if (respectRenderRange &&
            (Configs.Visuals.ENABLE_RENDERING.getBooleanValue() == false ||
             Configs.Visuals.ENABLE_SCHEMATIC_RENDERING.getBooleanValue() == invert))
        {
            return null;
        }

        World world = SchematicWorldHandler.getSchematicWorld();

        if (world == null)
        {
            return null;
        }

        Vec3 eyesPos = entity.getPositionEyes(1f);
        Vec3 rangedLookRot = States.scale(entity.getLook(1f), range);
        Vec3 lookEndPos = eyesPos.add(rangedLookRot);

        return rayTraceSchematicWorldBlocks(world, eyesPos, lookEndPos, false, true, respectRenderRange, 200);
    }

    @Nullable
    public static RayTraceWrapper getGenericTrace(World worldClient, Entity entity, double range, boolean respectRenderRange)
    {
        return getGenericTrace(worldClient, entity, range, respectRenderRange, false);
    }

    @Nullable
    public static RayTraceWrapper getGenericTrace(World worldClient, Entity entity, double range, boolean respectRenderRange, boolean includeVerifier)
    {
        MovingObjectPosition traceClient = getRayTraceFromEntity(worldClient, entity, true, range);
        MovingObjectPosition traceSchematic = traceToSchematicWorld(entity, range, respectRenderRange);
        double distClosest = -1D;
        HitType type = HitType.MISS;
        Vec3 eyesPos = entity.getPositionEyes(1f);
        MovingObjectPosition trace = null;

        if (traceSchematic != null && traceSchematic.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK)
        {
            double dist = eyesPos.squareDistanceTo(traceSchematic.hitVec);

            if (distClosest < 0 || dist < distClosest)
            {
                trace = traceSchematic;
                distClosest = eyesPos.squareDistanceTo(traceSchematic.hitVec);
                type = HitType.SCHEMATIC_BLOCK;
            }
        }

        if (traceClient != null && traceClient.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK)
        {
            double dist = eyesPos.squareDistanceTo(traceClient.hitVec);

            if (distClosest < 0 || dist < distClosest)
            {
                trace = traceClient;
                distClosest = dist;
                type = HitType.VANILLA;
            }
        }

        SchematicPlacement placement = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();

        if (includeVerifier && placement != null && placement.hasVerifier())
        {
            SchematicVerifier verifier = placement.getSchematicVerifier();
            List<BlockPos> posList = verifier.getSelectedMismatchBlockPositionsForRender();
            MovingObjectPosition traceMismatch = traceToPositions(posList, entity, range);

            // Mismatch overlay has priority over other hits
            if (traceMismatch != null)
            {
                trace = traceMismatch;
                type = HitType.MISMATCH_OVERLAY;
            }
        }

        if (trace != null)
        {
            return new RayTraceWrapper(type, trace);
        }

        return null;
    }

    @Nullable
    public static RayTraceWrapper getSchematicWorldTraceWrapperIfClosest(World worldClient, Entity entity, double range)
    {
        RayTraceWrapper trace = getGenericTrace(worldClient, entity, range, true);

        if (trace != null && trace.getHitType() == RayTraceWrapper.HitType.SCHEMATIC_BLOCK)
        {
            return trace;
        }

        return null;
    }

    @Nullable
    public static BlockPos getSchematicWorldTraceIfClosest(World worldClient, Entity entity, double range)
    {
        RayTraceWrapper trace = getSchematicWorldTraceWrapperIfClosest(worldClient, entity, range);
        return trace != null ? trace.getRayTraceResult().getBlockPos() : null;
    }

    @Nullable
    public static BlockPos getFurthestSchematicWorldTrace(World worldClient, Entity entity, double maxRange)
    {
        Vec3 eyesPos = entity.getPositionEyes(1f);
        Vec3 rangedLookRot = States.scale(entity.getLook(1f), maxRange);
        Vec3 lookEndPos = eyesPos.add(rangedLookRot);

        MovingObjectPosition traceVanilla = getRayTraceFromEntity(worldClient, entity, false, maxRange);

        if (traceVanilla.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK)
        {
            return null;
        }

        final double closestVanilla = traceVanilla.hitVec.squareDistanceTo(eyesPos);

        BlockPos closestVanillaPos = traceVanilla.getBlockPos();
        World worldSchematic = SchematicWorldHandler.getSchematicWorld();
        List<MovingObjectPosition> list = rayTraceSchematicWorldBlocksToList(worldSchematic, eyesPos, lookEndPos, false, false, false, true, 200);
        MovingObjectPosition furthestTrace = null;
        double furthestDist = -1D;

        if (list.isEmpty() == false)
        {
            for (MovingObjectPosition trace : list)
            {
                double dist = trace.hitVec.squareDistanceTo(eyesPos);

                if ((furthestDist < 0 || dist > furthestDist) && (dist < closestVanilla || closestVanilla < 0) &&
                     trace.getBlockPos().equals(closestVanillaPos) == false)
                {
                    furthestDist = dist;
                    furthestTrace = trace;
                }

                if (closestVanilla >= 0 && dist > closestVanilla)
                {
                    break;
                }
            }
        }

        // Didn't trace to any schematic blocks, but hit a vanilla block.
        // Check if there is a schematic block adjacent to the vanilla block
        // (which means that it has a non-full-cube collision box, since
        // it wasn't hit by the trace), and no block in the client world.
        // Note that this method is only used for the "pickBlockLast" type
        // of pick blocking, not for the "first" variant, where this would
        // probably be annoying if you want to pick block the client world block.
        if (furthestTrace == null)
        {
            BlockPos pos = closestVanillaPos.offset(traceVanilla.sideHit);
            LayerRange layerRange = DataManager.getRenderLayerRange();

            if (layerRange.isPositionWithinRange(pos) &&
                worldSchematic.getBlockState(pos).getBlock().getMaterial() != Material.air &&
                worldClient.getBlockState(pos).getBlock().getMaterial() == Material.air)
            {
                return pos;
            }
        }

        return furthestTrace != null ? furthestTrace.getBlockPos() : null;
    }

    @Nonnull
    public static MovingObjectPosition getRayTraceFromEntity(World world, Entity entity, boolean useLiquids, double range)
    {
        Vec3 eyesPos = entity.getPositionEyes(1f);
        Vec3 rangedLookRot = States.scale(entity.getLook(1f), range);
        Vec3 lookEndPos = eyesPos.add(rangedLookRot);

        MovingObjectPosition result = rayTraceBlocks(world, eyesPos, lookEndPos, useLiquids, false, false, 1000);

        if (result == null)
        {
            result = new MovingObjectPosition(MovingObjectPosition.MovingObjectType.MISS, new Vec3(0, 0, 0), EnumFacing.UP, BlockPos.ORIGIN);
        }

        AxisAlignedBB bb = entity.getEntityBoundingBox().expand(rangedLookRot.xCoord, rangedLookRot.yCoord, rangedLookRot.zCoord).expand(1d, 1d, 1d);
        List<Entity> list = world.getEntitiesWithinAABBExcludingEntity(entity, bb);

        double closest = result.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK ? eyesPos.distanceTo(result.hitVec) : Double.MAX_VALUE;
        MovingObjectPosition entityTrace = null;
        Entity targetEntity = null;

        for (int i = 0; i < list.size(); i++)
        {
            Entity entityTmp = list.get(i);
            bb = entityTmp.getEntityBoundingBox();
            MovingObjectPosition traceTmp = bb.calculateIntercept(lookEndPos, eyesPos);

            if (traceTmp != null)
            {
                double distance = eyesPos.distanceTo(traceTmp.hitVec);

                if (distance <= closest)
                {
                    targetEntity = entityTmp;
                    entityTrace = traceTmp;
                    closest = distance;
                }
            }
        }

        if (targetEntity != null)
        {
            result = new MovingObjectPosition(targetEntity, entityTrace.hitVec);
        }

        if (eyesPos.distanceTo(result.hitVec) > range)
        {
            result = new MovingObjectPosition(MovingObjectPosition.MovingObjectType.MISS, new Vec3(0, 0, 0), EnumFacing.UP, BlockPos.ORIGIN);
        }

        return result;
    }

    /**
     * Copy pasted from World#rayTraceBlocks() except for the added maxSteps argument
     */
    @Nullable
    public static MovingObjectPosition rayTraceBlocks(World world, Vec3 vec31, Vec3 vec32, boolean stopOnLiquid, boolean ignoreBlockWithoutBoundingBox, boolean returnLastUncollidableBlock, int maxSteps)
    {
        if (Double.isNaN(vec31.xCoord) || Double.isNaN(vec31.yCoord) || Double.isNaN(vec31.zCoord) ||
            Double.isNaN(vec32.xCoord) || Double.isNaN(vec32.yCoord) || Double.isNaN(vec32.zCoord))
        {
            return null;
        }

        final int xEnd = MathHelper.floor_double(vec32.xCoord);
        final int yEnd = MathHelper.floor_double(vec32.yCoord);
        final int zEnd = MathHelper.floor_double(vec32.zCoord);
        int x = MathHelper.floor_double(vec31.xCoord);
        int y = MathHelper.floor_double(vec31.yCoord);
        int z = MathHelper.floor_double(vec31.zCoord);
        BlockPos pos = new BlockPos(x, y, z);
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();

        if ((ignoreBlockWithoutBoundingBox == false || States.collisionBox(state, world, pos) != null) &&
             block.canCollideCheck(state, stopOnLiquid))
        {
            MovingObjectPosition raytraceresult = States.rayTrace(state, world, pos, vec31, vec32);

            if (raytraceresult != null)
            {
                return raytraceresult;
            }
        }

        MovingObjectPosition trace = null;

        while (--maxSteps >= 0)
        {
            if (Double.isNaN(vec31.xCoord) || Double.isNaN(vec31.yCoord) || Double.isNaN(vec31.zCoord))
            {
                return null;
            }

            if (x == xEnd && y == yEnd && z == zEnd)
            {
                return returnLastUncollidableBlock ? trace : null;
            }

            boolean flag2 = true;
            boolean flag = true;
            boolean flag1 = true;
            double d0 = 999.0D;
            double d1 = 999.0D;
            double d2 = 999.0D;

            if (xEnd > x)
            {
                d0 = (double)x + 1.0D;
            }
            else if (xEnd < x)
            {
                d0 = (double)x + 0.0D;
            }
            else
            {
                flag2 = false;
            }

            if (yEnd > y)
            {
                d1 = (double)y + 1.0D;
            }
            else if (yEnd < y)
            {
                d1 = (double)y + 0.0D;
            }
            else
            {
                flag = false;
            }

            if (zEnd > z)
            {
                d2 = (double)z + 1.0D;
            }
            else if (zEnd < z)
            {
                d2 = (double)z + 0.0D;
            }
            else
            {
                flag1 = false;
            }

            double d3 = 999.0D;
            double d4 = 999.0D;
            double d5 = 999.0D;
            double d6 = vec32.xCoord - vec31.xCoord;
            double d7 = vec32.yCoord - vec31.yCoord;
            double d8 = vec32.zCoord - vec31.zCoord;

            if (flag2)
            {
                d3 = (d0 - vec31.xCoord) / d6;
            }

            if (flag)
            {
                d4 = (d1 - vec31.yCoord) / d7;
            }

            if (flag1)
            {
                d5 = (d2 - vec31.zCoord) / d8;
            }

            if (d3 == -0.0D)
            {
                d3 = -1.0E-4D;
            }

            if (d4 == -0.0D)
            {
                d4 = -1.0E-4D;
            }

            if (d5 == -0.0D)
            {
                d5 = -1.0E-4D;
            }

            EnumFacing enumfacing;

            if (d3 < d4 && d3 < d5)
            {
                enumfacing = xEnd > x ? EnumFacing.WEST : EnumFacing.EAST;
                vec31 = new Vec3(d0, vec31.yCoord + d7 * d3, vec31.zCoord + d8 * d3);
            }
            else if (d4 < d5)
            {
                enumfacing = yEnd > y ? EnumFacing.DOWN : EnumFacing.UP;
                vec31 = new Vec3(vec31.xCoord + d6 * d4, d1, vec31.zCoord + d8 * d4);
            }
            else
            {
                enumfacing = zEnd > z ? EnumFacing.NORTH : EnumFacing.SOUTH;
                vec31 = new Vec3(vec31.xCoord + d6 * d5, vec31.yCoord + d7 * d5, d2);
            }

            x = MathHelper.floor_double(vec31.xCoord) - (enumfacing == EnumFacing.EAST ? 1 : 0);
            y = MathHelper.floor_double(vec31.yCoord) - (enumfacing == EnumFacing.UP ? 1 : 0);
            z = MathHelper.floor_double(vec31.zCoord) - (enumfacing == EnumFacing.SOUTH ? 1 : 0);
            pos = new BlockPos(x, y, z);
            IBlockState iblockstate1 = world.getBlockState(pos);
            Block block1 = iblockstate1.getBlock();

            if (!ignoreBlockWithoutBoundingBox || iblockstate1.getBlock().getMaterial() == Material.portal || States.collisionBox(iblockstate1, world, pos) != null)
            {
                if (block1.canCollideCheck(iblockstate1, stopOnLiquid))
                {
                    MovingObjectPosition raytraceresult1 = States.rayTrace(iblockstate1, world, pos, vec31, vec32);

                    if (raytraceresult1 != null)
                    {
                        return raytraceresult1;
                    }
                }
                else
                {
                    trace = new MovingObjectPosition(MovingObjectPosition.MovingObjectType.MISS, vec31, enumfacing, pos);
                }
            }
        }

        return returnLastUncollidableBlock ? trace : null;
    }

    @Nullable
    public static MovingObjectPosition rayTraceSchematicWorldBlocks(World world, Vec3 posStart, Vec3 posEnd,
            boolean ignoreBlockWithoutBoundingBox, boolean returnLastUncollidableBlock, boolean respectRenderRange, int maxSteps)
    {
        if (Double.isNaN(posStart.xCoord) || Double.isNaN(posStart.yCoord) || Double.isNaN(posStart.zCoord) ||
            Double.isNaN(posEnd.xCoord) || Double.isNaN(posEnd.yCoord) || Double.isNaN(posEnd.zCoord))
        {
            return null;
        }

        final int xEnd = MathHelper.floor_double(posEnd.xCoord);
        final int yEnd = MathHelper.floor_double(posEnd.yCoord);
        final int zEnd = MathHelper.floor_double(posEnd.zCoord);
        RayTraceCalcsData data = new RayTraceCalcsData(posStart, posEnd);
        LayerRange range = DataManager.getRenderLayerRange();

        data.x = MathHelper.floor_double(data.posStart.xCoord);
        data.y = MathHelper.floor_double(data.posStart.yCoord);
        data.z = MathHelper.floor_double(data.posStart.zCoord);
        data.pos = new BlockPos(data.x, data.y, data.z);
        IBlockState state = world.getBlockState(data.pos);

        // TODO 1.13+: switch to isAir()
        if (state.getBlock().getMaterial() != Material.air &&
            (respectRenderRange == false || range.isPositionWithinRange(data.x, data.y, data.z)) &&
            (ignoreBlockWithoutBoundingBox == false || States.collisionBox(state, world, data.pos) != null))
        {
            MovingObjectPosition trace = States.rayTrace(state, world, data.pos, data.posStart, posEnd);

            if (trace != null)
            {
                return trace;
            }
        }

        MovingObjectPosition trace = null;

        while (--maxSteps >= 0)
        {
            if (Double.isNaN(data.posStart.xCoord) || Double.isNaN(data.posStart.yCoord) || Double.isNaN(data.posStart.zCoord))
            {
                return null;
            }

            if (data.x == xEnd && data.y == yEnd && data.z == zEnd)
            {
                return returnLastUncollidableBlock ? trace : null;
            }

            rayTraceCalcs(data);

            state = world.getBlockState(data.pos);

            // TODO 1.13+: switch to isAir()
            if (state.getBlock().getMaterial() != Material.air &&
                (respectRenderRange == false || range.isPositionWithinRange(data.x, data.y, data.z)) &&
                (ignoreBlockWithoutBoundingBox == false || state.getBlock().getMaterial() == Material.portal ||
                 States.collisionBox(state, world, data.pos) != null))
            {
                MovingObjectPosition traceTmp = States.rayTrace(state, world, data.pos, data.posStart, posEnd);

                if (traceTmp != null)
                {
                    return traceTmp;
                }
            }
        }

        return returnLastUncollidableBlock ? trace : null;
    }

    public static List<MovingObjectPosition> rayTraceSchematicWorldBlocksToList(World world, Vec3 posStart, Vec3 posEnd,
            boolean stopOnLiquid, boolean ignoreBlockWithoutBoundingBox, boolean returnLastUncollidableBlock, boolean respectRenderRange, int maxSteps)
    {
        if (Double.isNaN(posStart.xCoord) || Double.isNaN(posStart.yCoord) || Double.isNaN(posStart.zCoord) ||
            Double.isNaN(posEnd.xCoord) || Double.isNaN(posEnd.yCoord) || Double.isNaN(posEnd.zCoord))
        {
            return ImmutableList.of();
        }

        final int xEnd = MathHelper.floor_double(posEnd.xCoord);
        final int yEnd = MathHelper.floor_double(posEnd.yCoord);
        final int zEnd = MathHelper.floor_double(posEnd.zCoord);
        RayTraceCalcsData data = new RayTraceCalcsData(posStart, posEnd);
        LayerRange range = DataManager.getRenderLayerRange();

        data.x = MathHelper.floor_double(data.posStart.xCoord);
        data.y = MathHelper.floor_double(data.posStart.yCoord);
        data.z = MathHelper.floor_double(data.posStart.zCoord);
        data.pos = new BlockPos(data.x, data.y, data.z);
        IBlockState state = world.getBlockState(data.pos);
        Block block = state.getBlock();
        List<MovingObjectPosition> hits = new ArrayList<>();

        if ((respectRenderRange == false || range.isPositionWithinRange(data.x, data.y, data.z)) &&
            (ignoreBlockWithoutBoundingBox == false || States.collisionBox(state, world, data.pos) != null) &&
             block.canCollideCheck(state, stopOnLiquid))
        {
            MovingObjectPosition traceTmp = States.rayTrace(state, world, data.pos, data.posStart, posEnd);

            if (traceTmp != null)
            {
                //return ImmutableList.of(traceTmp.getBlockPos());
                hits.add(traceTmp);
            }
        }

        while (--maxSteps >= 0)
        {
            if (Double.isNaN(data.posStart.xCoord) || Double.isNaN(data.posStart.yCoord) || Double.isNaN(data.posStart.zCoord))
            {
                return hits;
            }

            if (data.x == xEnd && data.y == yEnd && data.z == zEnd)
            {
                return hits;
            }

            rayTraceCalcs(data);

            state = world.getBlockState(data.pos);
            block = state.getBlock();

            if ((respectRenderRange == false || range.isPositionWithinRange(data.x, data.y, data.z)) &&
                (!ignoreBlockWithoutBoundingBox || state.getBlock().getMaterial() == Material.portal ||
                 States.collisionBox(state, world, data.pos) != null))
            {
                if (block.canCollideCheck(state, stopOnLiquid))
                {
                    MovingObjectPosition traceTmp = States.rayTrace(state, world, data.pos, data.posStart, posEnd);

                    if (traceTmp != null)
                    {
                        hits.add(traceTmp);
                    }
                }
            }
        }

        return hits;
    }

    private static void rayTraceCalcs(RayTraceCalcsData data)
    {
        boolean xDiffers = true;
        boolean yDiffers = true;
        boolean zDiffers = true;
        double nextX = 999.0D;
        double nextY = 999.0D;
        double nextZ = 999.0D;

        if (data.xEnd > data.x)
        {
            nextX = (double) data.x + 1.0D;
        }
        else if (data.xEnd < data.x)
        {
            nextX = (double) data.x + 0.0D;
        }
        else
        {
            xDiffers = false;
        }

        if (data.yEnd > data.y)
        {
            nextY = (double) data.y + 1.0D;
        }
        else if (data.yEnd < data.y)
        {
            nextY = (double) data.y + 0.0D;
        }
        else
        {
            yDiffers = false;
        }

        if (data.zEnd > data.z)
        {
            nextZ = (double) data.z + 1.0D;
        }
        else if (data.zEnd < data.z)
        {
            nextZ = (double) data.z + 0.0D;
        }
        else
        {
            zDiffers = false;
        }

        double d3 = 999.0D;
        double d4 = 999.0D;
        double d5 = 999.0D;
        double d6 = data.posEnd.xCoord - data.posStart.xCoord;
        double d7 = data.posEnd.yCoord - data.posStart.yCoord;
        double d8 = data.posEnd.zCoord - data.posStart.zCoord;

        if (xDiffers)
        {
            d3 = (nextX - data.posStart.xCoord) / d6;
        }

        if (yDiffers)
        {
            d4 = (nextY - data.posStart.yCoord) / d7;
        }

        if (zDiffers)
        {
            d5 = (nextZ - data.posStart.zCoord) / d8;
        }

        if (d3 == -0.0D)
        {
            d3 = -1.0E-4D;
        }

        if (d4 == -0.0D)
        {
            d4 = -1.0E-4D;
        }

        if (d5 == -0.0D)
        {
            d5 = -1.0E-4D;
        }

        if (d3 < d4 && d3 < d5)
        {
            data.facing = data.xEnd > data.x ? EnumFacing.WEST : EnumFacing.EAST;
            data.posStart = new Vec3(nextX, data.posStart.yCoord + d7 * d3, data.posStart.zCoord + d8 * d3);
        }
        else if (d4 < d5)
        {
            data.facing = data.yEnd > data.y ? EnumFacing.DOWN : EnumFacing.UP;
            data.posStart = new Vec3(data.posStart.xCoord + d6 * d4, nextY, data.posStart.zCoord + d8 * d4);
        }
        else
        {
            data.facing = data.zEnd > data.z ? EnumFacing.NORTH : EnumFacing.SOUTH;
            data.posStart = new Vec3(data.posStart.xCoord + d6 * d5, data.posStart.yCoord + d7 * d5, nextZ);
        }

        data.x = MathHelper.floor_double(data.posStart.xCoord) - (data.facing == EnumFacing.EAST ?  1 : 0);
        data.y = MathHelper.floor_double(data.posStart.yCoord) - (data.facing == EnumFacing.UP ?    1 : 0);
        data.z = MathHelper.floor_double(data.posStart.zCoord) - (data.facing == EnumFacing.SOUTH ? 1 : 0);
        data.pos = new BlockPos(data.x, data.y, data.z);
    }

    private static class RayTraceCalcsData
    {
        private Vec3 posStart;
        private final Vec3 posEnd;
        private final int xEnd;
        private final int yEnd;
        private final int zEnd;
        private int x;
        private int y;
        private int z;
        private BlockPos pos;
        private EnumFacing facing;

        private RayTraceCalcsData(Vec3 posStart, Vec3 posEnd)
        {
            this.posStart = posStart;
            this.posEnd = posEnd;
            this.xEnd = MathHelper.floor_double(posEnd.xCoord);
            this.yEnd = MathHelper.floor_double(posEnd.yCoord);
            this.zEnd = MathHelper.floor_double(posEnd.zCoord);
            this.x = MathHelper.floor_double(posStart.xCoord);
            this.x = MathHelper.floor_double(posStart.xCoord);
            this.x = MathHelper.floor_double(posStart.xCoord);
            this.pos = new BlockPos(x, y, z);
        }
    }

    public static class RayTraceWrapper
    {
        private final HitType type;
        private final Corner corner;
        private final Vec3 hitVec;
        @Nullable
        private final MovingObjectPosition trace;
        @Nullable
        private final Box box;
        @Nullable
        private final SchematicPlacement schematicPlacement;
        @Nullable
        private final String placementRegionName;

        public RayTraceWrapper()
        {
            this.type = HitType.MISS;
            this.corner = Corner.NONE;
            this.hitVec = new Vec3(0, 0, 0);
            this.trace = null;
            this.box = null;
            this.schematicPlacement = null;
            this.placementRegionName = null;
        }

        public RayTraceWrapper(MovingObjectPosition trace)
        {
            this.type = HitType.VANILLA;
            this.corner = Corner.NONE;
            this.hitVec = trace.hitVec;
            this.trace = trace;
            this.box = null;
            this.schematicPlacement = null;
            this.placementRegionName = null;
        }

        public RayTraceWrapper(HitType type)
        {
            this.type = type;
            this.corner = Corner.NONE;
            this.hitVec = new Vec3(0, 0, 0);
            this.trace = null;
            this.box = null;
            this.schematicPlacement = null;
            this.placementRegionName = null;
        }

        public RayTraceWrapper(HitType type, MovingObjectPosition trace)
        {
            this.type = type;
            this.corner = Corner.NONE;
            this.hitVec = trace.hitVec;
            this.trace = trace;
            this.box = null;
            this.schematicPlacement = null;
            this.placementRegionName = null;
        }

        public RayTraceWrapper(Box box, Corner corner, Vec3 hitVec)
        {
            this.type = corner == Corner.NONE ? HitType.SELECTION_BOX_BODY : HitType.SELECTION_BOX_CORNER;
            this.corner = corner;
            this.hitVec = hitVec;
            this.trace = null;
            this.box = box;
            this.schematicPlacement = null;
            this.placementRegionName = null;
        }

        public RayTraceWrapper(SchematicPlacement placement, Vec3 hitVec, @Nullable String regionName)
        {
            this.type = regionName != null ? HitType.PLACEMENT_SUBREGION : HitType.PLACEMENT_ORIGIN;
            this.corner = Corner.NONE;
            this.hitVec = hitVec;
            this.trace = null;
            this.box = null;
            this.schematicPlacement = placement;
            this.placementRegionName = regionName;
        }

        public HitType getHitType()
        {
            return this.type;
        }

        @Nullable
        public MovingObjectPosition getRayTraceResult()
        {
            return this.trace;
        }

        @Nullable
        public Box getHitSelectionBox()
        {
            return this.box;
        }

        @Nullable
        public SchematicPlacement getHitSchematicPlacement()
        {
            return this.schematicPlacement;
        }

        @Nullable
        public String getHitSchematicPlacementRegionName()
        {
            return this.placementRegionName;
        }

        public Vec3 getHitVec()
        {
            return this.hitVec;
        }

        public Corner getHitCorner()
        {
            return this.corner;
        }

        public enum HitType
        {
            MISS,
            VANILLA,
            SELECTION_BOX_BODY,
            SELECTION_BOX_CORNER,
            SELECTION_ORIGIN,
            PLACEMENT_SUBREGION,
            PLACEMENT_ORIGIN,
            SCHEMATIC_BLOCK,
            MISMATCH_OVERLAY;
        }
    }
}
