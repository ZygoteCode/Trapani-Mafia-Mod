package it.trapanimafia.events.basket;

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

/** The ball of the match when it is in the air or on the floor by itself; when a player holds it, it is in his hands (his model) and this one is not drawn. */
public final class PalloneEntity extends Entity {
	private static final EntityDataAccessor<Boolean> FREE = SynchedEntityData.defineId(PalloneEntity.class, EntityDataSerializers.BOOLEAN);
	/** Whether it is a football, that rolls, and not the ball of the basket. */
	private static final EntityDataAccessor<Boolean> CALCIO = SynchedEntityData.defineId(PalloneEntity.class, EntityDataSerializers.BOOLEAN);

	private int kept;

	public PalloneEntity(EntityType<? extends PalloneEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(FREE, false);
		builder.define(CALCIO, false);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 2);
	}

	public boolean calcio() {
		return entityData.get(CALCIO);
	}

	public void calcio(boolean football) {
		entityData.set(CALCIO, football);
	}

	public boolean free() {
		return entityData.get(FREE);
	}

	public void keep(double x, double y, double z, boolean free) {
		kept = tickCount;
		setPos(x, y, z);
		if (entityData.get(FREE) != free) {
			entityData.set(FREE, free);
		}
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
