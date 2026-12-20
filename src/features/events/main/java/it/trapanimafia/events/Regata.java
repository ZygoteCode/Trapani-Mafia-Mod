package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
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
final class Regata {
	static final int DAY = 14;
	static final double FROM = 17.5, TO = 19.5;
	static final String QUAY = "Lungomare Dante Alighieri";
	/** Where the keel of a gozzo is: five pixels under the top of the water. */
	static final double KEEL = TrapaniGrid.SEA_SURFACE_Y + 1 - 5 / 16.0;
	/** How near a player must be for the boats to be on the water, in blocks. */
	private static final double SEEN = 320;

	private static final Map<Integer, GozzoRegataEntity> BOATS = new HashMap<>();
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
			course = null;
			courseOf = null;
		});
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
		boolean on = p != null && held(day) && hour >= Corsa.LINE_UP && hour < Corsa.END;
		double[] mid = p == null ? null : p.middle();
		if (!on || city.players().stream().noneMatch(pl -> Math.hypot(pl.getX() - mid[0], pl.getZ() - mid[1]) < SEEN)) {
			BOATS.values().forEach(Entity::discard);
			BOATS.clear();
		} else {
			for (int lane = 0; lane < Corsa.LANES; lane++) {
				GozzoRegataEntity boat = BOATS.get(lane);
				double[] at = p.at(Corsa.along(day, lane, ticks), lane);
				if (boat == null || boat.isRemoved()) {
					boat = EventsFeature.GOZZO_REGATA.create(city, EntitySpawnReason.EVENT);
					if (boat == null) {
						continue;
					}
					boat.lane(lane);
					boat.snapTo(at[0], KEEL, at[1], p.yaw(), 0f);
					if (!city.addFreshEntity(boat)) {
						continue;
					}
					BOATS.put(lane, boat);
				}
				boat.keep(at[0], KEEL, at[1], p.yaw());
				boat.act(Corsa.act(day, lane, ticks));
			}
		}
		if (on && told != day && ticks >= Corsa.finish(day, Corsa.winner(day))) {
			told = day;
			List<Quartiere> crews = Corsa.crews(day);
			Quartiere won = crews.get(Corsa.winner(day));
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				PhoneService.notify(player, Component.translatable("trapani_mafia.regata.mittente"), "regata", Component.translatable("trapani_mafia.regata.risultato",
						Component.translatable(won.key()), Component.translatable(crews.get(0).key()), Component.translatable(crews.get(1).key()),
						Component.translatable(crews.get(2).key()), Component.translatable(crews.get(3).key())));
			}
		}
	}

	/** Whether the regatta is held on a day: its day of the cycle, without the maestrale. */
	static boolean held(long day) {
		return CityCalendar.cycleDay(day) == DAY && CityWeather.of(day) != CityWeather.Wind.MAESTRALE;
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
