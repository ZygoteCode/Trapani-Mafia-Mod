package it.trapanimafia.personaggi.fauna;

import it.trapanimafia.personaggi.PersonaggiFeature;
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
 * A bird of Trapani (E-70): a flamingo of the salt pans or a gull of the port. {@link Fauna} says where it is and what it does, tick by
 * tick; here there is only what everybody sees of it. It cannot be hurt nor caught (they are protected), it is in nobody's way and it is
 * never saved.
 */
public final class UccelloEntity extends Entity {
	private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(UccelloEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> YOUNG = SynchedEntityData.defineId(UccelloEntity.class, EntityDataSerializers.BOOLEAN);

	/** Server side: the tick of its life at which it was last looked after; whom nobody looks after goes away. */
	private int kept;

	// what the client makes of it: the act before this one and when it changed, the steps walked, the lean in the turns
	private Atto before = Atto.RIPOSO;
	private int changed = -100;
	private float steps, stepsBefore, pace, paceBefore, roll, rollBefore, tilt, tiltBefore;

	public UccelloEntity(EntityType<? extends UccelloEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(ACT, 0);
		builder.define(YOUNG, false);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	/** Which of the waders it is. */
	public Specie specie() {
		return Specie.di(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath());
	}

	public boolean gull() {
		return getType() == PersonaggiFeature.GABBIANO;
	}

	public Atto act() {
		return Atto.of(entityData.get(ACT));
	}

	public void act(Atto act) {
		if (act.ordinal() != entityData.get(ACT)) {
			entityData.set(ACT, act.ordinal());
		}
	}

	public boolean young() {
		return entityData.get(YOUNG);
	}

	public void young(boolean young) {
		entityData.set(YOUNG, young);
	}

	/** Puts it where it is in this tick, turned a little at a time towards where it looks. */
	/** For who moves one that belongs to no flock (phase 32 [AD-58]). */
	public void tieni(double x, double y, double z, float yaw, float turn) {
		keep(x, y, z, yaw, turn);
	}

	void keep(double x, double y, double z, float yaw, float turn) {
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
		double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo;
		float way = (float) Math.sqrt(dx * dx + dz * dz);
		boolean air = act().air();
		stepsBefore = steps;
		paceBefore = pace;
		rollBefore = roll;
		tiltBefore = tilt;
		if (!air) {
			steps += way;
		}
		pace += (Math.clamp(air ? 0 : way * (gull() ? 30 : 45), 0f, 1f) - pace) * 0.25f;
		roll += (Math.clamp(air ? Mth.wrapDegrees(getYRot() - yRotO) * 7 : 0, -42f, 42f) - roll) * 0.15f;
		tilt += (Math.clamp(air ? (float) (Mth.atan2(dy, Math.max(0.05, way)) * Mth.RAD_TO_DEG) * 0.7f : 0, -32f, 38f) - tilt) * 0.2f;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (ACT.equals(key) && level().isClientSide()) {
			Atto now = act();
			if (now != shown) {
				before = shown;
				shown = now;
				changed = tickCount;
			}
		}
	}

	private Atto shown = Atto.RIPOSO;

	/** What it was doing before, for the passage from one to the other. */
	public Atto before() {
		return before;
	}

	/** How far it has gone into what it does now, 0 to 1. */
	public float passage(float partial) {
		return Math.clamp((tickCount + partial - changed) / (act().air() || before.air() ? 6f : 12f), 0f, 1f);
	}

	/** The way walked, in blocks. */
	public float steps(float partial) {
		return Mth.lerp(partial, stepsBefore, steps);
	}

	/** How much it is walking, 0 to 1. */
	public float pace(float partial) {
		return Mth.lerp(partial, paceBefore, pace);
	}

	public float roll(float partial) {
		return Mth.lerp(partial, rollBefore, roll);
	}

	public float tilt(float partial) {
		return Mth.lerp(partial, tiltBefore, tilt);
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
