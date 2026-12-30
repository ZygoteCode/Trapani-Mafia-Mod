package it.trapanimafia.vehicles;

import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.residents.entity.CittadinoEntity;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A drivable vehicle. It uses the "ridden" movement of living entities (as horses do): the driver's client
 * simulates the movement and the server receives it, so driving feels immediate in multiplayer too.
 * W/S accelerate and brake (and reverse), A/D steer; steering grip grows with speed. Vehicles never take damage;
 * the owner puts one away by hitting it while sneaking, and calls it back with the keys.
 */
public final class VehicleEntity extends Mob implements it.trapanimafia.residents.entity.InPiedi {
	private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> TRAFFIC = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> PARKED = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> TAXI = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
	/** The car of the driving school (phase 19 [UL-22]): the roof sign, the stripe, the instructor in the other seat. */
	private static final EntityDataAccessor<Boolean> SCHOOL = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
	/** A taxi or a bus that a player drives on a shift (phase 19 [UL-41]): the sign on the roof, the player at the wheel. */
	private static final EntityDataAccessor<Boolean> DUTY = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
	/** A car stopped by a minor crash (phase 19 [UL-24]): the hazard lights, nobody gets in. */
	/** The lights and the siren of who runs to help: 0 nothing, 1 the lights, 2 the siren too (see {@link Precedenza}). */
	private static final EntityDataAccessor<Integer> SIREN = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
	/** What a truck of the fire brigade does with its ladder, its crane or its shutters: turn, pitch, how far out; and since when, less than nothing when it folds (see {@link Opera}). */
	private static final EntityDataAccessor<org.joml.Vector3fc> OPERA = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Long> OPERA_DA = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Boolean> INCIDENT = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
	/** Where it was at the last tick and how far it went since: the pace of any vehicle, driven by a player or by the city. */
	private double paceFromX = Double.NaN, paceFromZ, paceX, paceZ;
	/** The pace of what a player drives, on the server, by what the player says. */
	private final Andatura andatura = new Andatura();
	/** Whether it belongs to a firm or to a comune that has lent it for a shift: it goes back when the shift is no more, also after a restart. */
	private boolean ditta;
	private static final EntityDataAccessor<Boolean> SELLER = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
	/** On a bus: who has each seat, by the number of their entity, 0 where nobody sits; and what is written over the windscreen. */
	private static final EntityDataAccessor<String> SEATS = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<String> SIGN = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
	/** The litres in the tank of a vehicle of a player; below zero not known yet, full at the first use (phase 19 [UL-21]). The server uses them up, who drives reads them. */
	private static final EntityDataAccessor<Float> FUEL = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
	/** How sound it is, from 100 down to 0, broken down (see {@link Danni}). */
	private static final EntityDataAccessor<Integer> CONDITION = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
	/** Until when its indicators blink because the keys have asked where it is [NC3-126]. */
	/** What the radio is playing (Radio.Stato), empty when it is off; the station stays with the vehicle. */
	private static final EntityDataAccessor<String> RADIO = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
	private Radio.Stazione stazione = Radio.Stazione.SPENTA;
	/** Server side: how long the piece on lasts, how many there have been. */
	int dura;
	long brani;
	private static final EntityDataAccessor<Long> BIP = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.LONG);
	/** When the tube of the tracked one last made its noise at the range (phase 28 [FA-47]), 0 for never. */
	private static final EntityDataAccessor<Long> COLPO = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.LONG);
	/** How far the seat of a bus is over the point that the seats of the players are measured from, and the hips of who sits over their feet. */
	private static final double CUSHION = 0.2, HIPS = 0.58;

	private final VehicleType kind;
	private UUID owner;
	private float speed;
	private Vec3 lastServerPos;
	private final Map<UUID, Long> recentlyHit = new HashMap<>();
	/** How far it went in the tick before, on the server; until when the engine is stalled, on the side that drives; where its triangle is. */
	private double lastMoved;
	private int stalledUntil;
	private net.minecraft.core.BlockPos triangle;
	/** What the client has made ready of the words of {@link #sign()}. */
	public Object drawn;
	private String seatsRead = "";
	private int[] seats = new int[0];

	public VehicleEntity(EntityType<? extends VehicleEntity> type, Level level, VehicleType kind) {
		super(type, level);
		this.kind = kind;
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder attributes() {
		return createMobAttributes()
				.add(Attributes.MAX_HEALTH, 40)
				.add(Attributes.MOVEMENT_SPEED, 0.2)
				.add(Attributes.STEP_HEIGHT, 1.1)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(COLOR, 0);
		builder.define(TRAFFIC, false);
		builder.define(PARKED, false);
		builder.define(TAXI, false);
		builder.define(SCHOOL, false);
		builder.define(DUTY, false);
		builder.define(INCIDENT, false);
		builder.define(SIREN, 0);
		builder.define(OPERA, new org.joml.Vector3f());
		builder.define(OPERA_DA, 0L);
		builder.define(SELLER, false);
		builder.define(SEATS, "");
		builder.define(SIGN, "");
		builder.define(CONDITION, 100);
		builder.define(FUEL, -1f);
		builder.define(BIP, 0L);
		builder.define(COLPO, 0L);
		builder.define(RADIO, "");
	}

	/** The keys ask where it is: two short notes, the indicators for two seconds. */
	void bip() {
		entityData.set(BIP, level().getGameTime() + 44);
		for (int k = 0; k < 2; k++) {
			level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BIT.value(), net.minecraft.sounds.SoundSource.NEUTRAL, 1.6f, k == 0 ? 1.7f : 1.95f);
		}
	}

	/** The tube makes its noise. Server side. */
	public void colpo() {
		entityData.set(COLPO, level().getGameTime());
	}

	/** How many ticks ago the tube made its noise; less than nothing when it never did. */
	public float colpoDa(float partial) {
		long when = entityData.get(COLPO);
		return when == 0 ? -1 : level().getGameTime() - when + partial;
	}

	/** Whether the indicators blink because the keys have asked. */
	public boolean risponde() {
		return entityData.get(BIP) > level().getGameTime();
	}

	/** The litres as they are written down: below nought when nobody has counted them. */
	float litri() {
		return entityData.get(FUEL);
	}

	/** It is the same vehicle as before, called from somewhere else: with its petrol and its knocks. */
	void eredita(float litres, int state) {
		entityData.set(FUEL, litres);
		entityData.set(CONDITION, Math.clamp(state, 0, 100));
	}

	/** Whether a firm or a comune has lent it for a shift. */
	boolean prestato() {
		return ditta;
	}

	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide() && reason == RemovalReason.UNLOADED_TO_CHUNK) {
			Registro.osserva(this);
		}
		super.remove(reason);
	}

	/** How sound the vehicle is: 100 new, 0 broken down. */
	public int condition() {
		return entityData.get(CONDITION);
	}

	/** Whether it is broken down: the hazard lights blink. */
	public boolean brokenDown() {
		return condition() <= 0;
	}

	/** A knock: its state goes down; at nothing it breaks down, and the triangle goes behind it. Server side. */
	void damage(int points, ServerPlayer driver) {
		int before = condition(), now = Math.max(0, before - points);
		entityData.set(CONDITION, now);
		level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.NEUTRAL, 0.35f, 0.7f + random.nextFloat() * 0.2f);
		if (driver != null) {
			driver.sendOverlayMessage(Component.translatable(now <= 0 ? "trapani_mafia.danni.panne" : "trapani_mafia.danni.botta", now));
			if (now <= 0) {
				driver.sendSystemMessage(Component.translatable("trapani_mafia.danni.panne.aiuto").withStyle(net.minecraft.ChatFormatting.YELLOW));
				it.trapanimafia.phone.PhoneService.addContact(driver, Danni.SOCCORSO, "Soccorso stradale", "trapani_mafia.numeri.soccorso");
			}
		}
		if (now <= 0 && before > 0) {
			putTriangle();
		}
	}

	/** It stops here for something that was wrong with it: the hazard lights, the triangle behind it. Server side. */
	public void siFerma() {
		if (!brokenDown()) {
			entityData.set(CONDITION, 0);
			putTriangle();
		}
	}

	/** Some of what was wrong has been put right. */
	public void mend(int points) {
		entityData.set(CONDITION, Math.min(100, condition() + Math.max(0, points)));
		if (condition() > 0) {
			takeTriangle();
		}
	}

	/** Put back as new by the garage: the triangle is taken away. */
	public void mend() {
		entityData.set(CONDITION, 100);
		takeTriangle();
	}

	/** The red triangle four blocks behind, on the road, where there is room. */
	void putTriangle() {
		if (!(level() instanceof ServerLevel server)) {
			return;
		}
		double yaw = Math.toRadians(getYRot());
		double bx = getX() + Math.sin(yaw) * (kind.width() + 4), bz = getZ() - Math.cos(yaw) * (kind.width() + 4);
		net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(bx, getY(), bz);
		var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(it.trapanimafia.core.TrapaniIds.id("triangolo_emergenza"));
		var state = block.defaultBlockState();
		if (state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)) {
			state = state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, getDirection());
		}
		for (int up = 0; up < 3; up++) {
			net.minecraft.core.BlockPos p = at.above(up);
			if (server.getBlockState(p).canBeReplaced() && !server.getBlockState(p.below()).isAir()) {
				server.setBlock(p, state, net.minecraft.world.level.block.Block.UPDATE_ALL);
				triangle = p;
				return;
			}
		}
	}

	void takeTriangle() {
		if (triangle != null && level() instanceof ServerLevel server
				&& net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(server.getBlockState(triangle).getBlock()).getPath().equals("triangolo_emergenza")) {
			server.removeBlock(triangle, false);
		}
		triangle = null;
	}

	public VehicleType kind() {
		return kind;
	}

	public int color() {
		return Math.floorMod(entityData.get(COLOR), VehicleType.COLORS);
	}

	public void setColor(int color) {
		entityData.set(COLOR, Math.floorMod(color, VehicleType.COLORS));
	}

	public UUID owner() {
		return owner;
	}

	public void setOwner(UUID owner) {
		this.owner = owner;
	}

	/** Driven by the city (traffic, buses): moved by the {@link TrafficDirector}, never saved, never steered by players. */
	public boolean isTraffic() {
		return entityData.get(TRAFFIC);
	}

	public void setTraffic(boolean traffic) {
		entityData.set(TRAFFIC, traffic);
		setNoAi(traffic);
		setNoGravity(traffic);
	}

	/** The car of the driving school: of a drive of a player with the instructor, or of a lesson passing in the traffic. */
	public boolean isSchool() {
		return entityData.get(SCHOOL);
	}

	public boolean isDuty() {
		return entityData.get(DUTY);
	}

	public void setDuty(boolean duty) {
		entityData.set(DUTY, duty);
	}

	public void setSchool(boolean school) {
		entityData.set(SCHOOL, school);
	}

	/** A car stopped by a minor crash: the hazard lights blink and it is nobody's to drive. */
	public boolean isIncident() {
		return entityData.get(INCIDENT);
	}

	public int siren() {
		return entityData.get(SIREN);
	}

	void setSiren(int how) {
		entityData.set(SIREN, how);
	}

	/** What it does with its ladder, its crane, its shutters. */
	public Opera opera() {
		long since = entityData.get(OPERA_DA);
		if (since == 0) {
			return Opera.FERMA;
		}
		org.joml.Vector3fc o = entityData.get(OPERA);
		return new Opera(o.x(), o.y(), o.z(), Math.abs(since), since < 0);
	}

	public void opera(Opera o) {
		entityData.set(OPERA, new org.joml.Vector3f(o.giro(), o.alza(), o.allunga()));
		entityData.set(OPERA_DA, o == Opera.FERMA ? 0L : o.chiude() ? -Math.max(1, o.da()) : Math.max(1, o.da()));
	}

	public void setIncident(boolean incident) {
		entityData.set(INCIDENT, incident);
	}

	/** How far it went in the last tick, east and south (blocks): the same for the vehicles of the players and those the city moves. */
	public double paceX() {
		return paceX;
	}

	public double paceZ() {
		return paceZ;
	}

	/** How fast it really goes, in blocks a tick. On the server the movement of what a player drives is always nothing (it is the client that moves it): this is what counts there. */
	public double passo() {
		return andatura.viva(level().getGameTime()) ? andatura.blocchi(level().getGameTime()) : Math.hypot(paceX, paceZ);
	}

	/** Whether it is lent for a shift (see {@link VehiclesFeature#affida}). */
	public boolean dittaria() {
		return ditta;
	}

	void setDitta(boolean ditta) {
		this.ditta = ditta;
	}

	/** A taxi called by a player ({@link TaxiService}): driven by the city, with a roof sign; the customer sits next to the driver. */
	public boolean isTaxi() {
		return entityData.get(TAXI);
	}

	public void setTaxi(boolean taxi) {
		entityData.set(TAXI, taxi);
		if (taxi) {
			setTraffic(true);
		}
	}

	/** A taxi that waits at a rank, with its sign on the roof: nobody at the wheel, one calls one with the phone. */
	public void setRank(boolean rank) {
		entityData.set(TAXI, rank);
	}

	/** The three-wheeler of a street vendor: crates of fruit behind, a loudspeaker on the roof; driven by the city, with the vendor on board or beside it. */
	public boolean isSeller() {
		return entityData.get(SELLER);
	}

	public void setSeller(boolean seller) {
		entityData.set(SELLER, seller);
		if (seller) {
			setTraffic(true);
		}
	}

	/** What is written, and not shown, on one that stands there to be looked at: one may sit in it, and it goes nowhere (phase 28 [FA-14]). */
	public static final String IN_MOSTRA = "in_mostra";

	/** Parked along a kerb by the city ({@link ParkedCars}): locked, never saved. */
	public boolean isParked() {
		return entityData.get(PARKED);
	}

	public void setParked(boolean parked) {
		entityData.set(PARKED, parked);
		setNoAi(parked);
	}

	@Override
	public boolean shouldBeSaved() {
		return !isTraffic() && !isParked() && super.shouldBeSaved();
	}

	/** Current signed speed of the driving simulation (authoritative side). */
	public float drivingSpeed() {
		return speed;
	}

	// ------------------------------------------------------------------ persistence

	/** What has been used and not yet taken from the tank: a packet every twentieth of a litre, not one a tick. */
	private double used;
	private boolean warnedReserve;
	/** The part of its pace a scooter for hire keeps where it is now. */
	private float walkingPace = 1f;
	private java.util.UUID lastRider;

	/** What turns on the tracked one, on the server; whether who drives may aim it, where one has stopped to do it (phase 28 [FA-47]). */
	private Torretta torretta = Torretta.AVANTI;
	public boolean miraChiGuida;

	public Torretta torretta() {
		return torretta;
	}

	/** Who aims it: who sits in the turret, or who drives where that is allowed. */
	private Entity mira() {
		return getPassengers().size() > 1 && getPassengers().get(1) instanceof Player second ? second : miraChiGuida && getFirstPassenger() instanceof Player first ? first : null;
	}

	private void punta() {
		Entity who = mira();
		Torretta then = who == null ? torretta.torna() : torretta.segue(who.getYHeadRot(), who.getXRot(), getYRot());
		if (!then.equals(torretta)) {
			torretta = then;
			opera(then.avanti() ? Opera.FERMA : Opera.cannone(then.giro(), then.alza(), level().getGameTime()));
		}
	}

	/** The litres in the tank. */
	public float fuel() {
		float now = entityData.get(FUEL);
		return now < 0 ? Carburante.capacity(kind) : now;
	}

	/** How many litres the tank holds. */
	public float tank() {
		return Carburante.capacity(kind);
	}

	/** Some litres into the tank, never more than it holds. */
	public void refuel(float litres) {
		entityData.set(FUEL, Math.min(tank(), fuel() + litres));
		warnedReserve = false;
	}

	/** The tank, tick by tick (phase 19 [UL-21]): what one has on getting in, the reserve, and dry. On the server. */
	private void consuma(ServerPlayer driver, double moved) {
		if (!fuelled()) {
			return;
		}
		double factor = it.trapanimafia.core.TrapaniConfig.get().vehicles.fuelFactor;
		if (!driver.getUUID().equals(lastRider)) {
			lastRider = driver.getUUID();
			driver.sendOverlayMessage(Component.translatable("trapani_mafia.carburante.livello", String.format(java.util.Locale.ROOT, "%.1f", fuel()), (int) Math.round(Carburante.range(kind, fuel(), factor))));
		}
		if (moved > 0.01 && moved < 3) {
			used += moved * Carburante.perBlock(kind, factor);
			if (used >= 0.05 || used >= fuel()) {
				entityData.set(FUEL, (float) Math.max(0, fuel() - used));
				used = 0;
				if (!warnedReserve && fuel() > 0 && Carburante.reserve(kind, fuel())) {
					warnedReserve = true;
					driver.sendOverlayMessage(Component.translatable("trapani_mafia.carburante.riserva", String.format(java.util.Locale.ROOT, "%.1f", fuel())));
				}
			}
		}
		if (fuel() <= 0 && tickCount % 60 == 0) {
			driver.sendOverlayMessage(Component.translatable("trapani_mafia.carburante.secco"));
		}
	}

	/** Whether the fuel of this vehicle is the player's business: theirs, not a bus or a taxi, with fuel on in the configuration. */
	private boolean fuelled() {
		return it.trapanimafia.core.TrapaniConfig.get().vehicles.fuel && owner != null && Carburante.counts(kind) && !isTaxi() && !ditta;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putFloat("carburante", entityData.get(FUEL));
		out.putInt("stazione", stazione.ordinal());
		out.putBoolean("ditta", ditta);
		out.putInt("color", color());
		out.putBoolean("scuola", isSchool());
		out.putInt("stato", condition());
		if (triangle != null) {
			out.putLong("triangolo", triangle.asLong());
		}
		if (owner != null) {
			out.store("owner", UUIDUtil.CODEC, owner);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		setColor(in.getIntOr("color", 0));
		stazione = Radio.Stazione.values()[Math.clamp(in.getIntOr("stazione", 0), 0, Radio.Stazione.values().length - 1)];
		setSchool(in.getBooleanOr("scuola", false));
		entityData.set(FUEL, in.getFloatOr("carburante", -1f));
		ditta = in.getBooleanOr("ditta", false);
		entityData.set(CONDITION, Math.clamp(in.getIntOr("stato", 100), 0, 100));
		long t = in.getLongOr("triangolo", Long.MIN_VALUE);
		triangle = t == Long.MIN_VALUE ? null : net.minecraft.core.BlockPos.of(t);
		owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	/** No hearts on the HUD while driving: vehicles do not take damage. */
	@Override
	public boolean showVehicleHealth() {
		return false;
	}

	@Override
	public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
		return false;
	}

	// ------------------------------------------------------------------ passengers

	/** The place of the stretcher in the room of an ambulance, and that of who comes along, beside the driver (phase 27). */
	private static final int BARELLA = 2, ACCANTO = 1;

	/** Who asks to come along on an ambulance that is not theirs: a friend of who lies in it. True when they are let in. Set by the health service, that comes later. */
	public static volatile java.util.function.BiPredicate<VehicleEntity, ServerPlayer> accompagna;

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		if (kind == VehicleType.AMBULANZA) {
			boolean bed = passenger instanceof it.trapanimafia.residents.entity.Giaciglio;
			return getPassengers().stream().filter(p -> p instanceof it.trapanimafia.residents.entity.Giaciglio == bed).count() < (bed || isTraffic() ? 1 : 2);
		}
		if (isTaxi() || !kind.bus()) {
			return getPassengers().size() < (isTaxi() ? 1 : kind.seatCount());
		}
		// a player always sits; the people of the town stand in the aisle when the seats are taken
		return passenger instanceof Player ? freeSeat() >= 0 : getPassengers().size() < kind.places();
	}

	/** The first seat nobody has, or -1. */
	private int freeSeat() {
		int[] now = seats();
		for (int i = 0; i < kind.seatCount(); i++) {
			if (now[i] == 0) {
				return i;
			}
		}
		return -1;
	}

	/** Who stands in the aisle of a bus, a hand on the rail, and who rides an electric scooter. */
	@Override
	public boolean standing(Entity passenger) {
		return kind == VehicleType.MONOPATTINO || kind.bus() && seatOf(passenger) >= kind.seatCount();
	}

	@Override
	public LivingEntity getControllingPassenger() {
		return !isTraffic() && !isParked() && kind != VehicleType.AUTOEMOTECA && getFirstPassenger() instanceof Player p ? p : null;
	}

	/** Whether who drives has gone up into the turret to aim: nobody else is there, and the vehicle stands where one may (phase 28 [FA-47]). */
	private boolean inTorretta() {
		return miraChiGuida && kind.torretta() && getPassengers().size() == 1;
	}

	/** Seat positions; x is to the driver's left (in Italy the driver sits on the left). */
	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		int taken = kind.bus() ? seatOf(passenger) : -1;
		int index = taken >= 0 ? taken : kind == VehicleType.AMBULANZA ? posto(passenger) : Math.max(0, getPassengers().indexOf(passenger)) + (isTaxi() || inTorretta() ? 1 : 0);
		boolean onFoot = kind.bus() && index >= kind.seatCount();
		float[] s = onFoot ? kind.place(index) : kind.seat(Math.min(index, kind.seatCount() - 1));
		// the citizens are held by their feet, the players by the hips; who stands has the feet on the floor
		double y = onFoot ? s[1] : kind.bus() && passenger instanceof CittadinoEntity c ? s[1] + CUSHION - HIPS * c.visualScale() : s[1];
		return new Vec3(s[0], y, s[2]).yRot(-getYRot() * Mth.DEG_TO_RAD);
	}

	/** Which place of an ambulance is somebody's: the stretcher in the room behind; who drives it, when it is a player's; who comes along. */
	private int posto(Entity passenger) {
		if (passenger instanceof it.trapanimafia.residents.entity.Giaciglio) {
			return BARELLA;
		}
		if (isTraffic()) {
			return ACCANTO;
		}
		int before = 0;
		for (Entity p : getPassengers()) {
			if (p == passenger) {
				break;
			}
			before += p instanceof it.trapanimafia.residents.entity.Giaciglio ? 0 : 1;
		}
		return Math.min(before, ACCANTO);
	}

	/** On a bus: the seats, each with the number of who has it, or 0. */
	private int[] seats() {
		String now = entityData.get(SEATS);
		if (!now.equals(seatsRead) || seats.length != kind.places()) {
			int[] read = new int[kind.places()];
			String[] words = now.split(",");
			for (int i = 0; i < Math.min(read.length, words.length); i++) {
				read[i] = words[i].isEmpty() ? 0 : Integer.parseInt(words[i]);
			}
			seats = read;
			seatsRead = now;
		}
		return seats;
	}

	private int seatOf(Entity passenger) {
		int[] now = seats();
		for (int i = 0; i < now.length; i++) {
			if (now[i] == passenger.getId()) {
				return i;
			}
		}
		return -1;
	}

	private void seat(int seat, int who) {
		int[] now = seats();
		StringBuilder words = new StringBuilder();
		for (int i = 0; i < now.length; i++) {
			words.append(i == 0 ? "" : ",").append(i == seat ? who : now[i]);
		}
		entityData.set(SEATS, words.toString());
	}

	/** Nobody changes place when somebody gets off: a player takes the first seat that is free, the others any. */
	@Override
	protected void addPassenger(Entity passenger) {
		if (kind.bus() && level() instanceof ServerLevel && seatOf(passenger) < 0) {
			int[] now = seats();
			// a seat if there is one (a player the first free one, the others any), otherwise a place on foot
			int from = 0, to = kind.seatCount();
			int free = 0;
			for (int i = from; i < to; i++) {
				free += now[i] == 0 ? 1 : 0;
			}
			if (free == 0 && !(passenger instanceof Player)) {
				from = kind.seatCount();
				to = now.length;
				for (int i = from; i < to; i++) {
					free += now[i] == 0 ? 1 : 0;
				}
			}
			int skip = free == 0 || passenger instanceof Player ? 0 : getRandom().nextInt(free);
			for (int i = from; i < to; i++) {
				if (now[i] == 0 && skip-- == 0) {
					seat(i, passenger.getId());
					break;
				}
			}
		}
		super.addPassenger(passenger);
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (kind.bus() && level() instanceof ServerLevel && seatOf(passenger) >= 0) {
			seat(seatOf(passenger), 0);
		}
	}

	/** On a screen a vehicle leans with the street (phase 32-bis [NC2-14]), and who rides goes with their seat: from where they would be over its foot to where they are. The screens say how. */
	public static volatile java.util.function.BiFunction<VehicleEntity, Vec3, Vec3> inclinato = (vehicle, at) -> at;

	/** Who rides on a bus looks ahead, and turns the head only so far. */
	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		super.positionRider(passenger, !level().isClientSide() ? move : (who, x, y, z) -> {
			Vec3 at = inclinato.apply(this, new Vec3(x - getX(), y - getY(), z - getZ()));
			move.accept(who, getX() + at.x, getY() + at.y, getZ() + at.z);
		});
		if (passenger instanceof it.trapanimafia.residents.entity.Giaciglio) { // the stretcher is held fast to the floor
			passenger.setYRot(getYRot());
			passenger.yRotO = yRotO;
		}
		if (kind.bus() && passenger instanceof CittadinoEntity c) {
			float turn = Math.clamp(Mth.wrapDegrees(c.getYHeadRot() - getYRot()), -70f, 70f);
			c.setYRot(getYRot());
			c.setYBodyRot(getYRot());
			c.setYHeadRot(getYRot() + turn);
		}
	}

	/** One gets off a bus by the door, on the right, on to the pavement when there is one. */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		if (kind.bus()) {
			for (double out : new double[] {0.9, 1.5, 2.2, 3.0}) {
				for (double along : new double[] {-0.2, 0.8, -1.2}) {
					Vec3 at = position().add(new Vec3(-(kind.width() / 2 + out), 0, along).yRot(-getYRot() * Mth.DEG_TO_RAD));
					net.minecraft.core.BlockPos here = net.minecraft.core.BlockPos.containing(at.x, getY() + 0.6, at.z);
					for (int up = 1; up >= -1; up--) {
						Vec3 floor = net.minecraft.world.entity.vehicle.DismountHelper.findSafeDismountLocation(passenger.getType(), level(), here.above(up), false);
						if (floor != null) {
							return floor;
						}
					}
				}
			}
		}
		return super.getDismountLocationForPassenger(passenger);
	}

	/** What a bus has written over the windscreen: the number of the line and where it is going; empty when it is on no line. */
	public String sign() {
		return entityData.get(SIGN);
	}

	public void setSign(String words) {
		if (!words.equals(sign())) {
			entityData.set(SIGN, words);
		}
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND || player.isSecondaryUseActive() || player.isPassenger()) {
			return InteractionResult.PASS;
		}
		// towed to the pound: the removal is paid first (phase 16)
		if (player instanceof ServerPlayer sp && !Rimozione.release(this, sp)) {
			return InteractionResult.FAIL;
		}
		if (isTaxi() && isParked()) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("trapani_mafia.taxi.rank"));
			}
			return InteractionResult.FAIL;
		}
		if (isTaxi()) {
			if (!(player instanceof ServerPlayer sp)) {
				return InteractionResult.SUCCESS;
			}
			return TaxiService.board(this, sp) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
		}
		if (isTraffic() && kind.sanitario() && player instanceof ServerPlayer sp && accompagna != null && accompagna.test(this, sp)) {
			return InteractionResult.SUCCESS;
		}
		if (isTraffic() && !kind.bus()) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("trapani_mafia.vehicle.passing_by"));
			}
			return InteractionResult.FAIL;
		}
		if (isParked() && !sign().equals(IN_MOSTRA)) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("trapani_mafia.vehicle.parked_locked"));
			}
			return InteractionResult.FAIL;
		}
		if (isIncident()) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("trapani_mafia.incidente.ferma"));
			}
			return InteractionResult.FAIL;
		}
		if (isSchool() && !Autoscuola.mayRide(player, this)) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("trapani_mafia.patente.non_tua"));
			}
			return InteractionResult.FAIL;
		}
		if (owner != null && !owner.equals(player.getUUID()) && getPassengers().isEmpty()) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("trapani_mafia.vehicle.locked"));
			}
			return InteractionResult.FAIL;
		}
		if (!canAddPassenger(player)) {
			return InteractionResult.PASS;
		}
		if (!level().isClientSide()) {
			player.startRiding(this);
			if (kind.bus() && player instanceof ServerPlayer sp) {
				LineBuses.get().aboard(this, sp);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (isTraffic() || isParked()) {
			return false;
		}
		if (source.getEntity() instanceof ServerPlayer p && p.isShiftKeyDown() && (owner == null || owner.equals(p.getUUID()))) {
			ejectPassengers();
			if (owner != null) {
				Registro.dove(this, Registro.RIPOSTO);
			}
			discard();
			p.sendOverlayMessage(Component.translatable("trapani_mafia.vehicle.parked", Component.translatable(kind.nameKey())));
			return true;
		}
		return false;
	}

	// ------------------------------------------------------------------ driving

	@Override
	protected void tickRidden(Player player, Vec3 input) {
		super.tickRidden(player, input);
		if (!canSimulateMovement()) {
			return;
		}
		float forward = player.zza;
		float strafe = player.xxa;
		Guida.Mano hand = Guida.mano;
		if (hand != null) {
			strafe = hand.volante(strafe, tickCount);
			forward = hand.pedale(forward, tickCount);
		}
		int state = condition();
		if (Danni.stalls(state, tickCount, getId())) {
			stalledUntil = tickCount + 40;
			player.sendOverlayMessage(Component.translatable("trapani_mafia.danni.spento"));
		}
		if (Carburante.counts(kind) && entityData.get(FUEL) == 0f && it.trapanimafia.core.TrapaniConfig.get().vehicles.fuel) {
			forward = 0; // dry: the server says so (consuma), here it only rolls to a stop
		}
		if (state <= 0 || tickCount < stalledUntil) {
			forward = 0; // broken down, or the engine has stalled: it only rolls to a stop
			if (state <= 0 && tickCount % 60 == 0) {
				player.sendOverlayMessage(Component.translatable("trapani_mafia.danni.panne", 0));
			}
		}
		if (forward > 0.01f) {
			// where one goes on foot the scooters for hire slow down by themselves (phase 19 [UL-25])
			if (kind == VehicleType.MONOPATTINO && tickCount % 5 == 0) {
				walkingPace = Monopattini.limit(level(), getX(), getZ());
			}
		}
		speed = Guida.spinta(kind, speed, forward, kind.maxSpeed() * Danni.pace(state) * walkingPace);
		float turn = Guida.sterza(kind, speed, strafe);
		if (turn != 0) {
			setYRot(getYRot() - turn);
		}
		setYBodyRot(getYRot());
		setYHeadRot(getYRot());
	}

	@Override
	protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
		return new Vec3(0, 0, 1);
	}

	@Override
	protected float getRiddenSpeed(Player player) {
		return speed;
	}

	/** Which way the trailer of a tractor looks: it follows the hitch, so it comes round after it (on the screen only). */
	private float trailer = Float.NaN, trailerBefore;

	public float trailerYaw(float partial) {
		return Float.isNaN(trailer) ? getYRot() : trailerBefore + net.minecraft.util.Mth.wrapDegrees(trailer - trailerBefore) * partial;
	}

	private void tow() {
		if (Float.isNaN(trailer)) {
			trailer = getYRot();
		}
		trailerBefore = trailer;
		double gone = Math.hypot(getX() - xo, getZ() - zo);
		// a pole of two blocks and a half behind the hitch
		trailer += net.minecraft.util.Mth.wrapDegrees(getYRot() - trailer) * (float) Math.min(1, gone / 2.6);
	}

	@Override
	public void move(net.minecraft.world.entity.MoverType type, net.minecraft.world.phys.Vec3 way) {
		double x = getX(), z = getZ();
		super.move(type, way);
		if (type == net.minecraft.world.entity.MoverType.PLAYER && !level().isClientSide()) {
			andatura.segna(Math.hypot(getX() - x, getZ() - z), level().getGameTime());
		}
	}

	/** The station the radio is on, whether or not somebody is there to hear it. */
	public Radio.Stazione stazione() {
		return stazione;
	}

	void stazione(Radio.Stazione station) {
		stazione = station;
	}

	/** What is on now. */
	public Radio.Stato radio() {
		return Radio.Stato.leggi(entityData.get(RADIO));
	}

	void radio(Radio.Stato now) {
		entityData.set(RADIO, now.scrivi());
	}

	@Override
	public void tick() {
		if (tickCount % 10 == 3 && !level().isClientSide()) {
			Radio.tick(this);
		}
		if (kind == VehicleType.TRATTORE && level().isClientSide()) {
			tow();
		}
		if (kind.torretta() && !isTraffic() && !isParked() && !level().isClientSide()) {
			punta();
		}
		super.tick();
		if (getControllingPassenger() == null) {
			speed = 0f;
		}
		if (!Double.isNaN(paceFromX)) {
			paceX = getX() - paceFromX;
			paceZ = getZ() - paceFromZ;
			double real = passo(), seen = Math.hypot(paceX, paceZ);
			if (seen > real && real > 0) { // two words in one tick: the way is right, the length is not
				paceX *= real / seen;
				paceZ *= real / seen;
			}
		}
		paceFromX = getX();
		paceFromZ = getZ();
		// a car of the driving school left from a drive that is no more (a restart of the server): the instructor took it back
		if (isSchool() && !isTraffic() && tickCount > 40 && level() instanceof ServerLevel && !Autoscuola.active(this)) {
			ejectPassengers();
			discard();
			return;
		}
		// what was lent for a shift that is no more (a restart of the server, a stretch of road that was not loaded when it ended): the firm fetched it
		if (ditta && tickCount > 200 && level() instanceof ServerLevel && !VehiclesFeature.IN_SERVIZIO.contains(getUUID())) {
			ejectPassengers();
			discard();
			return;
		}
		if (owner != null && level() instanceof ServerLevel && tickCount > 5) {
			if (tickCount < 60 && Registro.richiamato(getUUID())) { // its keys have called it elsewhere while it was here alone
				ejectPassengers();
				discard();
				return;
			}
			if (tickCount % 40 == 21) {
				Registro.osserva(this);
			}
		}
		// a car of the hire whose day is over: the firm took it back
		if (!VehiclesFeature.RECALLED.isEmpty() && VehiclesFeature.RECALLED.remove(getUUID())) {
			ejectPassengers();
			discard();
			return;
		}
		// a bike of the sharing left from a rental that is no more (a restart): the firm fetched it
		if (kind.pedals() && !isParked() && tickCount > 40 && level() instanceof ServerLevel && !Bici.active(this) && !Monopattini.active(this)) {
			ejectPassengers();
			discard();
			return;
		}
		// a car of a crash that is over or forgotten (a restart): it drove away
		if (isIncident() && tickCount > 40 && level() instanceof ServerLevel && !Incidenti.active(this)) {
			takeTriangle();
			discard();
			return;
		}
		if (level() instanceof ServerLevel server && getControllingPassenger() instanceof ServerPlayer driver) {
			Vec3 pos = position();
			double moved = lastServerPos == null ? 0 : pos.distanceTo(lastServerPos);
			lastServerPos = pos;
			consuma(driver, moved);
			double pace = passo(); // by what the player says: a word late is not a sudden stop, two together are not twice as fast
			boolean told = andatura.viva(level().getGameTime());
			if (pace > 0.2 && moved > 0 && moved < 4) { // farther in one tick is not driving: somebody has been taken elsewhere with their vehicle
				hitPedestrians(driver, pace);
			}
			// a knock with another vehicle: the minor crash (phase 19 [UL-24])
			if (moved > 0.05 && driver.getUUID().equals(owner) && !isSchool()) {
				Incidenti.check(driver, this);
			}
			// a run into something: going fast, stopped all at once
			int knock = isTraffic() || owner == null || kind.pedals() || !told ? 0 : Danni.knock(lastMoved, pace, kind.maxSpeed());
			if (knock > 0) {
				damage(knock, driver);
				Danni.knocked(driver, Danni.day(server));
			} else if (moved < 2) {
				Danni.drove(driver, Danni.day(server), moved);
			}
			lastMoved = told ? pace : 0;
		} else {
			lastServerPos = null;
			lastMoved = 0;
			lastRider = null;
		}
		// the engine that smokes, from the bonnet
		int puff = Danni.smoke(condition());
		if (level().isClientSide() && puff > 0 && tickCount % puff == 0) {
			double yaw = Math.toRadians(getYRot());
			double fx = getX() - Math.sin(yaw) * (kind.width() * 0.9), fz = getZ() + Math.cos(yaw) * (kind.width() * 0.9);
			level().addParticle(condition() < 25 ? net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE : net.minecraft.core.particles.ParticleTypes.SMOKE,
					fx + (random.nextDouble() - 0.5) * 0.3, getY() + kind.height() * 0.6, fz + (random.nextDouble() - 0.5) * 0.3, 0, 0.04, 0);
		}
	}

	/** Pedestrians are pushed aside; at speed, running into them is a crime that witnesses can report. */
	private void hitPedestrians(ServerPlayer driver, double moved) {
		long now = level().getGameTime();
		recentlyHit.values().removeIf(t -> now - t > 200);
		for (CittadinoEntity c : level().getEntitiesOfClass(CittadinoEntity.class, getBoundingBox().inflate(0.4))) {
			Vec3 away = c.position().subtract(position());
			away = away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize();
			c.push(away.x * 0.8, 0.3, away.z * 0.8);
			if (isSchool() && moved > 0.15) {
				Autoscuola.pedestrian(this);
			}
			if (moved > 0.3 && c.residentId() != null && recentlyHit.putIfAbsent(c.residentId(), now) == null) {
				TrapaniEvents.CRIME_COMMITTED.invoker().onCrime(driver, "investimento", 2, c.blockPosition(), c.residentId());
				Danni.knocked(driver, Danni.day((ServerLevel) level()));
			}
		}
	}
}
