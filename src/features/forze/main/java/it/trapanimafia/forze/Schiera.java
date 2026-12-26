package it.trapanimafia.forze;

import it.trapanimafia.residents.entity.Portata;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * People who go at one step (phase 28 [FA-13]): the band that runs, a squad that marches. Whoever is in it is its passenger, on their feet, each in their place, as the rows of the processions are; the step is that of the clock, a hundred and
 * eighty to the minute at a run and a hundred and twenty at a march. Who has made it says where it is, tick by tick; never saved.
 */
public final class Schiera extends Entity implements Portata {
	public enum Passo {
		FERMO(20, 0), MARCIA(20, 0.62f), CORSA(40 / 3f, 1);

		/** How many ticks two steps take, and how wide they are. */
		final float ciclo, ampio;

		Passo(float ciclo, float ampio) {
			this.ciclo = ciclo;
			this.ampio = ampio;
		}
	}

	private static final EntityDataAccessor<Integer> FORMA = SynchedEntityData.defineId(Schiera.class, EntityDataSerializers.INT), PASSO = SynchedEntityData.defineId(Schiera.class, EntityDataSerializers.INT);
	/** From one to the next beside them, and to the one behind. */
	static final double ACCANTO = 1.15, DIETRO = 1.5;
	/** For how long it stays where nobody moves it any more. */
	private static final int LASCIATA = 60;

	private int kept;
	private float phase, phaseBefore, amount, amountBefore;

	public Schiera(EntityType<? extends Schiera> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(FORMA, 0x301);
		builder.define(PASSO, 0);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	/** How many side by side, and how many rows. */
	public void forma(int abreast, int rows) {
		entityData.set(FORMA, abreast << 8 | rows);
	}

	public int accanto() {
		return entityData.get(FORMA) >> 8;
	}

	public int file() {
		return entityData.get(FORMA) & 255;
	}

	public void passo(Passo p) {
		if (p.ordinal() != entityData.get(PASSO)) {
			entityData.set(PASSO, p.ordinal());
		}
	}

	public Passo passo() {
		return Passo.values()[Math.floorMod(entityData.get(PASSO), Passo.values().length)];
	}

	/** Puts it where it is in this tick. */
	public void tiene(double x, double y, double z, float yaw) {
		kept = tickCount;
		setPos(x, y, z);
		setYRot(yaw);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount - kept > LASCIATA) {
			ejectPassengers();
			discard();
			return;
		}
		Passo p = passo();
		phaseBefore = phase;
		amountBefore = amount;
		amount += (p.ampio - amount) * 0.25f;
		phase = (float) (level().getGameTime() % 120_000L % p.ciclo) / p.ciclo * Mth.TWO_PI;
		if (phase < phaseBefore) {
			phaseBefore -= Mth.TWO_PI;
		}
	}

	@Override
	public float stride(float partial) {
		return Mth.lerp(partial, phaseBefore, phase) / 0.6662f;
	}

	@Override
	public float width(float partial) {
		return Mth.lerp(partial, amountBefore, amount);
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().size() < accanto() * file();
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		return Vec3.ZERO;
	}

	@Override
	protected void positionRider(Entity passenger, Entity.MoveFunction move) {
		int k = getPassengers().indexOf(passenger), n = Math.max(1, accanto());
		if (k < 0) {
			return;
		}
		double right = (k % n - (n - 1) / 2.0) * ACCANTO, ahead = -(k / n) * DIETRO, a = Math.toRadians(getYRot());
		double x = getX() - Math.cos(a) * right - Math.sin(a) * ahead, z = getZ() - Math.sin(a) * right + Math.cos(a) * ahead;
		// who runs leaves the ground a little at every step
		double hop = amount > 0.8 ? 0.07 * Math.abs(Mth.sin(phase)) : 0;
		move.accept(passenger, x, Portata.suolo(level(), x, getY(), z) + hop, z);
		if (passenger instanceof LivingEntity living) {
			living.setYBodyRot(getYRot());
			living.setYHeadRot(getYRot() + Math.clamp(Mth.wrapDegrees(living.getYHeadRot() - getYRot()), -30f, 30f));
		}
	}

	@Override
	public void onPassengerTurned(Entity passenger) {
		if (passenger instanceof LivingEntity living) {
			living.setYBodyRot(getYRot());
		}
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return passenger.position();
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

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}
}
