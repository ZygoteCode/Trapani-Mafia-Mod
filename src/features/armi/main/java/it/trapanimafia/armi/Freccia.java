package it.trapanimafia.armi;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** An arrow of the workshop (phase 29 [AR-46]): where a point would be it has a rubber cup. It sticks to straw, falls down from anything else, does nothing to anybody, and after a while somebody has picked it up. */
public final class Freccia extends ThrowableItemProjectile {
	/** How long it stays on the straw, and on the floor. */
	private static final int RESTA = 420, PER_TERRA = 140;
	/** From its middle to its cup. */
	private static final double LUNGA = 0.5;
	private int ferma;
	private boolean detto;

	public Freccia(EntityType<? extends Freccia> type, Level level) {
		super(type, level);
	}

	Freccia(ServerLevel city, double x, double y, double z, Entity who, Vec3 speed) {
		super(ArmiFeature.FRECCIA, x, y, z, city, new ItemStack(ArmiFeature.FRECCIA_VENTOSA));
		setOwner(who);
		setDeltaMovement(speed);
		setYRot((float) Math.toDegrees(Math.atan2(speed.x, speed.z)));
		setXRot((float) Math.toDegrees(Math.atan2(speed.y, speed.horizontalDistance())));
		yRotO = getYRot();
		xRotO = getXRot();
	}

	/** Whether it is where it has stuck, or where it has fallen. */
	public boolean ferma() {
		return isNoGravity();
	}

	@Override
	protected Item getDefaultItem() {
		return ArmiFeature.FRECCIA_VENTOSA;
	}

	@Override
	protected double getDefaultGravity() {
		return Arco.CADE;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public void tick() {
		if (ferma()) {
			baseTick();
			if (!level().isClientSide() && ++ferma > RESTA) {
				discard();
			}
			return;
		}
		super.tick();
		if (!level().isClientSide() && tickCount > 200) {
			cade(-1);
			discard();
		}
	}

	private void cade(int points) {
		if (!detto) {
			detto = true;
			if (getOwner() instanceof ServerPlayer p) {
				Sala.arriva(p, points);
			}
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		setDeltaMovement(getDeltaMovement().multiply(-0.1, 0.3, -0.1)); // rubber: it falls at their feet
	}

	private void posa(Vec3 at) {
		setPos(at.x, at.y, at.z);
		setDeltaMovement(Vec3.ZERO);
		setNoGravity(true);
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (!(hit instanceof BlockHitResult block) || !(level() instanceof ServerLevel city) || ferma()) {
			return;
		}
		Vec3 v = getDeltaMovement(), at = block.getLocation();
		int points = Sala.paglia(city, block);
		if (points >= 0) {
			posa(at.subtract(v.normalize().scale(LUNGA)));
			city.playSound(null, at.x, at.y, at.z, ArmiSuoni.VENTOSA, SoundSource.PLAYERS, 0.9f, 0.94f + city.getRandom().nextFloat() * 0.14f);
			cade(points);
		} else if (block.getDirection().getAxis().isHorizontal()) { // plaster: it does not hold
			setDeltaMovement(-v.x * 0.12, Math.min(0, v.y) * 0.4 - 0.03, -v.z * 0.12);
			cade(-1);
		} else {
			posa(at.add(0, 0.07, 0));
			setXRot(0);
			ferma = RESTA - PER_TERRA;
			cade(-1);
		}
	}
}
