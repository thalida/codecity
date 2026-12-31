package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.SharedConstants;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A nautilus that swims through a city's air with someone on it. It is steered as the game's own
 * one is under water, and is a kind of its own, so those stay as they are.
 */
public final class Ride extends Mob implements PlayerRideableJumping {
  private static final ResourceKey<EntityType<?>> KEY =
      ResourceKey.create(Registries.ENTITY_TYPE, CodeCityMod.id("ride"));
  // As big as the game's own, and with the same seat.
  static final EntityType<Ride> TYPE =
      EntityType.Builder.<Ride>of(Ride::new, MobCategory.MISC)
          .sized(0.875f, 0.95f)
          .passengerAttachments(1.1375f)
          .eyeHeight(0.2751f)
          .clientTrackingRange(10)
          .noLootTable()
          .fireImmune()
          .build(KEY);

  /** How much of its pace is left after a tick, as for the game's own. */
  private static final double GLIDES = 0.9;
  /** What the game makes of a key that is held down. */
  private static final double PUSH = 0.98;
  private static final double SINKS = 0.1;
  private static final double HOVERS = 0.4;
  /** How much of the way that is left it makes in a tick at most, so it comes to a soft stop. */
  private static final double EASES = 0.2;
  private static final double THERE = 0.05;
  private static final int RESTS = 2 * SharedConstants.TICKS_PER_SECOND;

  /** Where it is on its way to, or null, and which way it faces there. */
  private Vec3 goal;
  private float faces;
  private float dash;
  private int rests;

  private Ride(EntityType<Ride> type, Level level) {
    super(type, level);
    setNoGravity(true);
    setPersistenceRequired();
    setPermanentlyInvulnerable(true);
  }

  static void register() {
    Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, TYPE);
    FabricDefaultAttributeRegistry.register(TYPE, Mob.createMobAttributes());
  }

  /** Gives it the size from the settings, which can change at any time. */
  void resize() {
    getAttribute(Attributes.SCALE).setBaseValue(SettingsLoader.rideSize());
  }

  void comeTo(Vec3 place, float yaw) {
    goal = place;
    faces = yaw;
  }

  @Override
  public void tick() {
    super.tick();
    if (rests > 0) rests--;
    if (level().isClientSide()) return;
    if (isVehicle()) goal = null;
    else if (goal != null) come();
    // Down to where it can be climbed on again.
    else if (level().noCollision(this, getBoundingBox().expandTowards(0, -HOVERS, 0)))
      setDeltaMovement(0, -SINKS, 0);
  }

  private void come() {
    Vec3 way = goal.subtract(position());
    double far = way.length();
    setDeltaMovement(Vec3.ZERO);
    if (far < THERE) {
      turn(faces);
      goal = null;
      return;
    }
    double step = Math.min(perTick(), Math.max(THERE, far * EASES));
    setPos(position().add(way.scale(Math.min(1, step / far))));
    // Along its way at first, and then more and more like whoever called it.
    float along = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    turn(Mth.rotLerp((float) Math.min(1, 1 / far), along, faces));
  }

  private void turn(float yaw) {
    setYRot(yaw);
    setYBodyRot(yaw);
    setYHeadRot(yaw);
  }

  private static double perTick() {
    return SettingsLoader.rideSpeed() / SharedConstants.TICKS_PER_SECOND;
  }

  /** It never uses up or takes what someone holds. */
  @Override
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
    if (!level().isClientSide() && !isVehicle() && !player.isSecondaryUseActive())
      player.startRiding(this);
    return InteractionResult.SUCCESS;
  }

  @Override
  public LivingEntity getControllingPassenger() {
    return getFirstPassenger() instanceof Player rider ? rider : null;
  }

  @Override
  protected Vec3 getRiddenInput(Player rider, Vec3 input) {
    double ahead = rider.zza < 0 ? rider.zza / 2.0 : rider.zza;
    double pitch = Math.toRadians(rider.getXRot());
    return new Vec3(rider.xxa, -Math.sin(pitch) * ahead, Math.cos(pitch) * ahead);
  }

  @Override
  protected float getRiddenSpeed(Player rider) {
    return (float) (perTick() * (1 - GLIDES) / PUSH);
  }

  @Override
  protected void tickRidden(Player rider, Vec3 input) {
    super.tickRidden(rider, input);
    float turns = Mth.wrapDegrees(rider.getYRot() - getYRot()) / 2;
    setRot(getYRot() + turns, rider.getXRot() / 2);
    yRotO = yBodyRot = yHeadRot = getYRot();
    if (!isLocalInstanceAuthoritative() || dash <= 0 || isJumping()) return;
    addDeltaMovement(
        rider.getLookAngle().scale(SettingsLoader.rideDash() * (1 - GLIDES) * dash));
    dash = 0;
    rests = RESTS;
  }

  @Override
  public void travel(Vec3 input) {
    moveRelative(getSpeed(), input);
    move(MoverType.SELF, getDeltaMovement());
    setDeltaMovement(getDeltaMovement().scale(GLIDES));
  }

  @Override
  public void calculateEntityAnimation(boolean withHeight) {
    super.calculateEntityAnimation(true);
  }

  @Override
  public boolean canJump() {
    return SettingsLoader.rideDash() > 0;
  }

  @Override
  public void onPlayerJump(int held) {
    if (rests == 0) dash = getPlayerJumpPendingScale(held);
  }

  @Override
  public void handleStartJump(int held) {
    makeSound(SoundEvents.NAUTILUS_DASH);
  }

  @Override
  public void handleStopJump() {}

  @Override
  public int getJumpCooldown() {
    return rests;
  }

  // There is always one for whoever is in a city, so none is ever kept with it.
  @Override
  public boolean shouldBeSaved() {
    return false;
  }

  @Override
  public boolean removeWhenFarAway(double away) {
    return false;
  }

  @Override
  public boolean isFlyingVehicle() {
    return true;
  }

  @Override
  public boolean showVehicleHealth() {
    return false;
  }

  @Override
  public boolean causeFallDamage(double fell, float much, DamageSource how) {
    return false;
  }

  @Override
  public boolean isPushable() {
    return false;
  }

  @Override
  protected void doPush(Entity other) {}

  @Override
  public boolean canBeLeashed() {
    return false;
  }
}
