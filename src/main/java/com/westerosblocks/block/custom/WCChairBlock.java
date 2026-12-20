package com.westerosblocks.block.custom;

import com.westerosblocks.block.BlockSettingsFactory;
import com.google.common.collect.ImmutableMap;
import com.westerosblocks.entity.ModEntities;
import com.westerosblocks.entity.custom.ChairEntity;
import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.List;
import java.util.Map;

import com.westerosblocks.data.BlockDefinition;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;

public class WCChairBlock extends Block implements WCBlockDef {
    protected BlockDefinition def;

    public static final IntProperty ROTATION = net.minecraft.state.property.Properties.ROTATION;
    public static final net.minecraft.state.property.BooleanProperty WATERLOGGED = net.minecraft.state.property.Properties.WATERLOGGED;
    private static final VoxelShape CHAIR_SHAPE = Block.createCuboidShape(2, 0, 2, 14, 18, 14);

    private final Map<BlockState, VoxelShape> shapeByIndex;

    public WCChairBlock(AbstractBlock.Settings settings, BlockDefinition def) {
        super(settings);
        this.def = def;

        setDefaultState(getDefaultState().with(ROTATION, 0).with(WATERLOGGED, false));

        this.shapeByIndex = this.makeShapes();
    }

    public static class Factory extends BlockFactory {
        @Override
        public Block buildBlockClass(BlockDefinition definition) {
            // Handle null definition for manual block creation
            AbstractBlock.Settings settings = definition != null
                    ? BlockSettingsFactory.makeSettings(definition)
                    : AbstractBlock.Settings.create();

            return new WCChairBlock(settings, definition);
        }
    }

    private Map<BlockState, VoxelShape> makeShapes() {
        ImmutableMap.Builder<BlockState, VoxelShape> builder = ImmutableMap.builder();

        for (boolean w : new boolean[]{false, true}) for (int rotation = 0; rotation < 16; rotation++) {
            VoxelShape shape = CHAIR_SHAPE;

            BlockState state = this.getDefaultState()
                    .with(ROTATION, rotation).with(WATERLOGGED, w);

            builder.put(state, shape);
        }

        return builder.build();
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient()) {
            Entity entity = null;
            List<ChairEntity> entities = world.getEntitiesByType(ModEntities.CHAIR, new Box(pos), chair -> true);
            if (entities.isEmpty()) {
                entity = ModEntities.CHAIR.spawn((ServerWorld) world, pos, SpawnReason.TRIGGERED);
            } else {
                entity = entities.get(0);
            }

            player.startRiding(entity);
        }

        return ActionResult.SUCCESS;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(ROTATION, WATERLOGGED);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        int rotation = MathHelper.floor((double) (ctx.getPlayerYaw() * 8.0F / 360.0F) + 0.5D) & 7;

        return this.getDefaultState().with(ROTATION, rotation * 2);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return this.shapeByIndex.get(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return this.shapeByIndex.get(state);
    }

    public BlockDefinition getDefinition() {
        return def;
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(ROTATION, rotation.rotate(state.get(ROTATION), 16));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.with(ROTATION, mirror.mirror(state.get(ROTATION), 16));
    }
}
