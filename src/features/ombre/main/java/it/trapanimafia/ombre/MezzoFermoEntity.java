package it.trapanimafia.ombre;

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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiPredicate;

/** A van that has been parked for the morning, its back doors open: that of the unit with the dog, that of whoever goes round to talk (phase 30 [DD-14, DD-28]). Never saved, gone when nobody keeps it any more. */
public final class MezzoFermoEntity extends Entity {
	/** Which of them: its place in {@code MezzoFermoRenderer}. */
	static final int CINOFILI = 0, CAMPER = 1;
	private static final EntityDataAccessor<Integer> QUALE = SynchedEntityData.defineId(MezzoFermoEntity.class, EntityDataSerializers.INT);
	/** What happens when a player uses one. */
	static volatile BiPredicate<ServerPlayer, Integer> usa = (p, which) -> false;
	private int kept;

	public MezzoFermoEntity(EntityType<? extends MezzoFermoEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(QUALE, 0);
	}

	public int quale() {
		return entityData.get(QUALE);
	}

	void quale(int which) {
		entityData.set(QUALE, which);
	}

	void resta() {
		kept = tickCount;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount - kept > 80) {
			discard();
		}
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	public boolean canBeCollidedWith(Entity other) {
		return true;
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		return !(player instanceof ServerPlayer p) ? InteractionResult.SUCCESS : usa.test(p, quale()) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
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
