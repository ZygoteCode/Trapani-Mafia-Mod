package it.trapanimafia.armi;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** An animal of the country (phase 29 [AR-23]): {@link Selvatici} says where it is and what it does, tick by tick; here there is what everybody sees of it. Nothing hurts it but what the module says, and it is never saved. */
public class SelvaticoEntity extends Entity {
	/** What it does. */
	public enum Atto {
		FERMO, MANGIA, ALLERTA, CORRE, VOLA, PLANA, SOSPESO, CHIUSO, CADE, GIACE;

		public boolean aria() {
			return this == VOLA || this == PLANA || this == SOSPESO;
		}
	}

	private static final EntityDataAccessor<Integer> SPECIE = SynchedEntityData.defineId(SelvaticoEntity.class, EntityDataSerializers.INT), ATTO = SynchedEntityData.defineId(SelvaticoEntity.class, EntityDataSerializers.INT);
	private int kept;
	private float passi, passiPrima, andatura, andaturaPrima, inclina, inclinaPrima, giroPrima;
	private Atto mostrato = Atto.FERMO, prima = Atto.FERMO;
	private int cambiato = -100;
	/** Who has taken it and how that stands, once it lies there; only the server knows. */
	private java.util.UUID chi;
	private Carniere.Esito esito = Carniere.Esito.LUOGO;

	public SelvaticoEntity(EntityType<? extends SelvaticoEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(SPECIE, 0);
		builder.define(ATTO, 0);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	Fauna.Specie specie() {
		return Fauna.tutte().get(Math.clamp(entityData.get(SPECIE), 0, Fauna.tutte().size() - 1));
	}

	public String id() {
		return specie().id();
	}

	public boolean uccello() {
		return specie().uccello();
	}

	void specie(Fauna.Specie s) {
		entityData.set(SPECIE, Fauna.tutte().indexOf(s));
	}

	public Atto atto() {
		return Atto.values()[Math.clamp(entityData.get(ATTO), 0, Atto.values().length - 1)];
	}

	public void atto(Atto a) {
		if (a.ordinal() != entityData.get(ATTO)) {
			entityData.set(ATTO, a.ordinal());
		}
	}

	/** Puts it where it is in this tick, turned a little at a time towards where it goes. */
	public void tiene(double x, double y, double z, float yaw, float turn) {
		kept = tickCount;
		setPos(x, y, z);
		setYRot(Mth.approachDegrees(getYRot(), yaw, turn));
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide()) {
			if (tickCount - kept > 60) {
				discard();
			}
			return;
		}
		float way = (float) Math.hypot(getX() - xo, getZ() - zo);
		passiPrima = passi;
		andaturaPrima = andatura;
		inclinaPrima = inclina;
		passi += way;
		andatura += (Math.clamp(way * 9, 0f, 1f) - andatura) * 0.3f;
		float turn = Mth.wrapDegrees(getYRot() - giroPrima);
		giroPrima = getYRot();
		inclina += (Math.clamp(turn * 5, -46f, 46f) - inclina) * 0.18f;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (ATTO.equals(key) && level().isClientSide() && atto() != mostrato) {
			prima = mostrato;
			mostrato = atto();
			cambiato = tickCount;
		}
	}

	public Atto prima() {
		return prima;
	}

	/** How far it has gone into what it does now, 0 to 1. */
	public float passaggio(float partial) {
		return Math.clamp((tickCount + partial - cambiato) / 6f, 0f, 1f);
	}

	public float passi(float partial) {
		return Mth.lerp(partial, passiPrima, passi);
	}

	public float andatura(float partial) {
		return Mth.lerp(partial, andaturaPrima, andatura);
	}

	/** How much it leans into a turn, in degrees. */
	public float inclina(float partial) {
		return Mth.lerp(partial, inclinaPrima, inclina);
	}

	void preso(java.util.UUID who, Carniere.Esito how) {
		chi = who;
		esito = how;
	}

	java.util.UUID chi() {
		return chi;
	}

	Carniere.Esito esito() {
		return esito;
	}

	@Override
	public net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.Vec3 at) {
		if (hand != net.minecraft.world.InteractionHand.MAIN_HAND || atto() != Atto.GIACE) {
			return net.minecraft.world.InteractionResult.PASS;
		}
		return !(player instanceof net.minecraft.server.level.ServerPlayer p) ? net.minecraft.world.InteractionResult.SUCCESS : Carniere.raccoglie(p, this) ? net.minecraft.world.InteractionResult.SUCCESS_SERVER : net.minecraft.world.InteractionResult.PASS;
	}

	@Override
	public boolean isPickable() {
		return atto() == Atto.GIACE;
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
