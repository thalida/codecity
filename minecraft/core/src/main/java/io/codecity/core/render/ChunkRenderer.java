package io.codecity.core.render;

/** Draws one 16 × 16 chunk at a time. Called in any order, from any thread. */
@FunctionalInterface
public interface ChunkRenderer {
  void renderChunk(int chunkX, int chunkZ, BlockSink out);
}
