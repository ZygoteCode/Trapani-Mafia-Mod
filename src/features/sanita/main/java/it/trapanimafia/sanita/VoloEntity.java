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
	/** Whose it is, for who paints it: 0 of the rescues, 1 of the foresters (phase 29 [AR-44]). */
	private static final EntityDataAccessor<Integer> LIVREA = SynchedEntityData.defineId(VoloEntity.class, EntityDataSerializers.INT);
	public static final int FORESTALE = 1;
	/** Whether the first player aboard has the seat beside the pilot; whether they have the controls (phase 27 [OS-42]); where the wind pushes meanwhile. */
	private static final EntityDataAccessor<Boolean> COMANDI_A = SynchedEntityData.defineId(VoloEntity.class, EntityDataSerializers.BOOLEAN), PILOTATA = SynchedEntityData.defineId(VoloEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Float> VENTO_X = SynchedEntityData.defineId(VoloEntity.class, EntityDataSerializers.FLOAT), VENTO_Z = SynchedEntityData.defineId(VoloEntity.class, EntityDataSerializers.FLOAT);
	/** What the keys of who has the controls ask for: set by the client, that knows of keys. */
	public static volatile java.util.function.Function<net.minecraft.world.entity.player.Player, Pilotaggio.Comandi> tasti = p -> Pilotaggio.Comandi.NIENTE;
	/** The seats, across to the left and ahead of the middle, and how high, in blocks: by the door, behind it, at the back; then those of who flies. On the boat: on the deck behind the cabin. */
	private static final double[][] SEDILI = {{-0.42, 1.3, 0.42}, {-0.3, 1.3, -0.62}, {0.25, 1.3, -0.9}}, PONTE = {{-0.9, 1.75, -3.7}, {-0.9, 1.75, -4.7}, {0.9, 1.75, -5.4}};
	private static final Vec3 LETTO = new Vec3(0.38, 0.84, -0.1), LETTO_BARCA = new Vec3(0.3, 0.9, -4.2);
	/** The seat of who learns to fly it: that on the left, ahead. */
	private static final double[] COMANDI = {0.47, 1.3, 1.62};

	private Tragitto rotta;
	private String letta = "";
	private double orologio = Double.NaN;
	private int kept;
	private float giri, pale, palePrima, porta, portaPrima, pitch, pitchPrima, bank, bankPrima;
	/** How it goes while a player has the controls: on their screen alone. */
	private Pilotaggio stato;
	/** How fast it was coming down a moment ago, in blocks a tick: for how hard it touches. */
	private double scende, primaY = Double.NaN;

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
		builder.define(LIVREA, 0);
		builder.define(COMANDI_A, false);
		builder.define(PILOTATA, false);
		builder.define(VENTO_X, 0f);
		builder.define(VENTO_Z, 0f);
	}

	public boolean barca() {
		return getType() == BARCA;
	}

	Tragitto rotta() {
		String now = entityData.get(ROTTA);
		if (!now.equals(letta)) {
			letta = now;
			rotta = Tragitto.leggi(now);
		}
		return rotta;
	}

	/** It goes along a way: from the tick the way says. */
	public void segue(Tragitto way) {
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

	public VoloEntity livrea(int which) {
		entityData.set(LIVREA, which);
		return this;
	}

	public int livrea() {
		return entityData.get(LIVREA);
	}

	void apre(boolean open) {
		entityData.set(APERTA, open);
	}

	/** Whoever sent it still wants it. Far from everybody the game does not move it: then it is put where its way says, or it would never arrive. */
	public void resta() {
		kept = tickCount;
		if (level() instanceof ServerLevel city && !pilotata() && rotta() != null && !city.isPositionEntityTicking(blockPosition())) {
			Rotta.Punto p = rotta.at(city.getGameTime() - rotta.parte());
			setPos(p.x(), p.y(), p.z());
			setYRot(p.yaw());
		}
	}

	/** How many ticks of its way are left; 0 when it is there. */
	int manca() {
		Tragitto r = rotta();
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
		Tragitto r = rotta();
		scende = Double.isNaN(primaY) ? 0 : primaY - getY();
		primaY = getY();
		palePrima = pale;
		portaPrima = porta;
		pitchPrima = pitch;
		bankPrima = bank;
		if (pilotata()) {
			pilota();
		} else if (r != null) {
			stato = null;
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

	// ------------------------------------------------------------------ in the hands of a player

	public boolean pilotata() {
		return entityData.get(PILOTATA);
	}

	/** Gives the controls to the first player aboard, or takes them back. */
	void pilota(boolean on, double wx, double wz) {
		if (on) {
			entityData.set(ROTTA, "");
			entityData.set(VENTO_X, (float) wx);
			entityData.set(VENTO_Z, (float) wz);
		}
		entityData.set(PILOTATA, on);
		resta();
	}

	/** How fast it is coming down, in blocks a tick. */
	double scende() {
		return scende;
	}

	/** How high the ground is under it. */
	double terra() {
		return level().getHeight(Heightmap.Types.MOTION_BLOCKING, blockPosition().getX(), blockPosition().getZ()) + 0.08;
	}

	@Override
	public LivingEntity getControllingPassenger() {
		if (pilotata()) { // the first of the players: a stretcher may have got on before them
			for (Entity e : getPassengers()) {
				if (e instanceof net.minecraft.world.entity.player.Player p) {
					return p;
				}
			}
		}
		return null;
	}

	/** A tick in the hands of a player: it is their screen that says where it is, the others only look on. */
	private void pilota() {
		giri = Math.min(1, giri + 0.02f);
		if (level().isClientSide() && isLocalInstanceAuthoritative() && getControllingPassenger() instanceof net.minecraft.world.entity.player.Player p) {
			if (stato == null || Math.hypot(stato.x() - getX(), stato.z() - getZ()) > 6) { // it has been put somewhere else
				stato = Pilotaggio.fermo(getX(), getY(), getZ(), getYRot());
			}
			stato = stato.passo(tasti.apply(p), terra(), entityData.get(VENTO_X), entityData.get(VENTO_Z));
			setPos(stato.x(), stato.y(), stato.z());
			setYRot(stato.yaw());
			pitch += (stato.inclina() - pitch) * 0.2f;
			bank += (stato.sbanda() - bank) * 0.2f;
		} else {
			pitch *= 0.92f;
			bank *= 0.92f;
			needsSync = true; // it goes where they say: everybody else must be told at once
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

	/** Puts the first player who gets on in the seat beside the pilot. */
	void aiComandi(boolean on) {
		entityData.set(COMANDI_A, on);
	}

	public boolean aiComandi() {
		return entityData.get(COMANDI_A);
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
		double[] at = barca() ? PONTE[Math.min(k, PONTE.length - 1)] : k == 0 && aiComandi() ? COMANDI : SEDILI[Math.min(k, SEDILI.length - 1)];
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
