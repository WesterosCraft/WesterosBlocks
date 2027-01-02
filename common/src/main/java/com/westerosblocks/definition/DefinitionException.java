package com.westerosblocks.definition;

import java.util.List;

/** The definitions could not be loaded. Carries every problem found, not only the first. */
public final class DefinitionException extends RuntimeException {
    private final List<String> problems;

    DefinitionException(List<String> problems) {
        super(problems.size() + " problem(s) in the block definitions:\n  " + String.join("\n  ", problems));
        this.problems = List.copyOf(problems);
    }

    public List<String> problems() {
        return problems;
    }
}
