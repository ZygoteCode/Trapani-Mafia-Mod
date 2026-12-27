package it.trapanimafia.events;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The tournament of the quarters (phase 16 [NC-92]): once a cycle, on a Sunday-like afternoon, the boys and girls of four quarters play on the biggest
 * pitch of the town, two semifinals and a final, with the neighbours round the edge. The result comes in the evening, the winners' quarter is proud of
 * it for a month. Football as it is played in the streets: no money, no bets.
 */
public final class Torneo {
	/** One of the three matches of a cycle (0 and 1 the semifinals, 2 the final): the two quarters, and whether the first of them wins. */
	public record Gara(long ciclo, int quale, Quartiere a, Quartiere b, boolean vinceA) {
		String chiave() {
			return ciclo + ":" + quale;
		}
	}

	/** How those went in which one of us has played (phase 32 [NC3-108]): the others are told by the cycle. Kept with the world. */
	private static final AttachmentType<Map<String, Boolean>> DATO = AttachmentRegistry.create(TrapaniIds.id("torneo_rioni"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.BOOL)));
	private static volatile Map<String, Boolean> giocate = Map.of();

	static final int DAY = 20;
	static final double FROM = 15.5, TO = 19;
	static final Quartiere[] PLAYING = {Quartiere.CENTRO, Quartiere.SAN_PIETRO, Quartiere.BORGO, Quartiere.LUNGOMARE, Quartiere.CAPPUCCINELLI,
			Quartiere.ANNUNZIATA, Quartiere.SANT_ALBERTO, Quartiere.FONTANELLE_SUD, Quartiere.FONTANELLE_MILO, Quartiere.VILLA_ROSINA, Quartiere.XITTA};

	private static long told = Long.MIN_VALUE;

	private Torneo() {
	}

	static void register() {
		DATO.identifier();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> giocate = server.overworld().getAttachedOrElse(DATO, Map.of()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> giocate = Map.of());
		Programme.register(Torneo::duty);
		NewsDesk.addSpecial(day -> CityCalendar.cycleDay(day) == DAY ? "trapani_mafia.news.special.torneo" : null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 133) {
				tick(server);
			}
		});
	}

	/** The four quarters of a cycle's tournament, always the same for that cycle. */
	static List<Quartiere> teams(long day) {
		List<Quartiere> pool = new ArrayList<>(List.of(PLAYING));
		long h = CityHash.mix(day / CityCalendar.CYCLE * 0x7041E0L);
		List<Quartiere> out = new ArrayList<>();
		while (out.size() < 4) {
			out.add(pool.remove((int) Math.floorMod(h, (long) pool.size())));
			h = CityHash.mix(h);
		}
		return out;
	}

	/** One of the matches of a day: how it goes is written in the cycle, unless one of us has played it. */
	static Gara gara(long day, int which) {
		List<Quartiere> t = teams(day);
		long cycle = day / CityCalendar.CYCLE, h = CityHash.mix(cycle * 0x60A1L + 7);
		Quartiere a, b;
		if (which < 2) {
			a = t.get(which * 2);
			b = t.get(which * 2 + 1);
		} else {
			Gara one = gara(day, 0), two = gara(day, 1);
			a = one.vinceA ? one.a : one.b;
			b = two.vinceA ? two.a : two.b;
		}
		return new Gara(cycle, which, a, b, giocate.getOrDefault(cycle + ":" + which, (h >> which & 1) == 0));
	}

	/** The winner of two semifinals and a final. */
	static Quartiere winner(long day) {
		Gara last = gara(day, 2);
		return last.vinceA ? last.a : last.b;
	}

	/** The match being played now on a pitch, when it is that of the tournament and nobody of us has played it yet; null otherwise. */
	public static Gara adesso(ServerLevel city, double x, double z) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		double[] at = CityCalendar.cycleDay(day) != DAY || hour < FROM || hour >= TO ? null : pitch();
		if (at == null || Math.hypot(at[0] - x, at[1] - z) > 70) {
			return null;
		}
		Gara g = gara(day, hour < 16.7 ? 0 : hour < 17.9 ? 1 : 2);
		return giocate.containsKey(g.chiave()) ? null : g;
	}

	/** One of us has played it: so it went, for the telephone, for the Gazzetta, for the quarter. */
	public static void giocata(ServerLevel city, Gara g, boolean first) {
		Map<String, Boolean> all = new HashMap<>(giocate);
		all.put(g.chiave(), first);
		giocate = Map.copyOf(all);
		city.getServer().overworld().setAttached(DATO, giocate);
	}

	private static double[] pitch;
	private static Object pitchOf;

	/** The biggest pitch of the town, in blocks: its centre. */
	static synchronized double[] pitch() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		if (pitchOf != city.data()) {
			pitchOf = city.data();
			Area best = null;
			for (Area a : city.data().areas()) {
				if (a.kind() == AreaKind.PITCH && (best == null || a.shape().areaSquareMetres() > best.shape().areaSquareMetres())) {
					best = a;
				}
			}
			pitch = best == null ? null : new double[] {best.shape().centroid()[0] / 10, best.shape().centroid()[1] / 10};
		}
		return pitch;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (CityCalendar.cycleDay(day) != DAY || hour < FROM || hour >= TO) {
			return null;
		}
		double[] at = pitch();
		if (at == null) {
			return null;
		}
		Quartiere home = Quartiere.at(r.home().doorX(), r.home().doorZ());
		int team = teams(day).indexOf(home);
		if (team < 0) {
			return null;
		}
		int age = r.identity().age();
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day);
		if (age >= 14 && age <= 24 && r.faction.isEmpty() && Math.floorMod(h, 4L) == 0) {
			// on the pitch: each team in its half, the four in turn
			int side = team % 2 == 0 ? -1 : 1;
			return new Programme.Duty(Activity.PASSEGGIATA, (int) at[0] + side * (3 + (int) Math.floorMod(h >>> 8, 12L)), (int) at[1] + (int) Math.floorMod(h >>> 16, 15L) - 7);
		}
		if (age > 24 && age < 75 && Math.floorMod(h, 25L) == 0) {
			// the neighbours round the edge
			int edge = (int) Math.floorMod(h >>> 20, 4L);
			return new Programme.Duty(Activity.PASSEGGIATA, (int) at[0] + (edge < 2 ? (edge == 0 ? -20 : 20) : (int) Math.floorMod(h >>> 24, 30L) - 15),
					(int) at[1] + (edge >= 2 ? (edge == 2 ? -12 : 12) : (int) Math.floorMod(h >>> 28, 20L) - 10));
		}
		return null;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (CityCalendar.cycleDay(day) != DAY || CityCalendar.hour(clock) < TO || told == day) {
			return;
		}
		told = day;
		List<Quartiere> t = teams(day);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PhoneService.notify(p, Component.translatable("trapani_mafia.torneo.mittente"), "torneo", Component.translatable("trapani_mafia.torneo.risultato",
					Component.translatable(winner(day).key()), Component.translatable(t.get(0).key()), Component.translatable(t.get(1).key()),
					Component.translatable(t.get(2).key()), Component.translatable(t.get(3).key())));
		}
	}
}
