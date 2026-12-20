package it.trapanimafia.vehicles;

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
 * The water tanker of the Protezione civile (phase 19 [UL-7], see the Autobotte of civic): parked in a square of a quarter without water in the hours
 * written on the phone, the queue of the jerrycans behind it. The Autobotte says where it stands and when the valve is open; never saved, gone when nobody
 * keeps it any more. «Open» here is the water running.
 */
public final class AutobotteEntity extends Entity {
	private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(AutobotteEntity.class, EntityDataSerializers.BOOLEAN);

	private int kept;
	/** On the client: when the valve was opened or closed, in ticks of this entity. */
	private int changed = -100;

	public AutobotteEntity(EntityType<? extends AutobotteEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(OPEN, false);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (OPEN.equals(key)) {
			changed = tickCount;
		}
	}

	public void open(boolean open) {
		if (entityData.get(OPEN) != open) {
			entityData.set(OPEN, open);
		}
	}

	public boolean open() {
		return entityData.get(OPEN);
	}

	/** Seconds since the valve was opened, or closed. */
	public float sinceChange(float partial) {
		return (tickCount + partial - changed) / 20f;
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
		if (!level().isClientSide() && tickCount - kept > 200) {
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
