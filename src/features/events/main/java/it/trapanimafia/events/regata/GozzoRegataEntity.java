package it.trapanimafia.events.regata;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A gozzo of the regatta with its crew of a quarter: four rowers and the helmsman. {@link Corsa} says where it is at every tick and what the crew
 * does; never saved, gone when nobody keeps it any more.
 */
public final class GozzoRegataEntity extends Entity {
	/** The lane, which is also the colour of the boat and of the jerseys. */
	private static final EntityDataAccessor<Integer> LANE = SynchedEntityData.defineId(GozzoRegataEntity.class, EntityDataSerializers.INT);
	/** What the crew does: the ordinal of {@link Corsa.Atto}. */
	private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(GozzoRegataEntity.class, EntityDataSerializers.INT);

	private int kept;

	public GozzoRegataEntity(EntityType<? extends GozzoRegataEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(LANE, 0);
		builder.define(ACT, 0);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	public void lane(int lane) {
		entityData.set(LANE, lane);
	}

	public int lane() {
		return Math.floorMod(entityData.get(LANE), Corsa.LANES);
	}

	public void act(Corsa.Atto act) {
		if (entityData.get(ACT) != act.ordinal()) {
			entityData.set(ACT, act.ordinal());
		}
	}

	public Corsa.Atto act() {
		int a = entityData.get(ACT);
		return a >= 0 && a < Corsa.Atto.values().length ? Corsa.Atto.values()[a] : Corsa.Atto.FERMO;
	}

	/** Whether one of us has the last thwart: whoever was there is not drawn (phase 32 [NC3-111]). */
	public boolean ospite() {
		return !getPassengers().isEmpty();
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().isEmpty();
	}

	@Override
	public boolean canBeCollidedWith(Entity other) {
		return false;
	}

	/** On the last thwart, their back to the bow, as one rows. */
	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		double yaw = Math.toRadians(getYRot()), back = 22 / 16.0;
		move.accept(passenger, getX() + Math.sin(yaw) * back, getY() + 0.62 - 0.6, getZ() - Math.cos(yaw) * back);
		passenger.setYBodyRot(getYRot() + 180);
	}

	/** Puts it where it is in this tick. */
	public void keep(double x, double y, double z, float yaw) {
		kept = tickCount;
		setPos(x, y, z);
		setYRot(yaw);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount - kept > 60) {
			discard();
		}
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
