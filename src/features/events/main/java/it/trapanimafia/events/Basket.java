package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.basket.CestistaEntity;
import it.trapanimafia.events.basket.PalloneEntity;
import it.trapanimafia.events.basket.Partita;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The town's basketball (phase 16 [NC-93]): «Drepanum Basket», an invented team, plays on Sunday from autumn to spring at the Palasport, and the match is
 * there to be watched ({@link Partita}): ten players and two referees made in Blockbench run, dribble, pass and shoot, the ball flies to the ring, the
 * board over the floor (a bar on the screen of whoever is inside) gives the score by quarter, and the people of the town fill the steps. At the end the
 * phones give the result; on Monday the Gazzetta tells how it went, as the town says it at the bar. Teams and players invented: no real club.
 */
final class Basket {
	static final int VARIANTS = 3;
	/** The building of the Palasport on the map. */
	static final long PALASPORT = 105432015L;
	/** How near the middle of the floor a player must be for the match to be on, and to see the board. */
	private static final double SEEN = 64, BOARD = 34;

	private static final Map<Integer, CestistaEntity> PEOPLE = new HashMap<>();
	private static PalloneEntity ball;
	private static final Map<UUID, ServerBossEvent> BOARDS = new HashMap<>();
	private static double[] court;
	private static Object courtOf;
	private static long told = Long.MIN_VALUE;

	private Basket() {
	}

	static void register() {
		NewsDesk.addSpecial(Basket::news);
		Programme.register(Basket::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 2 == 0) {
				tick(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			PEOPLE.clear();
			ball = null;
			BOARDS.clear();
			court = null;
			courtOf = null;
		});
	}

	/** Whether the team played on a day: Sundays out of summer. */
	static boolean played(long day) {
		return Partita.played(day);
	}

	/** Whether the team won the match of a day: a little more than half of the times; the same as on the floor. */
	static boolean won(long day) {
		return Partita.won(day);
	}

	/** The Monday news of the Sunday match, or null. */
	static String news(long day) {
		long sunday = day - 1;
		if (CityCalendar.weekday(day) != 0 || !played(sunday)) {
			return null;
		}
		int k = (int) Math.floorMod(CityHash.mix(sunday ^ 0x7E57L), (long) VARIANTS);
		return "trapani_mafia.news.special.basket." + (won(sunday) ? "vinto" : "perso") + "." + k;
	}

	/** The middle of the floor of the Palasport and the height one stands on it: {x, z, y}; null without the map. */
	static synchronized double[] court() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		if (courtOf != city.data()) {
			courtOf = city.data();
			court = null;
			for (int b = 0; b < city.data().buildings().size(); b++) {
				Building bd = city.data().buildings().get(b);
				if (bd.osmRef() == PALASPORT) {
					double[] c = bd.shape().centroid();
					court = new double[] {c[0] / 10, c[1] / 10, CityTerrain.lotY(city.data(), city.index(), b, 0) + 1};
					break;
				}
			}
		}
		return court;
	}

	/** The people of the town on the steps for the match: one in thirty, between ten and seventy-five years old. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!played(day) || hour < Partita.WARM_UP || hour >= Partita.TO + 0.1) {
			return null;
		}
		int age = r.identity().age();
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0xBA5L);
		if (age < 10 || age > 75 || Math.floorMod(h, 30L) != 0) {
			return null;
		}
		double[] c = court();
		if (c == null) {
			return null;
		}
		// round the floor, on the steps: the oval of the floor and two to six blocks more
		double a = Math.floorMod(h >>> 8, 360L) * Math.PI / 180, cos = Math.cos(a), sin = Math.sin(a);
		double floor = 1 / Math.sqrt(cos * cos / (20.5 * 20.5) + sin * sin / (13.5 * 13.5)), d = floor + 2 + Math.floorMod(h >>> 20, 5L);
		return new Programme.Duty(Activity.PASSEGGIATA, (int) Math.floor(c[0] + cos * d), (int) Math.floor(c[1] + sin * d));
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock), ticks = (hour - Partita.FROM) * 1000;
		double[] c = court();
		boolean on = c != null && played(day) && hour >= Partita.WARM_UP && hour < Partita.TO + 0.15;
		boolean seen = on && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - c[0], p.getZ() - c[1]) < SEEN);
		if (!seen) {
			PEOPLE.values().forEach(Entity::discard);
			PEOPLE.clear();
			if (ball != null) {
				ball.discard();
				ball = null;
			}
		} else {
			Partita.Momento now = Partita.at(day, ticks);
			for (int k = 0; k < Partita.PLAYERS; k++) {
				Partita.Persona who = now.people()[k];
				CestistaEntity e = PEOPLE.get(k);
				if (e == null || e.isRemoved()) {
					e = EventsFeature.CESTISTA.create(city, EntitySpawnReason.EVENT);
					if (e == null) {
						continue;
					}
					e.role(k);
					e.snapTo(c[0] + who.x(), c[2], c[1] + who.z(), who.yaw(), 0f);
					if (!city.addFreshEntity(e)) {
						continue;
					}
					PEOPLE.put(k, e);
				}
				e.keep(c[0] + who.x(), c[2], c[1] + who.z(), who.yaw());
				e.act(who.act());
			}
			if (ball == null || ball.isRemoved()) {
				ball = EventsFeature.PALLONE.create(city, EntitySpawnReason.EVENT);
				if (ball != null) {
					ball.snapTo(c[0], c[2], c[1], 0f, 0f);
					if (!city.addFreshEntity(ball)) {
						ball = null;
					}
				}
			}
			if (ball != null) {
				Partita.Palla b = now.ball();
				ball.keep(c[0] + b.x(), c[2] + b.y(), c[1] + b.z(), b.free());
			}
		}
		board(server, city, c, on, day, ticks);
		if (on && told != day && ticks >= Partita.TICKS) {
			told = day;
			int[] end = Partita.finale(day);
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				PhoneService.notify(p, Component.translatable("trapani_mafia.basket.mittente"), "basket", Component.translatable(won(day) ? "trapani_mafia.basket.vinto" : "trapani_mafia.basket.perso",
						end[0], end[1], Component.translatable("trapani_mafia.basket.ospiti." + Partita.visitors(day))));
			}
		}
	}

	/** The board over the floor: a bar for whoever is inside, with the score and the quarter, and the time of the match that runs. */
	private static void board(MinecraftServer server, ServerLevel city, double[] c, boolean on, long day, double ticks) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			boolean inside = on && p.level() == city && Math.hypot(p.getX() - c[0], p.getZ() - c[1]) < BOARD;
			ServerBossEvent bar = BOARDS.get(p.getUUID());
			if (!inside) {
				if (bar != null) {
					bar.removeAllPlayers();
					BOARDS.remove(p.getUUID());
				}
				continue;
			}
			if (bar == null) {
				bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
				bar.addPlayer(p);
				BOARDS.put(p.getUUID(), bar);
			}
			Partita.Momento now = Partita.at(day, ticks);
			Component visitors = Component.translatable("trapani_mafia.basket.ospiti." + Partita.visitors(day));
			bar.setName(ticks < 0 ? Component.translatable("trapani_mafia.basket.riscaldamento", visitors)
					: ticks >= Partita.TICKS ? Component.translatable("trapani_mafia.basket.finale", now.home(), now.away(), visitors)
					: Component.translatable("trapani_mafia.basket.tabellone", now.home(), now.away(), visitors, now.quarter()));
			bar.setProgress((float) Math.clamp(ticks / Partita.TICKS, 0, 1));
		}
	}
}
