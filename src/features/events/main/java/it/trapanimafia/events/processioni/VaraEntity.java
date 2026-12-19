package it.trapanimafia.events.processioni;

import it.trapanimafia.residents.entity.Portata;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A vara in the streets, or a row of those who walk with it: who carries it, who has a candle or a drum, are its passengers, on their feet, each in
 * their place, so that all go at one step. The men sway as they walk, and the vara with them (the annacata): both sides work it out from the same clock.
 * {@link Processioni} says where it is; never saved.
 */
public final class VaraEntity extends Entity implements Portata {
	/** The rows that walk with a vara: how many side by side, and how many behind one another. */
	public enum Fila {
		/** The banner of the guilds, alone. */
		STENDARDO(1, 1),
		/** Three drums. */
		TAMBURI(3, 1),
		/** Two by two with a candle. */
		CERI(2, 2),
		/** The band, the winds and then the drums. */
		FIATI(3, 2), CASSA(2, 1),
		/** Who pulls the ropes of a cart. */
		FUNI(2, 3);

		public final int abreast, rows;

		Fila(int abreast, int rows) {
			this.abreast = abreast;
			this.rows = rows;
		}

		public int people() {
			return abreast * rows;
		}
	}

	/** The number of a group, or a hundred and the number of a row. */
	private static final EntityDataAccessor<Integer> WHAT = SynchedEntityData.defineId(VaraEntity.class, EntityDataSerializers.INT);
	/** 1 it is on the shoulders, 2 it goes, or sways where it is, 4 who carries it is under the poles. */
	private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(VaraEntity.class, EntityDataSerializers.INT);
	/** Who carries a vara, and the place of who gives the orders. */
	public static final int BEARERS = 8, CAPORALE = 8;
	/** One sway to a side and back, in ticks: the beat of the drum is half of it. */
	public static final int SWAY = 56;

	private int kept;
	// both sides: the clock of the sway, how much it sways, how high it is
	private float phase, phaseBefore, amount, amountBefore, height, heightBefore;
	private boolean first = true;

	public VaraEntity(EntityType<? extends VaraEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(WHAT, 0);
		builder.define(STATE, 0);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	public void group(Gruppo g) {
		entityData.set(WHAT, g.ordinal());
	}

	public void row(Fila f) {
		entityData.set(WHAT, 100 + f.ordinal());
	}

	/** The group on it, or null for a row of people. */
	public Gruppo group() {
		int what = entityData.get(WHAT);
		return what >= 0 && what < Gruppo.values().length ? Gruppo.values()[what] : null;
	}

	/** The row it is, or null for a vara. */
	public Fila row() {
		int what = entityData.get(WHAT) - 100;
		return what >= 0 && what < Fila.values().length ? Fila.values()[what] : null;
	}

	public void state(boolean lifted, boolean going, boolean manned) {
		int s = (lifted ? 1 : 0) | (going ? 2 : 0) | (manned ? 4 : 0);
		if (s != entityData.get(STATE)) {
			entityData.set(STATE, s);
		}
	}

	public boolean lifted() {
		return (entityData.get(STATE) & 1) != 0;
	}

	public boolean going() {
		return (entityData.get(STATE) & 2) != 0;
	}

	public boolean manned() {
		return (entityData.get(STATE) & 4) != 0;
	}

	/** Puts it where it is in this tick. */
	void keep(double x, double y, double z, float yaw) {
		kept = tickCount;
		setPos(x, y, z);
		setYRot(yaw);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount - kept > 60) {
			ejectPassengers();
			discard();
			return;
		}
		phaseBefore = phase;
		amountBefore = amount;
		heightBefore = height;
		boolean sways = lifted() && going();
		amount += ((sways ? 1 : 0) - amount) * 0.06f;
		phase = (float) (level().getGameTime() % SWAY) / SWAY * Mth.TWO_PI;
		if (phase < phaseBefore) {
			phaseBefore -= Mth.TWO_PI;
		}
		float up = lifted() ? 1 : 0;
		height = first ? up : Mth.approach(height, up, 0.07f);
		if (first) {
			heightBefore = height;
			amount = amountBefore = sways ? 1 : 0;
			phaseBefore = phase;
			first = false;
		}
	}

	// ------------------------------------------------------------------ the step

	@Override
	public float stride(float partial) {
		// two steps to a sway, whatever the way made: they mark time when it does not move
		return Mth.lerp(partial, phaseBefore, phase) / 0.6662f;
	}

	@Override
	public float width(float partial) {
		return 0.3f * Mth.lerp(partial, amountBefore, amount);
	}

	/** From -1 to 1: to which side it leans, as much as it does. */
	public float sway(float partial) {
		return Mth.sin(Mth.lerp(partial, phaseBefore, phase)) * Mth.lerp(partial, amountBefore, amount);
	}

	/** Forward and back within the step: three forward and two back, they say. */
	public float surge(float partial) {
		return Mth.sin(Mth.lerp(partial, phaseBefore, phase) * 2 + 0.8f) * Mth.lerp(partial, amountBefore, amount);
	}

	/** 0 on its trestles, 1 on the shoulders. */
	public float height(float partial) {
		float h = Mth.lerp(partial, heightBefore, height);
		return h * h * (3 - 2 * h);
	}

	/** How far to the side and forward the sway takes it, in blocks. */
	public static final float SIDE = 0.13f, FORWARD = 0.12f;

	// ------------------------------------------------------------------ the people

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		Fila f = row();
		return getPassengers().size() < (f != null ? f.people() : BEARERS + 1);
	}

	/** Where the passenger number k stands: to the right and forward of the middle. */
	private double[] place(int k) {
		Fila f = row();
		if (f != null) {
			double wide = f == Fila.CERI || f == Fila.FUNI ? 2.2 : 1.15, deep = f == Fila.FUNI ? 1.5 : 1.45;
			return new double[] {(k % f.abreast - (f.abreast - 1) / 2.0) * wide * (f == Fila.FUNI ? 0.5 : 1), -(k / f.abreast) * deep};
		}
		if (k == CAPORALE) {
			return new double[] {-1.15, 3.35};
		}
		double side = manned() ? 1.42 : 1.85;
		return new double[] {k % 2 == 0 ? side : -side, 2.05 - k / 2 * 1.36};
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		return Vec3.ZERO;
	}

	@Override
	protected void positionRider(Entity passenger, Entity.MoveFunction move) {
		int k = getPassengers().indexOf(passenger);
		if (k < 0) {
			return;
		}
		double[] p = place(k);
		float sway = k == CAPORALE || row() != null ? sway(1) * 0.4f : sway(1);
		double right = p[0] + sway * SIDE, ahead = p[1] + (row() != null ? 0 : surge(1) * FORWARD), a = Math.toRadians(getYRot());
		double x = getX() - Math.cos(a) * right - Math.sin(a) * ahead, z = getZ() - Math.sin(a) * right + Math.cos(a) * ahead;
		move.accept(passenger, x, ground(x, z), z);
		if (passenger instanceof LivingEntity living) {
			living.setYBodyRot(getYRot());
			float turn = Mth.wrapDegrees(living.getYHeadRot() - getYRot());
			living.setYHeadRot(getYRot() + Math.clamp(turn, -40f, 40f));
		}
	}

	@Override
	public void onPassengerTurned(Entity passenger) {
		if (passenger instanceof LivingEntity living) {
			living.setYBodyRot(getYRot());
		}
	}

	/** The paving there: each of them walks on it, up the steps and down, whatever the middle of the vara does. */
	private double ground(double x, double z) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int y = Mth.floor(getY() + 1.05); y >= Mth.floor(getY()) - 2; y--) {
			at.set(Mth.floor(x), y, Mth.floor(z));
			VoxelShape shape = level().getBlockState(at).getCollisionShape(level(), at);
			if (!shape.isEmpty()) {
				double top = y + shape.max(net.minecraft.core.Direction.Axis.Y);
				if (top <= getY() + 1.1) {
					return top;
				}
			}
		}
		return getY();
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return passenger.position();
	}

	// ------------------------------------------------------------------ what it is not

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
