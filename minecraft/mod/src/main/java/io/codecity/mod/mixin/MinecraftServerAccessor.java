package io.codecity.mod.mixin;

import java.util.Map;
import java.util.concurrent.Executor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What's needed to add a world to a running server, which Minecraft has no public way to do. */
@Mixin(MinecraftServer.class)
public interface MinecraftServerAccessor {
  @Accessor("levels")
  Map<ResourceKey<Level>, ServerLevel> codecity$levels();

  @Mutable
  @Accessor("levels")
  void codecity$setLevels(Map<ResourceKey<Level>, ServerLevel> levels);

  @Accessor("executor")
  Executor codecity$executor();

  @Accessor("storageSource")
  LevelStorageSource.LevelStorageAccess codecity$storage();
}
