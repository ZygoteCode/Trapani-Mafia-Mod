package it.trapanimafia.personaggi.fauna;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * An animal of a flock (phase 20 [PV-38]): a ewe of the Belice valley, the ram, a lamb, the dog. {@link Greggi} says where it is and what it does, tick by tick; here there
 * is only what everybody sees of it. It cannot be hurt, and it is never saved. The cars stop for it.
 */
public final class AnimaleEntity extends Entity {
	/** What it does; of a cat they are: it sits, it washes, it is frightened, it is curled up. */
	public enum Atto {
		RIPOSO, BRUCA, BELA, SDRAIATA
	}

	private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(AnimaleEntity.class, EntityDataSerializers.INT);
	/** The coat (0-3), and over it: 4 a lamb, 8 the ram, 16 a ewe with a bell. */
	private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(AnimaleEntity.class, EntityDataSerializers.INT);
	public static final int LAMB = 4, RAM = 8, BELL = 16;
	/** It is afraid, and shivers (phase 31 [CB-22]). */
	public static final int TREMA = 32;

	private int kept;
	private float steps, stepsBefore, pace, paceBefore;
	private Atto shown = Atto.RIPOSO, before = Atto.RIPOSO;
	private int changed = -100;

	public AnimaleEntity(EntityType<? extends AnimaleEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(ACT, 0);
		builder.define(LOOK, 0);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	public Atto act() {
		return Atto.values()[Math.clamp(entityData.get(ACT), 0, Atto.values().length - 1)];
	}

	public void act(Atto act) {
		if (act.ordinal() != entityData.get(ACT)) {
			entityData.set(ACT, act.ordinal());
		}
	}

	public int look() {
		return entityData.get(LOOK);
	}

	public void look(int look) {
		entityData.set(LOOK, look);
	}

	/** Whether it shivers. */
	public void trema(boolean yes) {
		if (is(TREMA) != yes) {
			look(yes ? look() | TREMA : look() & ~TREMA);
		}
	}

	public boolean is(int what) {
		return (look() & what) != 0;
	}

	/** Puts it where it is in this tick, turned a little at a time towards where it looks. */
	public void keep(double x, double y, double z, float yaw, float turn) {
		kept = tickCount;
		setPos(x, y, z);
		setYRot(Mth.approachDegrees(getYRot(), yaw, turn));
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide()) {
			if (tickCount - kept > 60) {
				discard();
			}
			return;
		}
		float way = (float) Math.hypot(getX() - xo, getZ() - zo);
		stepsBefore = steps;
		paceBefore = pace;
		steps += way;
		pace += (Math.clamp(way * 28, 0f, 1f) - pace) * 0.25f;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (ACT.equals(key) && level().isClientSide() && act() != shown) {
			before = shown;
			shown = act();
			changed = tickCount;
		}
	}

	public Atto before() {
		return before;
	}

	/** How far it has gone into what it does now, 0 to 1. */
	public float passage(float partial) {
		return Math.clamp((tickCount + partial - changed) / 9f, 0f, 1f);
	}

	public float steps(float partial) {
		return Mth.lerp(partial, stepsBefore, steps);
	}

	public float pace(float partial) {
		return Mth.lerp(partial, paceBefore, pace);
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
