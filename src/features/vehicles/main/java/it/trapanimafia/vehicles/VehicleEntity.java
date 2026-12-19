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
public final class VehicleEntity extends Mob {
	private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> TRAFFIC = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> PARKED = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> TAXI = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> SELLER = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
	/** On a bus: who has each seat, by the number of their entity, 0 where nobody sits; and what is written over the windscreen. */
	private static final EntityDataAccessor<String> SEATS = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<String> SIGN = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.STRING);
	/** How far the seat of a bus is over the point that the seats of the players are measured from, and the hips of who sits over their feet. */
	private static final double CUSHION = 0.2, HIPS = 0.58;

	private final VehicleType kind;
	private UUID owner;
	private float speed;
	private Vec3 lastServerPos;
	private final Map<UUID, Long> recentlyHit = new HashMap<>();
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
		builder.define(SELLER, false);
		builder.define(SEATS, "");
		builder.define(SIGN, "");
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

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putInt("color", color());
		if (owner != null) {
			out.store("owner", UUIDUtil.CODEC, owner);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		setColor(in.getIntOr("color", 0));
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

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().size() < (isTaxi() ? 1 : kind.seatCount());
	}

	@Override
	public LivingEntity getControllingPassenger() {
		return !isTraffic() && getFirstPassenger() instanceof Player p ? p : null;
	}

	/** Seat positions; x is to the driver's left (in Italy the driver sits on the left). */
	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		int taken = kind.bus() ? seatOf(passenger) : -1;
		int index = taken >= 0 ? taken : Math.max(0, getPassengers().indexOf(passenger)) + (isTaxi() ? 1 : 0);
		float[] s = kind.seat(Math.min(index, kind.seatCount() - 1));
		// the citizens are held by their feet, the players by the hips
		double y = kind.bus() && passenger instanceof CittadinoEntity c ? s[1] + CUSHION - HIPS * c.visualScale() : s[1];
		return new Vec3(s[0], y, s[2]).yRot(-getYRot() * Mth.DEG_TO_RAD);
	}

	/** On a bus: the seats, each with the number of who has it, or 0. */
	private int[] seats() {
		String now = entityData.get(SEATS);
		if (!now.equals(seatsRead) || seats.length != kind.seatCount()) {
			int[] read = new int[kind.seatCount()];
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
			int free = 0;
			for (int id : now) {
				free += id == 0 ? 1 : 0;
			}
			int skip = free == 0 || passenger instanceof Player ? 0 : getRandom().nextInt(free);
			for (int i = 0; i < now.length; i++) {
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

	/** Who rides on a bus looks ahead, and turns the head only so far. */
	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		super.positionRider(passenger, move);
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
		if (isTraffic() && !kind.bus()) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("trapani_mafia.vehicle.passing_by"));
			}
			return InteractionResult.FAIL;
		}
		if (isParked()) {
			if (player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.translatable("trapani_mafia.vehicle.parked_locked"));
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
		if (forward > 0.01f) {
			speed = Math.min(kind.maxSpeed(), speed + kind.acceleration());
		} else if (forward < -0.01f) {
			speed = speed > 0 ? Math.max(0f, speed - kind.acceleration() * 3f) : Math.max(-kind.maxReverse(), speed - kind.acceleration());
		} else {
			speed *= 0.94f;
			if (Math.abs(speed) < 0.002f) {
				speed = 0f;
			}
		}
		if (Math.abs(speed) > 0.01f && Math.abs(strafe) > 0.01f) {
			float grip = Math.min(1f, Math.abs(speed) / (kind.maxSpeed() * 0.5f));
			setYRot(getYRot() - strafe * kind.turnDegrees() * grip * Math.signum(speed));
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

	@Override
	public void tick() {
		super.tick();
		if (getControllingPassenger() == null) {
			speed = 0f;
		}
		if (level() instanceof ServerLevel && getControllingPassenger() instanceof ServerPlayer driver) {
			Vec3 pos = position();
			double moved = lastServerPos == null ? 0 : pos.distanceTo(lastServerPos);
			lastServerPos = pos;
			if (moved > 0.2) {
				hitPedestrians(driver, moved);
			}
		} else {
			lastServerPos = null;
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
			if (moved > 0.3 && c.residentId() != null && recentlyHit.putIfAbsent(c.residentId(), now) == null) {
				TrapaniEvents.CRIME_COMMITTED.invoker().onCrime(driver, "investimento", 2, c.blockPosition(), c.residentId());
			}
		}
	}
}
