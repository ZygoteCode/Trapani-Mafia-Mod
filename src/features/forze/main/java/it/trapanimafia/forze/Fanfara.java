package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.processioni.Percorso;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityFeatures.Tree;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The band of the bersaglieri (phase 28 [FA-13]): twelve with the feathered hat, brass alone, that go down the Corso at a run on an evening of June, a hundred and eighty steps a minute; they play standing before the Palazzo Senatorio, run,
 * stop before the cathedral and play again, and are gone. Where they are is worked out from the clock, so that who comes late finds them farther on. The three pieces are ours: the march everybody knows is not among them. Pure.
 */
public final class Fanfara {
	public enum Fase {
		NIENTE, SCHIERATA, SUONA, CORRE, DUOMO, VIA
	}

	/** Eight kilometres an hour, in blocks a tick; how many blocks that is in an hour of the game. */
	public static final double PASSO = 8000 / 3600.0 / 20, ORA = PASSO * 1000;
	/** When they form up, when they begin, how long they play where they stand. */
	static final double SCHIERA = 18.7, DALLE = 19, FERMI = 0.5;
	/** Four rows of three; how far one row is behind the other; where the first stands at the beginning. */
	public static final int FILE = 4, PER_FILA = 3, PERSONE = FILE * PER_FILA;
	static final double DIETRO = 1.7, PARTENZA = 7;
	/** How many look on, and how far from the middle of the street. */
	static final int PUBBLICO = 56;
	static final double LATO = 3.6, STRETTO = 2.3;

	private static CityRepository.Loaded di;
	private static Fanfara questa;

	private final Percorso via;
	/** How far along the way the cathedral is. */
	private final double duomo;

	/** Where those who look on stand: {x, z}. */
	private final List<int[]> guardano = new ArrayList<>();

	private Fanfara(CityRepository.Loaded city, Percorso via, double duomo) {
		this.via = via;
		this.duomo = duomo;
		Set<Long> taken = new HashSet<>();
		for (Tree t : city.data().trees()) {
			taken.add(cella(Math.floorDiv(t.xDm(), 10), Math.floorDiv(t.zDm(), 10)));
		}
		for (int k = 0; k < PUBBLICO; k++) {
			double w = 4 + (via.length() - 8) * (k + 0.5) / PUBBLICO;
			// against the houses, and nearer where the street is narrow; never where the band goes by
			for (double off = LATO + 1.2 - k % 3 * 0.5; off >= STRETTO; off -= 0.4) {
				double[] at = via.point(w, k % 2 == 0 ? off : -off);
				int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
				if (libero(city, x, z) && taken.add(cella(x, z))) {
					guardano.add(new int[] {x, z});
					break;
				}
			}
		}
	}

	/** Whether there is no wall there, nor beside it: the pilasters and the shutters stand a block out of the houses. */
	private static boolean libero(CityRepository.Loaded city, int x, int z) {
		for (int k = 0; k < 9; k++) {
			if (CityLocator.buildingAt(city, x + k % 3 - 1, z + k / 3 - 1) >= 0) {
				return false;
			}
		}
		return true;
	}

	private static long cella(int x, int z) {
		return (long) x << 32 ^ z & 0xffffffffL;
	}

	/** The run through the city as it is loaded, or null when one cannot go that way. */
	public static synchronized Fanfara di(CityRepository.Loaded city) {
		if (city == null) {
			return null;
		}
		if (di != city) {
			di = city;
			Percorso p = Percorso.lungo(city, Ricorrenze.fanfara());
			int[] door = CityLocator.landmarkArrival(city, Landmark.CATTEDRALE_SAN_LORENZO);
			questa = p == null || door == null ? null : new Fanfara(city, p, Math.clamp(p.nearest(door[0], door[1], p.length() / 2) + 3, 30, p.length() - 30));
		}
		return questa;
	}

	public static boolean giorno(long day) {
		return Ricorrenze.oggi("bersaglieri", day);
	}

	public Percorso via() {
		return via;
	}

	double duomo() {
		return duomo;
	}

	/** When they reach the cathedral, leave it, and are gone. */
	double arriva() {
		return DALLE + FERMI + (duomo - PARTENZA) / ORA;
	}

	double riparte() {
		return arriva() + FERMI;
	}

	public double finisce() {
		return riparte() + (via.length() - 1 - duomo) / ORA;
	}

	public Fase fase(double hour) {
		return hour < SCHIERA || hour >= finisce() ? Fase.NIENTE : hour < DALLE ? Fase.SCHIERATA : hour < DALLE + FERMI ? Fase.SUONA : hour < arriva() ? Fase.CORRE : hour < riparte() ? Fase.DUOMO : Fase.VIA;
	}

	/** How far along the way the first row is. */
	public double testa(double hour) {
		return switch (fase(hour)) {
			case NIENTE, SCHIERATA, SUONA -> PARTENZA;
			case CORRE -> PARTENZA + (hour - DALLE - FERMI) * ORA;
			case DUOMO -> duomo;
			case VIA -> duomo + (hour - riparte()) * ORA;
		};
	}

	/** Whether they are running now. */
	public boolean corre(double hour) {
		Fase f = fase(hour);
		return f == Fase.CORRE || f == Fase.VIA;
	}

	/** The middle of a row: {x, z, the way it looks in degrees}. */
	public double[] fila(double hour, int row) {
		double w = Math.max(0.3, testa(hour) - row * DIETRO);
		double[] at = via.point(w, 0);
		return new double[] {at[0], at[1], via.yaw(w)};
	}

	/** Those who look on, on either side of the street along the whole of it: where each stands. */
	public List<int[]> pubblico() {
		return guardano;
	}

	/** Whether somebody of the public is there by now: they come little by little, and go when it is over. */
	static boolean guarda(int k, double hour, double until) {
		return hour >= SCHIERA - 0.4 + k % 7 * 0.08 && hour < until + 0.1 + k % 5 * 0.06;
	}

	/** What each of them plays: seven trumpets, three trombones, two bass flugelhorns; no drum, for who runs. */
	public static Accessorio strumento(int k) {
		return k == 4 || k == 7 || k == 10 ? Accessorio.TROMBONE : k == 9 || k == 11 ? Accessorio.FLICORNO_BASSO : Accessorio.TROMBA;
	}

	public static Gesto gesto(int k) {
		return switch (strumento(k)) {
			case TROMBONE -> Gesto.TROMBONE;
			case FLICORNO_BASSO -> Gesto.FLICORNO;
			default -> Gesto.TROMBA;
		};
	}

	/** Whether the ones who play are of the barracks: which number there. */
	static int numero(int k) {
		return 7 + k;
	}

	static boolean oggi(long day, double hour) {
		return giorno(day) && hour >= SCHIERA - 0.5 && CityCalendar.weekday(day) >= 0;
	}
}
