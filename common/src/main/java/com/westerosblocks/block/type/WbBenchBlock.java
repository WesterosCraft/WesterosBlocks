package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block type {@code bench}: a bench that joins into a row like a table and that a player sits
 * on by using it. Sneaking and using it with an empty hand slides it left, to the middle or
 * right ({@code offset}).
 */
public class WbBenchBlock extends WbTableBlock {
    /** Where the bench sits across its block. */
    public enum Offset implements StringRepresentable {
        LEFT("left"), MIDDLE("middle"), RIGHT("right");

        private final String name;

        Offset(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Offset> OFFSET = EnumProperty.create("offset", Offset.class);
    private static final VoxelShape NORTH_SOUTH = Block.box(1, 6, 3, 15, 8, 13);
    private static final VoxelShape EAST_WEST = Block.box(3, 6, 1, 13, 8, 15);

    public WbBenchBlock(BlockDefinition definition, Properties properties) {
        super(definition, properties);
        registerDefaultState(defaultBlockState().setValue(OFFSET, Offset.MIDDLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OFFSET);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.cycle(OFFSET), Block.UPDATE_ALL);
            }
            return InteractionResult.SUCCESS;
        }
        return SeatEntity.sit(level, pos, player);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST;
    }
}
