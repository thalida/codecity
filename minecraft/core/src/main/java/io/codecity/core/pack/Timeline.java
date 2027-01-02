package io.codecity.core.pack;

import io.codecity.core.facts.Eras;
import io.codecity.core.facts.Work;
import java.util.List;

/** Every era a city can have, oldest first, for the cards that show how far something got. */
public record Timeline(List<Badge> badges, Eras eras) {
  public static final Timeline NONE = new Timeline(List.of(), new Eras(List.of(0)));

  /** How far something is from the first era to the last, from 0 to 1. */
  public double done(Work w) {
    boolean last = w.style() == eras.from().size() - 1;
    return along(w.style() + (last ? 0 : w.part()));
  }

  /** The same for where an era starts. Each is as far from the next. */
  public double start(Badge era) {
    return along(era.at());
  }

  private double along(double eras) {
    return Math.clamp(eras / Math.max(1, badges.size() - 1), 0, 1);
  }
}
