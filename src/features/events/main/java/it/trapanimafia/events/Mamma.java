package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The mother's call (phase 16 [NC-63]): every player has a mother in town, a woman of a household who is no longer young, chosen once and in the phone as
 * «Mamma». On Sunday mornings she calls: lunch at two, at her place. A bar counts down the time; who comes in time eats the busiate with the pesto and goes
 * away with the cannoli, who comes late eats it cold, who does not come hears about it.
 */
final class Mamma {
	static final double CALL = 10.5, LUNCH = 14, GIVE_UP = 15.5;
	static final int REACH = 700, DOOR = 6;

	private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();
	private static final Map<UUID, Long> CALLED = new HashMap<>();

	private Mamma() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 7) {
				tick(server);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> end(handler.player.getUUID()));
	}

	/** Who may be a mother: a woman of fifty to seventy-five who keeps a house, or retired, and has nothing to do with the organisations. */
	static boolean mayBe(Resident r) {
		int age = r.identity().age();
		return r.alive && r.identity().female() && age >= 50 && age <= 75 && r.faction.isEmpty()
				&& (r.profession() == Profession.CASALINGO || r.profession() == Profession.PENSIONATO);
	}

	/** The mother of a player: always the same, from the hash of the player and of the woman. */
	static Resident choose(Census census, UUID player) {
		return census.residents().stream().filter(Mamma::mayBe)
				.min(Comparator.comparingLong((Resident r) -> CityHash.mix(r.id().getLeastSignificantBits() ^ player.getMostSignificantBits())))
				.orElse(null);
	}

	private static Resident mother(ServerPlayer p) {
		String id = p.getAttached(EventsFeature.MAMMA);
		if (id != null) {
			Resident r = ResidentsFeature.resident(UUID.fromString(id));
			return r != null && r.alive ? r : null;
		}
		Census census = ResidentsFeature.census();
		Resident pick = census == null ? null : choose(census, p.getUUID());
		if (pick != null) {
			p.setAttached(EventsFeature.MAMMA, pick.id().toString());
			PhoneService.addContact(p, pick.id().toString(), "Mamma", "trapani_mafia.mamma.contatto");
		}
		return pick;
	}

	private static void end(UUID player) {
		ServerBossEvent bar = BARS.remove(player);
		if (bar != null) {
			bar.removeAllPlayers();
		}
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null || ResidentsFeature.census() == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (ServerPlayer p : city.players()) {
			UUID id = p.getUUID();
			ServerBossEvent bar = BARS.get(id);
			Resident m = mother(p);
			if (bar == null) {
				if (m == null || CityCalendar.weekday(day) != 6 || hour < CALL || hour >= CALL + 0.5 || CALLED.getOrDefault(id, Long.MIN_VALUE) == day) {
					continue;
				}
				CALLED.put(id, day);
				if (JusticeService.inProcedure(p) || Math.hypot(m.home().doorX() - p.getX(), m.home().doorZ() - p.getZ()) > REACH) {
					continue;
				}
				CityRepository.Loaded data = CityRepository.get();
				CityLocator.StreetHit street = data == null ? null : CityLocator.nearestStreet(data, m.home().doorX() + 0.5, m.home().doorZ() + 0.5, 40);
				PhoneService.notify(p, Component.literal("Mamma"), "mamma", Component.translatable("trapani_mafia.mamma.chiamata", street == null ? "" : street.name()));
				bar = new ServerBossEvent(UUID.randomUUID(), Component.translatable("trapani_mafia.mamma.barra"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
				bar.addPlayer(p);
				BARS.put(id, bar);
				continue;
			}
			if (m == null || CALLED.getOrDefault(id, Long.MIN_VALUE) != day) {
				end(id);
				continue;
			}
			bar.setProgress((float) Math.clamp((LUNCH - hour) / (LUNCH - CALL), 0, 1));
			if (hour >= LUNCH && bar.getColor() != BossEvent.BossBarColor.RED) {
				bar.setColor(BossEvent.BossBarColor.RED);
				bar.setName(Component.translatable("trapani_mafia.mamma.barra_tardi"));
			}
			if (Math.hypot(m.home().doorX() + 0.5 - p.getX(), m.home().doorZ() + 0.5 - p.getZ()) < DOOR) {
				end(id);
				boolean late = hour >= LUNCH;
				p.getFoodData().eat(late ? 10 : 20, late ? 0.4f : 1f);
				give(p, new ItemStack(FoodFeature.BUSIATE_PESTO));
				if (!late) {
					give(p, new ItemStack(FoodFeature.CANNOLO, 3));
				}
				m.relation(id).changeAffinity(late ? 2 : 5);
				ResidentsFeature.markDirty();
				city.playSound(null, p.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5f, 1f);
				p.sendSystemMessage(Component.translatable(late ? "trapani_mafia.mamma.tardi" : "trapani_mafia.mamma.in_tempo").withStyle(ChatFormatting.GOLD));
			} else if (hour >= GIVE_UP) {
				end(id);
				m.relation(id).changeAffinity(-2);
				ResidentsFeature.markDirty();
				PhoneService.notify(p, Component.literal("Mamma"), "mamma", Component.translatable("trapani_mafia.mamma.mancato"));
			}
		}
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack)) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}
}
