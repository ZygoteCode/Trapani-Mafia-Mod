package it.trapanimafia.viaggi;

import it.trapanimafia.world.live.funivia.Funivia;
import it.trapanimafia.world.live.funivia.Linea;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

/**
 * A cabin of the cableway one can get into (phase 9 [1, 16]): it is where the clock says the cabin of its ride is ({@link Funivia}), on the server and on every client,
 * so who sits in it climbs the mountain with the cabin that is drawn. It exists only while somebody is in it or it waits at a platform with a player near; the cabins
 * nobody uses are only drawn. One gets in at a platform with a ticket, and gets out at the other end; who crouches on the way closes the eyes and wakes up there.
 */
public final class CabinaEntity extends Entity {
	private static final EntityDataAccessor<Long> RIDE = SynchedEntityData.defineId(CabinaEntity.class, EntityDataSerializers.LONG);
	/** Four seats on each bench, the two benches facing each other: across, along. */
	private static final double[][] SEATS = {{-0.66, -0.56}, {-0.22, -0.56}, {0.22, -0.56}, {0.66, -0.56}, {-0.66, 0.56}, {-0.22, 0.56}, {0.22, 0.56}, {0.66, 0.56}};
	/** How high the hips of who sits are over the floor. */
	private static final double SEAT = 0.42;

	public CabinaEntity(EntityType<? extends CabinaEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(RIDE, Long.MIN_VALUE);
	}

	public long ride() {
		return entityData.get(RIDE);
	}

	void setRide(long ride) {
		entityData.set(RIDE, ride);
	}

	/** The cabin moves itself, on both sides: nothing to smooth from the server. */
	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return InterpolationHandler.NO_OP;
	}

	private double clock() {
		return level().isClientSide() ? Funivia.clientClock.getAsDouble() : level().getOverworldClockTime();
	}

	/** Whether a cabin is at a platform with its doors open: one gets in and out only then. */
	static boolean open(Funivia.Cabina c) {
		double u = c.ticks() % Linea.RIDE, at = Linea.atPlatform();
		return u > 25 && u < at || u > Linea.RIDE - at && u < Linea.RIDE - 25;
	}

	/** Whether it is at the platform where who came with it gets off: at the end of its half of the ring, before the wheel. */
	private static boolean arrived(Funivia.Cabina c) {
		double u = c.ticks() % Linea.RIDE, at = Linea.atPlatform();
		return u > Linea.RIDE - at * 0.65 && u < Linea.RIDE - at * 0.35;
	}

	@Override
	public void tick() {
		super.tick();
		double clock = clock();
		if (Double.isNaN(clock) || ride() == Long.MIN_VALUE) {
			return;
		}
		Funivia.Cabina c = Funivia.ride(ride(), clock);
		if (c == null) {
			if (!level().isClientSide()) {
				ejectPassengers();
				discard();
			}
			return;
		}
		Linea.Punto p = c.at();
		setPos(p.x(), p.y(), p.z());
		setYRot(p.yaw());
		if (level().isClientSide()) {
			return;
		}
		if (getPassengers().isEmpty() && !open(c)) {
			discard();
		} else if (arrived(c) && !getPassengers().isEmpty()) {
			for (Entity who : java.util.List.copyOf(getPassengers())) {
				who.stopRiding();
				if (who instanceof ServerPlayer sp) {
					sp.sendOverlayMessage(Component.translatable(c.up() ? "trapani_mafia.funivia.arrivo_erice" : "trapani_mafia.funivia.arrivo_trapani"));
				}
			}
		}
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().size() < Funivia.SEATS;
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		double[] seat = SEATS[Math.clamp(getPassengers().indexOf(passenger), 0, SEATS.length - 1)];
		return new Vec3(seat[0], SEAT, seat[1]).yRot(-getYRot() * Mth.DEG_TO_RAD);
	}

	/**
	 * Where one gets out: at a platform, on the side of the doors that faces away from the wheel; up in the air, at the platform it is going to, as if one had dozed off
	 * (who crouches on the way).
	 */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		Funivia.Cabina c = Funivia.ride(ride(), clock());
		if (c != null && open(c)) {
			double a = Math.toRadians(getYRot()), across = 1.7;
			Vec3 right = new Vec3(-Math.cos(a), 0, -Math.sin(a));
			Vec3 one = position().add(right.scale(across)), other = position().subtract(right.scale(across));
			double[] l1 = Linea.along(one.x, one.z), l2 = Linea.along(other.x, other.z);
			Vec3 out = Math.abs(l1[1]) > Math.abs(l2[1]) ? one : other;
			return new Vec3(out.x, Math.floor(getY()) + 1, out.z);
		}
		boolean up = c == null || c.up();
		double[] at = up ? Linea.column(Linea.LENGTH - 6, Linea.HALF + 2.2) : Linea.column(6, -Linea.HALF - 2.2);
		if (passenger instanceof ServerPlayer sp) {
			sp.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
			sp.sendSystemMessage(Component.translatable("trapani_mafia.funivia.occhi_chiusi").withStyle(ChatFormatting.GRAY));
		}
		return new Vec3(at[0], up ? Linea.MONTE_FLOOR : Linea.VALLE_FLOOR, at[1]);
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		if (hand != InteractionHand.MAIN_HAND || player.isPassenger()) {
			return InteractionResult.PASS;
		}
		if (!(player instanceof ServerPlayer sp)) {
			return InteractionResult.SUCCESS;
		}
		Funivia.Cabina c = Funivia.ride(ride(), clock());
		if (c == null || !open(c)) {
			sp.sendOverlayMessage(Component.translatable("trapani_mafia.funivia.porte_chiuse"));
			return InteractionResult.FAIL;
		}
		if (!canAddPassenger(sp)) {
			sp.sendOverlayMessage(Component.translatable("trapani_mafia.funivia.piena"));
			return InteractionResult.FAIL;
		}
		if (!Biglietteria.punch(sp, Biglietteria.Linea.FUNIVIA)) {
			return InteractionResult.FAIL;
		}
		sp.startRiding(this);
		sp.sendOverlayMessage(Component.translatable(c.up() ? "trapani_mafia.funivia.salita" : "trapani_mafia.funivia.discesa"));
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
