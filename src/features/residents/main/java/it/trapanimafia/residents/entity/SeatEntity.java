package it.trapanimafia.residents.entity;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * An invisible seat a citizen rides while sitting on a bench (riding gives the sitting pose). Never saved with the
 * chunk, it disappears as soon as nobody sits on it; the citizen faces the street.
 */
public final class SeatEntity extends Entity {
	/** Where the sitter stands up: the pavement in front of the bench. */
	private Vec3 standUpAt;
	/** The chair it is on, once found: when that is gone, one gets up [NC3-325]. */
	private net.minecraft.core.BlockPos chair;

	public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
		setNoGravity(true);
		setInvisible(true);
	}

	public void setStandUpAt(Vec3 at) {
		this.standUpAt = at;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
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

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && (!isVehicle() || tickCount > 20 * 60 * 10 && !(getFirstPassenger() instanceof net.minecraft.world.entity.player.Player))) {
			ejectPassengers();
			discard();
		} else if (!level().isClientSide() && tickCount == 1) {
			net.minecraft.core.BlockPos at = blockPosition();
			for (net.minecraft.core.BlockPos one : new net.minecraft.core.BlockPos[] {at, at.below()}) {
				chair = chair == null && it.trapanimafia.residents.sim.Seating.height(level().getBlockState(one)) > 0 ? one : chair;
			}
		} else if (!level().isClientSide() && chair != null && tickCount % 10 == 0 && it.trapanimafia.residents.sim.Seating.height(level().getBlockState(chair)) <= 0) {
			ejectPassengers();
			discard();
		}
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		return Vec3.ZERO;
	}

	@Override
	protected void positionRider(Entity passenger, Entity.MoveFunction move) {
		super.positionRider(passenger, move);
		if (passenger instanceof LivingEntity living) {
			living.setYBodyRot(getYRot());
			clampHead(living);
		}
	}

	@Override
	public void onPassengerTurned(Entity passenger) {
		if (passenger instanceof LivingEntity living) {
			clampHead(living);
		}
	}

	/** The sitter may look around, not behind its back. */
	private void clampHead(LivingEntity living) {
		float delta = Mth.wrapDegrees(living.getYHeadRot() - getYRot());
		float clamped = Math.clamp(delta, -100f, 100f);
		living.setYHeadRot(getYRot() + clamped);
		living.yHeadRotO = living.getYHeadRot();
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return standUpAt != null ? standUpAt : super.getDismountLocationForPassenger(passenger);
	}
}
