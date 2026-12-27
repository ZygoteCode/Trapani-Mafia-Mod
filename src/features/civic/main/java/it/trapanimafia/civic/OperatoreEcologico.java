package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.vehicles.CompattatoreEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The player on the collection crew (phase 19 [UL-3]): during a round, a click on the green truck and the crew chief takes one on — the first time with a
 * pair of numbered work gloves. A shift is four hours of the game spent by the truck, at dawn (or in the evening in the old town, two hours at most); every
 * bin one empties by hand is three minutes more, and so is every yellow sticker on a bin put out on the wrong evening. Paid by the hour and by the grade,
 * a little esteem of the neighbours; after five shifts the high-visibility vest and the grade of experienced operator, after fifteen the crew is one's own.
 * One shift a day, like the trades at the bench.
 */
final class OperatoreEcologico {
	/** A shift in ticks of presence (four hours), what a gesture is worth (three minutes), how near the truck one works, from how much a shift counts. */
	static final int SHIFT = 4000, GESTURE = 50, NEAR = 24, COUNTS = 2000, PAID_FROM = 250;
	/** The grades, after how many shifts each, the pay of an hour in cents for each. */
	static final String[] GRADES = {"operatore", "operatore_esperto", "capo_squadra"};
	static final int[] GRADE_AT = {5, 15};
	static final long[] HOURLY = {450, 600, 800};
	/** The orange of the vest. */
	static final int VEST = 0xFF6A13;

	/** A shift under way: its day, the presence and the gestures that made it, the bins and the stickers. */
	static final class Turno {
		final long day;
		int ticks, bins, stickers;

		Turno(long day) {
			this.day = day;
		}
	}

	private static final Map<UUID, Turno> SHIFTS = new ConcurrentHashMap<>();
	private static final it.trapanimafia.core.Oggi WORKED = new it.trapanimafia.core.Oggi("ecologico");
	private static final Map<UUID, Long> LAST_GESTURE = new ConcurrentHashMap<>();

	private OperatoreEcologico() {
	}

	/** The grade after so many shifts. Pure. */
	static int grade(int shifts) {
		int g = 0;
		for (int at : GRADE_AT) {
			g += shifts >= at ? 1 : 0;
		}
		return g;
	}

	/** What a shift pays: the hours worked, by the quarter of an hour, at the pay of the grade; never more than the four hours. Pure. */
	static long pay(int grade, int ticks) {
		double quarters = Math.floor(Math.min(ticks, SHIFT) / 250.0) / 4.0;
		return Math.round(HOURLY[Math.min(grade, HOURLY.length - 1)] * quarters);
	}

	/** Whether the collection is under way at an hour: at dawn, or in the evening of the old town. Pure. */
	static boolean hours(double hour) {
		return hour >= RifiutiCalendario.DAWN_FROM && hour < RifiutiCalendario.DAWN_TO || hour >= RifiutiCalendario.EVENING_FROM && hour < RifiutiCalendario.EVENING_TO;
	}

	/** The shifts done, from the profile: {@code operatore:<shifts>}; -1 for who was never taken on. */
	static int shifts(Profile p) {
		for (String f : p.flags()) {
			if (f.startsWith("operatore:")) {
				return Integer.parseInt(f.substring("operatore:".length()));
			}
		}
		return -1;
	}

	private static Profile withShifts(Profile p, int shifts) {
		for (String f : p.flags()) {
			if (f.startsWith("operatore:")) {
				p = p.withoutFlag(f);
			}
		}
		return p.withFlag("operatore:" + shifts);
	}

	static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> hand == InteractionHand.MAIN_HAND && entity instanceof CompattatoreEntity
				&& player instanceof ServerPlayer p && level instanceof ServerLevel city ? start(city, p) : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city
				? gesture(city, p, hit.getBlockPos()) : InteractionResult.PASS);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 13 && !SHIFTS.isEmpty()) {
				tick(server);
			}
		});
	}

	/** A click on the truck during its round: taken on (the gloves, the first time), and the shift begins. */
	private static InteractionResult start(ServerLevel city, ServerPlayer p) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (SHIFTS.containsKey(p.getUUID())) {
			return InteractionResult.PASS;
		}
		if (WORKED.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.operatore.gia_fatto").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		if (it.trapanimafia.core.Lucidita.ferma(p)) {
			return InteractionResult.SUCCESS;
		}
		Profile profile = FactionsFeature.profile(p);
		int done = shifts(profile);
		if (done < 0) {
			FactionsFeature.setProfile(p, withShifts(profile, 0));
			give(p, gloves());
			p.sendSystemMessage(Component.translatable("trapani_mafia.operatore.assunto").withStyle(ChatFormatting.GOLD));
		}
		SHIFTS.put(p.getUUID(), new Turno(day));
		p.sendSystemMessage(Component.translatable("trapani_mafia.operatore.inizio").withStyle(ChatFormatting.AQUA));
		return InteractionResult.SUCCESS;
	}

	/** A bin emptied by hand, or a yellow sticker on a wrong one, by the truck: three minutes more of the shift. */
	private static InteractionResult gesture(ServerLevel city, ServerPlayer p, net.minecraft.core.BlockPos pos) {
		Turno t = SHIFTS.get(p.getUUID());
		CompattatoreEntity truck = Rifiuti.truck();
		if (t == null || truck == null || p.distanceTo(truck) > NEAR || city.getGameTime() - LAST_GESTURE.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) < 20) {
			return InteractionResult.PASS;
		}
		if (Rifiuti.byHand(city, pos)) {
			t.ticks += GESTURE;
			t.bins++;
			city.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.9f, 0.8f);
			p.sendOverlayMessage(Component.translatable("trapani_mafia.operatore.svuotato").withStyle(ChatFormatting.AQUA));
		} else if (Rifiuti.sticker(city, pos)) {
			t.ticks += GESTURE;
			t.stickers++;
			city.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8f, 1.2f);
			p.sendOverlayMessage(Component.translatable("trapani_mafia.operatore.adesivo").withStyle(ChatFormatting.YELLOW));
		} else {
			return InteractionResult.PASS;
		}
		LAST_GESTURE.put(p.getUUID(), city.getGameTime());
		return InteractionResult.SUCCESS;
	}

	private static void tick(MinecraftServer server) {
		SHIFTS.forEach((id, t) -> {
			ServerPlayer p = server.getPlayerList().getPlayer(id);
			if (p == null) {
				SHIFTS.remove(id);
				return;
			}
			long clock = p.level().getOverworldClockTime();
			CompattatoreEntity truck = Rifiuti.truck();
			if (truck != null && p.level() == truck.level() && p.distanceTo(truck) <= NEAR) {
				t.ticks += 20;
			}
			if (t.ticks >= SHIFT || CityCalendar.day(clock) != t.day || !hours(CityCalendar.hour(clock))) {
				SHIFTS.remove(id);
				finish(p, t);
			}
		});
	}

	/** The end of the shift: the pay of the hours worked, the esteem of the neighbours, the grade and its tool when the shifts are enough. */
	private static void finish(ServerPlayer p, Turno t) {
		WORKED.put(p.getUUID(), t.day);
		if (t.ticks < PAID_FROM) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.operatore.lasciato").withStyle(ChatFormatting.GRAY));
			return;
		}
		Profile profile = FactionsFeature.profile(p);
		int before = Math.max(0, shifts(profile)), grade = grade(before);
		long pay = pay(grade, t.ticks);
		EconomyService.earn(p, pay, false, "trapani_mafia.ledger.turno", "trapani_mafia.operatore.mestiere");
		int done = t.ticks >= COUNTS ? before + 1 : before;
		FactionsFeature.setProfile(p, withShifts(FactionsFeature.profile(p), done).withReputation(Profile.CITY, 1));
		p.sendSystemMessage(Component.translatable("trapani_mafia.operatore.pagato", Money.format(pay), t.bins, t.stickers).withStyle(ChatFormatting.GREEN));
		int next = grade(done);
		if (next > grade) {
			if (next == 1) {
				give(p, vest());
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.operatore.grado." + GRADES[next]).withStyle(ChatFormatting.GOLD));
		}
	}

	/** The work gloves, numbered 1. */
	static ItemStack gloves() {
		ItemStack gloves = new ItemStack(CivicFeature.GUANTI_LAVORO);
		gloves.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.operatore.attrezzo.guanti").withStyle(ChatFormatting.WHITE));
		return gloves;
	}

	/** The high-visibility vest, numbered 2: a leather chestplate in the orange of the crews. */
	static ItemStack vest() {
		ItemStack vest = new ItemStack(Items.LEATHER_CHESTPLATE);
		vest.set(DataComponents.DYED_COLOR, new DyedItemColor(VEST));
		vest.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.operatore.attrezzo.pettorina").withStyle(ChatFormatting.WHITE));
		return vest;
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack)) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}
}
