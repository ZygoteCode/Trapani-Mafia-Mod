package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.VillaMargherita;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;

import java.util.ArrayList;
import java.util.List;

/**
 * The controra under the fig trees of Villa Margherita (phase 9 [13]): in summer, while the town sleeps behind its shutters, some old men go and sit in the shade of
 * the great ficus on the benches of the Villa, where it is cooler than at home. Not with the scirocco: then everybody stays in.
 */
final class Controra {
	private static final double FROM = 13.6, TO = 16.4;
	private static List<Spot> benches;
	private static int[] key;
	private static Object of;

	private Controra() {
	}

	static void register() {
		Premises.open(Controra::at);
		Programme.register(Controra::duty);
	}

	/** The benches of the Villa, a seat each: they look where the bench looks. */
	private static synchronized int[] key() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || of == city.data()) {
			return key;
		}
		of = city.data();
		key = null;
		VillaMargherita villa = VillaMargherita.of(city.data());
		if (villa == null) {
			return null;
		}
		List<Spot> seats = new ArrayList<>();
		long sx = 0, sz = 0;
		for (VillaMargherita.Piece p : villa.pieces()) {
			if (p.id().startsWith("panchina")) {
				int way = switch (p.facing()) {
					case "north" -> 0;
					case "east" -> 1;
					case "south" -> 2;
					default -> 3;
				};
				seats.add(new Spot(p.x(), CityTerrain.streetY(p.x(), p.z()) + 1, p.z(), way, true));
				sx += p.x();
				sz += p.z();
			}
		}
		if (seats.isEmpty()) {
			return null;
		}
		benches = List.copyOf(seats);
		key = new int[] {(int) (sx / seats.size()), (int) (sz / seats.size())};
		return key;
	}

	private static Premises.Place at(int x, int z) {
		int[] k = key();
		return k != null && x == k[0] && z == k[1] ? new Premises.Place(0, List.of(), benches) : null;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!DailyEvents.summer(day) || hour < FROM || hour >= TO || CityWeather.of(day) == CityWeather.Wind.SCIROCCO || r.identity().age() < 65 || r.identity().female()) {
			return null;
		}
		if (Math.floorMod(CityHash.mix(r.id().getMostSignificantBits() ^ day * 31 + CityCalendar.weekday(day)), 100L) >= 14) {
			return null;
		}
		int[] k = key();
		return k == null ? null : new Programme.Duty(Activity.FRESCO, k[0], k[1]);
	}
}
