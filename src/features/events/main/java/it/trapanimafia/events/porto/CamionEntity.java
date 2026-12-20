package it.trapanimafia.events.porto;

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
 * A lorry of the port (phase 19 [UL-27], see the PortoMerci of the events): in the queue on the quay for the ferry of the evening, up the ramp into the
 * hold, or down from it in the morning and off out of the port. The scene says where it is at every moment and which curtains it has; never saved, gone
 * when nobody keeps it any more.
 */
public final class CamionEntity extends Entity {
	private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(CamionEntity.class, EntityDataSerializers.BOOLEAN);
	/** Which curtains: 0 blue, 1 grey, 2 red. */
	private static final EntityDataAccessor<Integer> FIRM = SynchedEntityData.defineId(CamionEntity.class, EntityDataSerializers.INT);
	/** What the scene does when a player uses the van: true when something happened. */
	public static volatile BiPredicate<ServerPlayer, CamionEntity> use = (p, van) -> false;

	private int kept;
	/** On the client: when the side door began to open or to close, in ticks of this entity. */
	private int changed = -100;

	public CamionEntity(EntityType<? extends CamionEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(OPEN, false);
		builder.define(FIRM, 0);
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

	public int firm() {
		return entityData.get(FIRM);
	}

	public void firm(int firm) {
		entityData.set(FIRM, Math.floorMod(firm, 3));
	}

	/** Seconds since the side door began to open or to close. */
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
		if (hand != InteractionHand.MAIN_HAND) {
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
