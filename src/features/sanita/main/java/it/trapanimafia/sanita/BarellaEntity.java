package it.trapanimafia.sanita;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.entity.Giaciglio;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The stretcher (phase 27 [OS-5]), and whatever else one lies on: the bare ground where somebody has fainted, the bed of a ward, of which nothing is drawn here. Whoever is on it lies on their back with the head at its front end, and looks
 * about as they please. It is where {@link Soccorso} puts it at every tick; when nobody asks for it any more it goes. Never saved.
 */
public final class BarellaEntity extends Entity implements Giaciglio {
	public static final EntityType<BarellaEntity> TIPO = tipo();

	private static EntityType<BarellaEntity> tipo() {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("barella"));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<BarellaEntity>of(BarellaEntity::new, MobCategory.MISC).noLootTable().noSave().sized(0.9f, 0.6f).clientTrackingRange(8).updateInterval(1).build(key));
	}

	/** How it stands: nothing at all, the ground; folded; up on its legs; a bed. */
	public enum Come {
		TERRA(0.03f), BASSA(0.45f), ALTA(0.94f), LETTO(0.76f);

		/** How high what one lies on is, in blocks. */
		public final float alto;

		Come(float alto) {
			this.alto = alto;
		}
	}

	private static final EntityDataAccessor<Integer> COME = SynchedEntityData.defineId(BarellaEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> COPERTA = SynchedEntityData.defineId(BarellaEntity.class, EntityDataSerializers.BOOLEAN);
	/** How high the eyes of who lies are over what they lie on, how far from its middle towards its head; how high the eyes of a player are over their feet, how high the game holds them by the hips. */
	private static final float OCCHI = 0.3f, TESTA = 0.62f, ALTEZZA_OCCHI = 1.62f, FIANCHI = 0.6f, SCHIENA = 0.12f;

	private int kept;
	private float alto, altoPrima;

	public BarellaEntity(EntityType<? extends BarellaEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
		alto = altoPrima = Come.TERRA.alto;
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(COME, Come.TERRA.ordinal());
		builder.define(COPERTA, false);
	}

	public Come come() {
		return Come.values()[Math.clamp(entityData.get(COME), 0, Come.values().length - 1)];
	}

	void come(Come how) {
		entityData.set(COME, how.ordinal());
	}

	public boolean coperta() {
		return entityData.get(COPERTA);
	}

	void copri(boolean on) {
		entityData.set(COPERTA, on);
	}

	/** Whether there is a stretcher to be seen. */
	public boolean visibile() {
		return come() == Come.BASSA || come() == Come.ALTA;
	}

	/** How high it is now, for who draws it: it goes up and down on its legs. */
	public float alto(float partial) {
		return Mth.lerp(partial, altoPrima, alto);
	}

	/** It is still wanted. */
	void resta() {
		kept = tickCount;
	}

	/** Puts it where it is in this tick. */
	void porta(double x, double y, double z, float yaw) {
		resta();
		setPos(x, y, z);
		setYRot(yaw);
	}

	@Override
	public void tick() {
		altoPrima = alto;
		float to = come().alto;
		alto += Math.clamp(to - alto, -0.05f, 0.05f);
		super.tick();
		if (!level().isClientSide() && tickCount - kept > 100) {
			ejectPassengers();
			discard();
		}
	}

	@Override
	public boolean steso(Entity who) {
		return true;
	}

	/** A player is held so that the eyes are over the pillow: the feet are far under the ground, but nobody sees them there. */
	@Override
	public float sopra(Entity who) {
		return who instanceof Player ? ALTEZZA_OCCHI - OCCHI + SCHIENA : SCHIENA;
	}

	@Override
	public float talloni(Entity who) {
		return who instanceof Player ? -TESTA - 0.9f : -0.86f;
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity who, EntityDimensions dimensions, float scale) {
		float high = level().isClientSide() ? alto : come().alto;
		Vec3 at = who instanceof Player ? new Vec3(0, high + OCCHI - ALTEZZA_OCCHI + FIANCHI, TESTA) : new Vec3(0, high, 0);
		return at.yRot(-getYRot() * Mth.DEG_TO_RAD);
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().isEmpty();
	}

	@Override
	public Vec3 getDismountLocationForPassenger(net.minecraft.world.entity.LivingEntity who) {
		double a = Math.toRadians(getYRot());
		for (double side : new double[] {1.1, -1.1}) {
			Vec3 at = new Vec3(getX() + Math.cos(a) * side, getY(), getZ() + Math.sin(a) * side);
			for (int up = 1; up >= -1; up--) {
				Vec3 floor = net.minecraft.world.entity.vehicle.DismountHelper.findSafeDismountLocation(who.getType(), level(), net.minecraft.core.BlockPos.containing(at.x, at.y + 0.3 + up, at.z), false);
				if (floor != null) {
					return floor;
				}
			}
		}
		return position().add(0, 0.1, 0);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
