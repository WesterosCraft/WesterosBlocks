package com.westerosblocks.block;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * The optional properties a definition can switch on for a block, whatever its type:
 * {@code state}, {@code connectstate}, {@code unconnect} and {@code symmetrical}. Each
 * block type asks for the ones it supports; a trait is present only when the type supports
 * it and the definition turns it on.
 *
 * <p>A block class assigns its traits to a field before calling {@code super(...)}, because
 * the {@link Block} constructor builds the state definition and needs them by then.
 */
public final class Traits {
    private final StateProperty state;
    private final boolean connectstate;
    private final boolean unconnect;
    private final boolean unconnectDefault;
    private final boolean symmetrical;
    private final boolean toggleOnUse;
    private final boolean toggleConnectstate;

    private Traits(Builder builder) {
        this.state = builder.state;
        this.connectstate = builder.connectstate;
        this.unconnect = builder.unconnect;
        this.unconnectDefault = builder.unconnectDefault;
        this.symmetrical = builder.symmetrical;
        this.toggleOnUse = builder.definition.options().toggleOnUse();
        this.toggleConnectstate = builder.toggleConnectstate;
    }

    public static Builder of(BlockDefinition definition) {
        return new Builder(definition);
    }

    public static final class Builder {
        private final BlockDefinition definition;
        private StateProperty state;
        private boolean connectstate;
        private boolean unconnect;
        private boolean unconnectDefault;
        private boolean symmetrical;
        private boolean toggleConnectstate;

        private Builder(BlockDefinition definition) {
            this.definition = definition;
        }

        /** Supports the {@code state} property, for definitions that list more than one state. */
        public Builder state() {
            state = definition.stateIds().isEmpty() ? null : new StateProperty(definition.stateIds());
            return this;
        }

        public Builder connectstate() {
            connectstate = definition.options().connectstate();
            return this;
        }

        /** Supports {@code unconnect}, starting as {@code false} whatever the definition says. */
        public Builder unconnect() {
            unconnect = definition.options().hasUnconnect();
            return this;
        }

        /** Supports {@code unconnect}, starting as the definition's value. */
        public Builder unconnectWithDefault() {
            unconnect = definition.options().hasUnconnect();
            unconnectDefault = definition.options().unconnectDefault();
            return this;
        }

        public Builder symmetrical() {
            symmetrical = definition.options().symmetrical();
            return this;
        }

        /** With no {@code state} property, the creative toggle steps {@code connectstate} instead. */
        public Builder toggleConnectstate() {
            toggleConnectstate = true;
            return this;
        }

        public Traits build() {
            return new Traits(this);
        }
    }

    public boolean toggleOnUse() {
        return toggleOnUse;
    }

    public StateProperty state() {
        return state;
    }

    public boolean hasUnconnect() {
        return unconnect;
    }

    public boolean unconnectDefault() {
        return unconnectDefault;
    }

    /** Whether this block is frozen against reshaping to its neighbours. */
    public boolean isUnconnected(BlockState blockState) {
        return unconnect && blockState.getValue(WbProperties.UNCONNECT);
    }

    public void addTo(StateDefinition.Builder<Block, BlockState> builder) {
        if (unconnect) builder.add(WbProperties.UNCONNECT);
        if (connectstate) builder.add(WbProperties.CONNECTSTATE);
        if (symmetrical) builder.add(WbProperties.SYMMETRICAL);
        if (state != null) builder.add(state);
    }

    /** Sets each present trait to its default on top of the block's own default state. */
    public BlockState defaults(BlockState blockState) {
        if (unconnect) blockState = blockState.setValue(WbProperties.UNCONNECT, unconnectDefault);
        if (connectstate) blockState = blockState.setValue(WbProperties.CONNECTSTATE, 0);
        if (symmetrical) blockState = blockState.setValue(WbProperties.SYMMETRICAL, true);
        if (state != null) blockState = blockState.setValue(state, state.defaultValue());
        return blockState;
    }

    /** The creative toggle, for blocks whose definition has {@code toggleOnUse}. */
    public InteractionResult use(BlockState blockState, Level level, BlockPos pos, Player player) {
        if (!toggleOnUse) {
            return InteractionResult.PASS;
        }
        if (state != null) {
            return CreativeToggle.cycle(blockState, level, pos, player, state);
        }
        return toggleConnectstate && connectstate
                ? CreativeToggle.cycle(blockState, level, pos, player, WbProperties.CONNECTSTATE)
                : InteractionResult.PASS;
    }
}
