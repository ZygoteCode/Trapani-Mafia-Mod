package it.trapanimafia.events.traslochi;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.BiPredicate;

/**
 * The removal van of a move (phase 16, see the Traslochi of the events): parked by the front door with its back doors open while the boxes go in or come
 * out, then off along the street. The scene says where it is at every moment and whether the doors are open; never saved, gone when nobody keeps it any
 * more. Who helps takes a box from it, or puts one in.
 */
public final class FurgoneEntity extends Entity {
	private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(FurgoneEntity.class, EntityDataSerializers.BOOLEAN);
	/** Whether it is the van that takes to the prison (phase 16 [NC-79]) and not that of the removals. */
	private static final EntityDataAccessor<Boolean> TRADUZIONI = SynchedEntityData.defineId(FurgoneEntity.class, EntityDataSerializers.BOOLEAN);
	/** What the scene does when a player uses the van: true when something happened. */
	public static volatile BiPredicate<ServerPlayer, FurgoneEntity> use = (p, van) -> false;

	private int kept;
	/** On the client: when the doors began to open or to close, in ticks of this entity. */
	private int changed = -100;

	public FurgoneEntity(EntityType<? extends FurgoneEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(OPEN, false);
		builder.define(TRADUZIONI, false);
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

	void setTraduzioni() {
		entityData.set(TRADUZIONI, true);
	}

	/** Whether it is the one of the penitentiary police. */
	public boolean traduzioni() {
		return entityData.get(TRADUZIONI);
	}

	/** Seconds since the doors began to open or to close. */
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
	public InteractionResult interact(Player player, InteractionHand hand, net.minecraft.world.phys.Vec3 at) {
		if (hand != InteractionHand.MAIN_HAND || traduzioni()) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer p) {
			return use.test(p, this) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return true;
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
