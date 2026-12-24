package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The dinghy of the crew of the boats (phase 26 [VF-29]): a boat of the game for whoever is at its wheel, and otherwise where {@link InMare} says at every tick. Room for three besides the mate at the bow. Never saved, never broken.
 */
public final class GommoneEntity extends Boat {
	public static final EntityType<GommoneEntity> TIPO = tipo();

	private static EntityType<GommoneEntity> tipo() {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("gommone_vvf"));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<GommoneEntity>of(GommoneEntity::new, MobCategory.MISC).noLootTable().noSave().sized(1.9f, 0.5f).eyeHeight(0.8f).clientTrackingRange(12).updateInterval(2).build(key));
	}

	/** Whether the first who has got on is at the wheel; whether the blue lamps are on. */
	private static final EntityDataAccessor<Boolean> AFFIDATO = SynchedEntityData.defineId(GommoneEntity.class, EntityDataSerializers.BOOLEAN), LAMPI = SynchedEntityData.defineId(GommoneEntity.class, EntityDataSerializers.BOOLEAN);
	/** The seats, in blocks: aside, up, ahead. */
	private static final double[][] POSTI = {{0, 0.84, -0.91}, {0.74, 0.88, 0.1}, {-0.74, 0.88, 0.1}, {0.74, 0.88, -1.1}};
	/** How deep it lies in the water, in blocks. */
	public static final double PESCAGGIO = 0.33;

	private int kept;
	/** The turns of the propeller and the wash behind, for who draws it. */
	private float giri, giriPrima, scia, sciaPrima;

	public GommoneEntity(EntityType<? extends Boat> type, Level level) {
		super(type, level, () -> Items.AIR);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(AFFIDATO, false);
		builder.define(LAMPI, false);
	}

	public boolean affidato() {
		return entityData.get(AFFIDATO);
	}

	void affida(boolean toWhoIsFirst) {
		entityData.set(AFFIDATO, toWhoIsFirst);
	}

	public boolean lampi() {
		return entityData.get(LAMPI);
	}

	void lampi(boolean on) {
		entityData.set(LAMPI, on);
	}

	/** It is still wanted: to be said at every tick. */
	void resta() {
		kept = tickCount;
	}

	/** Puts it where it is in this tick, with the crew at the wheel. */
	void conduce(double x, double y, double z, float yaw, float turn) {
		resta();
		setDeltaMovement(Vec3.ZERO);
		setPos(x, y, z);
		setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), yaw, turn));
	}

	@Override
	public void tick() {
		if (level().isClientSide()) {
			super.tick();
			float way = (float) Math.hypot(getX() - xo, getZ() - zo);
			giriPrima = giri;
			sciaPrima = scia;
			giri += Math.min(1.6f, way * 5);
			scia += (Math.min(1, way * 3.2f) - scia) * 0.2f;
			if (way > 0.12f) { // the wash behind the engine
				double a = Math.toRadians(getYRot());
				for (int k = 0; k < 3; k++) {
					double side = (random.nextDouble() - 0.5) * 1.4;
					level().addParticle(net.minecraft.core.particles.ParticleTypes.SPLASH, getX() + Math.sin(a) * 2.7 + Math.cos(a) * side, getY() + PESCAGGIO + 0.1, getZ() - Math.cos(a) * 2.7 + Math.sin(a) * side, 0, 0.12, 0);
				}
			}
			return;
		}
		if (tickCount - kept > 80) {
			ejectPassengers();
			discard();
			return;
		}
		if (affidato() && getControllingPassenger() != null) {
			super.tick();
		} else {
			baseTick(); // the crew has the wheel: it neither drifts nor sinks
		}
	}

	public float giri(float partial) {
		return net.minecraft.util.Mth.lerp(partial, giriPrima, giri);
	}

	public float scia(float partial) {
		return net.minecraft.util.Mth.lerp(partial, sciaPrima, scia);
	}

	@Override
	public LivingEntity getControllingPassenger() {
		return affidato() && getFirstPassenger() instanceof Player p ? p : null;
	}

	/** One gets on from the shore, by the life ring: not by touching it. */
	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
		return InteractionResult.PASS;
	}

	@Override
	protected double rideHeight(EntityDimensions dimensions) {
		return POSTI[0][1];
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity who, EntityDimensions dimensions, float scale) {
		int seat = Math.max(0, getPassengers().indexOf(who)) + (affidato() ? 0 : 1); // the wheel is of the crew
		double[] at = POSTI[Math.min(seat, POSTI.length - 1)];
		return new Vec3(at[0], at[1], at[2]).yRot((float) Math.toRadians(-getYRot()));
	}

	@Override
	protected int getMaxPassengers() {
		return 3;
	}

	@Override
	public boolean hasEnoughSpaceFor(Entity entity) {
		return entity.getBbWidth() < getBbWidth();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
