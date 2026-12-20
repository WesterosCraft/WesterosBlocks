package com.westerosblocks.block.custom;

import com.westerosblocks.block.BlockSettingsFactory;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.block.blockentity.custom.WCBigDoorBlockEntity;
import com.westerosblocks.data.BlockDefinition;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

public class WCBigDoorBlock extends Block implements WCBlockDef, BlockEntityProvider {
    protected BlockDefinition def;
    private final Identifier textureLocation;

    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = Properties.OPEN;
    public static final EnumProperty<BigDoorPart> PART = EnumProperty.of("part", BigDoorPart.class);

    // Closed-door collision: a thin 3-pixel slab on each cardinal face of a 1x1
    // block, selected by direction at query time.
    private static final VoxelShape NORTH_SLAB = Block.createCuboidShape(0, 0, 0, 16, 16, 3);
    private static final VoxelShape SOUTH_SLAB = Block.createCuboidShape(0, 0, 13, 16, 16, 16);
    private static final VoxelShape WEST_SLAB = Block.createCuboidShape(0, 0, 0, 3, 16, 16);
    private static final VoxelShape EAST_SLAB = Block.createCuboidShape(13, 0, 0, 16, 16, 16);

    // Open-leaf collision, precomputed once per (hinge outer, forward facing)
    // pair the same way the closed slabs are cached — collision/outline queries
    // are hot, so we don't rebuild these per call. Indexed by Direction ordinal;
    // only the 8 perpendicular-horizontal pairs are populated (the only ones
    // hingeOuter can produce), the rest stay null.
    private static final VoxelShape[][] OPEN_LEAF_SLABS = new VoxelShape[6][6];
    static {
        for (Direction forward : Direction.Type.HORIZONTAL) {
            for (Direction outer : Direction.Type.HORIZONTAL) {
                if (outer.getAxis() != forward.getAxis()) {
                    OPEN_LEAF_SLABS[forward.ordinal()][outer.ordinal()] = buildOpenLeafSlab(outer, forward);
                }
            }
        }
    }

    private final boolean locked;

    // Suppresses the AIR-return in getStateForNeighborUpdate while onBreak is
    // already tearing the multiblock down. Without this, the NOTIFY_ALL flags
    // used by onBreak would bounce into sibling parts' neighbor-update path,
    // which drops items (ignoring our SKIP_DROPS on the original setBlockState).
    private static final ThreadLocal<Boolean> CLEANUP_IN_PROGRESS = ThreadLocal.withInitial(() -> false);

    public enum BigDoorPart implements StringIdentifiable {
        BOTTOM_LEFT("bottom_left", 0, 0),
        BOTTOM_CENTER("bottom_center", 1, 0),
        BOTTOM_RIGHT("bottom_right", 2, 0),
        MIDDLE_LEFT("middle_left", 0, 1),
        MIDDLE_CENTER("middle_center", 1, 1),
        MIDDLE_RIGHT("middle_right", 2, 1),
        TOP_LEFT("top_left", 0, 2),
        TOP_CENTER("top_center", 1, 2),
        TOP_RIGHT("top_right", 2, 2);

        private final String name;
        private final int horizontalOffset;
        private final int verticalOffset;

        BigDoorPart(String name, int horizontalOffset, int verticalOffset) {
            this.name = name;
            this.horizontalOffset = horizontalOffset;
            this.verticalOffset = verticalOffset;
        }

        @Override
        public String asString() {
            return this.name;
        }

        public boolean isCenterColumn() {
            return horizontalOffset == 1;
        }

        public boolean isLeftColumn() {
            return horizontalOffset == 0;
        }

        public boolean isRightColumn() {
            return horizontalOffset == 2;
        }

        public Vec3i getOffset(Direction facing) {
            // LEFT (0) -> +1 toward facing.left(); CENTER (1) -> 0; RIGHT (2) -> -1.
            int relativeHorizontal = 1 - horizontalOffset;
            Direction left = facing.rotateYCounterclockwise();
            int x = left.getOffsetX() * relativeHorizontal;
            int z = left.getOffsetZ() * relativeHorizontal;
            return new Vec3i(x, verticalOffset, z);
        }
    }

    public static class Factory extends BlockFactory {
        @Override
        public Block buildBlockClass(BlockDefinition definition) {
            return new WCBigDoorBlock(BlockSettingsFactory.makeSettings(definition), definition, definition.isLocked());
        }
    }

    public WCBigDoorBlock(Settings settings, BlockDefinition def, boolean locked) {
        // PistonBehavior.BLOCK: a piston pushing one part would orphan it and
        // cascade the rest of the multiblock to air with no drops.
        super(settings.nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
        this.def = def;
        this.locked = locked;
        this.textureLocation = resolveTextureLocation(def);

        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(OPEN, false)
                .with(PART, BigDoorPart.BOTTOM_CENTER));
    }

    private static Identifier resolveTextureLocation(BlockDefinition def) {
        String[] textures = def.getTexturesAsArray();
        if (textures.length > 0) {
            return WesterosBlocks.id("textures/block/" + textures[0] + ".png");
        }
        return DEFAULT_TEXTURE;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, PART);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return getCollisionShape(state, world, pos, context);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction facing = state.get(FACING);
        BigDoorPart part = state.get(PART);

        if (!state.get(OPEN)) {
            // Closed: the geo's closed leaves sit on the FACING-direction face
            // of the block (e.g. z=0..3 for FACING=NORTH). The multiblock's
            // back wall is at `facing`, not `facing.getOpposite()`.
            return slab(facing);
        }
        // Open: each leaf flush INSIDE its outer wall (thickness 3 px), running
        // along the FACING axis from 3 px inside the FACING face to 16 px past
        // it. A null hinge means this column is the empty gap between the two
        // leaves (the center column).
        Direction outer = hingeOuter(part, facing);
        return outer == null ? VoxelShapes.empty() : openLeafSlab(outer, facing);
    }

    // Ports 1.18.2's doorNoConnect=true behavior: no sturdy faces, so
    // walls/fences/panes never connect to doors regardless of open state.
    @Override
    public VoxelShape getSidesShape(BlockState state, BlockView world, BlockPos pos) {
        return VoxelShapes.empty();
    }

    /**
     * The hinge (outer) edge a column's open leaf swings about, or {@code null}
     * for the center column (the empty gap between the two leaves). LEFT = west
     * leaf (hinge facing.left), RIGHT = east leaf (hinge facing.right).
     */
    @Nullable
    private static Direction hingeOuter(BigDoorPart part, Direction facing) {
        if (part.isLeftColumn()) {
            return facing.rotateYCounterclockwise();
        }
        if (part.isRightColumn()) {
            return facing.rotateYClockwise();
        }
        return null; // center column = gap
    }

    /**
     * Collision for the open-door leaf after the animator rotates it 90°
     * around the center-of-thickness pivot:
     * <ul>
     *   <li>Thickness: 3 px flush against the INSIDE of the {@code outer} face.</li>
     *   <li>Length: 19 px along the {@code forward} axis — 3 px inside the block
     *       from the forward face, then 16 px past the forward face into the
     *       adjacent block.</li>
     * </ul>
     * The visible mesh extends 21 px past the forward face, but 16 px is a HARD
     * ceiling for the collision overhang — do NOT extend it to match the mesh.
     * {@code BlockCollisionSpliterator} only scans blocks within 1 block of an
     * entity's bounding box, so a shape overhanging more than 16 px is invisible
     * to entities approaching from the far side; once an entity penetrates an
     * unscanned shape, vanilla no longer constrains overlapping boxes and it can
     * walk clean through the leaf. The last 5 px of the leaf tip is visual-only.
     * {@code outer} and {@code forward} must be perpendicular horizontal directions.
     * VoxelShape supports coordinates outside {@code [0, 16]}.
     *
     * <p>Called only at class load to populate {@link #OPEN_LEAF_SLABS}; runtime
     * queries go through {@link #openLeafSlab(Direction, Direction)}.
     */
    private static VoxelShape buildOpenLeafSlab(Direction outer, Direction forward) {
        double minX = 0, minZ = 0, maxX = 16, maxZ = 16;

        // Thickness axis: 3 px inside the block, flush with the outer face.
        switch (outer) {
            case NORTH -> maxZ = 3;
            case SOUTH -> minZ = 13;
            case WEST -> maxX = 3;
            case EAST -> minX = 13;
            default -> { return VoxelShapes.empty(); }
        }
        // Length axis (perpendicular to thickness): 19 px, from 3 px inside
        // the block on the forward side, extending 16 px past the forward face
        // (the maximum reliable overhang — see javadoc).
        switch (forward) {
            case NORTH -> { minZ = -16; maxZ = 3; }   // forward face at z=0
            case SOUTH -> { minZ = 13; maxZ = 32; }   // forward face at z=16
            case WEST -> { minX = -16; maxX = 3; }    // forward face at x=0
            case EAST -> { minX = 13; maxX = 32; }    // forward face at x=16
            default -> { return VoxelShapes.empty(); }
        }
        return Block.createCuboidShape(minX, 0, minZ, maxX, 16, maxZ);
    }

    /** Cached open-leaf shape lookup; see {@link #OPEN_LEAF_SLABS}. */
    private static VoxelShape openLeafSlab(Direction outer, Direction forward) {
        VoxelShape shape = OPEN_LEAF_SLABS[forward.ordinal()][outer.ordinal()];
        return shape != null ? shape : VoxelShapes.empty();
    }

    private static VoxelShape slab(Direction face) {
        return switch (face) {
            case NORTH -> NORTH_SLAB;
            case SOUTH -> SOUTH_SLAB;
            case WEST -> WEST_SLAB;
            case EAST -> EAST_SLAB;
            default -> VoxelShapes.empty();
        };
    }


    // --- Multiblock iteration helpers ---

    /** Iterate all 9 parts of the door relative to origin. */
    private static void forEachPart(BlockPos origin, Direction facing, BiConsumer<BigDoorPart, BlockPos> action) {
        for (BigDoorPart part : BigDoorPart.values()) {
            action.accept(part, origin.add(part.getOffset(facing)));
        }
    }

    /** Test every part position; return false on the first failure. */
    private static boolean allParts(BlockPos origin, Direction facing, BiPredicate<BigDoorPart, BlockPos> test) {
        for (BigDoorPart part : BigDoorPart.values()) {
            if (!test.test(part, origin.add(part.getOffset(facing)))) {
                return false;
            }
        }
        return true;
    }

    /** Return true if any part position satisfies the predicate. */
    private static boolean anyPart(BlockPos origin, Direction facing, BiPredicate<BigDoorPart, BlockPos> test) {
        for (BigDoorPart part : BigDoorPart.values()) {
            if (test.test(part, origin.add(part.getOffset(facing)))) {
                return true;
            }
        }
        return false;
    }

    /** World position of the origin (BOTTOM_CENTER) for any part of the door. */
    private static BlockPos originPos(BlockPos pos, Direction facing, BigDoorPart part) {
        Vec3i offset = part.getOffset(facing);
        return pos.add(-offset.getX(), -offset.getY(), -offset.getZ());
    }

    private static BlockPos originPos(BlockPos pos, BlockState state) {
        return originPos(pos, state.get(FACING), state.get(PART));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction facing = ctx.getHorizontalPlayerFacing();
        if (!canPlaceAt(ctx, facing)) {
            return null;
        }
        return this.getDefaultState()
                .with(FACING, facing)
                .with(OPEN, false)
                .with(PART, BigDoorPart.BOTTOM_CENTER);
    }

    private boolean canPlaceAt(ItemPlacementContext ctx, Direction facing) {
        World world = ctx.getWorld();
        return allParts(ctx.getBlockPos(), facing, (part, partPos) ->
                world.getBlockState(partPos).canReplace(ctx) && world.getWorldBorder().contains(partPos));
    }

    @Override
    public void onPlaced(World world, BlockPos origin, BlockState state, LivingEntity placer, ItemStack stack) {
        if (world.isClient()) {
            return;
        }
        forEachPart(origin, state.get(FACING), (part, partPos) -> {
            if (part != BigDoorPart.BOTTOM_CENTER) {
                world.setBlockState(partPos, state.with(PART, part), Block.NOTIFY_ALL);
            }
        });
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient()) {
            CLEANUP_IN_PROGRESS.set(Boolean.TRUE);
            try {
                BlockPos origin = originPos(pos, state);
                forEachPart(origin, state.get(FACING), (part, partPos) -> {
                    if (partPos.equals(pos)) {
                        return;
                    }
                    BlockState partState = world.getBlockState(partPos);
                    if (partState.isOf(this)) {
                        world.setBlockState(partPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                        world.syncWorldEvent(player, 2001, partPos, Block.getRawIdFromState(partState));
                    }
                });
            } finally {
                CLEANUP_IN_PROGRESS.set(Boolean.FALSE);
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                                WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (CLEANUP_IN_PROGRESS.get()) {
            return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
        }
        BlockPos origin = originPos(pos, state);
        boolean neighborIsExpectedPart = anyPart(origin, state.get(FACING),
                (part, partPos) -> partPos.equals(neighborPos));
        if (neighborIsExpectedPart && !neighborState.isOf(this)) {
            return Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (this.locked) {
            return ActionResult.PASS;
        }

        boolean targetOpen = !state.get(OPEN);
        BlockPos origin = originPos(pos, state);
        Direction facing = state.get(FACING);

        // Block the open swing if anything with collision occupies the blocks
        // the leaves would swing into (one block past FACING from each of the
        // 6 side-column parts). Closing is always allowed — the leaves are
        // collapsing back into the frame. Run on BOTH sides so the client
        // doesn't play a hand-swing for a denied interaction; block states of
        // the neighbors are synced so the check gives the same result.
        if (targetOpen && !swingPathClear(world, origin, facing)) {
            // Vanilla pattern (matches DoorBlock.playOpenCloseSound): pass the
            // acting player as `except` on both sides. Client: plays locally
            // for the acting player only (prediction, zero latency). Server:
            // broadcasts to every other tracking client. No double-play.
            world.playSound(player, pos, SoundEvents.BLOCK_WOOD_HIT,
                    SoundCategory.BLOCKS, 0.4f, 0.6f);
            return ActionResult.FAIL;
        }

        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }

        // Start the swing before flipping OPEN so the BE sync packet is queued
        // before the 9 blockstate updates. Client then processes the swing first
        // (swingDir=OPENING/CLOSING) and renders the leaf mid-swing when OPEN
        // flips, avoiding a 1-frame snap to the far-end rest pose.
        if (world.getBlockEntity(origin) instanceof WCBigDoorBlockEntity bde) {
            bde.startSwingAnimation(player, targetOpen);
        }
        forEachPart(origin, facing, (part, partPos) -> {
            BlockState partState = world.getBlockState(partPos);
            if (partState.isOf(this)) {
                world.setBlockState(partPos, partState.with(OPEN, targetOpen), Block.NOTIFY_LISTENERS);
            }
        });
        return ActionResult.CONSUME;
    }

    /**
     * True if every block the leaves will occupy when open (one block past
     * FACING from each side-column part) has an empty collision shape.
     */
    private boolean swingPathClear(World world, BlockPos origin, Direction facing) {
        for (BigDoorPart part : BigDoorPart.values()) {
            if (hingeOuter(part, facing) == null) {
                continue; // gap column (center) has no leaf to swing
            }
            BlockPos partPos = origin.add(part.getOffset(facing));
            BlockPos swingPos = partPos.offset(facing);
            BlockState neighborState = world.getBlockState(swingPos);
            if (neighborState.isOf(this)) {
                continue;
            }
            if (!neighborState.getCollisionShape(world, swingPos).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        if (state.get(PART) != BigDoorPart.BOTTOM_CENTER) {
            return null;
        }
        return new WCBigDoorBlockEntity(pos, state, def.getBlockName());
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient()) {
            return null;
        }
        return (w, pos, s, be) -> {
            if (be instanceof WCBigDoorBlockEntity bde) {
                WCBigDoorBlockEntity.serverTick(w, pos, s, bde);
            }
        };
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    public BlockDefinition getDefinition() {
        return def;
    }

    // Shared geo for all bigdoor variants (one mesh). Per-door texture is
    // resolved from BlockDefinition.textures[0] in resolveTextureLocation.
    private static final Identifier DEFAULT_GEO = WesterosBlocks.id("geo/block/bigdoor.geo.json");
    private static final Identifier DEFAULT_TEXTURE = WesterosBlocks.id("textures/block/doors/bigdoor_test.png");

    public Identifier getGeoLocation() {
        return DEFAULT_GEO;
    }

    public Identifier getTextureLocation() {
        return textureLocation;
    }
}
