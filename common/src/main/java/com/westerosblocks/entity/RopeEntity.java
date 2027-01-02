package com.westerosblocks.entity;

import com.westerosblocks.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.OptionalDouble;

/**
 * A rope or chain hanging between two points, each a block and a place within that block.
 * It sits at the middle of its curve. A player in creative mode can hit it or sneak and use it
 * to remove it, use it with an empty hand to switch between rope and chain, and use it with
 * the rope item to change how tight it is. Saved under the names existing worlds use.
 *
 * <p>The ends are saved as world positions, so the rope also saves where it was and which way
 * it pointed. When an editor pastes or moves it, it reads from those how far it moved and how
 * it was turned, and moves its ends along.
 */
public class RopeEntity extends Entity {
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> END =
            SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> START_X =
            SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Y =
            SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Z =
            SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_X =
            SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_Y =
            SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_Z =
            SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> TENSION =
            SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(RopeEntity.class, EntityDataSerializers.INT);

    /** Ropes are found by their middle, so this covers ropes up to twice as long. */
    public static final double SEARCH_RANGE = 64.0;
    /** How far beside a rope a player may aim, in blocks. */
    private static final double AIM_MARGIN = 0.15;
    /** How far the middle hangs below the straight line, in blocks, for each tension from 0 to 6. */
    private static final double[] SAG = {5.5, 4.0, 3.0, 2.0, 1.0, 0.5, 0.0};
    /** The yaw and pitch every rope keeps: at these, each quarter turn and each flip points a different way. */
    private static final float MARK = 30.0F;

    /** Where this rope was when it was saved; null once {@link #followMove} has used it. */
    private Vec3 savedPosition;
    private float savedYaw;
    private float savedPitch;
    private boolean firstTickDone;

    /** The tightest of the seven tensions, and the one a new rope has. */
    public static final int TIGHTEST = 6;
    private static final String[] TENSION_NAMES = {"Very Saggy", "Somewhat Saggy", "Loose", "Medium",
            "Medium Loose", "Taut", "Very Taut"};

    public RopeEntity(EntityType<? extends RopeEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    public RopeEntity(Level level, BlockPos start, Vec3 startOffset, BlockPos end, Vec3 endOffset) {
        this(ModEntities.ROPE.get(), level);
        entityData.set(START, start.asLong());
        entityData.set(END, end.asLong());
        setOffset(START_X, START_Y, START_Z, startOffset);
        setOffset(END_X, END_Y, END_Z, endOffset);
        moveToMiddle();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(START, 0L);
        builder.define(END, 0L);
        builder.define(START_X, 0.5F);
        builder.define(START_Y, 0.5F);
        builder.define(START_Z, 0.5F);
        builder.define(END_X, 0.5F);
        builder.define(END_Y, 0.5F);
        builder.define(END_Z, 0.5F);
        builder.define(TENSION, TIGHTEST);
        builder.define(VARIANT, 0);
    }

    private void setOffset(EntityDataAccessor<Float> x, EntityDataAccessor<Float> y, EntityDataAccessor<Float> z,
                           Vec3 offset) {
        entityData.set(x, Mth.clamp((float) offset.x, 0.0F, 1.0F));
        entityData.set(y, Mth.clamp((float) offset.y, 0.0F, 1.0F));
        entityData.set(z, Mth.clamp((float) offset.z, 0.0F, 1.0F));
    }

    public BlockPos start() {
        return BlockPos.of(entityData.get(START));
    }

    public BlockPos end() {
        return BlockPos.of(entityData.get(END));
    }

    /** Where the rope starts, in the world. */
    public Vec3 startPoint() {
        return Vec3.atLowerCornerOf(start()).add(entityData.get(START_X), entityData.get(START_Y),
                entityData.get(START_Z));
    }

    /** Where the rope ends, in the world. */
    public Vec3 endPoint() {
        return Vec3.atLowerCornerOf(end()).add(entityData.get(END_X), entityData.get(END_Y), entityData.get(END_Z));
    }

    /** False for a rope that has not been given its two ends. */
    private boolean hasEnds() {
        return !start().equals(BlockPos.ZERO) && !end().equals(BlockPos.ZERO);
    }

    /** How many blocks the middle of the rope hangs below the straight line between its ends. */
    public double sag() {
        return SAG[Mth.clamp(tension(), 0, TIGHTEST)];
    }

    /** The place on the rope's curve at {@code part}, from 0 (start) to 1 (end). */
    public Vec3 pointAt(double part) {
        return startPoint().lerp(endPoint(), part).subtract(0, Math.sin(part * Math.PI) * sag(), 0);
    }

    /** The space the whole rope takes up. */
    public AABB reach() {
        return new AABB(startPoint(), endPoint()).expandTowards(0, -sag(), 0).inflate(0.1);
    }

    /** Puts the rope's own position, and with it the box players click, on the middle of the curve. */
    private void moveToMiddle() {
        if (hasEnds()) {
            setDeltaMovement(Vec3.ZERO);
            setPos(pointAt(0.5));
        }
    }

    /**
     * The height at which a rope crosses the middle of the block at {@code pos}, from 0 (bottom
     * of the block) to 1 (top), or empty when no rope does.
     */
    public static OptionalDouble heightInBlock(Level level, BlockPos pos) {
        double best = 0.5;
        OptionalDouble height = OptionalDouble.empty();
        for (RopeEntity rope : level.getEntitiesOfClass(RopeEntity.class, new AABB(pos).inflate(SEARCH_RANGE),
                RopeEntity::hasEnds)) {
            Vec3 point = rope.pointInColumn(pos);
            if (point == null) {
                continue;
            }
            double distance = point.subtract(Vec3.atCenterOf(pos)).horizontalDistance();
            double y = point.y - pos.getY();
            if (distance <= best && y > 0 && y <= 1) {
                best = distance;
                height = OptionalDouble.of(y);
            }
        }
        return height;
    }

    /** The point on the rope nearest to the middle of the block column of {@code pos}; null when it hangs straight down. */
    private Vec3 pointInColumn(BlockPos pos) {
        Vec3 start = startPoint();
        Vec3 chord = endPoint().subtract(start).multiply(1, 0, 1);
        if (chord.lengthSqr() < 1e-4) {
            return null;
        }
        double part = Vec3.atCenterOf(pos).subtract(start).dot(chord) / chord.lengthSqr();
        return pointAt(Mth.clamp(part, 0, 1));
    }

    /**
     * The block a plant would hang in when placed on the rope a player aims at, or null when
     * none is within {@code reach}. {@code direction} has length 1.
     */
    public static BlockPos aimedBlock(Level level, Vec3 eye, Vec3 direction, double reach) {
        AABB ray = new AABB(eye, eye.add(direction.scale(reach))).inflate(AIM_MARGIN);
        BlockPos found = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (RopeEntity rope : level.getEntitiesOfClass(RopeEntity.class, ray.inflate(SEARCH_RANGE),
                RopeEntity::hasEnds)) {
            if (!rope.reach().intersects(ray)) {
                continue;
            }
            double length = rope.startPoint().distanceTo(rope.endPoint()) + 2 * rope.sag();
            int steps = Math.max(1, Mth.ceil(length / 0.05));
            Vec3 aimed = null;
            double closest = AIM_MARGIN;
            for (int i = 0; i <= steps; i++) {
                Vec3 point = rope.pointAt((double) i / steps);
                double along = point.subtract(eye).dot(direction);
                if (along < 0 || along > reach) {
                    continue;
                }
                double off = point.distanceTo(eye.add(direction.scale(along)));
                if (off < closest) {
                    closest = off;
                    aimed = point;
                }
            }
            if (aimed == null || aimed.distanceTo(eye) >= nearest) {
                continue;
            }
            BlockPos column = BlockPos.containing(aimed);
            Vec3 hang = rope.pointInColumn(column);
            if (hang == null || hang.subtract(Vec3.atCenterOf(column)).horizontalDistance() > 0.5) {
                continue;
            }
            nearest = aimed.distanceTo(eye);
            // A rope along the top face of a block hangs its plant in that block
            found = new BlockPos(column.getX(), Mth.ceil(hang.y) - 1, column.getZ());
        }
        return found;
    }

    /** How tight the rope is, from 0 (sagging most) to {@link #TIGHTEST}. */
    public int tension() {
        return entityData.get(TENSION);
    }

    public void cycleTension() {
        entityData.set(TENSION, (tension() + 1) % (TIGHTEST + 1));
        moveToMiddle();
    }

    public String tensionName() {
        return TENSION_NAMES[Mth.clamp(tension(), 0, TIGHTEST)];
    }

    /** 0 for rope, 1 for chain. */
    public int variant() {
        return entityData.get(VARIANT);
    }

    public void cycleVariant() {
        entityData.set(VARIANT, (variant() + 1) % 2);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            if (!hasEnds()) {
                discard();
                return;
            }
            followMove();
        }
        if (!firstTickDone || tickCount % 20 == 0) {
            firstTickDone = true;
            moveToMiddle();
        }
    }

    /**
     * Moves the ends with a rope that was pasted or moved since it was saved: by as many blocks
     * as it moved, and turned or flipped the way its yaw and pitch were. Ropes saved before the
     * saved position existed are left where they are.
     */
    private void followMove() {
        Vec3 saved = savedPosition;
        if (saved == null) {
            setRot(MARK, MARK);
            return;
        }
        savedPosition = null;
        Vec3 now = position();
        double[] turn = turnBetween(calculateViewVector(savedPitch, savedYaw), getLookAngle());
        setRot(MARK, MARK);
        if (turn == null) {
            Vec3 moved = now.subtract(saved);
            BlockPos shift = new BlockPos((int) Math.round(moved.x), (int) Math.round(moved.y),
                    (int) Math.round(moved.z));
            if (!shift.equals(BlockPos.ZERO)) {
                entityData.set(START, start().offset(shift).asLong());
                entityData.set(END, end().offset(shift).asLong());
            }
            return;
        }
        Vec3 start = startPoint();
        Vec3 end = endPoint();
        BlockPos startBlock = BlockPos.containing(turned(turn, Vec3.atCenterOf(start()).subtract(saved)).add(now));
        BlockPos endBlock = BlockPos.containing(turned(turn, Vec3.atCenterOf(end()).subtract(saved)).add(now));
        entityData.set(START, startBlock.asLong());
        setOffset(START_X, START_Y, START_Z,
                turned(turn, start.subtract(saved)).add(now).subtract(Vec3.atLowerCornerOf(startBlock)));
        entityData.set(END, endBlock.asLong());
        setOffset(END_X, END_Y, END_Z,
                turned(turn, end.subtract(saved)).add(now).subtract(Vec3.atLowerCornerOf(endBlock)));
    }

    /**
     * The turn that takes direction {@code from} to {@code to}, as {xx, xz, zx, zz, yy}, or null
     * when they are the same. Tries quarter turns with and without a flip, then any other angle.
     */
    private static double[] turnBetween(Vec3 from, Vec3 to) {
        if (from.distanceTo(to) < 0.01) {
            return null;
        }
        int[][] quarters = {{1, 0, 0, 1}, {0, -1, 1, 0}, {-1, 0, 0, -1}, {0, 1, -1, 0},
                {-1, 0, 0, 1}, {1, 0, 0, -1}, {0, 1, 1, 0}, {0, -1, -1, 0}};
        for (int y = 1; y >= -1; y -= 2) {
            for (int[] quarter : quarters) {
                double[] turn = {quarter[0], quarter[1], quarter[2], quarter[3], y};
                if (turned(turn, from).distanceTo(to) < 0.01) {
                    return turn;
                }
            }
        }
        double angle = Math.atan2(to.z, to.x) - Math.atan2(from.z, from.x);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new double[] {cos, -sin, sin, cos, 1};
    }

    private static Vec3 turned(double[] turn, Vec3 v) {
        return new Vec3(turn[0] * v.x + turn[1] * v.z, turn[4] * v.y, turn[2] * v.x + turn[3] * v.z);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (level().isClientSide()) {
            moveToMiddle();
        }
    }

    @Override
    protected AABB makeBoundingBox(Vec3 position) {
        if (hasEnds()) {
            Vec3 middle = pointAt(0.5);
            return new AABB(middle, middle).inflate(0.25);
        }
        return super.makeBoundingBox(position);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof Player player && player.isCreative()) {
            discard();
            return true;
        }
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND || !player.isCreative()) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        // Any other item, such as a plant to hang, is used as if the rope were not there
        if (!player.isShiftKeyDown() && !held.isEmpty() && !held.is(ModItems.ROPE.get())) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            discard();
        } else if (held.isEmpty()) {
            cycleVariant();
            player.sendOverlayMessage(Component.literal("Rope style: " + (variant() == 1 ? "Chain" : "Rope")));
        } else {
            cycleTension();
            player.sendOverlayMessage(Component.literal("Rope Tension: " + tensionName()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putDouble("SavedX", getX());
        output.putDouble("SavedY", getY());
        output.putDouble("SavedZ", getZ());
        output.putFloat("SavedYaw", getYRot());
        output.putFloat("SavedPitch", getXRot());
        output.putLong("Start", entityData.get(START));
        output.putLong("End", entityData.get(END));
        output.putFloat("SOx", entityData.get(START_X));
        output.putFloat("SOy", entityData.get(START_Y));
        output.putFloat("SOz", entityData.get(START_Z));
        output.putFloat("EOx", entityData.get(END_X));
        output.putFloat("EOy", entityData.get(END_Y));
        output.putFloat("EOz", entityData.get(END_Z));
        output.putInt("TensionLevel", entityData.get(TENSION));
        output.putInt("Variant", entityData.get(VARIANT));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        double savedX = input.getDoubleOr("SavedX", Double.NaN);
        savedPosition = Double.isNaN(savedX) ? null
                : new Vec3(savedX, input.getDoubleOr("SavedY", 0), input.getDoubleOr("SavedZ", 0));
        savedYaw = input.getFloatOr("SavedYaw", 0);
        savedPitch = input.getFloatOr("SavedPitch", 0);
        entityData.set(START, input.getLongOr("Start", entityData.get(START)));
        entityData.set(END, input.getLongOr("End", entityData.get(END)));
        entityData.set(START_X, input.getFloatOr("SOx", entityData.get(START_X)));
        entityData.set(START_Y, input.getFloatOr("SOy", entityData.get(START_Y)));
        entityData.set(START_Z, input.getFloatOr("SOz", entityData.get(START_Z)));
        entityData.set(END_X, input.getFloatOr("EOx", entityData.get(END_X)));
        entityData.set(END_Y, input.getFloatOr("EOy", entityData.get(END_Y)));
        entityData.set(END_Z, input.getFloatOr("EOz", entityData.get(END_Z)));
        entityData.set(TENSION, input.getIntOr("TensionLevel", entityData.get(TENSION)));
        entityData.set(VARIANT, input.getIntOr("Variant", entityData.get(VARIANT)));
    }
}
