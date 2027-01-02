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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A rope or chain hanging between two points, each a block and a place within that block.
 * It sits at the middle of the two. A player in creative mode can hit it or sneak and use it
 * to remove it, use it with an empty hand to switch between rope and chain, and use it with
 * the rope item to change how tight it is. Saved under the names existing worlds use.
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
        setPos(Vec3.atCenterOf(start));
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

    /** How tight the rope is, from 0 (sagging most) to {@link #TIGHTEST}. */
    public int tension() {
        return entityData.get(TENSION);
    }

    public void cycleTension() {
        entityData.set(TENSION, (tension() + 1) % (TIGHTEST + 1));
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
        if (hasEnds()) {
            if (tickCount % 20 == 0) {
                setPos(startPoint().add(endPoint()).scale(0.5));
                setDeltaMovement(Vec3.ZERO);
            }
        } else if (!level().isClientSide() && tickCount >= 10) {
            discard();
        }
    }

    @Override
    protected AABB makeBoundingBox(Vec3 position) {
        if (hasEnds()) {
            Vec3 middle = startPoint().add(endPoint()).scale(0.5);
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
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!player.isCreative()) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            discard();
        } else if (player.getItemInHand(hand).isEmpty()) {
            cycleVariant();
            player.sendOverlayMessage(Component.literal("Rope Variant: " + variant()));
        } else if (player.getItemInHand(hand).is(ModItems.ROPE.get())) {
            cycleTension();
            player.sendOverlayMessage(Component.literal("Rope Tension: " + tensionName()));
        } else {
            return InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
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
