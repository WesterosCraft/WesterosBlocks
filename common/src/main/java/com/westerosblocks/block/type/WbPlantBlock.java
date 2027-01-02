package com.westerosblocks.block.type;

import com.westerosblocks.block.BlockSettings;
import com.westerosblocks.block.LayerSupport;
import com.westerosblocks.block.Traits;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block type {@code plant}: a flat crossed picture you can walk through and break at once,
 * such as a flower. It can hold water. With {@code layerSensitive} it carries {@code layers}
 * and its models and outline sit lower on snow, bottom slabs and thin layers.
 */
public class WbPlantBlock extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;

    /** The outline for each {@code layers} value; 8 is a plant on a full block. */
    private static final VoxelShape[] OUTLINES = {
            Shapes.empty(),
            Block.box(2, -14, 2, 14, 2, 14),
            Block.box(2, -12, 2, 14, 4, 14),
            Block.box(2, -10, 2, 14, 6, 14),
            Block.box(2, -8, 2, 14, 8, 14),
            Block.box(2, -6, 2, 14, 10, 14),
            Block.box(2, -4, 2, 14, 12, 14),
            Block.box(2, -2, 2, 14, 13, 14),
            Block.box(2, 0, 2, 14, 13, 14)
    };

    private final BlockDefinition definition;
    private final Traits traits;
    protected final boolean layerSensitive;

    public WbPlantBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.traits = Traits.of(definition).state().build();
        this.layerSensitive = definition.options().layerSensitive();
        super(properties);
        BlockState state = traits.defaults(defaultBlockState().setValue(WATERLOGGED, false));
        registerDefaultState(layerSensitive ? state.setValue(LAYERS, 8) : state);
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noCollision().instabreak();
        BlockSettings.applyStateLight(definition, properties);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
        traits.addTo(builder);
        if (layerSensitive) {
            builder.add(LAYERS);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState()
                .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).is(Fluids.WATER));
        return layerSensitive
                ? state.setValue(LAYERS, LayerSupport.layersFromBelow(context.getLevel(), pos, 2))
                : state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return traits.use(state, level, pos, player);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINES[layerSensitive ? state.getValue(LAYERS) : 8];
    }
}
