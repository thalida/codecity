package io.codecity.core.style;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** The blocks one building uses for everything but its coloured walls and windows. */
public final class Materials {
  /** For each condition, the blocks to mix. */
  private final Map<String, List<List<String>>> roles;

  Materials(Map<String, List<List<String>>> roles) {
    this.roles = roles;
  }

  public Set<String> roles() {
    return roles.keySet();
  }

  /** A block for this spot. Its state may name sides as {in}, {out}, {left} and {right}. */
  public String block(String role, Condition condition, long seed) {
    List<List<String>> byCondition = roles.get(role);
    if (byCondition == null) throw new IllegalArgumentException("No block for " + role);
    List<String> mix = byCondition.get(condition.ordinal());
    return mix.get(Dice.pick(mix.size(), seed));
  }
}
