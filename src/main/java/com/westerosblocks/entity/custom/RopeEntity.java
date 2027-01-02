package com.westerosblocks.entity.custom;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.entity.ModEntities;
import com.westerosblocks.item.ModItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.OptionalDouble;

public class RopeEntity extends Entity {
    /** Ropes are found by their middle, so this covers ropes up to twice as long. */
    public static final double SEARCH_RANGE = 64.0;
    private static final String SAVED_X = "SavedX";
    private static final String SAVED_Y = "SavedY";
    private static final String SAVED_Z = "SavedZ";
    private static final String SAVED_YAW = "SavedYaw";
    private static final String SAVED_PITCH = "SavedPitch";
    /** How far beside a rope a player may aim, in blocks. */
    private static final double AIM_MARGIN = 0.15;

    private static final TrackedData<Long> START_POS;
    private static final TrackedData<Long> END_POS;
    private static final TrackedData<Float> START_OFFSET_X;
    private static final TrackedData<Float> START_OFFSET_Y;
    private static final TrackedData<Float> START_OFFSET_Z;
    private static final TrackedData<Float> END_OFFSET_X;
    private static final TrackedData<Float> END_OFFSET_Y;
    private static final TrackedData<Float> END_OFFSET_Z;
    private static final TrackedData<Integer> TENSION_LEVEL;
    private static final TrackedData<Integer> VARIANT;

    /** Where this rope was when it was saved; null once {@link #followMove} has used it. */
    private Vec3d savedPos;
    private float savedYaw;
    private float savedPitch;
    private boolean firstTickDone;

    public RopeEntity(EntityType<? extends RopeEntity> type, World world) {
        super(type, world);
    }

    public RopeEntity(World world, BlockPos start, Vec3d startOffset, BlockPos end, Vec3d endOffset) {
        this(ModEntities.ROPE_ENTITY, world);
        this.setStart(start);
        this.setEnd(end);
        this.setStartOffset(startOffset);
        this.setEndOffset(endOffset);
        this.setTensionLevel(6);
        this.moveToMiddle();
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(START_POS, BlockPos.ORIGIN.asLong());
        builder.add(END_POS, BlockPos.ORIGIN.asLong());
        builder.add(START_OFFSET_X, 0.5f);
        builder.add(START_OFFSET_Y, 0.5f);
        builder.add(START_OFFSET_Z, 0.5f);
        builder.add(END_OFFSET_X, 0.5f);
        builder.add(END_OFFSET_Y, 0.5f);
        builder.add(END_OFFSET_Z, 0.5f);
        builder.add(TENSION_LEVEL, 6);
        builder.add(VARIANT, 0);
    }

    @Override
    public boolean damage(net.minecraft.entity.damage.DamageSource source, float amount) {
        if (this.getWorld().isClient) return true;
        if (source.getAttacker() instanceof net.minecraft.entity.player.PlayerEntity player) {
            if (!player.isCreative()) return false;
            this.discard();
            return true;
        }

        return false;
    }

    @Override
    public void tick() {
        super.tick();
        World world = this.getWorld();
        if (!world.isClient) {
            if (!this.hasBothEnds()) {
                this.discard();
                return;
            }
            this.followMove();
        }
        if (this.firstTickDone && this.age % 20 != 0) return;
        this.firstTickDone = true;
        this.moveToMiddle();
        if (!world.isClient && !isUnsupportedAllowed()
                && world.isChunkLoaded(this.getStart()) && world.isChunkLoaded(this.getEnd())
                && (world.getBlockState(this.getStart()).isAir() || world.getBlockState(this.getEnd()).isAir())) {
            this.discard();
        }
    }

    /** True when ropes may hang from blocks that are no longer there. */
    public static boolean isUnsupportedAllowed() {
        return WesterosBlocks.CONFIG != null && WesterosBlocks.CONFIG.allowRopeUnsupported;
    }

    private boolean hasBothEnds() {
        return !this.getStart().equals(BlockPos.ORIGIN) && !this.getEnd().equals(BlockPos.ORIGIN);
    }

    /**
     * The ends are saved as world positions, so a rope that is pasted or moved (WorldEdit, a plot
     * move) still names the old place. Moves the ends with the rope: by as many blocks as it moved
     * since it was saved, and turned or flipped the way its yaw and pitch were. Ropes saved before
     * {@link #SAVED_X} existed are left where they are.
     */
    private void followMove() {
        Vec3d saved = this.savedPos;
        if (saved == null) {
            this.markDirection();
            return;
        }
        this.savedPos = null;
        Vec3d now = this.getPos();
        double[] turn = findTurn(getRotationVector(this.savedPitch, this.savedYaw), this.getRotationVector());
        this.markDirection();
        if (turn == null) {
            Vec3d moved = now.subtract(saved);
            BlockPos shift = new BlockPos((int) Math.round(moved.x), (int) Math.round(moved.y), (int) Math.round(moved.z));
            if (!shift.equals(BlockPos.ORIGIN)) {
                this.setStart(this.getStart().add(shift));
                this.setEnd(this.getEnd().add(shift));
            }
            return;
        }
        Vec3d start = this.getStartWorldPoint();
        Vec3d end = this.getEndWorldPoint();
        BlockPos startBlock = BlockPos.ofFloored(turn(turn, Vec3d.ofCenter(this.getStart()).subtract(saved)).add(now));
        BlockPos endBlock = BlockPos.ofFloored(turn(turn, Vec3d.ofCenter(this.getEnd()).subtract(saved)).add(now));
        this.setStart(startBlock);
        this.setStartOffset(turn(turn, start.subtract(saved)).add(now).subtract(Vec3d.of(startBlock)));
        this.setEnd(endBlock);
        this.setEndOffset(turn(turn, end.subtract(saved)).add(now).subtract(Vec3d.of(endBlock)));
    }

    /**
     * A rope has no front, but editors turn the yaw and pitch of what they paste. At these angles
     * every quarter turn and every flip gives a different direction, so it can be read back.
     */
    private void markDirection() {
        this.setRotation(30.0F, 30.0F);
    }

    /**
     * The turn that takes direction {@code from} to {@code to}, as {xx, xz, zx, zz, yy}, or null
     * when they are the same. Tries quarter turns with and without a flip, then any other angle.
     */
    private static double[] findTurn(Vec3d from, Vec3d to) {
        if (from.distanceTo(to) < 0.01) return null;
        int[][] quarters = {{1, 0, 0, 1}, {0, -1, 1, 0}, {-1, 0, 0, -1}, {0, 1, -1, 0},
                {-1, 0, 0, 1}, {1, 0, 0, -1}, {0, 1, 1, 0}, {0, -1, -1, 0}};
        for (int y = 1; y >= -1; y -= 2) {
            for (int[] q : quarters) {
                double[] turn = {q[0], q[1], q[2], q[3], y};
                if (turn(turn, from).distanceTo(to) < 0.01) return turn;
            }
        }
        double angle = Math.atan2(to.z, to.x) - Math.atan2(from.z, from.x);
        double cos = Math.cos(angle), sin = Math.sin(angle);
        return new double[]{cos, -sin, sin, cos, 1};
    }

    private static Vec3d turn(double[] m, Vec3d v) {
        return new Vec3d(m[0] * v.x + m[1] * v.z, m[4] * v.y, m[2] * v.x + m[3] * v.z);
    }

    /** Puts the rope's own position, and with it the box players click, on the middle of the curve. */
    private void moveToMiddle() {
        if (!this.hasBothEnds()) return;
        this.setVelocity(Vec3d.ZERO);
        this.setPosition(this.getPointAt(0.5));
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (this.getWorld().isClient) this.moveToMiddle();
    }

    @Override
    protected Box calculateBoundingBox() {
        if (!this.hasBothEnds()) return super.calculateBoundingBox();
        Vec3d middle = this.getPointAt(0.5);
        return new Box(middle, middle).expand(0.25);
    }

    /** The space the whole rope takes up, so it is only drawn when some of it is on screen. */
    @Override
    public Box getVisibilityBoundingBox() {
        if (!this.hasBothEnds()) return super.getVisibilityBoundingBox();
        return new Box(this.getStartWorldPoint(), this.getEndWorldPoint()).stretch(0, -this.getSag(), 0).expand(0.1);
    }

    /** How many blocks the middle of the rope hangs below the straight line between its ends. */
    public double getSag() {
        return switch (this.getTensionLevel()) {
            case 0 -> 5.5;
            case 1 -> 4.0;
            case 2 -> 3.0;
            case 3 -> 2.0;
            case 4 -> 1.0;
            case 5 -> 0.5;
            default -> 0.0;
        };
    }

    /** The world position on the rope's curve at {@code t}, from 0 (start) to 1 (end). */
    public Vec3d getPointAt(double t) {
        return this.getStartWorldPoint().lerp(this.getEndWorldPoint(), t)
                .subtract(0, Math.sin(t * Math.PI) * this.getSag(), 0);
    }

    /**
     * The height at which a rope crosses the middle of the block at {@code pos}, from 0 (bottom of
     * the block) to 1 (top), or empty when no rope does.
     */
    public static OptionalDouble findHeightInBlock(World world, BlockPos pos) {
        Box search = new Box(pos).expand(SEARCH_RANGE);
        double best = 0.5;
        OptionalDouble height = OptionalDouble.empty();
        for (RopeEntity rope : world.getEntitiesByClass(RopeEntity.class, search, RopeEntity::hasBothEnds)) {
            Vec3d point = rope.getPointInColumn(pos);
            if (point == null) continue;
            double distance = point.subtract(Vec3d.ofCenter(pos)).horizontalLength();
            double y = point.y - pos.getY();
            if (distance <= best && y > 0 && y <= 1) {
                best = distance;
                height = OptionalDouble.of(y);
            }
        }
        return height;
    }

    /** The point on the rope nearest to the middle of the block column of {@code pos}; null when it hangs straight down. */
    private Vec3d getPointInColumn(BlockPos pos) {
        Vec3d start = this.getStartWorldPoint();
        Vec3d chord = this.getEndWorldPoint().subtract(start).multiply(1, 0, 1);
        if (chord.lengthSquared() < 1e-4) return null;
        double t = Vec3d.ofCenter(pos).subtract(start).dotProduct(chord) / chord.lengthSquared();
        return this.getPointAt(MathHelper.clamp(t, 0, 1));
    }

    /**
     * The block a plant would hang in when placed on the rope a player aims at, or null when none
     * is within {@code reach}. {@code direction} has length 1.
     */
    public static BlockPos findAimedBlock(World world, Vec3d eye, Vec3d direction, double reach) {
        Box ray = new Box(eye, eye.add(direction.multiply(reach))).expand(AIM_MARGIN);
        BlockPos found = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (RopeEntity rope : world.getEntitiesByClass(RopeEntity.class, ray.expand(SEARCH_RANGE), RopeEntity::hasBothEnds)) {
            if (!rope.getVisibilityBoundingBox().intersects(ray)) continue;
            double length = rope.getStartWorldPoint().distanceTo(rope.getEndWorldPoint()) + 2 * rope.getSag();
            int steps = Math.max(1, MathHelper.ceil(length / 0.05));
            Vec3d aimed = null;
            double closest = AIM_MARGIN;
            for (int i = 0; i <= steps; i++) {
                Vec3d point = rope.getPointAt((double) i / steps);
                double along = point.subtract(eye).dotProduct(direction);
                if (along < 0 || along > reach) continue;
                double off = point.distanceTo(eye.add(direction.multiply(along)));
                if (off < closest) {
                    closest = off;
                    aimed = point;
                }
            }
            if (aimed == null || aimed.distanceTo(eye) >= nearest) continue;
            BlockPos column = BlockPos.ofFloored(aimed);
            Vec3d hang = rope.getPointInColumn(column);
            if (hang == null || hang.subtract(Vec3d.ofCenter(column)).horizontalLength() > 0.5) continue;
            nearest = aimed.distanceTo(eye);
            // A rope along the top face of a block hangs its plant in that block
            found = new BlockPos(column.getX(), MathHelper.ceil(hang.y) - 1, column.getZ());
        }
        return found;
    }

    public void setStart(BlockPos pos) {
        this.getDataTracker().set(START_POS, pos.asLong());
    }

    public BlockPos getStart() {
        return BlockPos.fromLong(this.getDataTracker().get(START_POS));
    }

    public void setEnd(BlockPos pos) {
        this.getDataTracker().set(END_POS, pos.asLong());
    }

    public BlockPos getEnd() {
        return BlockPos.fromLong(this.getDataTracker().get(END_POS));
    }

    public Vec3d getStartOffset() {
        var data = this.getDataTracker();
        return new Vec3d(
                data.get(START_OFFSET_X),
                data.get(START_OFFSET_Y),
                data.get(START_OFFSET_Z));
    }

    public void setStartOffset(Vec3d offset) {
        var data = this.getDataTracker();
        data.set(START_OFFSET_X, MathHelper.clamp((float) offset.x, 0.0f, 1.0f));
        data.set(START_OFFSET_Y, MathHelper.clamp((float) offset.y, 0.0f, 1.0f));
        data.set(START_OFFSET_Z, MathHelper.clamp((float) offset.z, 0.0f, 1.0f));
    }

    public Vec3d getEndOffset() {
        var data = this.getDataTracker();
        return new Vec3d(
                data.get(END_OFFSET_X),
                data.get(END_OFFSET_Y),
                data.get(END_OFFSET_Z));
    }

    public void setEndOffset(Vec3d offset) {
        var data = this.getDataTracker();
        data.set(END_OFFSET_X, MathHelper.clamp((float) offset.x, 0.0f, 1.0f));
        data.set(END_OFFSET_Y, MathHelper.clamp((float) offset.y, 0.0f, 1.0f));
        data.set(END_OFFSET_Z, MathHelper.clamp((float) offset.z, 0.0f, 1.0f));
    }

    public Vec3d getStartWorldPoint() {
        BlockPos pos = this.getStart();
        Vec3d offset = this.getStartOffset();
        return new Vec3d(pos.getX() + offset.x, pos.getY() + offset.y, pos.getZ() + offset.z);
    }

    public Vec3d getEndWorldPoint() {
        BlockPos pos = this.getEnd();
        Vec3d offset = this.getEndOffset();
        return new Vec3d(pos.getX() + offset.x, pos.getY() + offset.y, pos.getZ() + offset.z);
    }

    public int getTensionLevel() {
        return this.getDataTracker().get(TENSION_LEVEL);
    }

    public void setTensionLevel(int level) {
        this.getDataTracker().set(TENSION_LEVEL, MathHelper.clamp(level, 0, 6));
        this.moveToMiddle();
    }

    public void cycleTensionLevel() {
        this.setTensionLevel((this.getTensionLevel() + 1) % 7);
    }

    public String getTensionName() {
        return switch (this.getTensionLevel()) {
            case 0 -> "Very Saggy";
            case 1 -> "Somewhat Saggy";
            case 2 -> "Loose";
            case 3 -> "Medium";
            case 4 -> "Medium Loose";
            case 5 -> "Taut";
            default -> "Very Taut";
        };
    }

    public int getVariant() {
        return this.getDataTracker().get(VARIANT);
    }

    public void setVariant(int variant) {
        this.getDataTracker().set(VARIANT, variant);
    }

    public void cycleVariant() {
        this.setVariant((this.getVariant() + 1) % 2);
    }

    @Override
    public boolean canHit() {
        return true;
    }

    @Override
    public boolean shouldRender(double cameraX, double cameraY, double cameraZ) {
        return true;
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || !player.isCreative()) return ActionResult.PASS;
        ItemStack held = player.getStackInHand(hand);
        if (!player.isSneaking() && !held.isEmpty() && !held.isOf(ModItems.ROPE)) return ActionResult.PASS;
        if (this.getWorld().isClient) return ActionResult.SUCCESS;
        if (player.isSneaking()) {
            this.discard();
            return ActionResult.SUCCESS;
        }
        if (player.getStackInHand(hand).isEmpty()) {
            this.cycleVariant();
            player.sendMessage(
                    Text.literal("Rope style: " + (this.getVariant() == 1 ? "Chain" : "Rope")),
                    true);
            return ActionResult.SUCCESS;
        }
        if (player.getStackInHand(hand).isOf(ModItems.ROPE)) {
            this.cycleTensionLevel();
            player.sendMessage(
                    Text.literal("Rope Tension: " + this.getTensionName()),
                    true);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putDouble(SAVED_X, this.getX());
        nbt.putDouble(SAVED_Y, this.getY());
        nbt.putDouble(SAVED_Z, this.getZ());
        nbt.putFloat(SAVED_YAW, this.getYaw());
        nbt.putFloat(SAVED_PITCH, this.getPitch());
        nbt.putLong("Start", this.getDataTracker().get(START_POS));
        nbt.putLong("End", this.getDataTracker().get(END_POS));
        nbt.putFloat("SOx", this.getDataTracker().get(START_OFFSET_X));
        nbt.putFloat("SOy", this.getDataTracker().get(START_OFFSET_Y));
        nbt.putFloat("SOz", this.getDataTracker().get(START_OFFSET_Z));
        nbt.putFloat("EOx", this.getDataTracker().get(END_OFFSET_X));
        nbt.putFloat("EOy", this.getDataTracker().get(END_OFFSET_Y));
        nbt.putFloat("EOz", this.getDataTracker().get(END_OFFSET_Z));
        nbt.putInt("TensionLevel", this.getDataTracker().get(TENSION_LEVEL));
        nbt.putInt("Variant", this.getDataTracker().get(VARIANT));
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.savedPos = nbt.contains(SAVED_X)
                ? new Vec3d(nbt.getDouble(SAVED_X), nbt.getDouble(SAVED_Y), nbt.getDouble(SAVED_Z))
                : null;
        this.savedYaw = nbt.getFloat(SAVED_YAW);
        this.savedPitch = nbt.getFloat(SAVED_PITCH);
        if (nbt.contains("Start")) this.getDataTracker().set(START_POS, nbt.getLong("Start"));
        if (nbt.contains("End")) this.getDataTracker().set(END_POS, nbt.getLong("End"));
        if (nbt.contains("SOx")) this.getDataTracker().set(START_OFFSET_X, nbt.getFloat("SOx"));
        if (nbt.contains("SOy")) this.getDataTracker().set(START_OFFSET_Y, nbt.getFloat("SOy"));
        if (nbt.contains("SOz")) this.getDataTracker().set(START_OFFSET_Z, nbt.getFloat("SOz"));
        if (nbt.contains("EOx")) this.getDataTracker().set(END_OFFSET_X, nbt.getFloat("EOx"));
        if (nbt.contains("EOy")) this.getDataTracker().set(END_OFFSET_Y, nbt.getFloat("EOy"));
        if (nbt.contains("EOz")) this.getDataTracker().set(END_OFFSET_Z, nbt.getFloat("EOz"));
        if (nbt.contains("TensionLevel")) this.getDataTracker().set(TENSION_LEVEL, nbt.getInt("TensionLevel"));
        if (nbt.contains("Variant")) this.getDataTracker().set(VARIANT, nbt.getInt("Variant"));
    }

    static {
        START_POS = DataTracker.registerData(RopeEntity.class, TrackedDataHandlerRegistry.LONG);
        END_POS = DataTracker.registerData(RopeEntity.class, TrackedDataHandlerRegistry.LONG);
        START_OFFSET_X = DataTracker.registerData(RopeEntity.class, TrackedDataHandlerRegistry.FLOAT);
        START_OFFSET_Y = DataTracker.registerData(RopeEntity.class, TrackedDataHandlerRegistry.FLOAT);
        START_OFFSET_Z = DataTracker.registerData(RopeEntity.class, TrackedDataHandlerRegistry.FLOAT);
        END_OFFSET_X = DataTracker.registerData(RopeEntity.class, TrackedDataHandlerRegistry.FLOAT);
        END_OFFSET_Y = DataTracker.registerData(RopeEntity.class, TrackedDataHandlerRegistry.FLOAT);
        END_OFFSET_Z = DataTracker.registerData(RopeEntity.class, TrackedDataHandlerRegistry.FLOAT);
        TENSION_LEVEL = DataTracker.registerData(RopeEntity.class, TrackedDataHandlerRegistry.INTEGER);
        VARIANT = DataTracker.registerData(RopeEntity.class, TrackedDataHandlerRegistry.INTEGER);
    }
}
