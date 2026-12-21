package it.trapanimafia.civic.lavori;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A machine of the road works that take half a street (phase 19 [UL-19]): the mini excavator or the roller. It stands where the site wants it while a player
 * is about; in the hours of the men the renderer plays its work. Never saved, gone when the site no longer keeps it.
 */
public final class MezzoLavoriEntity extends Entity {
	private static final EntityDataAccessor<Boolean> ROLLER = SynchedEntityData.defineId(MezzoLavoriEntity.class, EntityDataSerializers.BOOLEAN),
			WORKING = SynchedEntityData.defineId(MezzoLavoriEntity.class, EntityDataSerializers.BOOLEAN);
	private int kept;

	public MezzoLavoriEntity(EntityType<? extends MezzoLavoriEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(ROLLER, false);
		builder.define(WORKING, false);
	}

	public boolean roller() {
		return entityData.get(ROLLER);
	}

	public boolean working() {
		return entityData.get(WORKING);
	}

	void set(boolean roller, boolean working) {
		entityData.set(ROLLER, roller);
		entityData.set(WORKING, working);
	}

	/** Kept where it is for a while more. */
	void keep() {
		kept = tickCount;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount - kept > 200) {
			discard();
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
