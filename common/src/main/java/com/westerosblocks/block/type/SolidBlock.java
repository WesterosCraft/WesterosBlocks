package com.westerosblocks.block.type;

import com.westerosblocks.block.BlockSettings;
import com.westerosblocks.block.CreativeToggle;
import com.westerosblocks.block.StateProperty;
import com.westerosblocks.block.WbProperties;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block type {@code solid}: a full block. A definition can give it a {@code state} property,
 * a {@code connectstate} counter and a {@code symmetrical} flag, and can mark it non-opaque
 * (windows, arrow slits) so that light and sight pass through.
 */
public class SolidBlock extends Block {
    private final BlockDefinition definition;
    private final StateProperty stateProperty;
    private final VoxelShape shape;

    public SolidBlock(BlockDefinition definition, Properties properties) {
        // Set before super(): the Block constructor builds the state definition from these.
        this.definition = definition;
        this.stateProperty = definition.stateIds().isEmpty() ? null : new StateProperty(definition.stateIds());
        this.shape = BlockSettings.collisionShape(definition);
        super(properties);

        BlockState state = defaultBlockState();
        if (definition.options().connectstate()) {
            state = state.setValue(WbProperties.CONNECTSTATE, 0);
        }
        if (definition.options().symmetrical()) {
            state = state.setValue(WbProperties.SYMMETRICAL, true);
        }
        if (stateProperty != null) {
            state = state.setValue(stateProperty, stateProperty.defaultValue());
        }
        registerDefaultState(state);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        if (definition.options().connectstate()) {
            builder.add(WbProperties.CONNECTSTATE);
        }
        if (definition.options().symmetrical()) {
            builder.add(WbProperties.SYMMETRICAL);
        }
        if (stateProperty != null) {
            builder.add(stateProperty);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return definition.options().toggleOnUse()
                ? CreativeToggle.cycle(state, level, pos, player, stateProperty)
                : InteractionResult.PASS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                           CollisionContext context) {
        return shape;
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return shape;
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return definition.nonOpaque() ? Shapes.empty() : shape;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return definition.nonOpaque() ? Shapes.empty() : Shapes.block();
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState neighbor, Direction direction) {
        return definition.nonOpaque() && (neighbor.is(this) || super.skipRendering(state, neighbor, direction));
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        Integer opacity = definition.lightOpacity();
        return opacity != null && opacity == 0 ? 1.0F : 0.2F;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return definition.nonOpaque();
    }
}
