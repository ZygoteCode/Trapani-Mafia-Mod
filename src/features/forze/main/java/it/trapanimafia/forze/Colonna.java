package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.processioni.Percorso;
import it.trapanimafia.forze.ParcoMezzi.Fermo;
import it.trapanimafia.forze.ParcoMezzi.Settimana;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The column of the week (phase 28 [FA-43]): one morning three vehicles leave the barracks and cross the town by its main streets, at twenty-five an hour, one well behind the other, as far as the store at its other end, from where the road
 * to the training ground is a country road; at the crossings somebody stops the cars, here and there children wave. They pass nobody and are in no hurry. The clock says where they are: here is their way, and who stands along it. Pure.
 */
public final class Colonna {
	/** How far to the right of the middle of the street they keep; how far apart the points of their way are. */
	static final double CORSIA = 1.5;
	/** Half as wide as one of them, and a little. */
	private static final double MEZZO = 1.4;
	private static final double TRATTO = 2;
	private static final int CARNEVALE = 1;
	/** How long before they come one is in one's place along the way, in hours, and how long after they have gone. */
	static final double PRIMA = 0.45, DOPO = 0.12;

	private static CityRepository.Loaded di;
	private static Colonna questa;

	private final List<double[]> linea = new ArrayList<>();
	private final double[] lungo;
	/** How far to the right of the middle of the street they keep, point by point: less, or on the other side, where a house stands in it. */
	private final double[] lato;
	/** How much of the way is before the first point of the streets: the yard and the gate; and where the streets are over, before the gate they go in by. */
	private final double cortile, strade;
	/** The way in the yard they come to, by its columns: off the lane, beside the ground. */
	private static final double[][] DENTRO = {{0, -3}, {0, 2}, {0, 7}, {0.6, 11}, {4, 16}, {8.6, 20}, {11, 25}, {11, 29}, {11, 33}};
	private final List<double[]> vigili = new ArrayList<>();
	private final List<int[]> salutano = new ArrayList<>();
	private final Settimana quando;

	private Colonna(CityRepository.Loaded city, Percorso streets, Zona gate, Zona to, Settimana week) {
		quando = week;
		// out of the yard, through the gate, on to the street
		double[] first = streets.point(0, 0);
		List<double[]> raw = new ArrayList<>();
		for (int v = 14; v >= -4; v -= 3) {
			raw.add(new double[] {gate.x(0, v) + 0.5, gate.z(0, v) + 0.5});
		}
		double[] out = raw.getLast();
		int[] street = strada(city, out);
		raw.add(new double[] {street[0], street[1]});
		double gone = Math.hypot(first[0] - street[0], first[1] - street[1]);
		for (double s = 6; s < gone - 3; s += 6) {
			raw.add(new double[] {street[0] + (first[0] - street[0]) * s / gone, street[1] + (first[1] - street[1]) * s / gone});
		}
		int before = raw.size();
		for (double s = 0; s < streets.length(); s += 6) {
			double[] p = streets.point(s, 0);
			raw.add(new double[] {p[0], p[1]});
		}
		double[] last = raw.getLast();
		int[] there = strada(city, new double[] {to.x(0, -4) + 0.5, to.z(0, -4) + 0.5});
		double left2 = Math.hypot(there[0] - last[0], there[1] - last[1]);
		for (double s = 6; s < left2 - 4; s += 6) {
			raw.add(new double[] {last[0] + (there[0] - last[0]) * s / left2, last[1] + (there[1] - last[1]) * s / left2});
		}
		raw.add(new double[] {there[0], there[1]});
		for (double[] d : DENTRO) {
			raw.add(new double[] {to.x(0, 0) + 0.5 + (to.x(1, 0) - to.x(0, 0)) * d[0] + (to.x(0, 1) - to.x(0, 0)) * d[1], to.z(0, 0) + 0.5 + (to.z(1, 0) - to.z(0, 0)) * d[0] + (to.z(0, 1) - to.z(0, 0)) * d[1]});
		}
		List<double[]> soft = raw;
		for (int k = 0; k < 2; k++) {
			soft = smussa(soft);
		}
		// points at even distances, that the vehicles turn little by little
		double left = 0;
		linea.add(soft.getFirst());
		for (int i = 1; i < soft.size(); i++) {
			double[] a = soft.get(i - 1), b = soft.get(i);
			double len = Math.hypot(b[0] - a[0], b[1] - a[1]);
			for (double s = TRATTO - left; s <= len; s += TRATTO) {
				linea.add(new double[] {a[0] + (b[0] - a[0]) * s / len, a[1] + (b[1] - a[1]) * s / len});
			}
			left = (left + len) % TRATTO;
		}
		lungo = new double[linea.size()];
		for (int i = 1; i < lungo.length; i++) {
			lungo[i] = lungo[i - 1] + Math.hypot(linea.get(i)[0] - linea.get(i - 1)[0], linea.get(i)[1] - linea.get(i - 1)[1]);
		}
		cortile = vicino(raw.get(before)[0], raw.get(before)[1], 0, length());
		strade = vicino(there[0], there[1], length() - 80, length());
		lato = corsie(city);
		Set<Long> taken = new HashSet<>();
		for (double at : week.incroci()) {
			double w = cortile + at;
			for (double back : new double[] {-9, -6, -12, 9, 6, 12}) {
				int[] spot = marciapiede(city, w + back, back < 0 ? 1 : -1, taken);
				if (spot != null) {
					vigili.add(new double[] {spot[0], spot[1], w});
					break;
				}
			}
		}
		for (double at : week.saluti()) {
			for (int k = 0; k < 5; k++) {
				int[] spot = marciapiede(city, cortile + at + 1.6 * k, 1, taken);
				if (spot != null) {
					salutano.add(spot);
				}
			}
		}
	}

	/** Whether one of them has room at a point of the way, so far to the right of its middle: no wall from one of its sides to the other. */
	private boolean libera(CityRepository.Loaded city, double w, double right) {
		for (double s = -MEZZO; s <= MEZZO + 0.01; s += MEZZO / 2) {
			double[] p = punto(w, right + s);
			if (CityLocator.buildingAt(city, (int) Math.floor(p[0]), (int) Math.floor(p[1])) >= 0) {
				return false;
			}
		}
		return true;
	}

	/** The side they keep to at each point: the right one, or as near to it as the walls let them, little by little from one to the other: a band drawn tight between the walls. */
	private double[] corsie(CityRepository.Loaded city) {
		int n = lungo.length;
		double[] lo = new double[n], hi = new double[n], out = new double[n];
		for (int i = 0; i < n; i++) {
			if (lungo[i] < 22 || lungo[i] > strade - 1) {
				continue; // in the yards and in the gates, in the middle
			}
			double best = CORSIA;
			for (double off = 0; off <= 4.5; off += 0.25) {
				if (libera(city, lungo[i], CORSIA - off)) {
					best = CORSIA - off;
					break;
				}
				if (off <= 1.5 && libera(city, lungo[i], CORSIA + off)) {
					best = CORSIA + off;
					break;
				}
			}
			lo[i] = hi[i] = best;
			while (lo[i] > -3 && libera(city, lungo[i], lo[i] - 0.25)) {
				lo[i] -= 0.25;
			}
			while (hi[i] < 3 && libera(city, lungo[i], hi[i] + 0.25)) {
				hi[i] += 0.25;
			}
			out[i] = best;
		}
		for (int k = 0; k < 80; k++) {
			for (int i = 1; i < n - 1; i++) {
				out[i] = Math.clamp((out[i - 1] + out[i + 1]) / 2 * 0.94 + CORSIA * 0.06, lo[i], hi[i]);
			}
		}
		return out;
	}

	/** How far to the right of the middle one of them is at a point of the way. */
	double corsia(double way) {
		int i = Math.clamp((int) (way / TRATTO), 0, lato.length - 1);
		return lato[i];
	}

	/** Where one of them is there: {x, z}. */
	double[] dove(double way) {
		return punto(way, corsia(way));
	}

	/** The point of the street nearest to one before a gate, in its middle. */
	private static int[] strada(CityRepository.Loaded city, double[] from) {
		double least = 40;
		int[] best = {(int) from[0], (int) from[1]};
		for (int ri : city.index().roads((int) from[0] - 40, (int) from[1] - 40, (int) from[0] + 40, (int) from[1] + 40)) {
			var r = city.data().roads().get(ri);
			if (!ZoneMilitari.pubblica(r)) {
				continue;
			}
			var l = r.line();
			for (int i = 1; i < l.size(); i++) {
				double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, ex = l.x(i) / 10.0 - ax, ez = l.z(i) / 10.0 - az, len = ex * ex + ez * ez, t = len == 0 ? 0 : Math.clamp(((from[0] - ax) * ex + (from[1] - az) * ez) / len, 0, 1);
				double d = Math.hypot(ax + t * ex - from[0], az + t * ez - from[1]);
				if (d < least) {
					least = d;
					best = new int[] {(int) Math.round(ax + t * ex), (int) Math.round(az + t * ez)};
				}
			}
		}
		return best;
	}

	/** The corners cut, once. */
	private static List<double[]> smussa(List<double[]> in) {
		List<double[]> out = new ArrayList<>();
		out.add(in.getFirst());
		for (int i = 1; i < in.size(); i++) {
			double[] a = in.get(i - 1), b = in.get(i);
			out.add(new double[] {a[0] * 0.75 + b[0] * 0.25, a[1] * 0.75 + b[1] * 0.25});
			out.add(new double[] {a[0] * 0.25 + b[0] * 0.75, a[1] * 0.25 + b[1] * 0.75});
		}
		out.add(in.getLast());
		return out;
	}

	/** A place to stand beside the street, on one side of it or on the other, that nobody has yet; not among the trees between two carriageways. */
	private int[] marciapiede(CityRepository.Loaded city, double w, int side, Set<Long> taken) {
		it.trapanimafia.world.Viali avenues = it.trapanimafia.world.Viali.of(city.data());
		for (int turn = 0; turn < 2; turn++) {
			for (double out = 4.4; out <= 6.4; out += 0.5) {
				double[] p = punto(w, side * (turn == 0 ? 1 : -1) * out);
				int x = (int) Math.floor(p[0]), z = (int) Math.floor(p[1]);
				if (Fanfara.libero(city, x, z) && !strada(city, x, z) && avenues.at(x, z) == null && taken.add((long) x << 32 ^ z & 0xffffffffL)) {
					return new int[] {x, z};
				}
			}
		}
		return null;
	}

	/** Whether a column is on the carriageway of a street. */
	private static boolean strada(CityRepository.Loaded city, int x, int z) {
		for (int ri : city.index().roads(x - 8, z - 8, x + 8, z + 8)) {
			var r = city.data().roads().get(ri);
			if (r.kind().carriesCars() && r.line().distance(x * 10 + 5, z * 10 + 5) < r.widthDm() / 2.0 + 4) {
				return true;
			}
		}
		return CityLocator.buildingAt(city, x, z) >= 0;
	}

	/** The column in the city as it is loaded, or null when one cannot go that way. */
	public static synchronized Colonna di(CityRepository.Loaded city) {
		if (city == null) {
			return null;
		}
		if (di != city) {
			di = city;
			Settimana week = ParcoMezzi.settimana();
			Percorso p = Percorso.lungo(city, week.via());
			Zona gate = ZoneMilitari.di(CasermeAperte.ZONA), to = ZoneMilitari.di(week.arrivo());
			questa = p == null || gate == null || to == null ? null : new Colonna(city, p, gate, to, week);
		}
		return questa;
	}

	/** Whether it goes on a day: on Tuesday, or on the first day after it when that is a holiday or the town has something else to think of; never at the end of the week. */
	public static boolean giorno(long day) {
		if (!libero(day)) {
			return false;
		}
		int first = ParcoMezzi.settimana().giorno(), today = CityCalendar.weekday(day);
		for (int k = first; k < today; k++) {
			if (libero(day - today + k)) {
				return false; // it has gone already
			}
		}
		return today >= first;
	}

	private static boolean libero(long day) {
		return !VoliMilitari.silenzio(day) && CityCalendar.cycleDay(day) != CARNEVALE;
	}

	public double length() {
		return lungo[lungo.length - 1];
	}

	/** How much of it is before the streets, and where they are over. */
	double cortile() {
		return cortile;
	}

	double strade() {
		return strade;
	}

	/** A point so far along the way, so far to the right of its middle. */
	double[] punto(double way, double right) {
		double w = Math.clamp(way, 0, length() - 0.01);
		int i = Math.min(linea.size() - 2, (int) (w / TRATTO));
		while (i > 0 && lungo[i] > w) {
			i--;
		}
		while (i < linea.size() - 2 && lungo[i + 1] < w) {
			i++;
		}
		double[] a = linea.get(i), b = linea.get(i + 1);
		double len = Math.max(1e-6, lungo[i + 1] - lungo[i]), t = (w - lungo[i]) / len, dx = (b[0] - a[0]) / len, dz = (b[1] - a[1]) / len;
		return new double[] {a[0] + (b[0] - a[0]) * t - dz * right, a[1] + (b[1] - a[1]) * t + dx * right};
	}

	/** Which way one looks who goes along it there: from a little behind to a little ahead, that a long body does not jerk. */
	float yaw(double way) {
		double[] a = dove(way - 3), b = dove(way + 3);
		return (float) Math.toDegrees(Math.atan2(-(b[0] - a[0]), b[1] - a[1]));
	}

	/** How far along the way the point nearest to a place is, between two ends. */
	double vicino(double x, double z, double from, double to) {
		double best = from, least = Double.MAX_VALUE;
		for (int i = 0; i < linea.size(); i++) {
			if (lungo[i] >= from && lungo[i] <= to) {
				double d = Math.hypot(linea.get(i)[0] - x, linea.get(i)[1] - z);
				if (d < least) {
					least = d;
					best = lungo[i];
				}
			}
		}
		return best;
	}

	/** Those who stop the cars: {x, z, how far along the crossing is}. */
	public List<double[]> vigili() {
		return vigili;
	}

	/** Those who wave: where each stands. */
	public List<int[]> salutano() {
		return salutano;
	}

	// ------------------------------------------------------------------ the clock

	/** How far along the first of them is at an hour, when nothing has kept it; the others are behind it. */
	double testa(double hour) {
		return Math.min(arrivo(), inizio() + Math.max(0, hour - quando.parte()) * 1000 * quando.passo());
	}

	/** Where the first of them stops, in the yard at the other end, with the others behind it and the last one through the gate. */
	double arrivo() {
		return length() - InColonna.META;
	}

	/** Where the first of them waits, so that the last is still in the yard. */
	double inizio() {
		return Math.min(cortile, 14 + 4);
	}

	/** When they have arrived. */
	public double finisce() {
		return passa(arrivo());
	}

	/** When the first of them is at a point of the way. */
	double passa(double way) {
		return quando.parte() + (way - inizio()) / (1000 * quando.passo());
	}

	/** Whether the vehicle of a bay of a yard is away with the column: from the hour they gather until the evening. */
	static boolean lontano(String zone, int bay, long day, double hour) {
		return zone.equals(CasermeAperte.ZONA) && giorno(day) && hour >= ParcoMezzi.settimana().raduno() && hour < 19 && ParcoMezzi.settimana().mezzi().stream().map(Fermo::baia).anyMatch(b -> b == bay);
	}
}
