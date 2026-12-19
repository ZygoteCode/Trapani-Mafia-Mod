package it.trapanimafia.personaggi;

import it.trapanimafia.residents.sim.RoutinePlanner;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The fishmonger who calls out his fish (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, P-12), one of the figures of the
 * life of Trapani, drawn with affection: rubber apron, white boots, a wool cap, a mackerel in his right hand. He keeps
 * his place by the Mercato del Pesce (PescivendoloKeeper). In the market hours, from 7 to half past one, when someone
 * walks by he holds up the fish to show it and then, hands round his mouth and head thrown back, cries his
 * abbanniata: the line, in Sicilian, shows above his head with its translation underneath; spoken to, he cries one
 * at any hour. He never fights and cannot be hurt. The model and its animation are on the client (PescivendoloModel,
 * from the clip "abbannia" of art/blockbench/personaggi/pescivendolo.bbmodel).
 */
public class PescivendoloEntity extends PathfinderMob {
	/** How many abbanniate he has (trapani_mafia.pescivendolo.line.0 ... and their .sub translations). */
	public static final int LINES = 5;
	/** The length of the gesture, in ticks: the fish held up, then the cry with the hands round the mouth. */
	public static final int GESTURE_TICKS = 60;
	/** How long the line stays above his head, in ticks. */
	public static final int SPEECH_TICKS = 80;
	/** The pause between two cries of his own, in ticks: the market is loud, but not that loud. */
	public static final int CRY_PAUSE_TICKS = 20 * 20;
	/** How near a player must walk for him to cry, in blocks. */
	public static final double CRY_RANGE = 12;
	/** How many abbanniate the server has started: each change starts the gesture on the clients too. */
	private static final EntityDataAccessor<Integer> GESTURE = SynchedEntityData.defineId(PescivendoloEntity.class, EntityDataSerializers.INT);
	/** The line he is crying, shown above his head, or -1 when he is quiet. */
	private static final EntityDataAccessor<Integer> SPEECH = SynchedEntityData.defineId(PescivendoloEntity.class, EntityDataSerializers.INT);

	private int line;
	/** The local tick at which the last abbanniata began. */
	private int gestureStart = -1000;
	/** Server side: the tick at which the line above his head goes away. */
	private int speechUntil;
	/** Server side: how many abbanniate he has cried, of his own or when spoken to. */
	private int cries;

	public PescivendoloEntity(EntityType<? extends PescivendoloEntity> type, Level level) {
		super(type, level);
		setPermanentlyInvulnerable(true);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder attributes() {
		return createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.2);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(GESTURE, 0);
		builder.define(SPEECH, -1);
	}

	@Override
	protected void registerGoals() {
		// he keeps to his counter: no strolling, only looking at the passers-by
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10f));
		goalSelector.addGoal(5, new RandomLookAroundGoal(this));
	}

	/** Cries the next abbanniata: every client sees the gesture and the line from now on. */
	public void callOut() {
		entityData.set(GESTURE, entityData.get(GESTURE) + 1);
		entityData.set(SPEECH, line);
		line = (line + 1) % LINES;
		gestureStart = tickCount;
		speechUntil = tickCount + SPEECH_TICKS;
		cries++;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (GESTURE.equals(key) && level().isClientSide()) {
			gestureStart = tickCount;
		}
	}

	/** Ticks since the last abbanniata began, or -1 if he is not calling out. */
	public int gestureAge() {
		int age = tickCount - gestureStart;
		return age < 0 || age >= GESTURE_TICKS ? -1 : age;
	}

	/** The line he is crying (an index of trapani_mafia.pescivendolo.line.N), or -1 when he is quiet. */
	public int speechLine() {
		return entityData.get(SPEECH);
	}

	/** How many abbanniate he has cried since he was loaded (server side). */
	public int cries() {
		return cries;
	}

	/** The market hours of Trapani's fish market, when the vendors cry their wares (the same as MarketCries). */
	public static boolean marketHours(Level level) {
		double hour = RoutinePlanner.hour(level.getOverworldClockTime());
		return hour >= 7 && hour < 13.5;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			return;
		}
		if (speechLine() >= 0 && tickCount >= speechUntil) {
			entityData.set(SPEECH, -1);
		}
		// of his own, in the market hours, when someone walks by; not when he is held still (a scene, the autotest)
		if (!isNoAi() && tickCount % 20 == 7 && gestureAge() < 0 && tickCount - gestureStart >= CRY_PAUSE_TICKS
				&& marketHours(level()) && level().getNearestPlayer(this, CRY_RANGE) != null) {
			callOut();
		}
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!level().isClientSide()) {
			int said = line;
			callOut();
			player.sendSystemMessage(Component.translatable("trapani_mafia.pescivendolo.says",
					Component.translatable("trapani_mafia.pescivendolo.line." + said),
					Component.translatable("trapani_mafia.pescivendolo.line." + said + ".sub")).withStyle(ChatFormatting.AQUA));
			getLookControl().setLookAt(player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}
}
