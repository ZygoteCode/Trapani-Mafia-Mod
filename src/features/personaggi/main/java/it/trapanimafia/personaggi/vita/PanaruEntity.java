package it.trapanimafia.personaggi.vita;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The basket on its rope (A-28, P-13): hung from a balcony, it goes down to the street and up again hand over hand. What is in it, and what happens when somebody puts a hand in it, is the
 * business of who let it down. Never saved.
 */
public final class PanaruEntity extends Entity {
	/** The height of the hands that hold the rope. */
	private static final EntityDataAccessor<Float> TOP = SynchedEntityData.defineId(PanaruEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Byte> INSIDE = SynchedEntityData.defineId(PanaruEntity.class, EntityDataSerializers.BYTE);
	/** How fast it goes, in blocks a tick. */
	private static final double PACE = 0.055;

	/** What is in the basket. */
	public enum Inside {
		NOTHING, NOTE, THINGS
	}

	/** Somebody puts a hand in the basket. */
	@FunctionalInterface
	public interface Touched {
		InteractionResult by(Player player, InteractionHand hand);
	}

	private double goal;
	private Touched touched = (player, hand) -> InteractionResult.PASS;

	public PanaruEntity(EntityType<? extends PanaruEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	/** Hangs it from a height, where it stays until it is told to go somewhere. */
	public void hang(double x, double top, double z, Touched touched) {
		entityData.set(TOP, (float) top);
		snapTo(x, top - 1.1, z, 0f, 0f);
		goal = getY();
		this.touched = touched;
	}

	/** Goes to a height; never higher than the hands. */
	public void go(double y) {
		goal = Math.min(y, top() - 1.1);
	}

	public boolean moving() {
		return Math.abs(getY() - goal) > 1e-3;
	}

	public float top() {
		return entityData.get(TOP);
	}

	public void put(Inside what) {
		entityData.set(INSIDE, (byte) what.ordinal());
	}

	public Inside inside() {
		return Inside.values()[Math.clamp(entityData.get(INSIDE), 0, Inside.values().length - 1)];
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			return;
		}
		if (moving()) {
			double step = Math.clamp(goal - getY(), -PACE, PACE);
			setPos(getX(), getY() + step, getZ());
			if (tickCount % 12 == 0) {
				level().playSound(null, blockPosition(), SoundEvents.LEAD_TIED, SoundSource.NEUTRAL, 0.35f, 0.8f);
			}
		}
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
		return level().isClientSide() ? InteractionResult.SUCCESS : touched.by(player, hand);
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(TOP, 0f);
		builder.define(INSIDE, (byte) 0);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
