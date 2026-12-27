package it.trapanimafia.events;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.regata.Corsa;
import it.trapanimafia.events.regata.GozzoRegataEntity;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The regatta of the gozzi (phase 16 [NC-93]): on a summer evening the crews of the quarters (invented) race the old wooden boats in the harbour, and
 * the town lines the quays of the Lungomare to watch; the Gazzetta tells it in the morning. Not with the maestrale: then it is put off. The boats are
 * there ({@link GozzoRegataEntity}): four gozzi in the colours of their quarters line up at a quarter to six on the course out at sea, go at six and
 * race to the line ({@link Corsa}); the first one's crew raises the oars, and the phones tell who won.
 */
public final class Regata {
	public static final int DAY = 14;
	static final double FROM = 17.5, TO = 19.5;
	static final String QUAY = "Lungomare Dante Alighieri";
	/** Where the keel of a gozzo is: five pixels under the top of the water. */
	static final double KEEL = TrapaniGrid.SEA_SURFACE_Y + 1 - 5 / 16.0;
	/** How near a player must be for the boats to be on the water, in blocks. */
	private static final double SEEN = 320;

	private static final Map<Integer, GozzoRegataEntity> BOATS = new HashMap<>();
	/** What those of us who row have given to each boat (phase 32 [NC3-111]), and the boat that has crossed the line first when there was one of us in one: -1 as long as nobody has. */
	private static final double[] SPINTE = new double[Corsa.LANES];
	private static int prima = -1;
	private static long delGiorno = Long.MIN_VALUE;
	/** The trials of the evening before, by lane: when each goes. */
	private static final Map<Integer, Long> PROVE = new HashMap<>();
	/** Who won the races one of us has rowed in, by cycle: the others are told by the day. Kept with the world. */
	private static final AttachmentType<Map<String, Integer>> VINTE = AttachmentRegistry.create(TrapaniIds.id("regate"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)));
	private static Corsa.Percorso course;
	private static Object courseOf;
	private static long told = Long.MIN_VALUE;

	private Regata() {
	}

	static void register() {
		Programme.register(Regata::duty);
		NewsDesk.addSpecial(day -> CityCalendar.cycleDay(day) == DAY
				? (held(day) ? "trapani_mafia.news.special.regata" : "trapani_mafia.news.special.regata_rinviata") : null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 2 == 1) {
				tick(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			BOATS.clear();
			PROVE.clear();
			java.util.Arrays.fill(SPINTE, 0);
			prima = -1;
			delGiorno = Long.MIN_VALUE;
			course = null;
			courseOf = null;
		});
		VINTE.identifier();
	}

	/** The course before the quay of the Lungomare, from the map: the same for everybody. */
	static synchronized Corsa.Percorso course() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		if (courseOf != city.data()) {
			courseOf = city.data();
			int[] quay = city.streetMidpoint(QUAY);
			course = quay == null ? null : Corsa.percorso(city.data().landMask(), quay[0], quay[1]);
		}
		return course;
	}

	/** Every other tick: the boats on the water where somebody can see them, where the race says; the result when the first crosses the line. */
	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock), ticks = (hour - Corsa.START) * 1000;
		Corsa.Percorso p = course();
		if (day != delGiorno) {
			delGiorno = day;
			java.util.Arrays.fill(SPINTE, 0);
			prima = -1;
			PROVE.clear();
		}
		boolean on = p != null && held(day) && hour >= Corsa.LINE_UP && hour < Corsa.END;
		if (!on && p != null && !PROVE.isEmpty()) {
			prove(city, p, day + 1);
			return;
		}
		double[] mid = p == null ? null : p.middle();
		if (!on || city.players().stream().noneMatch(pl -> Math.hypot(pl.getX() - mid[0], pl.getZ() - mid[1]) < SEEN)) {
			BOATS.values().forEach(Entity::discard);
			BOATS.clear();
		} else {
			for (int lane = 0; lane < Corsa.LANES; lane++) {
				GozzoRegataEntity boat = BOATS.get(lane);
				double far = Corsa.along(day, lane, ticks, SPINTE[lane]);
				double[] at = p.at(far, lane);
				boat = barca(city, boat, lane, at, p);
				if (boat == null) {
					continue;
				}
				if (far >= Corsa.LENGTH && prima < 0) { // the first over the line, whoever has rowed
					prima = lane;
				}
				boat.act(ticks < 0 ? Corsa.Atto.FERMO : far < Corsa.LENGTH ? Corsa.Atto.VOGA : lane == vincitore(server, day) ? Corsa.Atto.FESTA : Corsa.Atto.FERMO);
			}
			if (prima >= 0 && spinti() && !server.overworld().getAttachedOrElse(VINTE, Map.of()).containsKey(chiave(day))) {
				Map<String, Integer> all = new HashMap<>(server.overworld().getAttachedOrElse(VINTE, Map.of()));
				all.put(chiave(day), prima);
				server.overworld().setAttached(VINTE, Map.copyOf(all));
			}
		}
		if (on && told != day && (prima >= 0 || !spinti() && ticks >= Corsa.finish(day, Corsa.winner(day)))) {
			told = day;
			List<Quartiere> crews = Corsa.crews(day);
			Quartiere won = crews.get(vincitore(server, day));
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				PhoneService.notify(player, Component.translatable("trapani_mafia.regata.mittente"), "regata", Component.translatable("trapani_mafia.regata.risultato",
						Component.translatable(won.key()), Component.translatable(crews.get(0).key()), Component.translatable(crews.get(1).key()),
						Component.translatable(crews.get(2).key()), Component.translatable(crews.get(3).key())));
			}
		}
	}

	private static GozzoRegataEntity barca(ServerLevel city, GozzoRegataEntity boat, int lane, double[] at, Corsa.Percorso p) {
		if (boat == null || boat.isRemoved()) {
			boat = EventsFeature.GOZZO_REGATA.create(city, EntitySpawnReason.EVENT);
			if (boat == null) {
				return null;
			}
			boat.lane(lane);
			boat.snapTo(at[0], KEEL, at[1], p.yaw(), 0f);
			if (!city.addFreshEntity(boat)) {
				return null;
			}
			BOATS.put(lane, boat);
		}
		boat.keep(at[0], KEEL, at[1], p.yaw());
		return boat;
	}

	/** The boats that try the course the evening before, each when it likes. */
	private static void prove(ServerLevel city, Corsa.Percorso p, long day) {
		for (Map.Entry<Integer, Long> e : Map.copyOf(PROVE).entrySet()) {
			int lane = e.getKey();
			double far = Corsa.along(day, lane, city.getGameTime() - e.getValue(), SPINTE[lane]);
			GozzoRegataEntity boat = barca(city, BOATS.get(lane), lane, p.at(far, lane), p);
			if (boat != null) {
				boat.act(city.getGameTime() < e.getValue() || far >= Corsa.LENGTH ? Corsa.Atto.FERMO : Corsa.Atto.VOGA);
			}
		}
	}

	private static String chiave(long day) {
		return String.valueOf(day / CityCalendar.CYCLE);
	}

	/** Whether one of us has rowed today. */
	private static boolean spinti() {
		return java.util.Arrays.stream(SPINTE).anyMatch(v -> v != 0);
	}

	/** The lane that wins on a day: as it has been rowed, or as the day has it. */
	static int vincitore(MinecraftServer server, long day) {
		Integer kept = server.overworld().getAttachedOrElse(VINTE, Map.of()).get(chiave(day));
		return kept != null ? kept : day == delGiorno && prima >= 0 && spinti() ? prima : Corsa.winner(day);
	}

	// ------------------------------------------------------------------ for who sits at an oar (phase 32 [NC3-111])

	/** Where one waits on the quay: before the middle of the course. */
	public static int[] banchina() {
		CityRepository.Loaded city = CityRepository.get();
		Corsa.Percorso p = course();
		double[] mid = p == null ? null : p.middle();
		return city == null || mid == null ? null : city.streetMidpointNear(QUAY, (int) mid[0], (int) mid[1], 260);
	}

	public static GozzoRegataEntity barca(int lane) {
		GozzoRegataEntity b = BOATS.get(lane);
		return b == null || b.isRemoved() ? null : b;
	}

	/** One goes for a trial at a tick of the game. */
	public static void prova(int lane, long when) {
		SPINTE[lane] = 0;
		PROVE.put(lane, when);
	}

	public static void finitaProva(int lane) {
		if (PROVE.remove(lane) != null) {
			GozzoRegataEntity b = BOATS.remove(lane);
			if (b != null) {
				b.discard();
			}
		}
	}

	/** At which tick of the game a boat goes; -1 when nobody knows yet. */
	public static long partenza(int lane, long now, double hour) {
		Long trial = PROVE.get(lane);
		return trial != null ? trial : hour < Corsa.LINE_UP - 0.1 || hour > Corsa.END ? -1 : now + Math.round((Corsa.START - hour) * 1000);
	}

	/** A stroke has given it so much. */
	public static void spinge(int lane, double by) {
		SPINTE[lane] = Math.clamp(SPINTE[lane] + by, -4, 4);
	}

	private static double fatta(int lane) {
		GozzoRegataEntity b = barca(lane);
		Corsa.Percorso p = course();
		return b == null || p == null ? 0 : (b.getX() - p.x()) * p.dx() + (b.getZ() - p.z()) * p.dz();
	}

	public static boolean arrivata(int lane) {
		return fatta(lane) >= Corsa.LENGTH - 0.5;
	}

	/** Whether it has glided to a stop beyond the line. */
	public static boolean ferma(int lane) {
		return fatta(lane) >= Corsa.LENGTH + Corsa.RUN_OUT - 2;
	}

	/** Whether the regatta is held on a day: its day of the cycle, without the maestrale. */
	public static boolean held(long day) {
		return CityCalendar.cycleDay(day) == DAY && tempoBuono(day);
	}

	public static boolean tempoBuono(long day) {
		return CityWeather.of(day) != CityWeather.Wind.MAESTRALE;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < FROM || hour >= TO || !held(day) || r.identity().age() < 8) {
			return null;
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x4E6A7AL);
		if (Math.floorMod(h, 12L) != 0) {
			return null;
		}
		CityRepository.Loaded city = CityRepository.get();
		Corsa.Percorso p = course();
		double[] mid = p == null ? null : p.middle();
		// the stretch of the quay before the course, where it can be seen best
		int[] at = city == null ? null : mid == null ? city.streetMidpoint(QUAY) : city.streetMidpointNear(QUAY, (int) mid[0], (int) mid[1], 260);
		if (at == null && city != null) {
			at = city.streetMidpoint(QUAY);
		}
		return at == null ? null : new Programme.Duty(Activity.PASSEGGIATA, at[0] + (int) Math.floorMod(h >>> 8, 120L) - 60, at[1] + (int) Math.floorMod(h >>> 20, 5L) - 2);
	}
}
