package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.vehicles.VehicleType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * A shift in the operations room (phase 26 [VF-40]): from eight to twenty the calls of the province come in one after the other, and one says which station goes. Each has its trucks and no more: who sends the only ladder to a cat has none
 * when a cornice comes down. The same seed and the same choices give the same shift, so that the server can play it again and see that the score is true. Pure.
 */
public final class Centrale {
	/** When it begins and when it ends, in minutes of the day; how many of them go by in a second; after how many the call is taken by somebody else. */
	public static final int INIZIO = 8 * 60, FINE = 20 * 60, PAZIENZA = 45;
	public static final double VELOCE = 2;
	/** How many calls. */
	private static final int DA = 15, A = 19;

	/** A call: where, what for, at which minute. */
	public record Voce(int id, String comune, double x, double z, Caso caso, double ora) {
	}

	/** A station told to go: which trucks, when they are there, when they are done, when they are back. */
	public record Invio(int voce, String sede, List<VehicleType> mezzi, double ora, double arriva, double fine, double rientra) {
	}

	/** A truck in the workshop for some hours. */
	public record Guasto(String sede, VehicleType tipo, double da, double a) {
	}

	/** A choice of who plays, in tenths of a minute, for the server. */
	public record Mossa(int voce, int sede, int decimi) {
	}

	public enum Stato {
		/** Not yet; nobody goes there; they are on the way; they are at it; it is done; somebody else has gone. */
		FUTURA, ATTESA, VIAGGIO, POSTO, CHIUSA, PERSA
	}

	private final List<Voce> voci;
	private final List<Guasto> guasti;
	private final Map<Integer, Invio> invii = new HashMap<>();
	private final List<Mossa> mosse = new ArrayList<>();
	private double adesso = INIZIO;

	public Centrale(long seed) {
		SplittableRandom rng = new SplittableRandom(seed);
		List<Voce> calls = new ArrayList<>();
		List<Mappa.Confini> towns = new ArrayList<>(Mappa.get().confini);
		towns.removeIf(t -> Comuni.byIstat(t.istat()).isola()); // the islands have their own life: a boat, a helicopter
		double[] weight = new double[towns.size()];
		double sum = 0;
		for (int k = 0; k < weight.length; k++) {
			weight[k] = 0.5 + Comuni.byIstat(towns.get(k).istat()).abitanti() / 20_000.0;
			sum += weight[k];
		}
		boolean wind = rng.nextInt(3) == 0;
		int n = DA + rng.nextInt(A - DA + 1);
		for (int k = 0; k < n; k++) {
			double pick = rng.nextDouble() * sum;
			int t = 0;
			while (t < weight.length - 1 && pick >= weight[t]) {
				pick -= weight[t++];
			}
			Mappa.Confini town = towns.get(t);
			Comuni.Profilo p = Comuni.byIstat(town.istat());
			Caso what = null;
			while (what == null) {
				Caso c = Caso.values()[rng.nextInt(Caso.values().length)];
				boolean fits = c != Caso.CANTINA && (wind || c != Caso.RAMO && c != Caso.ALBERO) && (c != Caso.ASCENSORE || p.abitanti() > 12_000) && (c != Caso.GABBIANO && c != Caso.MARE && c != Caso.FONDALE || p.costa()) && (c != Caso.MARE && c != Caso.FONDALE || !wind);
				what = fits ? c : null;
			}
			double a = rng.nextDouble() * Math.PI * 2, far = rng.nextDouble() * (p.abitanti() > 25_000 ? 2_400 : 1_100);
			// more in the afternoon; none in the last three quarters of an hour, there would be no time
			double u = rng.nextDouble(), when = INIZIO + 6 + (FINE - INIZIO - 60) * Math.pow(u, 0.82);
			calls.add(new Voce(k, p.id(), town.x() + Math.cos(a) * far, town.z() + Math.sin(a) * far, what, when));
		}
		calls.sort(Comparator.comparingDouble(Voce::ora));
		List<Voce> out = new ArrayList<>();
		for (int k = 0; k < calls.size(); k++) {
			Voce v = calls.get(k);
			out.add(new Voce(k, v.comune(), v.x(), v.z(), v.caso(), v.ora()));
		}
		voci = List.copyOf(out);
		List<Guasto> broken = new ArrayList<>();
		List<Sedi.Sede> stations = sedi();
		for (int k = 0; k < 2; k++) {
			Sedi.Sede s = stations.get(rng.nextInt(stations.size()));
			List<Flotta.Mezzo> fleet = Flotta.di(s);
			double from = INIZIO + 60 + rng.nextInt(420);
			broken.add(new Guasto(s.id(), fleet.get(rng.nextInt(fleet.size())).tipo(), from, from + 60 + rng.nextInt(90)));
		}
		broken.sort(Comparator.comparingDouble(Guasto::da));
		guasti = List.copyOf(broken);
	}

	/** The stations one may send. */
	public static List<Sedi.Sede> sedi() {
		return Sedi.fisse().stream().filter(s -> s.territorio() && !Comuni.of(s.comune()).isola()).toList();
	}

	public List<Voce> voci() {
		return voci;
	}

	public List<Guasto> guasti() {
		return guasti;
	}

	public List<Mossa> mosse() {
		return List.copyOf(mosse);
	}

	public double adesso() {
		return adesso;
	}

	public boolean finito() {
		return adesso >= FINE;
	}

	/** Time goes on, never back. */
	public void passa(double minuti) {
		adesso = Math.min(FINE, adesso + Math.max(0, minuti));
	}

	public Invio invio(Voce v) {
		return invii.get(v.id());
	}

	public Stato stato(Voce v) {
		Invio i = invii.get(v.id());
		if (i != null) {
			return adesso < i.arriva() ? Stato.VIAGGIO : adesso < i.fine() ? Stato.POSTO : Stato.CHIUSA;
		}
		return adesso < v.ora() ? Stato.FUTURA : adesso - v.ora() > PAZIENZA ? Stato.PERSA : Stato.ATTESA;
	}

	/** How many minutes from a station to a call: a kilometre and a bit a minute, and two to get off. */
	public static double minuti(Sedi.Sede s, Voce v) {
		return 2 + s.km(v.x(), v.z()) * 1.25;
	}

	/** The trucks of a station that are in now. */
	public List<VehicleType> dentro(Sedi.Sede s) {
		List<VehicleType> in = new ArrayList<>(Flotta.di(s).stream().map(Flotta.Mezzo::tipo).toList());
		for (Invio i : invii.values()) {
			if (i.sede().equals(s.id()) && adesso < i.rientra()) {
				i.mezzi().forEach(in::remove);
			}
		}
		for (Guasto g : guasti) {
			if (g.sede().equals(s.id()) && adesso >= g.da() && adesso < g.a()) {
				in.remove(g.tipo());
			}
		}
		return in;
	}

	/** Which trucks a station would send to a call: the first is needed, or what may take its place; without the others the work is longer. Empty when it cannot go. */
	public List<VehicleType> manda(Sedi.Sede s, Caso what) {
		List<VehicleType> in = dentro(s), out = new ArrayList<>();
		for (int k = 0; k < what.mezzi.size(); k++) {
			VehicleType found = null;
			for (VehicleType kind : Flotta.vale(what.mezzi.get(k))) {
				found = found == null && in.contains(kind) ? kind : found;
			}
			if (found == null && k == 0) {
				return List.of();
			}
			if (found != null) {
				in.remove(found);
				out.add(found);
			}
		}
		return out;
	}

	/** Sends a station to a call. @return whether it goes */
	public boolean invia(int call, int station) {
		List<Sedi.Sede> all = sedi();
		if (finito() || call < 0 || call >= voci.size() || station < 0 || station >= all.size()) {
			return false;
		}
		Voce v = voci.get(call);
		Sedi.Sede s = all.get(station);
		List<VehicleType> go = stato(v) == Stato.ATTESA ? manda(s, v.caso()) : List.of();
		if (go.isEmpty()) {
			return false;
		}
		double way = minuti(s, v), work = 10 + v.caso().secondi / 4.0 + 12 * (v.caso().mezzi.size() - go.size());
		invii.put(call, new Invio(call, s.id(), List.copyOf(go), adesso, adesso + way, adesso + way + work, adesso + 2 * way + work));
		mosse.add(new Mossa(call, station, (int) Math.round(adesso * 10)));
		return true;
	}

	/** What a call is worth, 0 to 100: all of it when the nearest station that has the truck goes at once, three less for every minute more. -1 while it is not known. */
	public int punti(Voce v) {
		Stato now = stato(v);
		if (now == Stato.FUTURA || now == Stato.ATTESA && !finito()) {
			return -1;
		}
		Invio i = invii.get(v.id());
		if (i == null) {
			return 0;
		}
		double best = Double.MAX_VALUE;
		for (Sedi.Sede s : sedi()) {
			boolean has = Flotta.di(s).stream().anyMatch(m -> Flotta.vale(v.caso().mezzi.getFirst()).contains(m.tipo()));
			best = has ? Math.min(best, minuti(s, v)) : best;
		}
		return (int) Math.round(Math.clamp(100 - 3 * (i.arriva() - v.ora() - best - 2), 0, 100)); // two minutes to answer and to think
	}

	/** The mean of those that have an answer; 0 when none has. */
	public int media() {
		int sum = 0, n = 0;
		for (Voce v : voci) {
			int p = punti(v);
			sum += Math.max(0, p);
			n += p >= 0 ? 1 : 0;
		}
		return n == 0 ? 0 : Math.round(sum / (float) n);
	}

	/** Plays a shift again from its choices. Null when they cannot have been made: out of order, or for trucks that were out. */
	public static Centrale rigioca(long seed, List<Mossa> moves) {
		Centrale c = new Centrale(seed);
		for (Mossa m : moves) {
			if (m.decimi() < Math.round(c.adesso * 10) || m.decimi() > FINE * 10) {
				return null;
			}
			c.adesso = m.decimi() / 10.0;
			if (!c.invia(m.voce(), m.sede())) {
				return null;
			}
		}
		c.adesso = FINE;
		return c;
	}
}
