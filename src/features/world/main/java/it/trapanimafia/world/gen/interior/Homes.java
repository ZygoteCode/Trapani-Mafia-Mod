package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.gen.interior.Furnisher.Piece;

/**
 * How people live in Trapani, room by room (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, 3.7): the iron bed with its painted
 * medallion and the kitchen of masonry in the old houses, the wooden bed and the fitted kitchen in the flats; the sofa before
 * the television, the sideboard with the good service, the family on the wall, the demijohns in the cellar. Every dwelling has
 * one taste, and keeps it from room to room.
 */
final class Homes {
	private final Furnisher f;
	private final Plot p;
	private final boolean old;

	Homes(Furnisher f) {
		this.f = f;
		this.p = f.p;
		this.old = switch (p.epoch) {
			case MEDIEVAL, BAROQUE, NINETEENTH, TWENTIETH, ERICE, COUNTRY -> true;
			default -> false;
		};
	}

	void furnish(Space s) {
		f.enter(s);
		switch (s.use) {
			case BEDROOM -> bedroom();
			case GUEST -> guest();
			case CHILDREN -> children();
			case KITCHEN -> kitchen();
			case LIVING -> living();
			case LIVING_KITCHEN -> livingKitchen();
			case STUDIO -> studio();
			case DINING -> dining();
			case STUDY -> study();
			case BATH -> bath();
			case CLOSET -> closet();
			case CORRIDOR -> corridor();
			case HALL -> hall();
			case CELLAR -> cellar();
			case GARAGE -> garage();
			case WORKS -> works();
			default -> {
			}
		}
	}

	// ------------------------------------------------------------------ taste

	/** Grandmother's walnut in the old houses, chestnut or white in the others. */
	private String wood() {
		int t = f.taste(1, 10);
		return old ? t < 6 ? "noce" : t < 9 ? "castagno" : "bianco" : t < 3 ? "noce" : t < 6 ? "castagno" : "bianco";
	}

	private String cooking() {
		int t = f.taste(2, 10);
		return old ? t < 6 ? "muratura" : t < 9 ? "legno" : "bianca" : t < 2 ? "muratura" : t < 5 ? "legno" : "bianca";
	}

	private String cloth() {
		return new String[] {"verde", "bordeaux", "grigio", "beige"}[f.taste(3, 4)];
	}

	private String chair() {
		return old || f.taste(4, 3) == 0 ? "sedia_impagliata" : "sedia_moderna";
	}

	private String kitchenTable() {
		int t = f.taste(5, 4);
		return t == 0 ? "tavolo_fiori" : t == 1 ? "tavolo_quadri" : t == 2 ? "tavolo_noce" : "tavolo_bianco";
	}

	private static final String[] PICTURES = {"quadro_saline", "quadro_barca", "quadro_erice", "quadro_egadi"};

	private void picture(int row) {
		f.hang(PICTURES[f.pick(4)], Math.min(row, f.rows), (i, d) -> 1 + f.corner(i, d) * -0.5);
	}

	// ------------------------------------------------------------------ where one sleeps

	private Piece bed() {
		String[] irons = {"crema", "azzurro", "bordeaux"}, covers = {"crema", "bordeaux", "azzurro", "verde"};
		String id = old && f.taste(6, 4) > 0 ? "letto_ferro_" + irons[f.pick(3)] : "letto_legno_" + covers[f.pick(4)];
		return f.place(id, true, (i, d) -> {
			int right = p.step[d + 1 & 3];
			double sides = (f.free(i - right) ? 2 : 0) + (f.free(i + 2 * right) ? 2 : 0);
			return f.window(i, d + 2 & 3) || f.window(i + right, d + 2 & 3) ? -1 : sides + f.away(i) * 0.25;
		});
	}

	private void bedroom() {
		Piece bed = bed();
		if (bed == null) {
			children();
			return;
		}
		// the two tables beside the head; one lamp in three is on
		int right = p.step[bed.facing() + 1 & 3];
		String wood = wood();
		for (int at : new int[] {bed.cell() - right, bed.cell() + 2 * right}) {
			Piece table = f.put("comodino_" + wood, at, bed.facing(), true);
			if (table != null) {
				f.state(table, "lit=" + (f.pick(3) == 0));
			}
		}
		int wardrobes = f.s.size() >= 18 ? 3 : f.s.size() >= 13 ? 2 : 1;
		for (int k = 0; k < wardrobes; k++) {
			f.place("armadio_" + wood, true, (i, d) -> 2 + f.corner(i, d) * 2 + (f.beside(i, d) ? 2 : 0) + (d == (bed.facing() + 2 & 3) ? 1 : 0));
		}
		if (f.left() >= 6) {
			f.place("como_" + wood, true, (i, d) -> 2 + (d == (bed.facing() + 2 & 3) ? 3 : 0));
		}
		if (f.left() >= 7) {
			f.place("sedia_impagliata", true, (i, d) -> 1 + f.corner(i, d));
		}
		warm();
		if (f.rows >= 4) {
			f.hangAt(f.pick(2) == 0 && f.s.use == Use.BEDROOM ? "foto_famiglia" : PICTURES[f.pick(4)], bed.cell(), bed.facing(), 3);
		} else {
			picture(2);
		}
	}

	/** A room of a hotel: a bedroom with a desk and the television, and no photographs of the family. */
	private void guest() {
		bedroom();
		if (f.left() >= 6) {
			f.place("scrivania_" + wood(), true, (i, d) -> f.window(i, d + 2 & 3) ? 4 : 2);
		}
		if (f.left() >= 6 && p.building() != BuildingKind.MONASTERY) {
			f.place("televisore", true, (i, d) -> 1 + f.corner(i, d));
		}
	}

	private void children() {
		String[] covers = {"azzurro", "rosa", "verde"};
		String wood = wood(), cover = covers[f.pick(3)];
		int beds = f.s.size() >= 14 ? 2 : 1;
		for (int k = 0; k < beds; k++) {
			f.place("letto_singolo_" + cover, true, (i, d) -> f.window(i, d + 2 & 3) ? -1 : 2 + f.corner(i, d) * 2 + f.away(i) * 0.15);
		}
		Piece desk = f.s.size() >= 9 ? f.place("scrivania_" + wood, true, (i, d) -> f.window(i, d + 2 & 3) ? 5 : 2) : null;
		if (desk != null) {
			f.chair(old ? "sedia_impagliata" : "sedia_ufficio", desk.cell() + p.step[desk.facing()], desk.facing() + 2 & 3);
		}
		f.place("armadio_" + wood, true, (i, d) -> 2 + f.corner(i, d) * 2);
		if (f.left() >= 5) {
			f.place("libreria_" + wood, true, (i, d) -> 2 + (f.beside(i, d) ? 1 : 0));
		}
		warm();
		picture(2);
	}

	// ------------------------------------------------------------------ where one cooks and eats

	/**
	 * The kitchen along a wall: the refrigerator at one end, the sink under the window, the cooker with its hood.
	 *
	 * @return how many columns it takes
	 */
	private int cooker(int most) {
		int[] run = f.run(2, most);
		if (run == null) {
			run = f.run(1, 1);
			return run != null && f.put("cucina_fornelli_" + cooking(), run[0], run[1], true) != null ? 1 : 0;
		}
		String look = cooking();
		int right = p.step[run[1] + 1 & 3], d = run[1], n = run[2], back = d + 2 & 3;
		int cold = -1;
		if (n >= 3) {
			// at the end in the corner, where the wall is whole
			int first = f.corner(run[0], d) >= f.corner(run[0] + (n - 1) * right, d) ? 0 : n - 1;
			for (int k : new int[] {first, n - 1 - first}) {
				if (cold < 0 && f.fits("frigorifero", run[0] + k * right, d, true)) {
					cold = k;
				}
			}
		}
		int sink = -1;
		for (int k = 0; k < n; k++) {
			sink = k != cold && f.window(run[0] + k * right, back) && sink < 0 ? k : sink;
		}
		int free = n - (cold >= 0 ? 1 : 0), start = cold == 0 ? 1 : 0;
		sink = sink >= 0 ? sink : start + (free >= 3 ? 1 : 0);
		int fire = -1;
		for (int k = start; k < start + free; k++) {
			boolean dark = !f.window(run[0] + k * right, back);
			if (k != sink && (fire < 0 || dark && (f.window(run[0] + fire * right, back) || Math.abs(k - sink) == 2))) {
				fire = k;
			}
		}
		if (fire < 0) {
			fire = sink; // one thing only: better to eat than to wash up
			sink = -1;
		}
		// what one cannot do without goes first, in case something does not fit
		boolean cooks = false;
		for (int turn = 0; turn < 3; turn++) {
			for (int k = 0; k < n; k++) {
				if (turn != (k == fire ? 0 : k == sink || k == cold ? 1 : 2)) {
					continue;
				}
				int at = run[0] + k * right;
				String id = k == cold ? "frigorifero" : k == sink ? "cucina_lavello_" + look : k == fire ? "cucina_fornelli_" + look : "cucina_piano_" + look;
				if (f.put(id, at, d, true) == null || k == cold) {
					continue;
				}
				cooks |= k == fire;
				if (k == fire) {
					f.hangAt("cucina_cappa_" + look, at, d, 2);
				} else if (n < 5 || k != start + free - 1) {
					f.hangAt("cucina_pensile_" + look, at, d, 2);
				}
			}
		}
		if (!cooks) {
			f.place("cucina_fornelli_" + look, true, (i, way) -> 1);
		}
		return n;
	}

	private void kitchen() {
		cooker(6);
		if (f.left() >= 5) {
			f.table(kitchenTable(), chair(), f.left() >= 9 ? 4 : 2);
		}
		if (f.left() >= 6) {
			f.place(old ? "credenza_" + wood() : "dispensa", true, (i, d) -> 2 + f.corner(i, d));
		}
		if (old && f.pick(3) == 0) {
			f.ceiling(f.pick(2) == 0 ? "trecce_aglio" : "meloni_appesi");
		}
		couscous();
		warm();
		f.hang(f.pick(2) == 0 ? "calendario" : "orologio_parete", 2, (i, d) -> 1);
	}

	/** In a house in three the couscous steamer on the worktop, or the bowl where the semolina is worked. */
	private void couscous() {
		if (f.taste(9, 3) != 0) {
			return;
		}
		String thing = f.taste(10, 2) == 0 ? "cuscusiera" : "mafaradda";
		for (Piece piece : f.pieces) {
			if (piece.id().startsWith("cucina_piano") && f.on(piece, 0, thing, piece.facing())) {
				return;
			}
		}
	}

	/** The sofa before the television, each against its wall where the room is narrow enough. */
	private boolean television() {
		String set = old && f.taste(7, 3) == 0 ? "tv_tubo" : "televisore", cloth = cloth();
		Piece[] tv = new Piece[1];
		tv[0] = f.place(set, true, (i, d) -> {
			// how far the first column is, straight ahead, that a sofa could have at its back
			int n = 1;
			while (n < 7 && f.free(i + n * p.step[d])) {
				n++;
			}
			return n < 3 ? -1 : 6 - Math.abs(n - 4) + (f.lit(i) ? -2 : 0) + f.corner(i, d) * -0.5;
		});
		if (tv[0] == null) {
			return false;
		}
		f.state(tv[0], "lit=" + (f.pick(3) == 0));
		int d = tv[0].facing(), back = d + 2 & 3;
		Piece sofa = null;
		for (String id : new String[] {"divano_" + cloth, "poltrona_" + cloth}) {
			sofa = sofa != null ? sofa : f.place(id, false, (i, way) -> {
				if (way != back) {
					return -1;
				}
				int off = d % 2 == 0 ? Math.abs(i % p.w - tv[0].cell() % p.w) : Math.abs(i / p.w - tv[0].cell() / p.w);
				int far = d % 2 == 0 ? Math.abs(i / p.w - tv[0].cell() / p.w) : Math.abs(i % p.w - tv[0].cell() % p.w);
				return off > 1 || far < 2 || far > 6 ? -1 : 8 - Math.abs(far - 3) - off + (f.wall(i, d, 1) ? 3 : 0);
			});
		}
		if (sofa != null && f.left() >= 9) {
			Piece seat = sofa;
			f.place("poltrona_" + cloth, false, (i, way) -> {
				int dx = Math.abs(i % p.w - seat.cell() % p.w), dz = Math.abs(i / p.w - seat.cell() / p.w);
				return way == back || way == d || dx + dz > 4 ? -1 : 5 - dx - dz + (f.wall(i, way + 2 & 3, 1) ? 2 : 0);
			});
		}
		return sofa != null;
	}

	private void living() {
		television();
		if (f.left() >= 14) {
			f.table(f.s.size() >= 22 ? "tavolo_lungo" : old ? "tavolo_noce" : "tavolo_bianco", chair(), f.s.size() >= 22 ? 6 : 4);
		}
		String wood = wood();
		if (f.left() >= 6) {
			f.place("credenza_" + wood, true, (i, d) -> 2 + f.corner(i, d));
		}
		if (f.left() >= 8 && f.pick(2) == 0) {
			f.place("libreria_" + wood, true, (i, d) -> 2 + (f.beside(i, d) ? 1 : 0));
		}
		plant();
		warm();
		picture(2);
		if (f.s.size() >= 14) {
			picture(2);
			f.hang(f.pick(2) == 0 ? "foto_famiglia" : "specchio_parete", 2, (i, d) -> 1);
		}
	}

	private void livingKitchen() {
		cooker(f.s.size() >= 16 ? 5 : 4);
		f.table(kitchenTable(), chair(), f.left() >= 9 ? 4 : 2);
		if (f.left() >= 7) {
			television();
		}
		if (f.left() >= 8) {
			f.place("credenza_" + wood(), true, (i, d) -> 2 + f.corner(i, d));
		}
		if (f.left() >= 7) {
			plant();
		}
		warm();
		picture(2);
		f.hang("orologio_parete", 2, (i, d) -> 1);
	}

	/** One room for everything. */
	private void studio() {
		cooker(f.s.size() >= 16 ? 4 : 3);
		Piece bed = f.s.size() >= 18 ? bed() : null;
		if (bed == null) {
			f.place("letto_singolo_" + (f.pick(2) == 0 ? "azzurro" : "verde"), true, (i, d) -> f.window(i, d + 2 & 3) ? -1 : 2 + f.corner(i, d) * 2);
		}
		f.table(kitchenTable(), chair(), 2);
		f.place("armadio_" + wood(), true, (i, d) -> 2 + f.corner(i, d));
		if (f.left() >= 6) {
			Piece tv = f.place("televisore", true, (i, d) -> 2 - (f.lit(i) ? 1 : 0));
			if (tv != null) {
				f.state(tv, "lit=" + (f.pick(3) == 0));
			}
		}
		warm();
		picture(2);
	}

	private void dining() {
		f.table(f.s.size() >= 9 ? "tavolo_lungo" : "tavolo_noce", "sedia_impagliata", f.s.size() >= 12 ? 6 : 4);
		String wood = wood();
		f.place("credenza_" + wood, true, (i, d) -> 2 + f.corner(i, d));
		if (f.left() >= 8) {
			f.place("credenza_" + wood, true, (i, d) -> 2 + (f.beside(i, d) ? 3 : 0));
		}
		plant();
		warm();
		picture(2);
		f.hang("orologio_parete", 2, (i, d) -> 1);
	}

	private void study() {
		String wood = wood();
		Piece desk = f.place("scrivania_" + wood, true, (i, d) -> f.window(i, d + 2 & 3) ? 4 : 2);
		if (desk != null) {
			f.chair("sedia_ufficio", desk.cell() + p.step[desk.facing()], desk.facing() + 2 & 3);
		}
		for (int k = 0; k < (f.s.size() >= 12 ? 3 : 2); k++) {
			f.place("libreria_" + wood, true, (i, d) -> 2 + (f.beside(i, d) ? 2 : 0) + f.corner(i, d) * 0.5);
		}
		if (f.left() >= 6) {
			f.place("poltrona_" + cloth(), true, (i, d) -> 2 + f.corner(i, d) * 2);
		}
		warm();
		picture(2);
	}

	// ------------------------------------------------------------------ the rest of the house

	private void bath() {
		boolean tub = f.s.size() >= 8 && f.taste(8, 3) > 0;
		Piece wet = tub ? f.place("vasca", true, (i, d) -> 2 + f.corner(i, d) * 2 + (f.window(i, d + 2 & 3) ? 1 : 0)) : null;
		Piece wc = f.place("wc", true, (i, d) -> 2 + f.away(i) * 0.3 + f.corner(i, d) * 0.5);
		Piece basin = f.place("lavabo", true, (i, d) -> f.window(i, d + 2 & 3) ? 1 : 3);
		if (basin != null) {
			f.hangAt("specchio_bagno", basin.cell(), basin.facing(), 2);
		}
		if (wc != null && f.left() >= 2) {
			f.place("bidet", true, (i, d) -> {
				int dx = Math.abs(i % p.w - wc.cell() % p.w), dz = Math.abs(i / p.w - wc.cell() / p.w);
				return d == wc.facing() && dx + dz == 1 ? 5 : 1;
			});
		}
		if (wet == null) {
			f.place("doccia", true, (i, d) -> 1 + f.corner(i, d) * 3);
		}
		if (f.left() >= 3) {
			f.place("lavatrice", true, (i, d) -> 1 + f.corner(i, d));
		}
		if (f.left() >= 2) {
			f.hang("asciugamano", 2, (i, d) -> f.free(i) ? 1 : -1);
		}
		if (wet != null) {
			f.drop("tappetino", wet.cell() + p.step[wet.facing()], wet.facing());
		}
	}

	private void closet() {
		int shelves = Math.max(1, f.s.size() / 3);
		for (int k = 0; k < shelves; k++) {
			f.place(f.pick(4) == 0 ? "armadio_castagno" : "dispensa", true, (i, d) -> 2 + f.corner(i, d));
		}
		if (f.left() >= 2) {
			f.place(f.pick(2) == 0 ? "scatoloni" : "damigiana", true, (i, d) -> 1 + f.corner(i, d));
		}
	}

	private void corridor() {
		f.hang("appendiabiti", 2, (i, d) -> f.away(i) > 4 ? -1 : 5 - f.away(i));
		for (int k = 0; k < Math.min(3, f.s.size() / 4); k++) {
			picture(2);
		}
		f.hang("specchio_parete", 2, (i, d) -> 1);
		if (f.s.size() >= 10 && f.left() >= 8) {
			f.place("como_" + wood(), true, (i, d) -> 1);
		}
	}

	/** Where everybody passes: the letter boxes by the street door, a bicycle, the lift that does not always work. */
	private void hall() {
		Space s = f.s;
		if (s.storey == 0) {
			f.hang("cassette_postali", 2, (i, d) -> f.away(i) > 5 ? -1 : 6 - f.away(i));
			if (s.size() >= 10) {
				f.place("pianta_salotto", true, (i, d) -> 1 + f.corner(i, d) * 2);
			}
			if (s.size() >= 14 && f.pick(2) == 0) {
				f.place("bicicletta", true, (i, d) -> 1);
			}
		}
		if (p.levels >= 5 && (p.epoch == Epoch.POSTWAR || p.epoch == Epoch.COUNCIL)) {
			f.hang("bacheca", 2, (i, d) -> s.storey == 0 ? 1 : -1);
		}
	}

	private void cellar() {
		int size = f.s.size();
		for (int k = 0; k < Math.min(4, size / 5); k++) {
			f.place(f.pick(3) == 0 ? "scaffale_attrezzi" : "dispensa", true, (i, d) -> 2 + f.corner(i, d) + (f.beside(i, d) ? 1 : 0));
		}
		for (int k = 0; k < Math.min(4, size / 4); k++) {
			String[] things = {"damigiana", "scatoloni", "damigiana", "scatoloni"};
			f.place(things[f.pick(4)], true, (i, d) -> 1 + f.corner(i, d));
		}
		if (size >= 10 && f.pick(2) == 0) {
			f.place("bicicletta", true, (i, d) -> 1);
		}
		if (old && f.pick(3) == 0) {
			f.ceiling("meloni_appesi");
		}
	}

	private void garage() {
		f.place("banco_lavoro", true, (i, d) -> 2 + f.away(i) * 0.2);
		for (int k = 0; k < Math.min(3, f.s.size() / 8); k++) {
			f.place("scaffale_attrezzi", true, (i, d) -> 2 + f.corner(i, d) + (f.beside(i, d) ? 1 : 0));
		}
		f.place("bicicletta", true, (i, d) -> 1);
		f.place("scatoloni", true, (i, d) -> 1 + f.corner(i, d));
	}

	/** A shed: shelves along the walls, benches, boxes; the middle is left to the work. */
	private void works() {
		int size = f.s.size();
		for (int k = 0; k < Math.min(14, size / 14); k++) {
			f.place("scaffale_attrezzi", true, (i, d) -> 2 + (f.beside(i, d) ? 2 : 0) + f.corner(i, d));
		}
		for (int k = 0; k < Math.min(6, size / 30); k++) {
			f.place("banco_lavoro", true, (i, d) -> 2 + (f.lit(i) ? 1 : 0));
		}
		for (int k = 0; k < Math.min(10, size / 12); k++) {
			f.place("scatoloni", true, (i, d) -> 1 + f.corner(i, d) + (f.beside(i, d) ? 1 : 0));
		}
	}

	private void plant() {
		if (f.left() >= 6) {
			f.place("pianta_salotto", true, (i, d) -> (f.lit(i) ? 3 : 1) + f.corner(i, d) * 2);
		}
	}

	/** The radiators came with the flats: under the window, where there is one. */
	private void warm() {
		if (!old && p.epoch != Epoch.VILLAGE && f.left() >= 4) {
			f.place("termosifone", true, (i, d) -> f.window(i, d + 2 & 3) ? 2 : -1);
		} else if (f.s.use == Use.LIVING && f.pick(3) == 0 && f.left() >= 7) {
			f.place("ventilatore_piantana", false, (i, d) -> 1 + f.corner(i, d));
		}
	}
}
