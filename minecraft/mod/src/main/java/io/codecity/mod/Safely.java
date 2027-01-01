package io.codecity.mod;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/** Minecraft closes on any mistake in what it calls. This lets the rest carry on. */
public final class Safely {
  private static final Set<String> OFF = ConcurrentHashMap.newKeySet();
  private static final AtomicInteger FAILED = new AtomicInteger();

  private Safely() {}

  /**
   * What to use instead if making something fails, which the log then says.
   *
   * @param what ends the sentence "Can't make"
   */
  static <T> T make(String what, Supplier<T> thing, T instead) {
    try {
      return thing.get();
    } catch (RuntimeException e) {
      FAILED.incrementAndGet();
      CodeCityMod.LOG.error("Can't make {}", what, e);
      return instead;
    }
  }

  /** For what runs many times a second: after one failure it stays off until the game restarts. */
  static void run(String part, Runnable action) {
    if (OFF.contains(part)) return;
    try {
      action.run();
      // The second is what another mod's update looks like to code that uses it.
    } catch (RuntimeException | LinkageError e) {
      FAILED.incrementAndGet();
      OFF.add(part);
      CodeCityMod.LOG.error("{} stopped working, and is off until the game restarts", part, e);
    }
  }

  /** How many times something failed, for tests to see what players are spared. */
  public static int failures() {
    return FAILED.get();
  }
}
