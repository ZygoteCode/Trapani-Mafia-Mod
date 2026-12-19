package it.trapanimafia.personaggi.capi;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.residents.model.Gesti;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * One of the invented bosses ({@link Capo}). They walk about their piece of street, look at who passes, and cannot help doing what gives them away: now and then, and when
 * spoken to, together with one of their lines, which shows above their head. They never fight and cannot be hurt, and they are never saved: {@link Capi} brings them and takes them
 * away. The models are in the client.
 */
public final class CapoEntity extends PathfinderMob {
	/** How long a line stays above the head, in ticks. */
	public static final int SPEECH_TICKS = 110;
	/** Between a gesture of their own accord and the next, in ticks. */
	private static final int PAUSE = 340;
	/**
	 * Which gesture, and how many have been started: each change starts it on the clients too, on their own ticks (the server's and the client's tick counts are not the same
	 * number).
	 */
	private static final EntityDataAccessor<Integer> GESTURE = SynchedEntityData.defineId(CapoEntity.class, EntityDataSerializers.INT);
	/** What the hands do, for those who have the body of the citizens ({@link Gesti}). */
	private static final EntityDataAccessor<Integer> HANDS = SynchedEntityData.defineId(CapoEntity.class, EntityDataSerializers.INT);
	/** The key of what they are saying, or nothing. */
	private static final EntityDataAccessor<String> SPEECH = SynchedEntityData.defineId(CapoEntity.class, EntityDataSerializers.STRING);

	private final Capo who;
	private final Gesti hands = new Gesti();
	private int line, next;
	/** The local tick at which the last gesture began. */
	private int gestureStart = -1000;
	private int speechUntil;
	/** Until when the hands are left to a scene, in local ticks. */
	private int busyUntil;

	public CapoEntity(EntityType<? extends CapoEntity> type, Level level, Capo who) {
		super(type, level);
		this.who = who;
		setPermanentlyInvulnerable(true);
		setPersistenceRequired();
		if (!level.isClientSide() && who.province()) {
			hold(EquipmentSlot.HEAD, who.head());
			hold(EquipmentSlot.MAINHAND, who.hand());
			hold(EquipmentSlot.OFFHAND, who.other());
			entityData.set(HANDS, Gesti.keep(0, who.habit()));
		}
	}

	public static AttributeSupplier.Builder attributes() {
		return createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.18).add(Attributes.STEP_HEIGHT, 1.0);
	}

	public Capo who() {
		return who;
	}

	private void hold(EquipmentSlot slot, Accessorio thing) {
		if (thing != null && !getItemBySlot(slot).is(PersonaggiFeature.item(thing))) {
			setItemSlot(slot, new ItemStack(PersonaggiFeature.item(thing)));
			setDropChance(slot, 0f);
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(GESTURE, 0);
		builder.define(HANDS, 0);
		builder.define(SPEECH, "");
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.7));
		goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.6));
		goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8f));
		goalSelector.addGoal(5, new RandomLookAroundGoal(this));
	}

	// ------------------------------------------------------------------ what gives them away

	/** Does one of the gestures of this boss: every client sees it from now on. */
	public void gesture(int which) {
		int w = Math.floorMod(which, who.gestures());
		entityData.set(GESTURE, (entityData.get(GESTURE) >>> 4) + 1 << 4 | w);
		if (who.province()) {
			entityData.set(HANDS, Gesti.once(entityData.get(HANDS), who.gesture()));
		}
		gestureStart = tickCount;
	}

	/** Says something: the key of the text, without "trapani_mafia.capo." before it. */
	public void say(String key) {
		entityData.set(SPEECH, key);
		speechUntil = tickCount + SPEECH_TICKS;
	}

	/** What they are saying, or null. */
	public String speech() {
		String said = entityData.get(SPEECH);
		return said.isEmpty() ? null : said;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (GESTURE.equals(key) && level().isClientSide()) {
			gestureStart = tickCount == 0 ? -1000 : tickCount;
		} else if (HANDS.equals(key)) {
			hands.take(entityData.get(HANDS), tickCount);
		}
	}

	/** The gesture that is going on: which one. */
	public int gestureNumber() {
		return entityData.get(GESTURE) & 15;
	}

	/** Ticks since the last gesture began, or -1 when there is none going on. */
	public int gestureAge() {
		int age = tickCount - gestureStart;
		return age < 0 || age >= who.ticks(gestureNumber()) ? -1 : age;
	}

	/** What the hands of one of the province are doing. */
	public Gesti hands() {
		return hands;
	}

	/** A scene has the say for so many ticks: no gestures of their own accord, nowhere to go. */
	public void busy(int ticks) {
		busyUntil = tickCount + ticks;
		getNavigation().stop();
	}

	public boolean busy() {
		return tickCount < busyUntil;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			return;
		}
		if (TrapaniConfig.get().gameplay.schoolMode) {
			discard(); // the school has been chosen while they were about
			return;
		}
		if (speech() != null && tickCount >= speechUntil) {
			entityData.set(SPEECH, "");
		}
		if (busy()) {
			getNavigation().stop();
		}
		int age = gestureAge();
		if (who == Capo.FOFO) {
			// the trunk is open just long enough for one to see that there is another bottom
			hold(EquipmentSlot.OFFHAND, age >= 8 && age < 27 ? Accessorio.BAULE_APERTO : Accessorio.BAULE);
		}
		// not when held still (no AI: a photograph, the autotest)
		if (!isNoAi() && !busy() && age < 0 && (tickCount + getId() * 53) % PAUSE == 0) {
			gesture(next++);
		}
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!level().isClientSide() && hand == InteractionHand.MAIN_HAND) {
			String said = who.line(line++);
			say(said);
			gesture(next++);
			player.sendSystemMessage(Component.translatable("trapani_mafia.capo.says", getType().getDescription(), Component.translatable("trapani_mafia.capo." + said)).withStyle(ChatFormatting.GOLD));
			getNavigation().stop();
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
