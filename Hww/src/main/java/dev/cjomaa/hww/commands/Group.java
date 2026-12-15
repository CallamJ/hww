package dev.cjomaa.hww.commands;

import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Shared parts of commands made of other commands: they require everything their parts require, for their whole run. */
abstract class Group implements Command {
    final List<Command> parts;
    private final Set<Object> requirements;

    Group(String kind, Command[] parts, boolean partsRunTogether) {
        for (int i = 0; i < parts.length; i++) {
            Objects.requireNonNull(parts[i], kind + " part " + i + " is null");
        }
        if (partsRunTogether) {
            Map<Command, Boolean> seen = new IdentityHashMap<>();
            for (Command part : parts) {
                if (seen.put(part, true) != null) {
                    throw new IllegalArgumentException(
                            kind + " contains the same command twice; they would run at once, so make two");
                }
            }
        }
        this.parts = Collections.unmodifiableList(Arrays.asList(parts.clone()));
        Set<Object> all = new LinkedHashSet<>();
        for (Command part : parts) {
            for (Object requirement : part.requirements()) {
                if (!all.add(requirement) && partsRunTogether) {
                    throw new IllegalArgumentException(kind + " has two commands requiring " + requirement
                            + ". Use a sequence to run them one after the other.");
                }
            }
        }
        this.requirements = Collections.unmodifiableSet(all);
    }

    @Override
    public Set<Object> requirements() {
        return requirements;
    }
}
