package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A paper aeroplane (phase 28 [FA-38]): it glides, the wind of the day carries it a little, it goes round whoever it meets, it lands and one picks it up again. The best throw of an afternoon is told to who has thrown it. */
public final class Aeroplanino extends ThrowableItemProjectile {
	private static final java.util.Map<java.util.UUID, Integer> RECORD = new java.util.concurrent.ConcurrentHashMap<>();
	private Vec3 from;

	public Aeroplanino(EntityType<? extends Aeroplanino> type, Level level) {
		super(type, level);
	}

	private Aeroplanino(Player who, Level level, ItemStack stack) {
		super(ForzeFeature.AEROPLANINO, who, level, stack);
	}

	static void clear() {
		RECORD.clear();
	}

	@Override
	protected Item getDefaultItem() {
		return BuiltInRegistries.ITEM.getValue(TrapaniIds.id("aeroplanino_carta"));
	}

	@Override
	protected double getDefaultGravity() {
		return 0.0075;
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel city && !isRemoved()) {
			if (from == null) {
				from = position();
			}
			// paper has little weight: what it loses in height it gains in way, and the wind has its say
			double[] w = verso(CityWeather.of(CityCalendar.day(city.getOverworldClockTime())));
			Vec3 v = getDeltaMovement();
			setDeltaMovement(v.x * 1.004 + w[0] * 0.0012, Math.max(-0.09, v.y), v.z * 1.004 + w[1] * 0.0012);
			if (tickCount > 600) {
				posa();
			}
		}
	}

	/** Which way the wind of a day blows, {x, z}: the scirocco to the north-west, the maestrale to the south-east; on the others the air of the sea, that is hardly there. */
	public static double[] verso(CityWeather.Wind wind) {
		return switch (wind) {
			case SCIROCCO -> new double[] {-0.7, -0.7};
			case MAESTRALE -> new double[] {0.9, 0.9};
			case CALMO -> new double[] {0.12, 0.16};
		};
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		setDeltaMovement(getDeltaMovement().multiply(-0.3, 0.2, -0.3)); // it does nobody any harm
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (hit instanceof BlockHitResult) {
			posa();
		}
	}

	private void posa() {
		if (!(level() instanceof ServerLevel city) || isRemoved()) {
			return;
		}
		spawnAtLocation(city, getItem());
		if (getOwner() instanceof ServerPlayer p && from != null) {
			int far = (int) Math.round(Math.hypot(getX() - from.x, getZ() - from.z)), best = RECORD.getOrDefault(p.getUUID(), 0);
			p.sendOverlayMessage(Component.translatable("trapani_mafia.forze.aria.volo" + (far > best && best > 0 ? ".record" : ""), far));
			RECORD.merge(p.getUUID(), far, Math::max);
		}
		discard();
	}

	/** The sheet, in the hand. */
	static final class Foglio extends Item {
		Foglio(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player who, InteractionHand hand) {
			ItemStack stack = who.getItemInHand(hand);
			level.playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7f, 1.3f);
			if (level instanceof ServerLevel city) {
				Aeroplanino plane = new Aeroplanino(who, level, stack.copyWithCount(1));
				plane.shootFromRotation(who, who.getXRot(), who.getYRot(), -4f, 0.62f, 1.2f);
				city.addFreshEntity(plane);
			}
			stack.consume(1, who);
			who.getCooldowns().addCooldown(stack, 10);
			return InteractionResult.SUCCESS;
		}
	}
}
