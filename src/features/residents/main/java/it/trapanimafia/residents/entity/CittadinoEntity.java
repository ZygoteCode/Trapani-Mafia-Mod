package it.trapanimafia.residents.entity;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.ResidentHooks;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Contatto;
import it.trapanimafia.residents.model.Gesti;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Vestire;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * The visible body of a {@link Resident}. Never saved in chunks: the census is the only source of truth,
 * the {@code PopulationDirector} materializes residents near players and removes them when they leave.
 */
public final class CittadinoEntity extends PathfinderMob {
	/** Who it is and how it is dressed ({@link it.trapanimafia.residents.model.Aspetto#number}). */
	private static final EntityDataAccessor<Long> LOOK = SynchedEntityData.defineId(CittadinoEntity.class, EntityDataSerializers.LONG);
	/** The colour of the frame of the wheelchair, -1 for who has none (phase 19 [UL-39]). */
	private static final EntityDataAccessor<Integer> SEDIA = SynchedEntityData.defineId(CittadinoEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> SCALE = SynchedEntityData.defineId(CittadinoEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<String> SPEECH = SynchedEntityData.defineId(CittadinoEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Integer> SPEECH_UNTIL = SynchedEntityData.defineId(CittadinoEntity.class, EntityDataSerializers.INT);
	/** What it does with its hands, as {@link Gesti} writes it. */
	private static final EntityDataAccessor<Integer> HANDS = SynchedEntityData.defineId(CittadinoEntity.class, EntityDataSerializers.INT);
	/** Separator between the line and its subtitle in {@link #SPEECH}. */
	public static final char SUBTITLE_SEPARATOR = '\u001F';

	private final Gesti hands = new Gesti();
	private UUID residentId;
	/** What it wears for an occasion, or null. */
	private Abito occasion;
	private net.minecraft.world.entity.Entity facing;
	private long facingUntil = Long.MIN_VALUE, turnedUntil = Long.MIN_VALUE;
	private float turned;
	private BlockPos target = BlockPos.ZERO;
	private Activity activity = Activity.HOME;
	private int roam = 3;
	/** Its own place in a shop, an office, a church; null outdoors. */
	private it.trapanimafia.world.signals.Premises.Spot place;
	/** When the director last looked for one (Resident.lastPlannedTick). */
	public long placeSought = Long.MIN_VALUE;
	/** Game time when it goes on to another stall of the market. */
	public long movesOnAt = Long.MAX_VALUE;
	int panicTicks;

	/** Who knows whether a step down from the kerb has to wait for the green: the lights belong to the vehicles, that come later. */
	@FunctionalInterface
	public interface Semaforo {
		boolean fermo(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos from, net.minecraft.core.BlockPos next);
	}

	public static volatile Semaforo semaforo = (level, from, next) -> false;
	Vec3 panicFrom = Vec3.ZERO;
	int stuckTicks;
	public long lastConversationTick = Long.MIN_VALUE;
	/** Game time until which the director keeps this NPC even if indoors-bound (mission encounters). */
	public long pinnedUntil = Long.MIN_VALUE;
	private net.minecraft.world.entity.Entity followTarget;
	private double followSpeed = 1.0;
	private long followUntil = Long.MIN_VALUE;

	public CittadinoEntity(EntityType<? extends CittadinoEntity> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		setCanPickUpLoot(false);
	}

	public static AttributeSupplier.Builder attributes() {
		return createMobAttributes()
				.add(Attributes.MAX_HEALTH, 20)
				.add(Attributes.MOVEMENT_SPEED, 0.24)
				.add(Attributes.FOLLOW_RANGE, 64)
				.add(Attributes.STEP_HEIGHT, 1.0);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new CittadinoNavigation(this, level);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new OpenDoorGoal(this, true));
		goalSelector.addGoal(1, new CittadinoGoals.Follow(this));
		goalSelector.addGoal(2, new CittadinoGoals.Panic(this));
		goalSelector.addGoal(3, new CittadinoGoals.SitOnBench(this));
		goalSelector.addGoal(3, new CittadinoGoals.TakePlace(this));
		goalSelector.addGoal(3, new CittadinoGoals.WalkToTarget(this));
		goalSelector.addGoal(4, new CittadinoGoals.Roam(this));
		goalSelector.addGoal(4, new CittadinoGoals.Face(this));
		goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8f));
		goalSelector.addGoal(6, new RandomLookAroundGoal(this));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(LOOK, 0L);
		builder.define(SEDIA, -1);
		builder.define(SCALE, 1000);
		builder.define(SPEECH, "");
		builder.define(SPEECH_UNTIL, 0);
		builder.define(HANDS, 0);
	}

	// ------------------------------------------------------------------ the hands

	/** Does something once with the hands: a greeting, a bang of the coffee filter. */
	public void gesture(Gesto what) {
		entityData.set(HANDS, Gesti.once(entityData.get(HANDS), what));
	}

	/** Keeps doing something with the hands from now on; null to leave them alone. */
	public void habit(Gesto what) {
		entityData.set(HANDS, Gesti.keep(entityData.get(HANDS), what));
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			contatto();
		} else if (pusher != null) {
			spinto();
		} else if (condottoFino != Long.MIN_VALUE && level().getGameTime() > condottoFino) {
			sciolto();
		}
	}

	// ------------------------------------------------------------------ led by a match

	private long condottoFino = Long.MIN_VALUE;

	/** Is where a match says, at every tick it says so (phase 32 [NC3-103]): no way to look for, no thoughts of its own; the legs run as much as it has gone. Half a second after the last time it is its own again. */
	public void condotto(double x, double y, double z, float yaw) {
		if (condottoFino == Long.MIN_VALUE) {
			leavePlace();
			getNavigation().stop();
			setNoAi(true);
			setDeltaMovement(Vec3.ZERO);
		}
		condottoFino = level().getGameTime() + 10;
		setPos(x, y, z);
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	/** Whether a match has it now. */
	public boolean inGioco() {
		return condottoFino != Long.MIN_VALUE;
	}

	/** The match lets it go. */
	public void sciolto() {
		if (condottoFino != Long.MIN_VALUE) {
			condottoFino = Long.MIN_VALUE;
			setNoAi(false);
		}
	}

	// ------------------------------------------------------------------ the wheelchair

	private net.minecraft.world.entity.Entity pusher;
	private long pushedUntil;
	/** On the client: how far its wheels have gone, for their turning. */
	private float strada, stradaPrima;

	/** The colour of the frame of its wheelchair; -1 when it has none. */
	public int sedia() {
		return entityData.get(SEDIA);
	}

	public boolean carrozzina() {
		return sedia() >= 0;
	}

	/** Somebody has the handles of the chair in their hands, for so many ticks from now: it goes where they go, a step before them. */
	public void spinge(net.minecraft.world.entity.Entity who, int ticks) {
		if (carrozzina()) {
			pusher = who;
			pushedUntil = level().getGameTime() + ticks;
			setNoAi(true);
			getNavigation().stop();
		}
	}

	/** Who pushes it now, or null. */
	public net.minecraft.world.entity.Entity spinta() {
		return pusher;
	}

	/** Lets go of the handles. */
	public void lascia() {
		pusher = null;
		setNoAi(false);
	}

	private void spinto() {
		if (pusher.isRemoved() || pusher.level() != level() || level().getGameTime() > pushedUntil) {
			lascia();
			return;
		}
		double yaw = Math.toRadians(pusher.getYRot()), x = pusher.getX() - Math.sin(yaw) * 1.15, z = pusher.getZ() + Math.cos(yaw) * 1.15;
		// on the ground there, a step up or down at most: a wall stops the chair, not the hands
		for (double y : new double[] {pusher.getY(), pusher.getY() + 0.5, pusher.getY() + 1, pusher.getY() - 0.5, pusher.getY() - 1}) {
			net.minecraft.world.phys.AABB box = getBoundingBox().move(x - getX(), y - getY(), z - getZ());
			if (level().noCollision(this, box.deflate(0.02)) && !level().noCollision(this, box.move(0, -0.55, 0))) {
				setPos(x, y, z);
				break;
			}
		}
		setYRot(pusher.getYRot());
		setYBodyRot(pusher.getYRot());
		setYHeadRot(pusher.getYRot());
	}

	/** On the client: how far the wheels have gone, in blocks. */
	public float strada(float partial) {
		return stradaPrima + (strada - stradaPrima) * partial;
	}

	/** On each one's screen: the noise of what the hands touch, when they touch it (Contatto). */
	private void contatto() {
		if (carrozzina()) {
			double yaw = Math.toRadians(yBodyRot), dx = getX() - xOld, dz = getZ() - zOld;
			stradaPrima = strada;
			strada += (float) (-Math.sin(yaw) * dx + Math.cos(yaw) * dz);
		}
		float now = tickCount, before = now - 1;
		Gesto once = hands.act(now), kept = hands.habit();
		Contatto c = Contatto.di(once);
		boolean touches = c != null && c.tocca(hands.age(before), hands.age(now));
		if (once == null && (c = Contatto.di(kept)) != null && (kept.walking() || getDeltaMovement().horizontalDistanceSqr() < 1e-4)) {
			double clock = Math.floorMod(getId() * 733L, 6000L) / 50.0; // as GestiState has it
			touches = c.tocca(before + clock, now + clock);
		}
		if (touches && level().getNearestPlayer(this, 14) != null) {
			level().playLocalSound(getX(), getY() + 1, getZ(), c.suono, net.minecraft.sounds.SoundSource.NEUTRAL, c.volume, c.altezza * (0.95f + random.nextFloat() * 0.1f), false);
		}
	}

	/** What the hands are doing, as this side knows it. */
	public Gesti hands() {
		return hands;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (HANDS.equals(key)) {
			hands.take(entityData.get(HANDS), tickCount);
		} else if (SPEECH_UNTIL.equals(key)) {
			hands.speak(tickCount, tickCount + speechTicksLeft());
		}
	}

	// ------------------------------------------------------------------ lifecycle managed by the director

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return false;
	}

	@Override
	public void checkDespawn() {
		// population director decides
	}

	public void bind(Resident r) {
		this.residentId = r.id();
		entityData.set(SCALE, Math.round(r.identity().scale() * 1000));
		entityData.set(SEDIA, it.trapanimafia.residents.model.Carrozzine.usa(r) ? it.trapanimafia.residents.model.Carrozzine.colore(r) : -1);
		setCustomName(Component.literal(r.displayName()));
		setTarget(r.targetX, r.targetZ, r.activity, roamFor(r.activity));
		dress();
	}

	/** Wears something for an occasion, whatever it is doing (a procession, a day of volunteers); null for its own ways again. */
	public void wear(Abito forTheOccasion) {
		occasion = forTheOccasion;
		dress();
	}

	/** What it wears for an occasion, or null: then it has a part in something, and its habits leave it alone. */
	public Abito occasion() {
		return occasion;
	}

	/** Whether it is where it does what it is doing, and not on the way. */
	public boolean arrived() {
		return place != null ? inPlace() : atTarget(2);
	}

	/** For how long after the last word it goes on listening, in ticks, and how far one may stand. */
	private static final int ASCOLTA = 300;
	private static final double A_PORTATA = 7;
	private net.minecraft.world.entity.player.Player parlaCon;
	private long parlaFino;

	/**
	 * Somebody is talking to it: it stands where it is and looks at them, until they say goodbye (null), go away, or have said nothing for a quarter of a minute. Without it the barman
	 * went back to his counter in the middle of the order, and the conversation was over.
	 */
	public void ascolta(net.minecraft.world.entity.player.Player who) {
		parlaCon = who;
		parlaFino = level().getGameTime() + ASCOLTA;
		if (who != null) {
			getNavigation().stop();
			face(who, ASCOLTA);
		}
	}

	/** Whether it is listening to somebody now. */
	public boolean ascolta() {
		return parlaCon != null && level().getGameTime() < parlaFino && !parlaCon.isRemoved() && distanceToSqr(parlaCon) < A_PORTATA * A_PORTATA;
	}

	/** Turns to somebody, for a while. */
	public void face(net.minecraft.world.entity.Entity other, int ticks) {
		facing = other;
		facingUntil = level().getGameTime() + ticks;
	}

	/** Stands turned that way for a while, whatever the way of its place. */
	public void turn(float yaw, int ticks) {
		turned = yaw;
		turnedUntil = level().getGameTime() + ticks;
	}

	/** The way it stands at its place. */
	float standing(float yaw) {
		return level().getGameTime() <= turnedUntil ? turned : yaw;
	}

	/** Whom it has turned to, or null. */
	net.minecraft.world.entity.Entity facing() {
		return facing == null || facing.isRemoved() || level().getGameTime() > facingUntil ? null : facing;
	}

	/** Dresses for what it is doing now: called when its body comes and when it gets where it was going, not on the way. */
	public void dress() {
		Resident r = resident();
		if (r != null) {
			Abito clothes = occasion != null ? occasion : Vestire.per(r, activity);
			entityData.set(LOOK, Vestire.look(r, clothes, it.trapanimafia.core.CityCalendar.day(level().getOverworldClockTime())));
		}
	}

	private static int roamFor(Activity a) {
		return it.trapanimafia.residents.sim.RoutinePlanner.roamRadius(a);
	}

	public void setTarget(int x, int z, Activity activity, int roam) {
		leavePlace();
		this.target = new BlockPos(x, it.trapanimafia.world.CityTerrain.standY(x, z), z);
		this.activity = activity;
		this.roam = roam;
	}

	/** Gives this citizen a place of its own indoors (Seating): it goes there and stays, standing or sitting. */
	public void settle(it.trapanimafia.world.signals.Premises.Spot spot) {
		this.place = spot;
		this.target = new BlockPos(spot.x(), spot.y(), spot.z());
		this.roam = 0;
	}

	/** Its place indoors, or null. */
	public it.trapanimafia.world.signals.Premises.Spot place() {
		return place;
	}

	private void leavePlace() {
		if (place != null) {
			if (seated()) {
				standUp();
			}
			place = null;
			if (residentId != null) {
				it.trapanimafia.residents.sim.Seating.leave(residentId);
			}
		}
	}

	/** The place is not there: the citizen stays about, as outdoors. */
	void giveUpPlace() {
		BlockPos at = target;
		leavePlace();
		this.target = at;
		this.roam = 3;
	}

	/** Whether it stands, or sits, where it has to. */
	public boolean inPlace() {
		if (place == null) {
			return false;
		}
		if (place.seat()) {
			return seated();
		}
		double dx = getX() - (place.x() + 0.5), dz = getZ() - (place.z() + 0.5);
		return dx * dx + dz * dz < 0.35 * 0.35 && Math.abs(getY() - place.y()) < 1;
	}

	/** Sits down on the chair of its place; false when it is not there. */
	boolean sitInPlace() {
		getNavigation().stop();
		return place != null && level() instanceof ServerLevel server
				&& it.trapanimafia.residents.sim.Seating.sit(server, target, this, it.trapanimafia.residents.sim.Seating.hips(visualScale()));
	}

	@Override
	public void remove(net.minecraft.world.entity.Entity.RemovalReason reason) {
		// it does not get up first: the game would look for the ground beside the chair, in a piece of world that may not be there any more, and wait for it
		if (place != null) {
			place = null;
			if (residentId != null) {
				it.trapanimafia.residents.sim.Seating.leave(residentId);
			}
		}
		super.remove(reason);
	}

	/**
	 * Orders this citizen to walk after an entity for a while (an officer chasing a wanted player, a relative
	 * walking the player home). The director keeps the NPC loaded meanwhile.
	 */
	public void follow(net.minecraft.world.entity.Entity target, double speed, int ticks) {
		this.followTarget = target;
		this.followSpeed = speed;
		this.followUntil = level().getGameTime() + ticks;
		this.pinnedUntil = Math.max(pinnedUntil, followUntil);
	}

	public void stopFollowing() {
		this.followTarget = null;
		this.followUntil = Long.MIN_VALUE;
		getNavigation().stop();
	}

	/** The entity this citizen is walking after, or null. */
	public net.minecraft.world.entity.Entity following() {
		if (followTarget == null || followTarget.isRemoved() || level().getGameTime() > followUntil
				|| followTarget.level() != level()) {
			return null;
		}
		return followTarget;
	}

	double followSpeed() {
		return followSpeed;
	}

	/** True for police officers of any force. */
	public boolean isOfficer() {
		Resident r = resident();
		return r != null && r.profession().lawEnforcement();
	}

	/** Ticks spent without making progress towards the target (the director removes lost NPCs). */
	public int stuckTicks() {
		return stuckTicks;
	}

	public UUID residentId() {
		return residentId;
	}

	public Resident resident() {
		return residentId == null ? null : ResidentsFeature.resident(residentId);
	}

	public BlockPos target() {
		return target;
	}

	public Activity activity() {
		return activity;
	}

	public int roam() {
		return roam;
	}

	/**
	 * Sits on seat {@code seat} (0 or 1) of a bench: an invisible seat entity carries the citizen, whose hips rest on
	 * the seat, half a block up (a stair, or the slats of the bench of the Villa). Returns false when the bench is not there (not generated, broken) or the citizen cannot sit now.
	 */
	public boolean sitOn(it.trapanimafia.world.signals.Benches.Bench bench, int seat) {
		if (!(level() instanceof net.minecraft.server.level.ServerLevel server) || isPassenger() || isVehicle()) {
			return false;
		}
		int sx = bench.seatX(seat), sz = bench.seatZ(seat);
		BlockPos at = new BlockPos(sx, it.trapanimafia.world.CityTerrain.streetStandY(sx, sz), sz);
		if (!it.trapanimafia.world.signals.Benches.seat(server.getBlockState(at))) {
			return false;
		}
		SeatEntity chair = ResidentsFeature.SEAT.create(server, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
		if (chair == null) {
			return false;
		}
		// the seat of a bottom stair is half a block up; the hips of a sitting body are about 0.58 blocks above its feet
		double y = at.getY() + 0.5 - 0.58 * visualScale();
		chair.snapTo(sx + 0.5 + bench.fx() * 0.15, y, sz + 0.5 + bench.fz() * 0.15, bench.yaw(), 0f);
		chair.setStandUpAt(new net.minecraft.world.phys.Vec3(sx + 0.5 + bench.fx(), it.trapanimafia.world.CityTerrain.streetStandY(sx + 0.5 + bench.fx(), sz + 0.5 + bench.fz()), sz + 0.5 + bench.fz()));
		server.addFreshEntity(chair);
		getNavigation().stop();
		if (!startRiding(chair, true, true)) {
			chair.discard();
			return false;
		}
		setYRot(bench.yaw());
		setYBodyRot(bench.yaw());
		setYHeadRot(bench.yaw());
		return true;
	}

	/** Stands up from a bench (the seat disappears by itself). */
	public void standUp() {
		if (getVehicle() instanceof SeatEntity) {
			stopRiding();
		}
	}

	/** True while sitting on a bench. */
	public boolean seated() {
		return getVehicle() instanceof SeatEntity;
	}

	public boolean atTarget(double slack) {
		double r = roam + slack;
		double dx = getX() - (target.getX() + 0.5), dz = getZ() - (target.getZ() + 0.5);
		return dx * dx + dz * dz <= r * r;
	}

	/** How it looks now, as a number ({@link it.trapanimafia.residents.model.Aspetto}). */
	public long look() {
		return entityData.get(LOOK);
	}

	public float visualScale() {
		return entityData.get(SCALE) / 1000f;
	}

	// ------------------------------------------------------------------ speech bubbles

	/** Shows a line above the head for {@code ticks} (line in the dialogue language, optional subtitle). */
	public void say(String line, String subtitle, int ticks) {
		say(line, subtitle, subtitle, ticks);
	}

	/**
	 * Shows a line with Italian and English subtitles; each client picks the subtitle of its own language
	 * and hides it when identical to the line.
	 */
	public void say(String line, String italian, String english, int ticks) {
		String it = italian == null ? "" : italian;
		String en = english == null ? it : english;
		entityData.set(SPEECH, line + SUBTITLE_SEPARATOR + it + SUBTITLE_SEPARATOR + en);
		entityData.set(SPEECH_UNTIL, (int) (level().getGameTime() + ticks));
	}

	public String speech() {
		return entityData.get(SPEECH);
	}

	public boolean speaking() {
		return !entityData.get(SPEECH).isEmpty() && (int) level().getGameTime() < entityData.get(SPEECH_UNTIL);
	}

	public int speechTicksLeft() {
		return entityData.get(SPEECH_UNTIL) - (int) level().getGameTime();
	}

	// ------------------------------------------------------------------ interaction

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer sp) {
			Resident r = resident();
			if (r != null) {
				getNavigation().stop();
				getLookControl().setLookAt(sp, 30f, 30f);
				if (!ResidentHooks.fireInteract(sp, this, r)) {
					say("Salutamu!", "Salve!", 60);
				}
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Goes away from something it does not like, for so many ticks (phase 29 [AR-33]). */
	public void scappa(Vec3 from, int ticks) {
		panicFrom = from;
		panicTicks = Math.max(panicTicks, ticks);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (source.getEntity() instanceof ServerPlayer player) {
			Resident r = resident();
			if (r == null || !r.profession().lawEnforcement()) {
				// officers stand their ground; everybody else runs away
				panicTicks = 100;
				panicFrom = player.position();
			}
			if (r != null) {
				ResidentHooks.fireAggression(player, this, r);
			}
			if (TrapaniConfig.get().gameplay.npcsInvulnerable) {
				return false;
			}
		}
		return super.hurtServer(level, source, amount);
	}
}
