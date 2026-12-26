package it.trapanimafia.sanita;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The helicopter of the rescues, and the sea ambulance (phase 27 [OS-25, OS-26]): it is where its {@link Rotta} says at every tick, on the server and on every screen, so that whoever sits in it goes as
 * smoothly as it does. The stretcher rides on the left, who comes along by the door. Whoever sent it keeps it; when nobody does any more it is gone. Never saved.
 */
public final class VoloEntity extends Entity {
	public static final EntityType<VoloEntity> ELICOTTERO = tipo("elisoccorso", 3.0f, 3.6f), BARCA = tipo("idroambulanza", 3.4f, 2.8f);

	private static EntityType<VoloEntity> tipo(String id, float wide, float high) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id(id));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<VoloEntity>of(VoloEntity::new, MobCategory.MISC).noLootTable().noSave().sized(wide, high).clientTrackingRange(24).updateInterval(20).build(key));
	}

	private static final EntityDataAccessor<String> ROTTA = SynchedEntityData.defineId(VoloEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Boolean> APERTA = SynchedEntityData.defineId(VoloEntity.class, EntityDataSerializers.BOOLEAN);
	/** The seats, across to the left and ahead of the middle, and how high, in blocks: by the door, behind it, at the back; then those of who flies. On the boat: on the deck behind the cabin. */
	private static final double[][] SEDILI = {{-0.42, 1.3, 0.42}, {-0.3, 1.3, -0.62}, {0.25, 1.3, -0.9}}, PONTE = {{-0.9, 1.75, -3.7}, {-0.9, 1.75, -4.7}, {0.9, 1.75, -5.4}};
	private static final Vec3 LETTO = new Vec3(0.38, 0.84, -0.1), LETTO_BARCA = new Vec3(0.3, 0.9, -4.2);
	/** The seat of who learns to fly it: that on the left, ahead. */
	private static final double[] COMANDI = {0.47, 1.3, 1.62};

	private Rotta rotta;
	private String letta = "";
	private double orologio = Double.NaN;
	private int kept;
	private float giri, pale, palePrima, porta, portaPrima, pitch, pitchPrima, bank, bankPrima;
	/** Whether the player who sits first is at the controls. */
	private boolean comandi;

	public VoloEntity(EntityType<? extends VoloEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return InterpolationHandler.NO_OP;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(ROTTA, "");
		builder.define(APERTA, false);
	}

	public boolean barca() {
		return getType() == BARCA;
	}

	Rotta rotta() {
		String now = entityData.get(ROTTA);
		if (!now.equals(letta)) {
			letta = now;
			rotta = Rotta.leggi(now);
		}
		return rotta;
	}

	/** It goes along a way: from the tick the way says. */
	void segue(Rotta way) {
		entityData.set(ROTTA, way.scritta());
		resta();
	}

	/** It stays where it is. */
	void sosta(double x, double y, double z, float yaw) {
		entityData.set(ROTTA, "");
		setPos(x, y, z);
		setYRot(yaw);
		resta();
	}

	void apre(boolean open) {
		entityData.set(APERTA, open);
	}

	void resta() {
		kept = tickCount;
	}

	/** How many ticks of its way are left; 0 when it is there. */
	int manca() {
		Rotta r = rotta();
		return r == null ? 0 : (int) Math.max(0, r.parte() + r.lungo() - level().getGameTime());
	}

	/** The clock of the way: on a screen it runs by itself, and is put right little by little. */
	private double adesso() {
		double real = level().getGameTime();
		if (!level().isClientSide()) {
			return real;
		}
		orologio = Double.isNaN(orologio) || Math.abs(real - orologio) > 12 ? real : orologio + 1 + Math.clamp(real - orologio - 1, -0.08, 0.08);
		return orologio;
	}

	@Override
	public void tick() {
		super.tick();
		double now = adesso();
		Rotta r = rotta();
		palePrima = pale;
		portaPrima = porta;
		pitchPrima = pitch;
		bankPrima = bank;
		if (r != null) {
			Rotta.Punto p = r.at(now - r.parte());
			setPos(p.x(), p.y(), p.z());
			setYRot(p.yaw());
			pitch = p.pitch();
			bank = p.bank();
			giri = p.giri();
		} else {
			pitch *= 0.9f;
			bank *= 0.9f;
			giri = Math.max(0, giri - 0.012f);
		}
		pale += giri * 1.35f;
		porta += Math.clamp((entityData.get(APERTA) ? 1 : 0) - porta, -0.05f, 0.05f);
		if (level().isClientSide()) {
			if (!barca() && giri > 0.45f) {
				polvere();
			}
			return;
		}
		if (tickCount % 38 == 1 && (giri > 0.15f || barca() && r != null)) {
			SoundEvent what = barca() ? BuiltInRegistries.SOUND_EVENT.getValue(TrapaniIds.id("fuoribordo")) : SanitaSuoni.PALE;
			if (what != null) {
				level().playSound(null, this, what, SoundSource.NEUTRAL, barca() ? 1.6f : 5f, barca() ? 0.72f : 0.7f + 0.3f * giri);
			}
		}
		if (tickCount - kept > 100 && getPassengers().stream().noneMatch(LivingEntity.class::isInstance)) {
			ejectPassengers();
			discard();
		}
	}

	/** Near the ground the blades raise whatever lies there, in a ring that runs outwards. */
	private void polvere() {
		int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING, blockPosition().getX(), blockPosition().getZ());
		double high = getY() - ground;
		if (high > 15 || high < -2) {
			return;
		}
		int many = (int) (5 * giri * (1 - high / 18));
		for (int k = 0; k < many; k++) {
			double a = random.nextDouble() * Math.PI * 2, r = 4 + random.nextDouble() * 5;
			level().addParticle(ParticleTypes.POOF, getX() + Math.cos(a) * r, ground + 0.2, getZ() + Math.sin(a) * r, Math.cos(a) * 0.34, 0.03, Math.sin(a) * 0.34);
		}
	}

	// ------------------------------------------------------------------ for who draws it

	public float pale(float partial) {
		return Mth.lerp(partial, palePrima, pale);
	}

	public float giri() {
		return giri;
	}

	public float porta(float partial) {
		return Mth.lerp(partial, portaPrima, porta);
	}

	public float inclina(float partial) {
		return Mth.lerp(partial, pitchPrima, pitch);
	}

	public float sbanda(float partial) {
		return Mth.lerp(partial, bankPrima, bank);
	}

	// ------------------------------------------------------------------ who is aboard

	/** Puts the first player who gets on at the controls. */
	void aiComandi(boolean on) {
		comandi = on;
	}

	@Override
	protected boolean canAddPassenger(Entity who) {
		return getPassengers().size() < 5;
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity who, EntityDimensions dimensions, float scale) {
		if (who instanceof BarellaEntity) {
			return (barca() ? LETTO_BARCA : LETTO).yRot(-getYRot() * Mth.DEG_TO_RAD);
		}
		int k = (int) getPassengers().stream().filter(e -> !(e instanceof BarellaEntity)).takeWhile(e -> e != who).count();
		double[] at = barca() ? PONTE[Math.min(k, PONTE.length - 1)] : k == 0 && comandi ? COMANDI : SEDILI[Math.min(k, SEDILI.length - 1)];
		return new Vec3(at[0], at[1], at[2]).yRot(-getYRot() * Mth.DEG_TO_RAD);
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity who) {
		double a = Math.toRadians(getYRot());
		Vec3 at = position().add(-Math.cos(a) * 2.6, 0, -Math.sin(a) * 2.6); // on the right, where the door is
		Vec3 floor = net.minecraft.world.entity.vehicle.DismountHelper.findSafeDismountLocation(who.getType(), level(), BlockPos.containing(at.x, at.y + 0.3, at.z), false);
		return floor != null ? floor : at.add(0, 0.3, 0);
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
