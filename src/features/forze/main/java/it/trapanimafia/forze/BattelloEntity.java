package it.trapanimafia.forze;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The grey boat of who learns to have a tiller in the hand (phase 28 [FA-49]): a boat of the game with an engine drawn on it. It lies at its quay on working days; whoever has a turn takes it out. Never saved, never broken. */
public final class BattelloEntity extends Boat {
	private static final double[][] POSTI = {{0, 0.84, -0.91}, {0.74, 0.88, 0.1}};
	/** How deep it lies in the water, in blocks. */
	public static final double PESCAGGIO = 0.33;

	private int kept;
	private java.util.UUID chi;
	private float giri, giriPrima, scia, sciaPrima;

	public BattelloEntity(EntityType<? extends Boat> type, Level level) {
		super(type, level, () -> Items.AIR);
	}

	void resta() {
		kept = tickCount;
	}

	/** Who may take it out now, or null. */
	void affida(java.util.UUID who) {
		chi = who;
	}

	@Override
	public void tick() {
		if (!level().isClientSide()) {
			if (tickCount - kept > 80) {
				ejectPassengers();
				discard();
				return;
			}
			if (getControllingPassenger() != null) {
				super.tick();
			} else {
				baseTick(); // at its mooring it neither drifts nor turns
			}
			return;
		}
		super.tick();
		float way = (float) Math.hypot(getX() - xo, getZ() - zo);
		giriPrima = giri;
		sciaPrima = scia;
		giri += Math.min(1.6f, way * 5);
		scia += (Math.min(1, way * 3.2f) - scia) * 0.2f;
		if (way > 0.12f) {
			double a = Math.toRadians(getYRot());
			for (int k = 0; k < 3; k++) {
				double side = (random.nextDouble() - 0.5) * 1.4;
				level().addParticle(net.minecraft.core.particles.ParticleTypes.SPLASH, getX() + Math.sin(a) * 2.7 + Math.cos(a) * side, getY() + PESCAGGIO + 0.1, getZ() - Math.cos(a) * 2.7 + Math.sin(a) * side, 0, 0.12, 0);
			}
		}
	}

	public float giri(float partial) {
		return Mth.lerp(partial, giriPrima, giri);
	}

	public float scia(float partial) {
		return Mth.lerp(partial, sciaPrima, scia);
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
		if (level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (player.getUUID().equals(chi) && getPassengers().isEmpty()) {
			return player.startRiding(this) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(PaginaCorso.K + "battello"));
		return InteractionResult.SUCCESS;
	}

	@Override
	protected double rideHeight(EntityDimensions dimensions) {
		return POSTI[0][1];
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity who, EntityDimensions dimensions, float scale) {
		double[] at = POSTI[Math.min(Math.max(0, getPassengers().indexOf(who)), POSTI.length - 1)];
		return new Vec3(at[0], at[1], at[2]).yRot((float) Math.toRadians(-getYRot()));
	}

	@Override
	protected int getMaxPassengers() {
		return 1;
	}

	@Override
	public boolean hasEnoughSpaceFor(Entity entity) {
		return entity.getBbWidth() < getBbWidth();
	}

	@Override
	public LivingEntity getControllingPassenger() {
		return getFirstPassenger() instanceof Player p ? p : null;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
