package it.trapanimafia.forze;

import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;

import java.util.ArrayList;
import java.util.List;

/**
 * A camp on a meadow (phase 28 [FA-30, FA-31, NC3-234]): six tents in two rows with a street between, the kitchen and its tables, the wash cabins, the lamps, the secretary under a gazebo, the board with the map, the flag, the lorries by the gate; and
 * on the day of the exercise its five stations. Where the ground is not level a thing moves a step or two. Pure but for the height of the ground.
 */
final class CampoMobile {
	private static final int[][] AVANTI = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

	/** A thing: how far to the right of who comes out by the gate it is, how far towards the gate, how it is turned, how much ground it wants (to the right, and behind). */
	record Cosa(String pezzo, int destra, int avanti, int giro, int largo, int fondo) {
	}

	/** Somebody of the camp: where, the way they look, what they do. */
	record Ruolo(String id, int destra, int avanti, int verso) {
	}

	final int x, z, way;

	CampoMobile(Volontariato.Dove at) {
		x = at.x();
		z = at.z();
		way = at.way();
	}

	int x(double right, double ahead) {
		return (int) Math.round(x - AVANTI[way][1] * right + AVANTI[way][0] * ahead);
	}

	int z(double right, double ahead) {
		return (int) Math.round(z + AVANTI[way][0] * right + AVANTI[way][1] * ahead);
	}

	int way(int turn) {
		return way + turn & 3;
	}

	/** The way something that looks like the camp does is turned, in degrees. */
	float yaw(int turn) {
		return (way(turn) * 90 + 180) % 360;
	}

	/** The tents: where the left corner of the door of each is, and the way it looks. */
	static final int[][] TENDE = {{-15, -5, 2}, {-8, -5, 2}, {-1, -5, 2}, {-18, -18, 0}, {-11, -18, 0}, {-4, -18, 0}};
	/** The tables of the kitchen. */
	static final int[][] TAVOLI = {{8, 1}, {12, 1}, {8, 5}, {12, 5}};

	/** What there is in every camp. */
	static List<Cosa> sempre() {
		List<Cosa> out = new ArrayList<>();
		for (int[] t : TENDE) {
			out.add(new Cosa("tenda_campo", t[0], t[1], t[2], 4, 5));
		}
		out.add(new Cosa("cucina_campo", 9, -4, 0, 3, 2));
		for (int[] t : TAVOLI) {
			out.add(new Cosa("tavolata_sagra", t[0], t[1], 0, 2, 1));
			out.add(new Cosa("panca_sagra", t[0], t[1] + 1, 0, 2, 1));
			out.add(new Cosa("panca_sagra", t[0], t[1] - 1, 0, 2, 1));
		}
		for (int k = 0; k < 3; k++) {
			out.add(new Cosa("bagno_campo", 9 + 2 * k, -17, 0, 1, 1));
		}
		out.add(new Cosa("torre_faro_campo", -20, -12, 0, 1, 1));
		out.add(new Cosa("torre_faro_campo", 5, -12, 0, 1, 1));
		out.add(new Cosa("torre_faro_campo", 16, 3, 0, 1, 1));
		out.add(new Cosa("gruppo_elettrogeno", 15, -11, 0, 2, 1));
		out.add(new Cosa("gazebo_comando", -4, 5, 0, 3, 2));
		out.add(new Cosa("totem_campo", 3, 9, 0, 2, 1));
		out.add(new Cosa("asta_bandiera", 1, 9, 0, 1, 1));
		out.add(new Cosa("pila_brandine", -6, -10, 1, 1, 1));
		out.add(new Cosa("pila_brandine", -13, -14, 0, 1, 1));
		out.add(new Cosa("cassette_dispensa", 13, -4, 0, 2, 1));
		return out;
	}

	/** What there is besides for the exercise: a pump with its hose, a heap of bags and the row of those laid, the sign of the meeting point, the cones. */
	static List<Cosa> prova() {
		return List.of(new Cosa("idrovora", -17, 8, 0, 3, 1), new Cosa("manichetta_stesa", -19, 8, 0, 2, 2), new Cosa("sacchi_sabbia", 10, 11, 0, 1, 1), new Cosa("sacchi_sabbia", 11, 11, 0, 1, 1), new Cosa("sacchi_sabbia", 12, 11, 0, 1, 1), new Cosa("sacchi_sabbia", 13, 11, 0, 1, 1),
				new Cosa("pila_brandine", -10, 9, 0, 1, 1), new Cosa("punto_raccolta", 17, 12, 0, 1, 1), new Cosa("cono_stradale", -6, 12, 0, 1, 1), new Cosa("cono_stradale", 7, 12, 0, 1, 1));
	}

	/** The small one of an exercise (phase 28 [FA-48]): three tents in a row, a kitchen with two tables, the lamps, the gazebo with the maps. */
	static List<Cosa> piccolo() {
		List<Cosa> out = new ArrayList<>();
		for (int k = 0; k < 3; k++) {
			out.add(new Cosa("tenda_verde", -13 + 7 * k, -8, 0, 4, 5));
		}
		out.add(new Cosa("cucina_campo", 9, -7, 0, 3, 2));
		for (int k = 0; k < 2; k++) {
			out.add(new Cosa("tavolata_sagra", 9, -1 + 4 * k, 0, 2, 1));
			out.add(new Cosa("panca_sagra", 9, 4 * k, 0, 2, 1));
			out.add(new Cosa("panca_sagra", 9, -2 + 4 * k, 0, 2, 1));
		}
		out.add(new Cosa("torre_faro_campo", -14, 1, 0, 1, 1));
		out.add(new Cosa("torre_faro_campo", 13, -3, 0, 1, 1));
		out.add(new Cosa("gruppo_elettrogeno", 8, -10, 0, 2, 1));
		out.add(new Cosa("gazebo_comando", -4, 2, 0, 3, 2));
		out.add(new Cosa("pila_brandine", 5, -6, 1, 1, 1));
		out.add(new Cosa("cassette_dispensa", 13, -7, 0, 2, 1));
		return out;
	}

	/** Who is there: at the pots, at the gazebo, at the tables, about the tents. */
	static final List<Ruolo> GENTE = List.of(new Ruolo("cuoco", 9, -6, 0), new Ruolo("aiuto", 11, -6, 0), new Ruolo("capo", -3, 4, 0), new Ruolo("segreteria", -1, 6, 2), new Ruolo("tavola0", 8, 2, 2), new Ruolo("tavola1", 9, 0, 0), new Ruolo("tavola2", 12, 2, 2), new Ruolo("tavola3", 13, 4, 0),
			new Ruolo("tenda0", -13, -12, 1), new Ruolo("tenda1", -11, -12, 3), new Ruolo("tenda2", -3, -12, 0), new Ruolo("cancello", 4, 10, 0), new Ruolo("branda", -7, -11, 1), new Ruolo("fila", 10, -1, 2));

	/** Who is at each station of the exercise, by the order of {@link Volontariato.Stazione}. */
	static final List<Ruolo> STAZIONI = List.of(new Ruolo("radio", -5, 7, 0), new Ruolo("pompa", -15, 10, 0), new Ruolo("tenda", -9, 10, 0), new Ruolo("sacchi", 12, 12, 0), new Ruolo("appello", 18, 13, 0));

	/** Where a thing goes: its first column, moved until the ground it wants is level; null when it is nowhere. */
	int[] posto(Cosa c) {
		for (int off = 0; off <= 3; off++) {
			for (int du = -off; du <= off; du++) {
				for (int dv = -off; dv <= off; dv++) {
					if (Math.max(Math.abs(du), Math.abs(dv)) == off && piano(c, c.destra + du, c.avanti + dv)) {
						return new int[] {x(c.destra + du, c.avanti + dv), z(c.destra + du, c.avanti + dv)};
					}
				}
			}
		}
		return null;
	}

	private boolean piano(Cosa c, int right, int ahead) {
		// a piece runs to the right of who looks from behind it, and what is deep comes towards who stands before it
		int[] f = AVANTI[c.giro & 3];
		int at = CityTerrain.standY(x(right, ahead), z(right, ahead));
		for (int w = 0; w < c.largo; w++) {
			for (int d = 0; d < c.fondo; d++) {
				int u = right + w * -f[1] + d * f[0], v = ahead + w * -f[0] - d * f[1];
				if (CityTerrain.standY(x(u, v), z(u, v)) != at) {
					return false;
				}
			}
		}
		return true;
	}

	/** The things of the camp as they are put up. */
	List<SetUps.SetUp> cose(String key, boolean drill, double from, double to) {
		List<Cosa> all = new ArrayList<>(sempre());
		if (drill) {
			all.addAll(prova());
		}
		return cose(key, all, from, to);
	}

	/** The same for the things one wants. */
	List<SetUps.SetUp> cose(String key, List<Cosa> all, double from, double to) {
		List<SetUps.SetUp> out = new ArrayList<>();
		int n = 0;
		for (Cosa c : all) {
			int[] at = posto(c);
			String id = SetUps.FAR + "campo/" + key + "/" + n++;
			if (at != null) {
				boolean slept = c.pezzo.startsWith("tenda_") && n % 3 != 0; // in some of them there are beds already
				out.add(new SetUps.SetUp(id, at[0], at[1], from, to, () -> {
					int y = CityTerrain.standY(at[0], at[1]), turn = way(c.giro);
					Pieces p = new Pieces().add(c.pezzo, at[0], y, at[1], turn);
					int[] f = AVANTI[turn];
					for (int k = 1; slept && k <= 2; k++) { // along the back wall, their feet towards the door
						p.add("brandina", at[0] - f[1] * k + f[0], y, at[1] + f[0] * k + f[1], turn);
					}
					return p.blocks();
				}).vicino(2));
			}
		}
		return out;
	}

	/** Where the vehicles stand, outside the gate: to the right, ahead. */
	static final int[][] MEZZI = {{-14, 16}, {-9, 16}, {-4, 16}, {10, 17}, {14, 17}};
}
