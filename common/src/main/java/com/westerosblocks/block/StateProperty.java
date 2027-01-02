package com.westerosblocks.block;

import net.minecraft.world.level.block.state.properties.Property;

import java.util.List;
import java.util.Optional;

/**
 * The {@code state} property of a block whose definition lists several states. Its values
 * are that block's state ids, so each such block has its own instance. The first id is the
 * default.
 */
public final class StateProperty extends Property<String> {
    private final List<String> values;

    public StateProperty(List<String> stateIds) {
        super("state", String.class);
        if (stateIds.isEmpty()) {
            throw new IllegalArgumentException("A state property needs at least one state id");
        }
        this.values = List.copyOf(stateIds);
    }

    public String defaultValue() {
        return values.getFirst();
    }

    @Override
    public List<String> getPossibleValues() {
        return values;
    }

    @Override
    public String getName(String value) {
        return value;
    }

    @Override
    public Optional<String> getValue(String name) {
        return values.contains(name) ? Optional.of(name) : Optional.empty();
    }

    @Override
    public int getInternalIndex(String value) {
        return values.indexOf(value);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof StateProperty that && super.equals(o) && values.equals(that.values));
    }

    @Override
    public int generateHashCode() {
        return 31 * super.generateHashCode() + values.hashCode();
    }
}
