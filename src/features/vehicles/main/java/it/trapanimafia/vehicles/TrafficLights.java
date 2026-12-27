package it.trapanimafia.vehicles;

import it.trapanimafia.arredi.SemaforoBlock;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.signals.SignalPlan;
import it.trapanimafia.world.signals.SignalPlan.Lamp;
import it.trapanimafia.world.signals.SignalPlan.Signal;
import it.trapanimafia.world.live.SensiAlternati;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs the traffic lights placed by the generator at the real OpenStreetMap positions: switches the lamps of the
 * lights near players as the phases of {@link SignalPlan} change, and tells drivers (traffic, taxis) when to stop.
 */
public final class TrafficLights {
	private static final int CELL = 32;
	private static final double SEEN_FROM = 112;
	private static List<Signal> signals;
	private static Map<Long, List<Signal>> grid;
	private static final Map<Signal, Lamp> SHOWN = new HashMap<>();

	private TrafficLights() {
	}

	public static synchronized List<Signal> signals() {
		if (signals == null) {
			CityRepository.Loaded city = CityRepository.get();
			if (city == null) {
				return List.of();
			}
			signals = SignalPlan.of(city.data(), city.index());
			grid = new HashMap<>();
			for (Signal s : signals) {
				grid.computeIfAbsent(cell(Math.floorDiv(s.x(), CELL), Math.floorDiv(s.z(), CELL)), k -> new ArrayList<>()).add(s);
			}
		}
		return signals;
	}

	private static long cell(int cx, int cz) {
		return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
	}

	/** Lights within a few blocks of a point. */
	static List<Signal> near(double x, double z) {
		signals();
		if (grid == null) {
			return List.of();
		}
		int cx = Math.floorDiv((int) Math.floor(x), CELL), cz = Math.floorDiv((int) Math.floor(z), CELL);
		List<Signal> out = new ArrayList<>(4);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				List<Signal> list = grid.get(cell(cx + dx, cz + dz));
				if (list != null) {
					out.addAll(list);
				}
			}
		}
		return out;
	}

	/** Whether a driver at (x, z) heading (fx, fz) has a red or amber light just ahead on its own axis, or an officer who says to wait. */
	public static boolean mustStop(ServerLevel level, double x, double z, double fx, double fz) {
		if (it.trapanimafia.personaggi.vita.Vigili.stops(level, x, z, fx, fz) || alternate(level, x, z, fx, fz)) {
			return true;
		}
		it.trapanimafia.world.CityRepository.Loaded here = it.trapanimafia.world.CityRepository.ready((int) Math.floor(x), (int) Math.floor(z));
		if (here != null && it.trapanimafia.world.live.treno.PassaggiALivello.ferma(here.data(), x, z, fx, fz, level.getOverworldClockTime())) {
			return true; // the bars of the railway are coming down
		}
		List<Signal> near = near(x, z);
		if (!near.isEmpty() && buio(level, x, z)) {
			return false; // they flash: one looks and goes
		}
		return !near.isEmpty() && SignalPlan.mustStop(near, x, z, fx, fz, level.getGameTime() / 20);
	}

	/**
	 * The lights on wheels of the road works that take half a street (phase 19 [UL-19]): red, or green with somebody who comes the other way still in the
	 * narrow part.
	 */
	private static boolean alternate(ServerLevel level, double x, double z, double fx, double fz) {
		long day = it.trapanimafia.core.CityCalendar.day(level.getOverworldClockTime());
		SensiAlternati.Sito s = SensiAlternati.atLine(day, x, z, fx, fz);
		if (s == null) {
			return false;
		}
		int way = s.way(fx, fz);
		if (SensiAlternati.lamp(s, way, level.getGameTime() / 20) != SensiAlternati.Luce.VERDE) {
			return true;
		}
		double[] middle = s.point(SensiAlternati.CLOSED / 2, 0);
		double reach = SensiAlternati.CLOSED / 2 + SensiAlternati.LINE;
		for (VehicleEntity v : level.getEntitiesOfClass(VehicleEntity.class, new net.minecraft.world.phys.AABB(middle[0] - reach, level.getMinY(), middle[1] - reach, middle[0] + reach, level.getMaxY(), middle[1] + reach), v -> !v.isParked())) {
			double yaw = Math.toRadians(v.getYRot());
			if (s.way(-Math.sin(yaw), Math.cos(yaw)) == -way && SensiAlternati.inside(day, v.getX(), v.getZ()) == s) {
				return true;
			}
		}
		return false;
	}

	private static boolean buio(ServerLevel city, double x, double z) {
		long clock = city.getOverworldClockTime();
		return it.trapanimafia.core.Corrente.manca(x, z, it.trapanimafia.core.CityCalendar.day(clock), it.trapanimafia.core.CityCalendar.hour(clock));
	}

	/** Once a second: the lamps of the lights near players follow the phases. */
	public static void tick(ServerLevel city) {
		long seconds = city.getGameTime() / 20;
		List<ServerPlayer> players = city.players();
		if (players.isEmpty()) {
			return;
		}
		for (Signal s : signals()) {
			boolean seen = false;
			for (ServerPlayer p : players) {
				if (p.distanceToSqr(s.poleX() + 0.5, p.getY(), s.poleZ() + 0.5) < SEEN_FROM * SEEN_FROM) {
					seen = true;
					break;
				}
			}
			if (!seen || city.getChunkSource().getChunkNow(s.poleX() >> 4, s.poleZ() >> 4) == null) {
				SHOWN.remove(s);
				continue;
			}
			if (buio(city, s.poleX(), s.poleZ())) { // without current the amber one flashes on its battery
				SHOWN.remove(s);
				SemaforoBlock.show(city, foot(s), seconds % 2 == 0 ? SemaforoBlock.Luce.GIALLO : SemaforoBlock.Luce.SPENTO);
				continue;
			}
			Lamp lamp = SignalPlan.lamp(s, seconds);
			if (SHOWN.get(s) == lamp) {
				continue;
			}
			SemaforoBlock.show(city, foot(s), switch (lamp) {
				case RED -> SemaforoBlock.Luce.ROSSO;
				case AMBER -> SemaforoBlock.Luce.GIALLO;
				case GREEN -> SemaforoBlock.Luce.VERDE;
			});
			SHOWN.put(s, lamp);
		}
	}

	/** Where the pole of a light stands: on the street, raised with it on the real terrain. */
	public static BlockPos foot(Signal s) {
		return new BlockPos(s.poleX(), it.trapanimafia.world.CityTerrain.streetY(s.poleX(), s.poleZ()) + 1, s.poleZ());
	}

	public static void clear() {
		SHOWN.clear();
		signals = null;
		grid = null;
	}
}
