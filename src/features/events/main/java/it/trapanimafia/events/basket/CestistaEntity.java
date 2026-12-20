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

/**
 * Somebody on the floor of the Palasport: a player of either team or a referee, by his place in {@link Partita}, which says where he is and what he does at
 * every tick. Never saved; gone when nobody keeps him any more. The client remembers when the clip changed, so that a shot or a pass starts from the beginning.
 */
public final class CestistaEntity extends Entity {
	private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(CestistaEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(CestistaEntity.class, EntityDataSerializers.INT);

	private int kept;
	/** On the client: the clip seen last and the tick it began. */
	private int seenAct = -1;
	private int actSince;

	public CestistaEntity(EntityType<? extends CestistaEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(ROLE, 0);
		builder.define(ACT, 0);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	public void role(int role) {
		entityData.set(ROLE, role);
	}

	/** 0-4 home, 5-9 visitors, 10-11 referees. */
	public int role() {
		return Math.floorMod(entityData.get(ROLE), Partita.PLAYERS);
	}

	public void act(Partita.Atto act) {
		if (entityData.get(ACT) != act.ordinal()) {
			entityData.set(ACT, act.ordinal());
		}
	}

	public Partita.Atto act() {
		int a = entityData.get(ACT);
		return a >= 0 && a < Partita.Atto.values().length ? Partita.Atto.values()[a] : Partita.Atto.ATTESA;
	}

	/** How many ticks the present clip has been going, as the client sees it. */
	public int inAct() {
		return tickCount - actSince;
	}

	public void keep(double x, double y, double z, float yaw) {
		kept = tickCount;
		setPos(x, y, z);
		setYRot(yaw);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			int now = entityData.get(ACT);
			if (now != seenAct) {
				seenAct = now;
				actSince = tickCount;
			}
		} else if (tickCount - kept > 60) {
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
