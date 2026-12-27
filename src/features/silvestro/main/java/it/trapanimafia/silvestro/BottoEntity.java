package it.trapanimafia.silvestro;

import it.trapanimafia.silvestro.Accensione.Stato;
import it.trapanimafia.silvestro.Catalogo.Famiglia;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.Regia.Cosa;
import it.trapanimafia.silvestro.Regia.Evento;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * One of them on the ground (phase 31 [CB-7, CB-8, CB-11]): put down, lit, going, over, or one that did not go. It touches nothing: no block changes, nobody is hurt by it; what one sees and hears each screen works out from the moment it
 * was lit. Never saved.
 */
public final class BottoEntity extends Entity {
	private static final EntityDataAccessor<Integer> COSA = SynchedEntityData.defineId(BottoEntity.class, EntityDataSerializers.INT), SEME = SynchedEntityData.defineId(BottoEntity.class, EntityDataSerializers.INT);
	/** When it was lit, on the clock of the game; less than nothing while it is not. */
	private static final EntityDataAccessor<Long> ACCESO = SynchedEntityData.defineId(BottoEntity.class, EntityDataSerializers.LONG);
	/** It did not go. */
	private static final EntityDataAccessor<Boolean> MANCA = SynchedEntityData.defineId(BottoEntity.class, EntityDataSerializers.BOOLEAN);
	/** Unlit it stays for five minutes; burnt out until somebody sweeps it up, or for a day. */
	private static final int DIMENTICATO = 20 * 300, RESTA = 24_000;

	private @Nullable UUID chi;
	private @Nullable List<Evento> scoppi;
	private int fatti;
	private boolean partito;

	public BottoEntity(EntityType<? extends BottoEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	BottoEntity(ServerLevel city, ServerPlayer who, Prodotto what, Vec3 at) {
		this(SilvestroFeature.BOTTO, city);
		chi = who.getUUID();
		entityData.set(COSA, Catalogo.tutti().indexOf(what));
		entityData.set(SEME, city.getRandom().nextInt(1 << 24));
		snapTo(at.x, at.y, at.z, who.getYRot() + 180, 0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(COSA, 0).define(SEME, 0).define(ACCESO, -1L).define(MANCA, false);
	}

	public Prodotto prodotto() {
		List<Prodotto> all = Catalogo.tutti();
		return all.get(Math.floorMod(entityData.get(COSA), all.size()));
	}

	public int seme() {
		return entityData.get(SEME);
	}

	/** Ticks since it was lit; less than nothing when it was not. */
	public int da() {
		long lit = entityData.get(ACCESO);
		return lit < 0 ? -1 : (int) Math.min(Integer.MAX_VALUE, Math.max(0, level().getGameTime() - lit));
	}

	public Stato stato() {
		return entityData.get(MANCA) && da() < 0 ? Stato.INNOCUO : Accensione.stato(prodotto(), da(), entityData.get(MANCA));
	}

	@Nullable ServerPlayer chi() {
		return chi != null && level() instanceof ServerLevel city && city.getPlayerByUUID(chi) instanceof ServerPlayer p ? p : null;
	}

	/** Lit now. */
	void accendi() {
		entityData.set(ACCESO, level().getGameTime());
	}

	/** Wetted: it does nothing any more. */
	void bagna() {
		entityData.set(MANCA, true);
		entityData.set(ACCESO, -1L);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel city)) {
			return;
		}
		Prodotto p = prodotto();
		int since = da();
		switch (stato()) {
			case POSATO -> {
				if (tickCount > DIMENTICATO) {
					Posa.riprende(this, chi());
				}
			}
			case MICCIA -> {
				if (since % 10 == 0) {
					Posa.largo(city, this);
				}
			}
			case VIA -> {
				if (!partito) {
					partito = true;
					if (Accensione.difettoso(p, seme()) || Posa.qualcuno(city, this)) {
						entityData.set(MANCA, true);
						Posa.nonParte(this);
						return;
					}
				}
				if (scoppi == null) {
					scoppi = Regia.di(p, seme()).stream().filter(e -> e.cosa() == Cosa.BOTTO).toList();
				}
				while (fatti < scoppi.size() && scoppi.get(fatti).tick() <= since - Accensione.miccia(p)) {
					Evento e = scoppi.get(fatti++);
					Botti.scoppia(city, position().add(e.x(), e.y(), e.z()), (int) Math.round(e.forza()), chi());
				}
			}
			case FINITO, INNOCUO -> {
				if (Regia.resti(p) == 0 || tickCount > RESTA) {
					discard();
				}
			}
			case MANCATO -> {
			}
		}
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer p) {
			Posa.tocca(p, this);
			return InteractionResult.SUCCESS_SERVER;
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public EntityDimensions getDimensions(Pose pose) {
		Famiglia f = prodotto().famiglia();
		return f == Famiglia.BATTERIA ? EntityDimensions.fixed(0.75f, 0.45f) : f == Famiglia.RAZZO || f == Famiglia.CANDELA || f == Famiglia.GIRANDOLA ? EntityDimensions.fixed(0.35f, 0.95f) : EntityDimensions.fixed(0.4f, 0.45f);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (COSA.equals(key)) {
			refreshDimensions();
		}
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
