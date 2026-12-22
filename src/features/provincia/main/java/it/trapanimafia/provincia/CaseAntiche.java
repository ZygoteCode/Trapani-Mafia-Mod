package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.live.LotLife;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The old houses of a town that a call may put out for one euro (phase 20 [PV-17]): small ones of one family near the square, with a door of their own on the street and room before it,
 * no shop, no monument. Always the same ones, in the same order: the state of the province ({@link Rinascita}) knows them by number. Nobody of the town lives in them. Both sides.
 */
public final class CaseAntiche {
	/** One of them: its number in its town, what the register of the properties calls it, its front. */
	public record Vecchia(int quale, String chiave, Fronte fronte) {
		public String via() {
			return fronte.via();
		}

		public int metri() {
			return fronte.metri();
		}

		/** Before its door. */
		public int x() {
			return fronte.ingresso().x();
		}

		public int z() {
			return fronte.ingresso().z();
		}
	}

	/** How far from the square they are at most, and how far one from the other at least. */
	private static final int LONTANO = 460, TRA = 15;
	private static final Map<String, List<Vecchia>> KNOWN = new ConcurrentHashMap<>();
	private static final Set<String> ASKED = ConcurrentHashMap.newKeySet();

	private CaseAntiche() {
	}

	/** Those of a comune; null while they are being looked for. */
	public static List<Vecchia> di(String comune) {
		List<Vecchia> all = KNOWN.get(comune);
		if (all == null && ASKED.add(comune)) {
			Util.backgroundExecutor().execute(() -> {
				try {
					trova(comune);
				} catch (RuntimeException e) {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Case a un euro: {}", comune, e);
					KNOWN.put(comune, List.of());
				}
			});
		}
		return all;
	}

	/** Those of a comune, looked for here and now: any thread but that of the game. */
	public static synchronized List<Vecchia> trova(String comune) {
		List<Vecchia> known = KNOWN.get(comune);
		if (known != null) {
			return known;
		}
		List<Vecchia> out = new ArrayList<>();
		int[] at = Piazze.centro(comune);
		CityRepository.Loaded data = Rinascita.adatto(Comuni.of(comune)) ? CityRepository.at(at[0], at[1]) : null;
		if (data != null) {
			List<int[]> maybe = new ArrayList<>();
			for (int b : data.index().buildings(at[0] - LONTANO, at[1] - LONTANO, at[0] + LONTANO, at[1] + LONTANO)) {
				Building bd = data.data().buildings().get(b);
				if (bd.kind() == BuildingKind.APARTMENTS || bd.kind() == BuildingKind.COMMERCIAL || bd.kind() == BuildingKind.RETAIL || !Facciate.abitata(data, b)) {
					continue;
				}
				for (int li = 0; li < bd.lots().size(); li++) {
					Lot l = bd.lots().get(li);
					double area = bd.shape().areaSquareMetres() / bd.lots().size();
					int levels = Math.max(1, bd.levels() + l.levelsDelta());
					if (l.doorX() != Integer.MIN_VALUE && area >= 32 && area <= 120 && levels <= 3 && area * levels <= 210 && Math.hypot(l.doorX() - at[0], l.doorZ() - at[1]) < LONTANO
							&& LotLife.intera(bd, li) && Houses.trade(data.data(), data.index(), b, li) == null && Houses.business(data.data(), data.index(), b, li) == null) {
						maybe.add(new int[] {b, li, l.doorX(), l.doorZ()});
					}
				}
			}
			// nearer to the square first, but not only: a number of its own for each
			maybe.sort(Comparator.comparingDouble(m -> Math.hypot(m[2] - at[0], m[3] - at[1]) + CityHash.at(m[2], m[3], 0x1E0) % 260));
			for (int[] m : maybe) {
				if (out.size() == Rinascita.VECCHIE) {
					break;
				}
				if (out.stream().anyMatch(v -> Math.hypot(v.x() - m[2], v.z() - m[3]) < TRA)) {
					continue;
				}
				Fronte f = Facciate.di(data, AcquaInPaese::paese, m[0], m[1]);
				if (f == null || !f.paese().equals(comune) || !f.anta() || !f.ingresso().libera() || f.colonne().size() < 4 || f.accanto(1) < 0
						|| CityTerrain.streetY(f.ingresso().x(), f.ingresso().z()) != f.livello() || !piano(f)) {
					continue;
				}
				out.add(new Vecchia(out.size(), "lot/" + f.id(), f));
			}
		}
		List<Vecchia> all = List.copyOf(out);
		KNOWN.put(comune, all);
		return all;
	}

	/** Whether the street is level before the door, three steps out and one on each side: a skip, a scaffolding and a table have to stand there. */
	private static boolean piano(Fronte f) {
		int x = f.ingresso().x(), z = f.ingresso().z(), y = CityTerrain.streetY(x, z);
		for (int out = 0; out < 3; out++) {
			for (int aside = -1; aside <= 1; aside++) {
				if (CityTerrain.streetY(x + f.dx() * out + f.dz() * aside, z + f.dz() * out + f.dx() * aside) != y) {
					return false;
				}
			}
		}
		return true;
	}

	/** The dataset the houses of a comune are numbered in: that of its square, which may not be the one a house stands in. Null when it is not in memory. */
	public static CityRepository.Loaded dati(String comune, boolean wait) {
		int[] at = Piazze.centro(comune);
		return wait ? CityRepository.at(at[0], at[1]) : CityRepository.ready(at[0], at[1]);
	}

	/** The numbers of the houses of the calls in a square of the province, for who makes its people: nobody lives there. Never on the thread of the game. */
	static Set<Long> riservate(CityRepository.Loaded square) {
		Set<Long> out = new HashSet<>();
		for (Comuni.Profilo c : Comuni.all()) {
			if (Rinascita.adatto(c)) {
				int[] at = Piazze.centro(c.id());
				if (square.data().inRegion(at[0], at[1]) || CityRepository.ready(at[0], at[1]) == square) {
					trova(c.id()).forEach(v -> out.add(v.fronte().seme()));
				}
			}
		}
		return out;
	}

	/** Whether a property is one of them, among those found so far: nobody rents it or sells it. */
	static boolean riservata(String key) {
		return con(key) != null;
	}

	/** The one with a key among the properties, among those found so far; null for any other. */
	static Vecchia con(String key) {
		for (List<Vecchia> all : KNOWN.values()) {
			for (Vecchia v : all) {
				if (v.chiave().equals(key)) {
					return v;
				}
			}
		}
		return null;
	}

	/** Whether a column is in one of them. */
	static boolean dentro(CityRepository.Loaded data, Vecchia v, int x, int z) {
		Building bd = data.data().buildings().get(v.fronte().edificio());
		return bd.shape().containsBlock(x, z) && (bd.lots().size() < 2 || bd.lotAt(x, z) == v.fronte().lotto());
	}

	/** Which of them has a number, among those found so far; null for any other house. */
	static Vecchia of(String comune, long seme) {
		List<Vecchia> all = KNOWN.get(comune);
		if (all != null) {
			for (Vecchia v : all) {
				if (v.fronte().seme() == seme) {
					return v;
				}
			}
		}
		return null;
	}
}
