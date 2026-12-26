package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.forze.Inseguimento.Punta;
import it.trapanimafia.residents.entity.CittadinoEntity;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The trailer one follows things in the sky from (phase 28 [FA-46], tools/mezzi_poligono.py): it does not go anywhere by itself. Its seat turns with its tubes after the eyes of who sits there; with nobody on it, while the model aeroplane
 * flies, it goes after that by itself. Each side works out where it points from what it sees, so that nothing has to be told. Who has put it there says that it stays; never saved.
 */
public final class Stazione extends Entity {
	/** The cushion, over the ground; the citizens are held by their feet, whose hips are so far over them. */
	private static final double CUSCINO = 19.5 / 16, ANCHE = 0.58;
	private static final int LASCIATA = 60;

	private int kept;
	private Punta punta = Punta.RIPOSO, prima = Punta.RIPOSO;

	public Stazione(EntityType<? extends Stazione> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	/** Somebody still wants it there. */
	void tiene() {
		kept = tickCount;
	}

	public Punta punta() {
		return punta;
	}

	/** Between a tick and the next, for the screen. */
	public Punta punta(float partial) {
		return new Punta(prima.giro() + Mth.wrapDegrees(punta.giro() - prima.giro()) * partial, Mth.lerp(partial, prima.alza(), punta.alza()));
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount - kept > LASCIATA) {
			ejectPassengers();
			discard();
			return;
		}
		prima = punta;
		if (getFirstPassenger() instanceof LivingEntity who) {
			punta = punta.segue(who.getYHeadRot(), who.getXRot(), getYRot());
			return;
		}
		long clock = level().getOverworldClockTime();
		double high = Ventomuto.vola(CityCalendar.day(clock), CityCalendar.hour(clock));
		if (high > 0.3) {
			double[] at = Aeromodello.dove(clock, high);
			double dx = at[0] - getX(), dy = at[1] - getY() - Inseguimento.ASSE, dz = at[2] - getZ();
			punta = punta.segue((float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), getYRot());
		} else {
			punta = punta.torna();
		}
	}

	@Override
	public InteractionResult interact(Player who, InteractionHand hand, Vec3 at) {
		if (who instanceof ServerPlayer p) {
			AllaStazione.tocca(p, this);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().isEmpty();
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		double high = passenger instanceof CittadinoEntity c ? CUSCINO - ANCHE * c.visualScale() : CUSCINO;
		return new Vec3(0, high, -Inseguimento.INDIETRO).yRot(-(getYRot() + punta.giro()) * Mth.DEG_TO_RAD);
	}

	@Override
	protected void positionRider(Entity passenger, Entity.MoveFunction move) {
		super.positionRider(passenger, move);
		if (passenger instanceof LivingEntity living) {
			living.setYBodyRot(getYRot() + punta.giro());
		}
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		double a = Math.toRadians(getYRot());
		return new Vec3(getX() + Math.sin(a) * 2.4, getY() + 0.05, getZ() - Math.cos(a) * 2.4);
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean canBeCollidedWith(Entity other) {
		return other == null || !hasPassenger(other);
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
