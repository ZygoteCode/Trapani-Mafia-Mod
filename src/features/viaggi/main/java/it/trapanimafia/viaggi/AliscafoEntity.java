package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.live.mare.Navigazione;
import it.trapanimafia.world.live.mare.Viaggio;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The open deck astern of a hydrofoil for the Egadi (phase 9 [2]), where who has a ticket sits: it is where the clock says that hydrofoil is ({@link Navigazione}), on
 * the server and on every client. Once the harbour is behind, the day on the islands begins ({@link Gite}).
 */
public final class AliscafoEntity extends Entity {
	private static final EntityDataAccessor<Long> TRIP = SynchedEntityData.defineId(AliscafoEntity.class, EntityDataSerializers.LONG);
	/** Two rows of four on the deck behind the cabin: across, astern of the middle of the hull, in blocks. */
	private static final double[][] SEATS = {{-1.6, 12.6}, {-0.55, 12.6}, {0.55, 12.6}, {1.6, 12.6}, {-1.6, 13.7}, {-0.55, 13.7}, {0.55, 13.7}, {1.6, 13.7}};
	/** The deck over the water, and the seat over the deck. */
	private static final double DECK = 2.0, SEAT = 0.4;
	static final double WATER = TrapaniGrid.SEA_SURFACE_Y + 0.89;

	public AliscafoEntity(EntityType<? extends AliscafoEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(TRIP, Long.MIN_VALUE);
	}

	/** Which voyage: the day times sixteen, and its number in the day. */
	public long trip() {
		return entityData.get(TRIP);
	}

	void setTrip(long trip) {
		entityData.set(TRIP, trip);
	}

	static Viaggio voyage(long trip) {
		List<Viaggio> all = Navigazione.hydrofoils(Math.floorDiv(trip, 16));
		int k = (int) Math.floorMod(trip, 16);
		return k < all.size() ? all.get(k) : null;
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return InterpolationHandler.NO_OP;
	}

	private double clock() {
		return level().isClientSide() ? it.trapanimafia.world.live.funivia.Funivia.clientClock.getAsDouble() : level().getOverworldClockTime();
	}

	/** How high the deck is: the hydrofoil rises out of the water on its wings when it runs. */
	static double deck(Viaggio.Stato s) {
		return WATER + DECK + 1.7 * Math.clamp((s.speed() - 0.45) / 0.35, 0, 1);
	}

	/** Whether one gets on and off: lying at its berth, not about to leave. */
	static boolean boarding(Viaggio v, double clock) {
		return clock > v.arrives + 40 && clock < v.leaves - 60;
	}

	@Override
	public void tick() {
		super.tick();
		double clock = clock();
		Viaggio v = Double.isNaN(clock) ? null : voyage(trip());
		Viaggio.Stato s = v == null ? null : v.at(clock);
		if (s == null) {
			if (!level().isClientSide() && trip() != Long.MIN_VALUE) {
				for (Entity who : List.copyOf(getPassengers())) {
					if (who instanceof ServerPlayer sp) {
						Gite.home(sp);
					}
				}
				discard();
			}
			return;
		}
		setPos(s.x(), deck(s), s.z());
		setYRot(s.yaw());
		if (level().isClientSide()) {
			return;
		}
		if (getPassengers().isEmpty() && !boarding(v, clock)) {
			discard();
			return;
		}
		// out of the harbour: the day on the islands begins for whoever is aboard
		if (s.phase() == Viaggio.Fase.PARTE && Math.hypot(s.x() - v.berth.x(), s.z() - v.berth.z()) > 650) {
			for (Entity who : List.copyOf(getPassengers())) {
				if (who instanceof ServerPlayer sp) {
					Gite.begin(sp, CityCalendar.day((long) clock));
				}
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

	/** At the berth one steps onto the pier beside it; at sea one is taken back to the quay of Trapani with the next hydrofoil. */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		Viaggio v = voyage(trip());
		if (v != null && boarding(v, clock())) {
			return Gite.quay(v.berth);
		}
		if (passenger instanceof ServerPlayer sp) {
			sp.sendSystemMessage(Component.translatable("trapani_mafia.egadi.indietro"));
		}
		return Gite.quay(Navigazione.HYDROFOIL_A);
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		if (hand != InteractionHand.MAIN_HAND || player.isPassenger()) {
			return InteractionResult.PASS;
		}
		if (!(player instanceof ServerPlayer sp)) {
			return InteractionResult.SUCCESS;
		}
		Viaggio v = voyage(trip());
		if (v == null || !boarding(v, clock())) {
			sp.sendOverlayMessage(Component.translatable("trapani_mafia.egadi.non_ora"));
			return InteractionResult.FAIL;
		}
		if (!canAddPassenger(sp) || !Biglietteria.punch(sp, Biglietteria.Linea.EGADI)) {
			return InteractionResult.FAIL;
		}
		sp.startRiding(this);
		sp.sendOverlayMessage(Component.translatable("trapani_mafia.egadi.a_bordo"));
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
