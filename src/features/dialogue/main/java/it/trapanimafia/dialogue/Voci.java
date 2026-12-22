package it.trapanimafia.dialogue;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The voices of the quarter (phase 16 [NC-26]): something that happens in the town is seen by the resident who lives nearest, who tells it to two friends a
 * day, who tell it on; every passage makes it less sure. Asked «what do people say?», a resident tells what they know as they know it: «I saw it with my own
 * eyes», «X told me, who was there», «people say... but I wasn't there», «just talk». A voice lives a week, and goes no further than three passages.
 */
public final class Voci implements DialogueOptions.Provider {
	static final int HOPS = 3, LIFE_DAYS = 7, FRIENDS_PER_DAY = 2, NEAR = 80;

	/** Something seen: its words (a key and the arguments), who saw it, when. */
	public record Voce(int id, String key, List<String> args, UUID witness, long day) {
	}

	private static final List<Voce> VOCI = new CopyOnWriteArrayList<>();
	private static final Map<UUID, Map<Integer, Integer>> HELD = new ConcurrentHashMap<>();
	private static int next = 1;
	private static long spreadDay = Long.MIN_VALUE;

	static void register() {
		DialogueOptions.register(new Voci());
		TrapaniEvents.CRIME_COMMITTED.register((player, kind, severity, where, victim) -> {
			if (where != null) {
				nasce("trapani_mafia.voce.reato", where.getX(), where.getZ(), CityCalendar.day(player.level().getOverworldClockTime()),
						"trapani_mafia.crime." + kind, street(where.getX(), where.getZ()));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 600 == 311) {
				spread(server);
			}
		});
	}

	/** The street of a place, for the words of a voice ("" off the streets). */
	public static String street(double x, double z) {
		CityRepository.Loaded city = CityRepository.ready((int) Math.floor(x), (int) Math.floor(z));
		CityLocator.StreetHit hit = city == null ? null : CityLocator.nearestStreet(city, x + 0.5, z + 0.5, 40);
		return hit == null ? "" : hit.name();
	}

	/** How sure a voice is after so many passages, in hundredths. */
	public static int credibility(int hop) {
		return Math.max(10, 100 - hop * 30);
	}

	/** Something happens at a place: the resident who lives nearest saw it (or nobody, and no voice is born). Arguments that are keys are translated. */
	public static synchronized Voce nasce(String key, double x, double z, long day, String... args) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		Resident best = null;
		double near = NEAR;
		for (Resident r : census.residents()) {
			if (!r.alive || r.profession() == Profession.BAMBINO || r.home() == null) {
				continue;
			}
			double d = Math.hypot(r.home().doorX() - x, r.home().doorZ() - z);
			if (d < near) {
				near = d;
				best = r;
			}
		}
		if (best == null) {
			return null;
		}
		Voce v = new Voce(next++, key, List.of(args), best.id(), day);
		VOCI.add(v);
		HELD.computeIfAbsent(best.id(), k -> new ConcurrentHashMap<>()).put(v.id(), 0);
		return v;
	}

	/** Once a day: every voice goes one passage further, to two friends of each who knows it, and the old ones are forgotten. */
	static synchronized void spread(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (day == spreadDay) {
			return;
		}
		spreadDay = day;
		spreadOnce(day);
	}

	static synchronized void spreadOnce(long day) {
		List<Integer> gone = new ArrayList<>();
		VOCI.removeIf(v -> {
			boolean old = day - v.day() > LIFE_DAYS;
			if (old) {
				gone.add(v.id());
			}
			return old;
		});
		HELD.values().forEach(m -> gone.forEach(m::remove));
		Map<UUID, Map<Integer, Integer>> told = new HashMap<>();
		HELD.forEach((who, known) -> {
			Resident r = ResidentsFeature.resident(who);
			if (r == null) {
				return;
			}
			List<UUID> friends = new ArrayList<>(r.family().friends());
			friends.sort(Comparator.comparingLong(f -> CityHash.mix(f.getLeastSignificantBits() ^ day)));
			known.forEach((id, hop) -> {
				if (hop >= HOPS) {
					return;
				}
				for (UUID f : friends.subList(0, Math.min(FRIENDS_PER_DAY, friends.size()))) {
					told.computeIfAbsent(f, k -> new HashMap<>()).merge(id, hop + 1, Math::min);
				}
			});
		});
		told.forEach((who, known) -> {
			Map<Integer, Integer> mine = HELD.computeIfAbsent(who, k -> new ConcurrentHashMap<>());
			known.forEach((id, hop) -> mine.merge(id, hop, Math::min));
		});
	}

	/** What a resident knows: the freshest voice and how many passages away, or null. */
	static Map.Entry<Voce, Integer> known(UUID resident) {
		Map<Integer, Integer> m = HELD.get(resident);
		if (m == null || m.isEmpty()) {
			return null;
		}
		Voce best = null;
		for (Voce v : VOCI) {
			if (m.containsKey(v.id()) && (best == null || v.day() > best.day())) {
				best = v;
			}
		}
		return best == null ? null : Map.entry(best, m.get(best.id()));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (known(r.id()) != null) {
			out.add(new DialogueOptions.Option("voci", Component.translatable("trapani_mafia.voce.domanda"), 31));
		}
	}

	private static String in(String code, Voce v, int hop) {
		Object[] args = new Object[v.args().size()];
		for (int i = 0; i < args.length; i++) {
			String a = v.args().get(i);
			args[i] = a.startsWith("trapani_mafia.") ? ModLang.text(code, a) : a;
		}
		String fact = ModLang.text(code, v.key(), args);
		Resident witness = ResidentsFeature.resident(v.witness());
		return ModLang.text(code, "trapani_mafia.voce.cornice." + Math.min(hop, HOPS), fact, witness == null ? "" : witness.displayName());
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"voci".equals(id)) {
			return null;
		}
		Map.Entry<Voce, Integer> k = known(r.id());
		if (k == null) {
			return null;
		}
		Voce v = k.getKey();
		int hop = k.getValue();
		String it = in("it_it", v, hop), en = in("en_us", v, hop), scn = in("scn_it", v, hop);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> it;
			case "en" -> en;
			default -> scn;
		};
		p.sendOverlayMessage(Component.translatable("trapani_mafia.voce.credibilita", credibility(hop)).withStyle(hop == 0 ? ChatFormatting.GREEN : ChatFormatting.GRAY));
		return DialogueOptions.Reply.of(new Spoken(main, it, en, "comune"));
	}
}
