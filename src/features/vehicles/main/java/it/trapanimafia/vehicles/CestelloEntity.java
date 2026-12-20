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
 * The truck of the electricians of the public lighting (phase 19 [UL-33], see the Luci of civic): parked under a lamp post that has gone out, the boom
 * unfolds and the electrician in the basket mends it. Luci says where it stands and when the boom is up; never saved, gone when nobody keeps it any more.
 * «Open» here is the boom up.
 */
public final class CestelloEntity extends Entity {
	private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(CestelloEntity.class, EntityDataSerializers.BOOLEAN);
	/** The crew of the public gardens, in their green, instead of the electricians (phase 19 [UL-35]). */
	private static final EntityDataAccessor<Boolean> GREEN = SynchedEntityData.defineId(CestelloEntity.class, EntityDataSerializers.BOOLEAN);

	private int kept;
	/** On the client: when the boom went up or came down, in ticks of this entity. */
	private int changed = -100;

	public CestelloEntity(EntityType<? extends CestelloEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(OPEN, false);
		builder.define(GREEN, false);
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

	/** The truck of the green crew of the public gardens. */
	public void green(boolean green) {
		entityData.set(GREEN, green);
	}

	public boolean green() {
		return entityData.get(GREEN);
	}

	/** Seconds since the boom went up, or came down. */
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
