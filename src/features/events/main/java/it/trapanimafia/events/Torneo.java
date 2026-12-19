package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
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
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * The tournament of the quarters (phase 16 [NC-92]): once a cycle, on a Sunday-like afternoon, the boys and girls of four quarters play on the biggest
 * pitch of the town, two semifinals and a final, with the neighbours round the edge. The result comes in the evening, the winners' quarter is proud of
 * it for a month. Football as it is played in the streets: no money, no bets.
 */
final class Torneo {
	static final int DAY = 20;
	static final double FROM = 15.5, TO = 19;
	static final Quartiere[] PLAYING = {Quartiere.CENTRO, Quartiere.SAN_PIETRO, Quartiere.BORGO, Quartiere.LUNGOMARE, Quartiere.CAPPUCCINELLI,
			Quartiere.ANNUNZIATA, Quartiere.SANT_ALBERTO, Quartiere.FONTANELLE_SUD, Quartiere.FONTANELLE_MILO, Quartiere.VILLA_ROSINA, Quartiere.XITTA};

	private static long told = Long.MIN_VALUE;

	private Torneo() {
	}

	static void register() {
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

	/** The winner: of two semifinals and a final, from the hash of the cycle. */
	static Quartiere winner(long day) {
		List<Quartiere> t = teams(day);
		long h = CityHash.mix(day / CityCalendar.CYCLE * 0x60A1L + 7);
		Quartiere a = (h & 1) == 0 ? t.get(0) : t.get(1), b = (h & 2) == 0 ? t.get(2) : t.get(3);
		return (h & 4) == 0 ? a : b;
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
