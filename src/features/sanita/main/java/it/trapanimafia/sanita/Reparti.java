package it.trapanimafia.sanita;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Ospedale;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import it.trapanimafia.world.gen.interior.Space;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.Monument;
import it.trapanimafia.world.gen.monument.PiantaPronto;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What is where in a hospital (phase 27 [OS-7…OS-14, NC2-22]): every room with what it is for, its ward and its number, who works in it and from where, the chairs, the beds, the tables, read from the
 * plan the generator has built. Worked out aside, once: nobody waits for it. Pure but for the executor.
 */
public final class Reparti {
	/** A place: the column, where one stands on it, the way it looks (0 north, 1 east, 2 south, 3 west); {@code pezzo} what stands there, empty for a place where one stands. */
	public record Posto(String pezzo, int x, int y, int z, int way) {
		/** The column so many steps before it. */
		public int[] davanti(int steps) {
			return new int[] {x + new int[] {0, 1, 0, -1}[way] * steps, z + new int[] {-1, 0, 1, 0}[way] * steps};
		}

		public double lontano(double px, double pz) {
			return Math.hypot(x + 0.5 - px, z + 0.5 - pz);
		}
	}

	/**
	 * A room.
	 *
	 * @param piano  its storey
	 * @param y      where one stands in it
	 * @param x, z   a column about its middle where one can stand
	 * @param lavora where who works there stands, {@code sedie} the seats of who comes, {@code pezzi} the beds, the tables, the machines
	 */
	public record Sala(Stanza stanza, String reparto, int numero, int piano, int x, int y, int z, List<Posto> lavora, List<Posto> sedie, List<Posto> pezzi) {
		public List<Posto> pezzi(String id) {
			return pezzi.stream().filter(p -> p.pezzo.equals(id)).toList();
		}

		public Posto primo(String id) {
			return pezzi.stream().filter(p -> p.pezzo.equals(id)).findFirst().orElse(null);
		}

		public double lontana(double px, double pz) {
			return Math.hypot(x + 0.5 - px, z + 0.5 - pz);
		}
	}

	/** What is worth finding: where one lies or sits, what one is examined with, where one is served. */
	private static final List<String> COSE = List.of("letto_ospedale", "lettino_medico", "tavolo_radiologico", "tac_anello", "tac_lettino", "acceleratore", "ecografo", "poltrona_prelievi", "banco_triage", "tavolo_operatorio", "culla_nido", "culla_vuota",
			"incubatrice", "sportello", "bancone_bar", "banco_piantone", "monitor_parametri", "spalliera_palestra", "cyclette", "scrivania_ufficio", "banco_chiesa", "tavolo_bianco", "cavallo_dondolo");
	private static final Map<String, List<Sala>> SALE = new ConcurrentHashMap<>();
	private static final Map<String, Boolean> CHIESTE = new ConcurrentHashMap<>();

	private Reparti() {
	}

	// ------------------------------------------------------------------ asking

	/** The rooms of a hospital when they are known: empty until then. */
	public static List<Sala> sale(Presidio p) {
		List<Sala> known = SALE.get(p.id());
		if (known == null && CHIESTE.putIfAbsent(p.id(), true) == null) {
			Util.backgroundExecutor().execute(() -> {
				try {
					SALE.put(p.id(), cerca(p));
				} finally {
					CHIESTE.remove(p.id());
				}
			});
		}
		return known == null ? List.of() : known;
	}

	/** The rooms for something, the nearest to a point first. */
	public static List<Sala> per(Presidio p, Stanza what, double x, double z) {
		return sale(p).stream().filter(s -> s.stanza == what).sorted((a, b) -> Double.compare(a.lontana(x, z), b.lontana(x, z))).toList();
	}

	/** The first room for something, or null: the one with the lowest number. */
	public static Sala prima(Presidio p, Stanza what) {
		return sale(p).stream().filter(s -> s.stanza == what).findFirst().orElse(null);
	}

	/** The rooms of a ward. */
	public static List<Sala> reparto(Presidio p, String ward) {
		return sale(p).stream().filter(s -> s.reparto.equals(ward)).toList();
	}

	/** The room a point is in, or null. */
	public static Sala dove(Presidio p, double x, double y, double z) {
		Sala best = null;
		double near = 9;
		for (Sala s : sale(p)) {
			double d = s.lontana(x, z);
			if (Math.abs(s.y - y) < 2.5 && d < near) {
				near = d;
				best = s;
			}
		}
		return best;
	}

	// ------------------------------------------------------------------ reading the plan

	/** All the rooms of a hospital, those of the emergency room first. */
	static List<Sala> cerca(Presidio p) {
		CityRepository.Loaded d = CityRepository.at(p.x(), p.z());
		List<Sala> out = new ArrayList<>();
		if (d == null) {
			return out;
		}
		for (int b = 0; b < d.data().buildings().size(); b++) {
			long ref = d.data().buildings().get(b).osmRef();
			if (!p.edifici().contains(ref)) {
				continue;
			}
			if (ref == PiantaPronto.OSM) {
				out.addAll(0, pronto(d));
			} else if (it.trapanimafia.world.city.Ospedali.di(ref) != null) {
				House house = Houses.of(d.data(), d.index(), b);
				int level = CityTerrain.lotY(d.data(), d.index(), b, 0);
				for (Interior in : house.lot(0).inside()) {
					for (Ospedale.Camera c : Ospedale.camere(in).values()) {
						out.add(sala(in, c, level));
					}
				}
			}
		}
		return List.copyOf(out);
	}

	private static Sala sala(Interior in, Ospedale.Camera c, int level) {
		Space s = c.space();
		int row = in.plot.floors[s.storey], y = level + row + 1;
		List<Posto> works = new ArrayList<>(), seats = new ArrayList<>(), things = new ArrayList<>();
		for (int[] q : in.posts) {
			if (q[3] == row && in.at(q[0], q[1], s.storey) == s) {
				works.add(new Posto("", q[0], y, q[1], q[2]));
			}
		}
		for (int[] q : in.customers) {
			if (q[4] == row && in.at(q[0], q[1], s.storey) == s) {
				seats.add(new Posto(q[3] == 1 ? "sedia" : "", q[0], y, q[1], q[2]));
			}
		}
		for (String id : COSE) {
			for (int[] q : Ospedale.dove(in, s, id)) {
				things.add(new Posto(id, q[0], y, q[1], q[2]));
			}
		}
		int[] middle = mezzo(in, s, row);
		return new Sala(c.stanza(), c.reparto(), c.numero(), s.storey, middle[0], y, middle[1], List.copyOf(works), List.copyOf(seats), List.copyOf(things));
	}

	/** The free column nearest the middle of a room. */
	private static int[] mezzo(Interior in, Space s, int row) {
		double sx = 0, sz = 0;
		for (int i : s.cells) {
			sx += in.plot.x(i);
			sz += in.plot.z(i);
		}
		sx /= s.size();
		sz /= s.size();
		int best = s.cells[0];
		double near = Double.MAX_VALUE;
		for (int i : s.cells) {
			String here = in.blocks.get(i, row + 1);
			double d = Math.hypot(in.plot.x(i) - sx, in.plot.z(i) - sz) + (here == null || here.endsWith("air") ? 0 : 50);
			if (d < near) {
				near = d;
				best = i;
			}
		}
		return new int[] {in.plot.x(best), in.plot.z(best)};
	}

	/** The emergency room of Trapani, drawn by hand: its rooms are those of {@link PiantaPronto}. */
	private static List<Sala> pronto(CityRepository.Loaded d) {
		Monument house = Monument.all(d.data()).stream().filter(m -> m.name().equals("pronto_soccorso")).findFirst().orElse(null);
		List<Sala> out = new ArrayList<>();
		if (house == null) {
			return out;
		}
		int y = PiantaPronto.QUOTA + 1;
		Map<Integer, List<int[]>> free = new TreeMap<>();
		Map<Integer, List<Posto>> things = new TreeMap<>();
		Column c = new Column();
		for (int x = house.minX(); x <= house.maxX(); x++) {
			for (int z = house.minZ(); z <= house.maxZ(); z++) {
				int n = PiantaPronto.numero(x, z);
				if (n < 0) {
					continue;
				}
				String here = house.plan(x, z, c).get(1);
				if (here == null || here.equals(Column.AIR)) {
					free.computeIfAbsent(n, k -> new ArrayList<>()).add(new int[] {x, z});
					continue;
				}
				for (String id : COSE) {
					String head = "trapani_mafia:" + id + "[facing=";
					if (here.startsWith(head) && (!here.contains("part=") || here.endsWith("part=0]"))) {
						String way = here.substring(head.length(), here.indexOf(here.contains(",") ? "," : "]"));
						things.computeIfAbsent(n, k -> new ArrayList<>()).add(new Posto(id, x, y, z, List.of("north", "east", "south", "west").indexOf(way)));
					}
				}
			}
		}
		for (Map.Entry<Integer, List<int[]>> e : free.entrySet()) {
			int n = e.getKey();
			double sx = e.getValue().stream().mapToInt(q -> q[0]).average().orElse(0), sz = e.getValue().stream().mapToInt(q -> q[1]).average().orElse(0);
			int[] middle = e.getValue().stream().min((a, b) -> Double.compare(Math.hypot(a[0] - sx, a[1] - sz), Math.hypot(b[0] - sx, b[1] - sz))).orElseThrow();
			List<Posto> works = house.posts().stream().filter(q -> PiantaPronto.numero(q[0], q[1]) == n).map(q -> new Posto("", q[0], y, q[1], q[2])).toList();
			List<Posto> seats = house.guests().stream().filter(q -> PiantaPronto.numero(q[0], q[1]) == n).map(q -> new Posto(q[3] == 1 ? "sedia" : "", q[0], y, q[1], q[2])).toList();
			out.add(new Sala(PiantaPronto.stanza(middle[0], middle[1]), "pronto", n + 1, 0, middle[0], y, middle[1], works, seats, List.copyOf(things.getOrDefault(n, List.of()))));
		}
		return out;
	}
}
