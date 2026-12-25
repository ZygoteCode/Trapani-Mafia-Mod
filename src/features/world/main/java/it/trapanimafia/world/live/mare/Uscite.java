package it.trapanimafia.world.live.mare;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Porti;
import it.trapanimafia.world.live.Flotta;
import it.trapanimafia.world.live.mare.Viaggio.Fase;
import it.trapanimafia.world.live.mare.Viaggio.Stato;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The trawlers leave their moorings (phase 20 [PV-22]): those of the deep sea of Mazara go out one after the other before dawn, are away for days and come back up the harbour canal in the
 * afternoon ({@link Flotta}); the others, there and in the small ports, go out at night and are back after lunch, not with the maestrale, not on a Sunday. Everything follows from the clock and
 * from the map, so the server knows when a deck is under one's feet and every screen draws a boat in the same place without telling each other.
 * <p>
 * All the boats of a town go by the same water at the same speed: each has its own moment to pass where the ways end out at sea, so in the canal they are in a line, and never one in another.
 */
public final class Uscite {
	/**
	 * A trawler, where it lies and with whom it sails.
	 *
	 * @param gruppo one of the groups of {@link Flotta}, -1 for who is home every evening
	 * @param parte  the hour it casts off on a day it goes out, {@code torna} the one its ropes are fast again, when no other group does so on that day
	 * @param in     its way from the sea, {@code out} the way out; null for one that has none, and never leaves
	 */
	public record Barca(Porti.Ormeggio posto, Viaggio.Ormeggio molo, int gruppo, int seme, double parte, double torna, Rotta in, Rotta out) {
	}

	/** Hours from one to the next; when the first of the deep sea casts off; how many places earlier those of one day begin to pass. */
	private static final double PASSO = 0.4, ALBA = 4.2;
	private static final int PRIMA = 4;
	private static final String MAZARA = "mazara_del_vallo";

	/** The trawlers of each comune and their ways, worked out from the maps the first time somebody is near: the ports of a town may lie on two of them. */
	private static final Map<String, List<Barca>> BARCHE = new ConcurrentHashMap<>();
	private static final Set<String> CHIESTE = ConcurrentHashMap.newKeySet();

	private Uscite() {
	}

	/** The trawlers of the ports of a comune; reads the maps and traces the ways, if need be: a second or two. */
	public static List<Barca> barche(String town) {
		List<Barca> known = BARCHE.get(town);
		return known != null ? known : BARCHE.computeIfAbsent(town, Uscite::trova);
	}

	/** The same, for who cannot wait: null while they are being worked out aside. */
	public static List<Barca> note(String town) {
		List<Barca> known = BARCHE.get(town);
		if (known == null && CHIESTE.add(town)) {
			Thread.ofVirtual().name("trapani-pescherecci").start(() -> barche(town));
		}
		return known;
	}

	private static List<Barca> trova(String town) {
		record Posto(Porti.Ormeggio o, Viaggio.Ormeggio molo, Porti.Porto porto, Rotta in, Rotta out) {
			double dura() {
				return out == null ? 0 : out.duration() + Nave.PESCHERECCIO.slide();
			}
		}
		Map<Porti.Porto, List<Object[]>> found = new HashMap<>();
		Set<CityRepository.Loaded> maps = new LinkedHashSet<>();
		for (Porti.Porto p : Porti.all()) {
			if (p.comune().equals(town) && p.pescherecci() > 0) {
				maps.add(CityRepository.at(p.x(), p.z()));
			}
		}
		for (CityRepository.Loaded l : maps) {
			for (Porti.Ormeggio o : l == null ? List.<Porti.Ormeggio>of() : Porti.barche(l.data(), l.index()).pescherecci()) {
				Porti.Porto p = Porti.at((int) Math.floor(o.x()), (int) Math.floor(o.z()));
				if (p != null && p.comune().equals(town)) {
					found.computeIfAbsent(p, k -> new ArrayList<>()).add(new Object[] {o, molo(l.data(), o)});
				}
			}
		}
		List<Posto> all = new ArrayList<>();
		found.forEach((port, boats) -> {
			Acque water = Acque.di(port, boats.stream().map(b -> (Porti.Ormeggio) b[0]).toList());
			for (Object[] b : boats) {
				Porti.Ormeggio o = (Porti.Ormeggio) b[0];
				Viaggio.Ormeggio berth = (Viaggio.Ormeggio) b[1];
				double[] off = Viaggio.off(berth, Nave.PESCHERECCIO.off());
				double[][] way = water.fuori(off[0], off[1]);
				boolean goes = way != null && way.length > 2;
				all.add(new Posto(o, berth, port, goes ? new Rotta(Navigazione.back(way), Nave.PESCHERECCIO, true, o.yaw()) : null, goes ? new Rotta(way, Nave.PESCHERECCIO, false, o.yaw()) : null));
			}
		});
		// at Mazara those nearest to where the crews come ashore first, so that each group has one there
		all.sort(Comparator.comparingDouble((Posto q) -> Math.hypot(q.o.x() - Flotta.SBARCO_X, q.o.z() - Flotta.SBARCO_Z)).thenComparingDouble(q -> q.o.x()));
		double longest = all.stream().mapToDouble(Posto::dura).max().orElse(0) / 1000;
		List<Barca> out = new ArrayList<>();
		for (int group = -1; group < Flotta.GRUPPI; group++) {
			List<Posto> of = new ArrayList<>();
			for (int k = 0; k < all.size(); k++) {
				if ((MAZARA.equals(town) && k % 4 < Flotta.GRUPPI ? k % 4 : -1) == group) {
					of.add(all.get(k));
				}
			}
			if (of.isEmpty()) {
				continue;
			}
			// out: who is nearest to the sea casts off first; in: the first to come is the one the families wait for, then those that go farther up, so that nobody is late
			List<Posto> leaving = new ArrayList<>(of), coming = new ArrayList<>(of.subList(1, of.size()));
			leaving.sort(Comparator.comparingDouble(Posto::dura));
			coming.sort(Comparator.comparingDouble(Posto::dura).reversed());
			coming.addFirst(of.getFirst());
			double early = group < 0 ? (PRIMA + 0.5) * PASSO : 0, sea = ALBA + longest - early, land = Flotta.ATTRACCO - all.getFirst().dura() / 1000 - early;
			for (Posto q : of) {
				double hours = q.dura() / 1000;
				out.add(new Barca(q.o, q.molo, group, CityHash.at((int) q.o.x(), (int) q.o.z(), 0xBA6C), sea + leaving.indexOf(q) * PASSO - hours, land + coming.indexOf(q) * PASSO + hours, q.in, q.out));
			}
		}
		return List.copyOf(out);
	}

	/** The mooring with the way from the quay to the open water. */
	private static Viaggio.Ormeggio molo(CityData data, Porti.Ormeggio o) {
		double rad = Math.toRadians(o.yaw()), nx = Math.cos(rad), nz = Math.sin(rad);
		int land = 0;
		for (double d = Porti.HALF_WIDE; d < Porti.HALF_WIDE + 6; d++) {
			land += data.landMask().isLand((int) Math.floor(o.x() + nx * d), (int) Math.floor(o.z() + nz * d)) ? 1 : 0;
			land -= data.landMask().isLand((int) Math.floor(o.x() - nx * d), (int) Math.floor(o.z() - nz * d)) ? 1 : 0;
		}
		double way = land > 0 ? -1 : 1;
		return new Viaggio.Ormeggio("peschereccio", o.x(), o.z(), o.yaw(), nx * way, nz * way);
	}

	// ------------------------------------------------------------------ when

	/** Whether one that is home every evening goes out on a day: seven in ten of them, when the sea lets them. */
	static boolean giornata(Barca b, long day) {
		return day >= 0 && !Flotta.fermo(day) && CityCalendar.weekday(day) != 6 && !CityCalendar.solemn(day) && CityWeather.of(day) != CityWeather.Wind.MAESTRALE
				&& Math.floorMod(b.seme + Math.floorDiv(day, 5L) * 7, 10L) < 7;
	}

	private static boolean salpa(int group, long day) {
		return Flotta.inMare(group, day) && !Flotta.inMare(group, day - 1);
	}

	/** When it casts off on a day, on the clock of the town; not a number when it does not. */
	public static double parte(Barca b, long day) {
		if (b.out == null || (b.gruppo < 0 ? !giornata(b, day) : !salpa(b.gruppo, day))) {
			return Double.NaN;
		}
		int before = 0;
		for (int g = 0; g < b.gruppo; g++) {
			before += salpa(g, day) ? 1 : 0;
		}
		return Navigazione.clock(day, b.parte + before * DOPO);
	}

	/** When its ropes are fast again on a day; not a number when it does not come back. */
	public static double torna(Barca b, long day) {
		if (b.in == null || (b.gruppo < 0 ? !giornata(b, day) : !Flotta.rientra(b.gruppo, day))) {
			return Double.NaN;
		}
		int before = 0;
		for (int g = 0; g < b.gruppo; g++) {
			before += Flotta.rientra(g, day) ? 1 : 0;
		}
		return Navigazione.clock(day, b.torna + before * DOPO);
	}

	/** On a day on which two groups go, the second one follows the first: nine boats or so. */
	private static final double DOPO = 9 * PASSO;

	private static long giorno(double clock) {
		return (long) Math.floor((clock + 6000) / 24000);
	}

	/** Whether it lies at its quay, its deck under one's feet. */
	public static boolean ferma(Barca b, double clock) {
		if (b.out == null) {
			return true;
		}
		long day = giorno(clock);
		double leaves = parte(b, day), back = torna(b, day);
		if (clock < leaves || clock >= back) {
			return true;
		}
		return !(clock >= leaves) && !(clock < back) && (b.gruppo < 0 || !Flotta.inMare(b.gruppo, day));
	}

	/** Where it is at a moment: at its quay, on its way, or null when it is out at sea. */
	public static Stato dove(Barca b, double clock) {
		Nave n = Nave.PESCHERECCIO;
		if (ferma(b, clock)) {
			return new Stato(n, b.molo.x(), b.molo.z(), b.molo.yaw(), 0, Fase.FERMA);
		}
		long day = giorno(clock);
		for (long d = day - 1; d <= day; d++) {
			double t = parte(b, d);
			if (clock >= t && clock <= t + n.slide() + b.out.duration()) {
				return new Viaggio(n, b.molo, null, b.out, Double.NEGATIVE_INFINITY, t).at(clock);
			}
		}
		for (long d = day; d <= day + 1; d++) {
			double t = torna(b, d);
			if (clock < t && clock >= t - n.slide() - b.in.duration()) {
				return new Viaggio(n, b.molo, b.in, null, t, Double.POSITIVE_INFINITY).at(clock);
			}
		}
		return null;
	}

	/** The trawler whose deck a column is, or null; also null while the boats of the place are still being worked out. */
	public static Barca sopra(int x, int z) {
		Porti.Porto p = Porti.at(x, z);
		List<Barca> all = p == null || p.pescherecci() == 0 ? null : note(p.comune());
		if (all == null) {
			return null;
		}
		Barca best = null;
		double near = 14;
		for (Barca b : all) {
			double d = Math.hypot(b.posto.x() - x - 0.5, b.posto.z() - z - 0.5);
			if (d < near) {
				double rad = Math.toRadians(b.posto.yaw()), across = Math.abs((x + 0.5 - b.posto.x()) * Math.cos(rad) + (z + 0.5 - b.posto.z()) * Math.sin(rad));
				if (across < Porti.HALF_WIDE) {
					near = d;
					best = b;
				}
			}
		}
		return best;
	}
}
