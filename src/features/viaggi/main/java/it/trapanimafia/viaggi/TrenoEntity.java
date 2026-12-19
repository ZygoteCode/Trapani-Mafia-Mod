package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.live.funivia.Funivia;
import it.trapanimafia.world.live.treno.Treni;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The front car of a regional train, where who has a ticket sits (phase 9 [18]): where the clock says the train is ({@link Treni}), on the server and on every client.
 * One gets on at Trapani or at Paceco while it stands at the platform and gets off at the other one; who stays on past Paceco goes on to Marsala ({@link Gite}).
 */
public final class TrenoEntity extends Entity {
	private static final EntityDataAccessor<Long> RUN = SynchedEntityData.defineId(TrenoEntity.class, EntityDataSerializers.LONG);
	/** Eight seats in the middle of the car, four bays of two a side of the aisle: across, along. */
	private static final double[][] SEATS = {{-0.81, -3.75}, {0.81, -3.75}, {-0.81, -1.75}, {0.81, -1.75}, {-0.81, 0.25}, {0.81, 0.25}, {-0.81, 2.25}, {0.81, 2.25}};
	/** The floor over the rails, and the hips of who sits over the floor. */
	private static final double FLOOR = 1.125, SEAT = 0.42;
	/** Where each passenger got on: the middle of the train then. */
	private final Map<UUID, Double> from = new HashMap<>();

	public TrenoEntity(EntityType<? extends TrenoEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(RUN, Long.MIN_VALUE);
	}

	public long run() {
		return entityData.get(RUN);
	}

	void setRun(long run) {
		entityData.set(RUN, run);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return InterpolationHandler.NO_OP;
	}

	private double clock() {
		return level().isClientSide() ? Funivia.clientClock.getAsDouble() : level().getOverworldClockTime();
	}

	@Override
	public void tick() {
		super.tick();
		double clock = clock();
		Treni.Treno t = Double.isNaN(clock) ? null : Treni.run(run(), clock);
		if (t == null) {
			if (!level().isClientSide() && run() != Long.MIN_VALUE) {
				for (Entity who : List.copyOf(getPassengers())) {
					if (who instanceof ServerPlayer sp) {
						Gite.home(sp);
					}
				}
				discard();
			}
			return;
		}
		double[] c = t.car(0);
		setPos(c[0], c[1] + FLOOR, c[2]);
		setYRot((float) c[3]);
		if (level().isClientSide()) {
			return;
		}
		if (getPassengers().isEmpty() && !Treni.standing(t)) {
			discard();
			return;
		}
		for (Entity who : List.copyOf(getPassengers())) {
			Double boarded = from.get(who.getUUID());
			if (Treni.standing(t) && boarded != null && Math.abs(boarded - t.middle()) > 100) {
				who.stopRiding(); // arrived
				if (who instanceof ServerPlayer sp) {
					sp.sendOverlayMessage(Component.translatable(t.middle() == Treni.PACECO ? "trapani_mafia.treno.arrivo_paceco" : "trapani_mafia.treno.arrivo_trapani"));
				}
			} else if (t.out() && t.middle() > Treni.PACECO + 1200 && who instanceof ServerPlayer sp) {
				Gite.begin(sp, CityCalendar.day((long) clock), "marsala"); // on towards Marsala
			}
		}
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().size() < SEATS.length;
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		double[] seat = SEATS[Math.clamp(getPassengers().indexOf(passenger), 0, SEATS.length - 1)];
		return new Vec3(seat[0], SEAT, seat[1]).yRot(-getYRot() * Mth.DEG_TO_RAD);
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		from.remove(passenger.getUUID());
	}

	/** Onto the platform, on the side where there is ground to stand on. */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		double a = Math.toRadians(getYRot());
		Vec3 right = new Vec3(-Math.cos(a), 0, -Math.sin(a));
		for (double out : new double[] {2.4, -2.4, 3.4, -3.4}) {
			Vec3 at = position().add(right.scale(out));
			BlockPos here = BlockPos.containing(at.x, getY(), at.z);
			for (int up = 1; up >= -2; up--) {
				Vec3 floor = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), here.above(up), false);
				if (floor != null) {
					return floor;
				}
			}
		}
		return position().add(right.scale(2.4));
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		if (hand != InteractionHand.MAIN_HAND || player.isPassenger()) {
			return InteractionResult.PASS;
		}
		if (!(player instanceof ServerPlayer sp)) {
			return InteractionResult.SUCCESS;
		}
		Treni.Treno t = Treni.run(run(), clock());
		if (t == null || !Treni.standing(t)) {
			sp.sendOverlayMessage(Component.translatable("trapani_mafia.treno.porte_chiuse"));
			return InteractionResult.FAIL;
		}
		if (!canAddPassenger(sp) || !Biglietteria.punch(sp, Biglietteria.Linea.TRENO)) {
			return InteractionResult.FAIL;
		}
		sp.startRiding(this);
		from.put(sp.getUUID(), t.middle());
		sp.sendOverlayMessage(Component.translatable(t.out() ? "trapani_mafia.treno.verso_marsala" : "trapani_mafia.treno.verso_trapani"));
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
	}
}
