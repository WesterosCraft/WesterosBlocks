package com.westerosblocks.block.type;

import com.westerosblocks.block.BlockSettings;
import com.westerosblocks.block.FacingShapes;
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

import java.util.List;

/**
 * Block type {@code cuboid}: a block shaped by the boxes in its definition, which may
 * differ per {@code state}. It can hold water, never hides its neighbours' faces, and
 * with {@code layerSensitive} sits lower on snow, bottom slabs and layers.
 */
public class WbCuboidBlock extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;

    private final BlockDefinition definition;
    private final Traits traits;
    private final boolean layerSensitive;
    private final List<FacingShapes> shapesByState;

    public WbCuboidBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.traits = Traits.of(definition).state().build();
        this.layerSensitive = definition.options().layerSensitive();
        this.shapesByState = FacingShapes.ofStates(definition, Direction.EAST);
        super(properties);
        BlockState state = traits.defaults(defaultBlockState().setValue(WATERLOGGED, false));
        registerDefaultState(layerSensitive ? state.setValue(LAYERS, 8) : state);
    }

    /** Light per state, and the layer offset, on top of the settings every block gets. */
    public static void settings(BlockDefinition definition, Properties properties) {
        BlockSettings.applyStateLight(definition, properties);
        if (definition.options().layerSensitive()) {
            LayerSupport.applyOffset(properties);
        }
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

    /** How far this block goes down into snow or a soft layer under it. */
    protected int snowSinkLayers() {
        return 2;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState()
                .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).is(Fluids.WATER));
        return layerSensitive
                ? state.setValue(LAYERS, LayerSupport.layersFromBelow(context.getLevel(), pos, snowSinkLayers()))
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

    /** The way the shape faces in this state. A plain cuboid has one facing. */
    protected Direction shapeFacing(BlockState state) {
        return Direction.EAST;
    }

    /** Which of the definition's states this block state shows. */
    protected final int stateIndex(BlockState state) {
        return traits.state() == null ? 0 : traits.state().getInternalIndex(state.getValue(traits.state()));
    }

    protected VoxelShape shapeFor(BlockState state) {
        VoxelShape shape = shapesByState.get(stateIndex(state)).get(shapeFacing(state));
        return layerSensitive ? LayerSupport.offsetShape(shape, state) : shape;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                           CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }
}
