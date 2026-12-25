package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.gen.interior.Furnisher.Piece;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The stations of the fire brigade in the towns (phase 26 [VF-32]): Marsala, Castelvetrano, the harbour, the airport, on the outlines the map has. What is behind their walls nobody publishes: the rooms are invented, those a station has.
 * Down: who receives, with the relics and the gong; what one puts on and takes with one; the radio; where one trains. Up: where one eats and cooks, where one sleeps, who commands, the lockers. The larger the room the more it is needed.
 */
public final class Caserma {
	/** What a room is for. */
	public enum Stanza {
		INGRESSO, ATTREZZI, RADIO, PALESTRA, MENSA, CAMERATA, COMANDO, SPOGLIATOIO, MAGAZZINO, ATTESA
	}

	/** In which order the rooms are given out, from the largest: on the ground, over it, and in a station with one floor. */
	private static final Stanza[] TERRA = {Stanza.ATTREZZI, Stanza.RADIO, Stanza.PALESTRA, Stanza.SPOGLIATOIO, Stanza.ATTREZZI, Stanza.COMANDO, Stanza.MAGAZZINO},
			SOPRA = {Stanza.MENSA, Stanza.CAMERATA, Stanza.CAMERATA, Stanza.COMANDO, Stanza.SPOGLIATOIO, Stanza.CAMERATA, Stanza.PALESTRA}, SOLO = {Stanza.ATTREZZI, Stanza.MENSA, Stanza.CAMERATA, Stanza.RADIO, Stanza.SPOGLIATOIO, Stanza.CAMERATA};
	/** Below so many columns a room is for keeping things; from how many on one can receive somebody there. */
	private static final int PICCOLA = 9, LARGA = 16;

	private final Furnisher f;
	private final Interior in;
	private final Plot p;
	private Map<Space, Stanza> stanze;

	Caserma(Furnisher f) {
		this.f = f;
		this.in = f.in;
		this.p = f.p;
	}

	/** What each room of the station is for. */
	public static Map<Space, Stanza> stanze(Interior in) {
		Map<Space, Stanza> out = new HashMap<>();
		for (int k = 0; k < in.plot.levels; k++) {
			List<Space> rooms = new ArrayList<>();
			Space door = null;
			for (Space s : in.spaces) {
				if (s.storey != k) {
					continue;
				}
				switch (s.use) {
					case SHOP -> door = s;
					case WAITING -> out.put(s, Stanza.ATTESA);
					case ARCHIVE -> out.put(s, Stanza.MAGAZZINO);
					case OFFICE, MEETING, BACKROOM, CELLAR, GARAGE -> rooms.add(s); // where the station has not one door only, what would be the cellars is its own too
					default -> {
					}
				}
			}
			rooms.sort(Comparator.<Space>comparingInt(s -> -s.size()).thenComparingInt(s -> s.id));
			if (door != null) { // through a door that opens on a cupboard one goes on to the first real room
				boolean small = door.size() < LARGA && !rooms.isEmpty() && rooms.getFirst().size() >= LARGA;
				out.put(small ? rooms.removeFirst() : door, Stanza.INGRESSO);
				if (small) {
					out.put(door, Stanza.ATTESA);
				}
			}
			Stanza[] wanted = in.plot.levels == 1 ? SOLO : k == 0 ? TERRA : SOPRA;
			int n = 0;
			for (Space s : rooms) {
				out.put(s, s.size() < PICCOLA ? Stanza.MAGAZZINO : wanted[n++ % wanted.length]);
			}
		}
		return out;
	}

	/** Furnishes a room of a station; false for what every house has, and for any other house. */
	boolean furnish(Space s) {
		if (in.trade != Trade.CASERMA) {
			return false;
		}
		if (stanze == null) {
			stanze = stanze(in);
		}
		Stanza what = stanze.get(s);
		if (what == null) {
			return false;
		}
		f.enter(s);
		switch (what) {
			case INGRESSO -> ingresso();
			case ATTREZZI -> attrezzi();
			case RADIO -> radio();
			case PALESTRA -> palestra();
			case MENSA -> mensa();
			case CAMERATA -> camerata();
			case COMANDO -> comando();
			case SPOGLIATOIO -> spogliatoio();
			case MAGAZZINO -> magazzino();
			case ATTESA -> attesa();
		}
		in.customers.removeIf(c -> c[3] == 0 && c[4] == f.floor && in.at(c[0], c[1], s.storey) == s && !f.clear(p.index(c[0], c[1])));
		return true;
	}

	private void parete(String id, int many) {
		for (int k = 0; k < many; k++) {
			f.place(id, true, (i, d) -> 2 + (f.beside(i, d) ? 2 : 0) + f.corner(i, d));
		}
	}

	private void solo(String id, int many) {
		for (int k = 0; k < many; k++) {
			f.place(id, true, (i, d) -> 1 + f.corner(i, d));
		}
	}

	private void appende(String id, int row) {
		f.hang(id, row, (i, d) -> 1);
	}

	private void posto(int cell, int way) {
		in.posts.add(new int[] {p.x(cell), p.z(cell), way, f.floor});
	}

	/** Who receives, behind the desk, towards the door. */
	private void ingresso() {
		Piece desk = f.place("banco_piantone", false, (i, d) -> {
			int right = p.step[d + 1 & 3], behind = i - p.step[d];
			return f.free(behind) && f.free(behind + right) ? 3 - Math.abs(f.away(i) - 4) * 0.3 : -1;
		});
		if (desk != null) {
			int behind = desk.cell() - p.step[desk.facing()];
			f.hold(behind);
			posto(behind, desk.facing());
			f.chair("sedia_ufficio", behind + p.step[desk.facing() + 1 & 3], desk.facing());
		}
		solo("vetrina_storica", 1);
		f.place("panca_attesa", true, (i, d) -> 3 - f.away(i) * 0.1);
		solo("bandiere_ufficio", 1);
		if (f.s.size() >= 30) {
			f.table("tavolo_noce", "sedia_moderna", 4);
			solo("distributore_automatico", 1);
			solo("libreria_noce", 1);
		}
		solo("bacheca_pompieri", 1);
		appende("gong_caserma", Math.min(3, f.rows));
		appende("defibrillatore", 2);
		solo("estintore", 1);
		if (f.left() >= 10) {
			f.place("pianta_salotto", true, (i, d) -> (f.lit(i) ? 2 : 1) + f.corner(i, d) * 2);
		}
	}

	/** What one puts on in a minute, and what goes on the truck. */
	private void attrezzi() {
		int size = f.s.size();
		// one of each first: the walls are soon full
		for (int k = 0; k < Math.clamp(size / 14, 1, 6); k++) {
			parete("divise_appese", 1);
			parete("scaffale_manichette", 1);
			parete("rastrelliera_bombole", k % 2 == 0 ? 1 : 0);
			parete("scaffale_attrezzi", k % 2);
		}
		if (size >= 40) {
			f.table("tavolo_lungo", "sedia_moderna", 2);
			f.place("banco_lavoro", true, (i, d) -> 2 + (f.lit(i) ? 1 : 0));
		}
		solo("estintore", 2);
		solo("scatoloni", Math.min(3, size / 16));
	}

	/** The radio: the map of the province on the wall, who listens before it. */
	private void radio() {
		boolean map = f.rows >= 3 && f.place("mappa_operativa", true, (i, d) -> 3 + f.corner(i, d)) != null;
		for (int k = 0; k < (f.s.size() >= 34 ? 2 : 1); k++) {
			Piece desk = f.place("consolle_operativa", false, (i, d) -> {
				int right = p.step[d + 1 & 3], behind = i + right - p.step[d];
				return f.free(behind) ? 3 - f.away(i) * 0.05 : -1;
			});
			if (desk != null) {
				int behind = desk.cell() + p.step[desk.facing() + 1 & 3] - p.step[desk.facing()];
				if (f.chair("sedia_ufficio", behind, desk.facing())) {
					posto(behind, desk.facing());
				}
			}
		}
		if (!map) {
			appende("carta_geografica", 2);
		}
		solo("schedario", 2);
		appende("orologio_parete", 2);
	}

	private void palestra() {
		int size = f.s.size();
		for (int k = 0; k < Math.clamp(size / 10, 1, 8); k++) {
			f.place(k % 3 == 0 ? "panca_pesi" : "cyclette", k % 2 == 0, (i, d) -> 2);
		}
		for (int k = 0; k < Math.min(2, size / 24); k++) {
			f.ceiling("sacco_boxe");
		}
		appende("specchio_parete", 2);
		solo("distributore_acqua", 1);
	}

	/** Where one eats together, what one of them cooks. */
	private void mensa() {
		int size = f.s.size();
		int[] run = f.run(3, 7);
		for (int k = 0; run != null && k < run[2]; k++) {
			f.put("cucina_" + (k == 1 ? "lavello" : k == 3 || k == 4 ? "fornelli" : "piano") + "_bianca", run[0] + k * p.step[run[1] + 1 & 3], run[1], true);
		}
		solo("frigorifero", size >= 30 ? 2 : 1);
		for (int k = 0; k < Math.clamp(size / 16, 1, 6); k++) {
			f.table("tavolo_lungo", "sedia_moderna", 6);
		}
		solo("televisore", 1);
		solo("dispensa", 2);
		appende("orologio_parete", 2);
		appende("calendario", 2);
	}

	/** Bunk beds along the walls, a locker for each. */
	private void camerata() {
		int size = f.s.size();
		parete("letto_castello", Math.min(2, size / 9));
		parete("armadietti_vvf", 1);
		parete("letto_castello", Math.clamp(size / 7, 1, 10) - 1);
		parete("armadietti_vvf", Math.clamp(size / 18, 0, 4));
		if (f.left() >= 8) {
			f.table("tavolo_noce", "sedia_moderna", 2);
		}
		appende("orologio_parete", 2);
		appende("quadro_erice", 2);
	}

	/** Who commands: the desk with its flags, the papers. */
	private void comando() {
		Piece desk = f.place("scrivania_ufficio", false, (i, d) -> {
			int right = p.step[d + 1 & 3], behind = i - p.step[d];
			return f.free(behind) && f.free(behind + right) ? 2 + (f.wall(behind, d + 2 & 3, 1) ? 2 : 0) : -1;
		});
		if (desk != null) {
			int behind = desk.cell() + p.step[desk.facing() + 1 & 3] - p.step[desk.facing()];
			if (f.chair("sedia_ufficio", behind, desk.facing())) {
				posto(behind, desk.facing());
			}
			f.chair("sedia_moderna", desk.cell() + p.step[desk.facing()], desk.facing() + 2 & 3);
		}
		solo("bandiere_ufficio", 1);
		solo("libreria_noce", 1);
		solo("schedario", f.s.size() >= 14 ? 3 : 1);
		appende("carta_geografica", 2);
		appende("quadro_saline", 2);
		if (f.left() >= 8) {
			f.place("pianta_salotto", true, (i, d) -> (f.lit(i) ? 2 : 1) + f.corner(i, d) * 2);
		}
	}

	private void spogliatoio() {
		parete("armadietti_vvf", Math.clamp(f.s.size() / 6, 1, 8));
		f.place("panca_attesa", false, (i, d) -> 2 + f.away(i) * 0.05);
		parete("divise_appese", 1);
		appende("specchio_parete", 2);
	}

	private void magazzino() {
		int size = f.s.size();
		parete("scaffale_manichette", Math.clamp(size / 12, 1, 5));
		parete("scaffale_attrezzi", Math.clamp(size / 10, 1, 6));
		if (size >= 12) {
			solo("lavatrice", 2);
		}
		solo("scatoloni", Math.clamp(size / 8, 1, 4));
	}

	private void attesa() {
		f.place("panca_attesa", true, (i, d) -> 3 - f.away(i) * 0.1);
		parete("armadietti_vvf", Math.min(2, f.s.size() / 14));
		appende("calendario", 2);
		solo("estintore", 1);
	}
}
