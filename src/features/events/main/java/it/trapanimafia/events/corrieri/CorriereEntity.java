package it.trapanimafia.events.corrieri;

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
 * The van of a courier (phase 19 [UL-9], see the Corrieri of the events): stopped in double file before a door with the hazard lights on and the side door
 * open while the courier rings the intercom, then off along the street. The round says where it is at every moment, whether the door is open and which
 * of the three invented firms it is; never saved, gone when nobody keeps it any more.
 */
public final class CorriereEntity extends Entity {
	private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(CorriereEntity.class, EntityDataSerializers.BOOLEAN);
	/** Which firm: 0 Spedizioni Ponente, 1 Corriere Grecale, 2 Pacchi Levante; 3 the van of the morning supplies to the shops. */
	private static final EntityDataAccessor<Integer> FIRM = SynchedEntityData.defineId(CorriereEntity.class, EntityDataSerializers.INT);
	/** What the scene does when a player uses the van: true when something happened. */
	public static volatile BiPredicate<ServerPlayer, CorriereEntity> use = (p, van) -> false;

	private int kept;
	/** On the client: when the side door began to open or to close, in ticks of this entity. */
	private int changed = -100;

	public CorriereEntity(EntityType<? extends CorriereEntity> type, Level level) {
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
		entityData.set(FIRM, Math.floorMod(firm, 4));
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
