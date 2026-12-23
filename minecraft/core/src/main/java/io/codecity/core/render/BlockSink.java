package io.codecity.core.render;

/** Receives blocks, in the city's own coordinates. Anything not set is air. */
@FunctionalInterface
public interface BlockSink {
  void set(int x, int y, int z, String block);
}
