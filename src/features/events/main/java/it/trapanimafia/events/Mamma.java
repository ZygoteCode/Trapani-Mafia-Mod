package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The mother's call (phase 16 [NC-63]): the mother of the family every player has in town since the choice of the role (FactionsFeature). On Sunday mornings she calls: lunch at two, at her place. A bar counts down the time; who comes in time eats the busiate with the pesto and goes
 * away with the cannoli, who comes late eats it cold, who does not come hears about it.
 */
public final class Mamma {
	static final double CALL = 10.5, LUNCH = 14, GIVE_UP = 15.5;
	static final int REACH = 700, DOOR = 6;

	/** Whether she is worried for somebody: then she asks for lunch in another voice (phase 30 [DD-10]). */
	public static volatile java.util.function.Predicate<ServerPlayer> inPena = p -> false;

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

	/** The mother of a player: the one of the family given at the choice of the role (FactionsFeature), alive. Null before the choice. */
	public static Resident mother(ServerPlayer p) {
		var family = FactionsFeature.profile(p).family();
		// a collaborator's family that followed into the protected place is not in Trapani for Sunday lunch (phase 13)
		if (family.isEmpty() || FactionsFeature.profile(p).has(it.trapanimafia.justice.Programma.FOLLOWS)) {
			return null;
		}
		Resident r = ResidentsFeature.resident(family.getFirst());
		return r != null && r.alive ? r : null;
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
				PhoneService.notify(p, Component.translatable("trapani_mafia.family.mother", m.identity().firstName()), "mamma", Component.translatable(inPena.test(p) ? "trapani_mafia.mamma.chiamata_pena" : "trapani_mafia.mamma.chiamata", street == null ? "" : street.name()));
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
				PhoneService.notify(p, Component.translatable("trapani_mafia.family.mother", m.identity().firstName()), "mamma", Component.translatable("trapani_mafia.mamma.mancato"));
			}
		}
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack)) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}
}
