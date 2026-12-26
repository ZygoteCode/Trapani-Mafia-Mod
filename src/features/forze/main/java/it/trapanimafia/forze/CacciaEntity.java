package it.trapanimafia.forze;

import it.trapanimafia.forze.Pilotaggio.Assetto;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The jet of who is learning (phase 28 [FA-45]): whoever sits in it steers it by looking, as {@link Pilotaggio} says, on their own side of the line as a boat is; behind them, drawn, who teaches. It passes through everything and hurts nothing,
 * and it is never far from the sea that is kept for it. Never saved.
 */
public final class CacciaEntity extends Entity {
	/** Where the eyes of who flies it are in the model: over the axis of the body, ahead of its middle, in blocks. */
	private static final double OCCHI_SU = 0.84, OCCHI_AVANTI = 3.02;
	private static final int LASCIATO = 60;

	private int kept;
	private double passo = 1.9;
	private float roll, rollPrima, yawPrima;

	public CacciaEntity(EntityType<? extends CacciaEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	/** It is still wanted: to be said at every tick. */
	void resta() {
		kept = tickCount;
	}

	public float roll(float partial) {
		return Mth.lerp(partial, rollPrima, roll);
	}

	/** How many blocks it does in a tick. */
	public double passo() {
		return passo;
	}

	/** How it lies now. */
	public Assetto assetto() {
		return new Assetto(getX(), getY(), getZ(), getYRot(), -getXRot(), roll, passo);
	}

	@Override
	public LivingEntity getControllingPassenger() {
		return getFirstPassenger() instanceof Player p ? p : null;
	}

	@Override
	public boolean isFlyingVehicle() {
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount - kept > LASCIATO) {
			ejectPassengers();
			discard();
			return;
		}
		rollPrima = roll;
		if (getControllingPassenger() instanceof Player who && canSimulateMovement() && isLocalInstanceAuthoritative()) {
			Assetto now = Pilotaggio.dopo(assetto(), who.getYRot(), who.getXRot(), who.zza > 0.1f ? 1 : who.zza < -0.1f ? -1 : 0);
			setDeltaMovement(now.x() - getX(), now.y() - getY(), now.z() - getZ());
			setPos(now.x(), now.y(), now.z());
			setYRot(now.yaw());
			setXRot(-now.pitch());
			roll = now.roll();
			passo = now.passo();
			return;
		}
		// whoever looks on sees its nose turn, and knows how it leans
		float turn = Mth.wrapDegrees(getYRot() - yawPrima);
		yawPrima = getYRot();
		roll += Math.clamp((tickCount < 3 ? 0 : Pilotaggio.inclina(turn)) - roll, -6, 6);
	}

	/** What is so far to the right, up and ahead in it, in the world. */
	public Vec3 punto(double right, double up, double ahead) {
		double r = Math.toRadians(roll), p = Math.toRadians(-getXRot()), y = Math.toRadians(getYRot());
		double x1 = right * Math.cos(r) + up * Math.sin(r), y1 = up * Math.cos(r) - right * Math.sin(r); // leaning to the right the head goes to the right
		double z2 = ahead * Math.cos(p) - y1 * Math.sin(p), y2 = y1 * Math.cos(p) + ahead * Math.sin(p);
		return new Vec3(getX() - x1 * Math.cos(y) - z2 * Math.sin(y), getY() + y2, getZ() - x1 * Math.sin(y) + z2 * Math.cos(y));
	}

	@Override
	protected void positionRider(Entity passenger, Entity.MoveFunction move) {
		Vec3 eyes = punto(0, OCCHI_SU, OCCHI_AVANTI);
		move.accept(passenger, eyes.x, eyes.y - passenger.getEyeHeight(), eyes.z);
		if (passenger instanceof LivingEntity living) {
			living.setYBodyRot(getYRot());
		}
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().isEmpty();
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
		return InteractionResult.PASS;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 420 * 420;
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
