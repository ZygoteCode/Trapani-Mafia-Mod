package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.gen.interior.Furnisher.Piece;

import java.util.List;

/**
 * The shops, the bars, the offices and the classrooms of Trapani (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, 3.1-3.6 and 3.8-3.9):
 * each with what its trade wants, the goods on the wall, the counter before them and whoever sells in between, and the tables
 * where one sits down. The places of the sellers and of the customers are written down for the citizens
 * ({@link Interior#posts}, {@link Interior#customers}).
 */
final class Shops {
	private final Furnisher f;
	private final Interior in;
	private final Plot p;
	private final boolean old;

	Shops(Furnisher f) {
		this.f = f;
		this.in = f.in;
		this.p = f.p;
		this.old = switch (p.epoch) {
			case MEDIEVAL, BAROQUE, NINETEENTH, TWENTIETH, ERICE, COUNTRY -> true;
			default -> false;
		};
	}

	/** Furnishes a room that is no home's; false for the others. */
	boolean furnish(Space s) {
		switch (s.use) {
			case SHOP, BACKROOM, OFFICE, WAITING, MEETING, COUNCIL, ARCHIVE, CLASSROOM -> f.enter(s);
			default -> {
				return false;
			}
		}
		switch (s.use) {
			case SHOP -> shop(in.trade == null ? Trade.VARIOUS : in.trade);
			case BACKROOM -> back(in.trade == null ? Trade.VARIOUS : in.trade);
			case OFFICE -> office(1);
			case WAITING -> waiting();
			case MEETING -> meeting();
			case COUNCIL -> council();
			case ARCHIVE -> archive();
			default -> classroom();
		}
		// where something came to stand afterwards nobody waits
		in.customers.removeIf(c -> c[3] == 0 && c[4] == f.floor && in.at(c[0], c[1], s.storey) == s && !f.clear(p.index(c[0], c[1])));
		in.posts.removeIf(c -> c[3] == f.floor && in.at(c[0], c[1], s.storey) == null);
		return true;
	}

	// ------------------------------------------------------------------ the counter

	private void post(int cell, int way) {
		in.posts.add(new int[] {p.x(cell), p.z(cell), way, f.floor});
	}

	private void customer(int cell, int way, boolean seat) {
		if (!seat && !f.clear(cell)) {
			return;
		}
		in.customers.add(new int[] {p.x(cell), p.z(cell), way, seat ? 1 : 0, f.floor});
	}

	/**
	 * A counter with what is behind it.
	 *
	 * @param front  the pieces of the counter, from the end towards the door: the last one is repeated
	 * @param behind what stands on the wall, or null
	 * @param least  how many columns it wants at least
	 * @return the pieces of the counter; none where it stands against a wall, the shop being too small
	 */
	private Piece[] counter(String[] front, String behind, int least, int most) {
		int[] at = f.counter(least, most);
		if (at == null) {
			return atWall(front);
		}
		int d = at[1], n = at[2], right = p.step[d + 1 & 3];
		boolean turned = f.away(at[0]) > f.away(at[0] + (n - 1) * right);
		int middle = at[0] + n / 2 * right - p.step[d];
		f.hold(middle);
		post(middle, d);
		Piece[] out = new Piece[n];
		for (int k = 0; k < n; k++) {
			int cell = at[0] + (turned ? n - 1 - k : k) * right;
			out[k] = f.put(front[Math.min(k, front.length - 1)], cell, d, false);
			customer(cell + p.step[d], d + 2 & 3, false);
		}
		for (int k = 0; k < n && behind != null; k++) {
			f.put(behind, at[0] + k * right - 2 * p.step[d], d, true);
		}
		return out;
	}

	/**
	 * Where one shoots with an arrow that ends in a rubber cup (phase 29 [AR-46]): straw targets side by side with their back to a wall, a yellow line on the floor as far from them as the room allows, and nothing in between. Behind the line
	 * whoever waits for their turn; beside it who teaches.
	 */
	private void lanes(int most) {
		int[] best = null;
		double worth = 0;
		for (int d = 0; d < 4; d++) {
			for (int i : f.s.cells) {
				for (int n = most; n > 0; n--) {
					int far = FAR + 1;
					for (int k = 0; k < n && far >= NEAR; k++) {
						int at = i + k * p.step[d + 1 & 3], go = 0;
						while (f.fits("bersaglio_paglia", at, d, true) && go <= FAR && f.free(at + (go + 1) * p.step[d])) {
							go++;
						}
						far = Math.min(far, go);
					}
					double w = n * 3 + far * 2 + Math.min(8, f.away(i)) * 0.4;
					if (far >= NEAR && (best == null || w > worth)) {
						worth = w;
						best = new int[] {i, d, n, far};
					}
				}
			}
		}
		if (best == null) {
			return;
		}
		int d = best[1], line = Math.min(best[3] - 1, FAR);
		for (int k = 0; k < best[2]; k++) {
			int at = best[0] + k * p.step[d + 1 & 3];
			if (f.put("bersaglio_paglia", at, d, true) == null) {
				continue;
			}
			for (int go = 1; go <= line; go++) {
				f.hold(at + go * p.step[d]);
			}
			f.drop("linea_gialla", at + line * p.step[d], d);
			customer(at + (line + 1) * p.step[d], d + 2 & 3, false);
			if (f.free(at + (line + 1) * p.step[d])) {
				f.hold(at + (line + 1) * p.step[d]); // where whoever shoots stands
			}
		}
		for (int side : new int[] {best[0] - p.step[d + 1 & 3], best[0] + best[2] * p.step[d + 1 & 3]}) { // nobody sits beside the straw
			for (int go = 0; go < Math.min(4, line); go++) {
				if (f.free(side + go * p.step[d])) {
					f.hold(side + go * p.step[d]);
				}
			}
		}
		for (int go : new int[] {line - 1, line, line + 1, line - 2, line + 2}) { // who teaches, beside the line on one side or on the other
			for (int side : new int[] {best[0] - p.step[d + 1 & 3], best[0] + best[2] * p.step[d + 1 & 3]}) {
				int at = side + go * p.step[d];
				if (in.posts.isEmpty() && f.clear(at)) {
					f.hold(at);
					post(at, side < best[0] == p.step[d + 1 & 3] > 0 ? d + 1 & 3 : d + 3 & 3);
				}
			}
		}
		if (in.posts.isEmpty() && f.clear(best[0] + (line + 2) * p.step[d])) {
			post(best[0] + (line + 2) * p.step[d], d + 2 & 3);
		}
	}

	/** How near and how far the line is from the targets, in columns. */
	private static final int NEAR = 4, FAR = 7;

	/** In a little shop the counter stands against the wall, and whoever sells before it. */
	private Piece[] atWall(String[] front) {
		int[] run = f.run(1, Math.min(3, front.length));
		Piece[] out = new Piece[run == null ? 0 : run[2]];
		boolean kept = false;
		for (int k = 0; k < out.length; k++) {
			out[k] = f.put(front[Math.min(k, front.length - 1)], run[0] + k * p.step[run[1] + 1 & 3], run[1], true);
			if (out[k] != null && !kept) {
				int keeper = out[k].cell() + p.step[out[k].facing()];
				f.hold(keeper);
				post(keeper, out[k].facing());
				kept = true;
			}
		}
		return out;
	}

	/** Stands something on the counter, if that part of it is there. */
	private void on(Piece[] counter, int k, String id) {
		if (k < counter.length && counter[k] != null) {
			f.on(counter[k], 0, id, counter[k].facing());
		}
	}

	private void walls(String id, int many) {
		for (int k = 0; k < many; k++) {
			f.place(id, true, (i, d) -> 2 + (f.beside(i, d) ? 2 : 0) + f.corner(i, d));
		}
	}

	private void alone(String id, int many) {
		for (int k = 0; k < many; k++) {
			f.place(id, true, (i, d) -> 1 + f.corner(i, d));
		}
	}

	/** The little tables in rows, with their chairs; the table is laid for the two who sit at it. */
	private void tables(String table, String chair, int most, boolean laid) {
		int before = f.pieces.size();
		List<Piece> set = f.rows(table, chair, most);
		// in the crooked rooms of the old houses a table stands where it can
		while (set.size() < Math.min(most, 4) && f.left() >= 4) {
			Piece more = f.table(table, chair, 2);
			if (more == null) {
				break;
			}
			set.add(more);
		}
		for (Piece t : set) {
			int next = f.pieces.indexOf(t) + 1;
			if (laid && next < f.pieces.size()) {
				// the places of the setting are to the north and to the south of it
				String[] dishes = {"coperto_pomodoro", "coperto_busiate", "coperto_cuscus"};
				f.on(t, 0, dishes[f.pick(3)], f.pieces.get(next).facing() & 1);
			} else if (table.equals("tavolino_bar") && f.pick(2) == 0) {
				f.on(t, 0, "set_tavolo_bar", f.pick(4));
			}
		}
		for (int n = before; n < f.pieces.size(); n++) {
			if (f.pieces.get(n).id().equals(chair)) {
				customer(f.pieces.get(n).cell(), f.pieces.get(n).facing(), true);
			}
		}
	}

	/** Writes down who can sit on a piece. */
	private void sit(Piece seat) {
		if (seat != null) {
			for (int c : seat.floor()) {
				customer(c, seat.facing(), true);
			}
		}
	}

	private void picture() {
		String[] pictures = {"quadro_saline", "quadro_barca", "quadro_erice", "quadro_egadi"};
		f.hang(pictures[f.pick(4)], 2, (i, d) -> 1);
	}

	private void plant() {
		if (f.left() >= 8) {
			f.place("pianta_salotto", true, (i, d) -> (f.lit(i) ? 2 : 1) + f.corner(i, d) * 2);
		}
	}

	private void seats() {
		sit(f.place("panca_attesa", true, (i, d) -> 3 - f.away(i) * 0.1));
	}

	// ------------------------------------------------------------------ the trades

	private void shop(Trade trade) {
		int size = f.s.size();
		boolean room = size >= 20;
		switch (trade) {
			case BAR -> {
				Piece[] c = counter(new String[] {"cassa_bar", "vetrina_dolci", "bancone_bar", "bancone_bar", "bancone_bar"}, "scaffale_bottiglie", 3, room ? 6 : 4);
				on(c, 2, "macchina_caffe_leva");
				on(c, 3, "macinadosatore");
				alone("frigo_bibite", 1);
				tables("tavolino_bar", "sedia_bistrot", Math.min(8, size / 7 + 1), false);
				f.hang("orologio_parete", 2, (i, d) -> 1);
				picture();
			}
			case GELATERIA -> {
				Piece[] c = counter(new String[] {"cassa_bar", "banco_gelati", "banco_gelati", "pozzetto_granita", "bancone_bar"}, "scaffale_bottiglie", 3, room ? 5 : 4);
				on(c, 4, "macinadosatore");
				alone("frigo_bibite", 1);
				tables("tavolino_bar", "sedia_bistrot", Math.min(6, size / 7 + 1), false);
				picture();
			}
			case PASTRY -> {
				Piece[] c = counter(new String[] {"cassa_bar", "vetrina_dolci", "vetrina_dolci", "bancone_bar", "vetrina_dolci", "bancone_bar"}, "scaffale_bottiglie", 3, room ? 6 : 4);
				on(c, 3, "guantiera");
				on(c, 5, "macchina_caffe_leva");
				tables("tavolino_bar", "sedia_bistrot", Math.min(4, size / 9 + 1), false);
				picture();
			}
			case BAKERY -> {
				Piece[] c = counter(new String[] {"cassa_bar", "banco_panificio", "bancone_bar", "banco_panificio", "vetrina_dolci"}, "scaffale_pane", 2, room ? 5 : 3);
				on(c, 2, "bilancia_bottega");
				alone("cesta_pane", 2);
				f.hang("calendario", 2, (i, d) -> 1);
			}
			case FISH -> {
				Piece[] c = counter(new String[] {"cassa_bar", "banco_pesce", "bancone_bar", "banco_pesce", "bancone_bar"}, null, 2, room ? 5 : 3);
				on(c, 2, c.length < 5 && f.pick(2) == 0 ? "testa_pesce_spada" : "bilancia_bottega");
				on(c, 4, "testa_pesce_spada");
				alone("cassetta_pesce", Math.min(4, size / 7));
				f.hang("quadro_barca", 2, (i, d) -> 1);
			}
			case MEAT -> {
				Piece[] c = counter(new String[] {"cassa_bar", "banco_macelleria", "bancone_bar", "banco_macelleria"}, null, 2, room ? 5 : 3);
				on(c, 2, "bilancia_bottega");
				alone("ceppo_macellaio", 1);
				alone("frigorifero", 1);
				f.hang("calendario", 2, (i, d) -> 1);
			}
			case FRUIT -> {
				Piece[] c = counter(new String[] {"cassa_bar", "bancone_bar"}, null, 2, 2);
				on(c, 1, "bilancia_bottega");
				String[] fruit = {"arance", "pomodori", "limoni", "melanzane"};
				for (int k = 0; k < Math.min(10, size / 3); k++) {
					f.place("espositore_frutta_" + fruit[k % 4], true, (i, d) -> 2 + (f.beside(i, d) ? 2 : 0));
				}
				for (int k = 0; k < Math.min(4, size / 8); k++) {
					f.place("cassetta_frutta_" + fruit[f.pick(4)], true, (i, d) -> 1);
				}
				f.ceiling("trecce_aglio");
				f.ceiling("meloni_appesi");
			}
			case GROCERY -> {
				Piece[] c = counter(new String[] {"cassa_bar", "banco_macelleria", "banco_macelleria", "bancone_bar", "banco_panificio"}, "scaffale_alimentari", 2, room ? 5 : 3);
				on(c, 3, "affettatrice");
				alone("frigo_bibite", size >= 200 ? 8 : size >= 30 ? 3 : 1);
				walls("scaffale_alimentari", Math.min(40, size / 4));
				aisles("scaffale_alimentari");
				alone("cassetta_frutta_arance", 1);
			}
			case TOBACCO -> {
				counter(new String[] {"cassa_bar", "banco_tabacchi"}, "parete_tabacchi", 2, room ? 4 : 3);
				alone("frigo_bibite", 1);
				alone("pila_giornali", 2);
				walls("parete_tabacchi", 1);
				f.hang("carta_geografica", 2, (i, d) -> 1);
			}
			case PHARMACY -> {
				counter(new String[] {"banco_farmacia"}, old ? "scaffale_albarelli" : "scaffale_farmacia", 2, room ? 5 : 3);
				walls("scaffale_farmacia", Math.min(8, size / 6));
				if (room) {
					seats();
				}
				plant();
			}
			case HARDWARE -> {
				Piece[] c = counter(new String[] {"cassa_bar", "bancone_bar", "banco_tabacchi"}, "scaffale_attrezzi", 2, 4);
				on(c, 1, "bilancia_bottega");
				walls("scaffale_attrezzi", Math.min(30, size / 5));
				aisles("scaffale_attrezzi");
				for (int k = 0; k < 3; k++) {
					f.hang("pannello_attrezzi", 2, (i, d) -> 1);
				}
			}
			case BARBER -> barber();
			case CLOTHES -> {
				counter(new String[] {"cassa_bar", "bancone_bar"}, null, 2, 2);
				for (int k = 0; k < Math.min(4, size / 12 + 1); k++) {
					f.place("manichino", false, (i, d) -> (f.lit(i) ? 4 : f.away(i) < 5 ? 2 : 0) + (f.window(i, d) ? 1 : 0));
				}
				walls("scaffale_scarpe", Math.min(16, size / 9));
				for (int k = 0; k < Math.min(30, size / 6); k++) {
					f.place("stand_abiti", k % 2 == 0, (i, d) -> 2 + (f.beside(i, d) ? 1 : 0));
				}
				// the fitting room at the back, the long mirror near it (phase 22 [CO-19])
				alone("camerino", 1);
				alone("specchio_lungo", 1);
				f.hang("specchio_parete", 2, (i, d) -> 1);
				alone("poltrona_beige", room ? 1 : 0);
			}
			case JEWELS -> {
				counter(new String[] {"cassa_bar", "vetrinetta_gioielli"}, null, 2, room ? 4 : 3);
				for (int k = 0; k < Math.min(5, size / 7); k++) {
					f.place("vetrinetta_gioielli", true, (i, d) -> 2);
				}
				Piece bench = f.place("banco_corallaro", true, (i, d) -> f.away(i) * 0.3);
				if (bench != null) {
					f.seated(bench, "sedia_impagliata");
				}
				f.hang("specchio_parete", 2, (i, d) -> 1);
				plant();
			}
			case CRAFT -> {
				Piece bench = f.place("banco_corallaro", true, (i, d) -> 2 + f.away(i) * 0.1);
				if (bench != null && f.seated(bench, "sedia_impagliata")) {
					post(bench.cell() + p.step[bench.facing()], bench.facing() + 2 & 3);
				}
				walls("scaffale_attrezzi", Math.min(4, size / 8));
				for (int k = 0; k < Math.min(3, size / 10); k++) {
					f.place("vetrinetta_gioielli", true, (i, d) -> 2);
				}
				f.hang("pannello_attrezzi", 2, (i, d) -> 1);
				picture();
			}
			case BOOKS -> {
				counter(new String[] {"cassa_bar", "bancone_bar"}, null, 2, 2);
				walls("libreria_castagno", Math.min(40, size / 4));
				aisles("libreria_castagno");
				for (int k = 0; k < Math.min(3, size / 14); k++) {
					f.place("tavolo_libri", false, (i, d) -> d == 0 ? 2 : -1);
				}
				alone("poltrona_verde", room ? 1 : 0);
				f.hang("carta_geografica", 2, (i, d) -> 1);
			}
			case RESTAURANT -> {
				// in a small place the till stands against the wall and leaves the room to the tables
				Piece[] c = size < 30 ? atWall(new String[] {"cassa_bar", "bancone_bar"}) : counter(new String[] {"cassa_bar", "bancone_bar"}, "scaffale_bottiglie", 2, size < 50 ? 2 : 4);
				on(c, 1, "macchina_caffe_leva");
				String cloth = f.taste(21, 2) == 0 ? "tavolo_quadri" : "tavolo_bianco";
				tables(cloth, "sedia_impagliata", Math.min(24, size / 4), true);
				plant();
				picture();
				picture();
			}
			case TAKEAWAY -> {
				Piece[] c = counter(new String[] {"cassa_bar", "vetrina_tavola_calda", "vetrina_tavola_calda", "bancone_bar"}, "scaffale_bottiglie", 2, room ? 5 : 3);
				on(c, 3, "macchina_caffe_leva");
				alone("frigo_bibite", 1);
				f.place("forno_pane", true, (i, d) -> f.away(i) * 0.4);
				// the corner of the panellaro (phase 16 [NC-40]): the fryer and the pot of batter against the wall, the marble where the batter sets
				f.place("friggitrice_panelle", true, (i, d) -> f.away(i) * 0.4);
				f.place("pentolone_panelle", true, (i, d) -> f.away(i) * 0.35);
				if (room) {
					f.place("tavola_panelle", false, (i, d) -> d == 0 ? 2 : -1);
				}
				tables("tavolo_quadri", "sedia_impagliata", Math.min(8, size / 7), true);
				picture();
			}
			case COUNTERS, TOWNHALL, SPORTELLI -> {
				windows(trade == Trade.TOWNHALL);
				plant();
			}
			case OFFICE -> {
				office(room ? 2 : 1);
				plant();
			}
			case POLICE -> police();
			case COURT -> court();
			case CLINIC -> {
				reception(null);
				seats();
				f.place("lettino_medico", true, (i, d) -> f.away(i) * 0.4 + f.corner(i, d));
				walls("scaffale_farmacia", Math.min(4, size / 8));
				alone("distributore_acqua", 1);
				f.hang("orologio_parete", 2, (i, d) -> 1);
				plant();
			}
			case HOTEL -> {
				reception("chiavi_albergo");
				String cloth = f.taste(22, 2) == 0 ? "beige" : "verde";
				sit(f.place("divano_" + cloth, true, (i, d) -> 2 + f.corner(i, d)));
				for (int k = 0; k < 2; k++) {
					sit(f.place("poltrona_" + cloth, true, (i, d) -> 1 + f.corner(i, d)));
				}
				plant();
				picture();
				picture();
			}
			case SCHOOL -> classroom();
			case GYM -> {
				reception(null);
				if (size >= 34) { // the mat of the evening courses (phase 32 [NC3-110]): in the middle, before the rest takes the room
					f.place("tatami", false, (i, d) -> 1 + (f.beside(i, d) ? 0 : 2));
				}
				for (int k = 0; k < Math.min(24, size / 9 + 1); k++) {
					f.place(k % 3 == 2 ? "panca_pesi" : "cyclette", k % 2 == 0, (i, d) -> 2);
				}
				for (int k = 0; k < Math.min(3, size / 20); k++) {
					f.ceiling("sacco_boxe");
				}
				alone("distributore_acqua", 1);
				f.hang("specchio_parete", 2, (i, d) -> 1);
				f.hang("orologio_parete", 2, (i, d) -> 1);
			}
			case MUSEUM -> {
				if (in.posts.isEmpty()) {
					reception(null);
				}
				for (int k = 0; k < Math.min(12, size / 8); k++) {
					f.place("vetrinetta_gioielli", k % 2 == 0, (i, d) -> 2);
				}
				for (int k = 0; k < Math.min(8, size / 6); k++) {
					picture();
				}
			}
			case LAUNDRY -> {
				walls("lavatrice", Math.min(8, size / 4));
				seats();
				alone("distributore_acqua", 1);
			}
			case FURNITURE -> {
				String[] show = {"letto_legno_crema", "divano_grigio", "credenza_noce", "armadio_bianco", "libreria_castagno", "poltrona_bordeaux", "como_noce", "scrivania_bianco"};
				for (int k = 0; k < Math.min(show.length, size / 5); k++) {
					f.place(show[k], true, (i, d) -> 2);
				}
				counter(new String[] {"cassa_bar"}, null, 1, 1);
				tables("tavolo_noce", "sedia_moderna", Math.min(2, size / 18), false);
			}
			case ELECTRONICS -> {
				counter(new String[] {"cassa_bar", "banco_tabacchi"}, "scaffale_alimentari", 2, 3);
				for (int k = 0; k < Math.min(5, size / 5); k++) {
					f.place("televisore", true, (i, d) -> 2 + (f.beside(i, d) ? 2 : 0));
				}
				walls("lavatrice", Math.min(3, size / 9));
			}
			case WORKSHOP -> {
				Piece bench = f.place("banco_lavoro", true, (i, d) -> 2);
				if (bench != null) {
					post(bench.cell() + p.step[bench.facing()], bench.facing() + 2 & 3);
				}
				walls("scaffale_attrezzi", Math.min(5, size / 8));
				for (int k = 0; k < Math.min(4, size / 10); k++) {
					f.place("bicicletta", true, (i, d) -> 1);
				}
				f.hang("pannello_attrezzi", 2, (i, d) -> 1);
				f.hang("pannello_attrezzi", 2, (i, d) -> 1);
			}
			case CLUB -> club();
			case DOPOSCUOLA -> {
				// half of the room is a class, the other half a large table where one does the homework with somebody beside
				group("tavolo_bianco", "sedia_moderna", size >= 60 ? 2 : 1);
				classroom();
				walls("libreria_bianco", Math.min(3, size / 14));
				alone("appendiabiti", 1);
				f.hang("quadro_barca", 2, (i, d) -> 1);
				plant();
			}
			case BIBLIOTECA -> {
				if (in.posts.isEmpty()) {
					reception(null);
				}
				walls("libreria_castagno", Math.min(30, size / 4));
				aisles("libreria_castagno");
				group("tavolo_noce", "sedia_moderna", Math.clamp(size / 22, 1, 4));
				for (int k = 0; k < 2; k++) {
					sit(f.place("poltrona_verde", true, (i, d) -> (f.lit(i) ? 2 : 1) + f.corner(i, d)));
				}
				f.hang("carta_geografica", 2, (i, d) -> 1);
				f.hang("orologio_parete", 2, (i, d) -> 1);
				plant();
			}
			case GIOVANI -> {
				if (size >= 40) {
					billiards();
				}
				sit(f.place("divano_verde", true, (i, d) -> 2 + f.corner(i, d)));
				f.place("televisore", true, (i, d) -> 1 + f.corner(i, d));
				group("tavolo_bianco", "sedia_moderna", Math.clamp(size / 20, 1, 3));
				if (size >= 24) {
					f.ceiling("sacco_boxe");
					f.place("cyclette", true, (i, d) -> 1 + f.corner(i, d));
				}
				if (in.posts.isEmpty()) {
					office(1);
				}
				walls("libreria_bianco", 1);
				f.hang("bacheca", 2, (i, d) -> 2);
				alone("distributore_acqua", 1);
				picture();
			}
			case RAGAZZI -> {
				// the longest way across the room is for the arrows; on the rest of it one does one's homework, on the sofa of who was there before
				lanes(size >= 46 ? 3 : 2);
				f.place("rastrelliera_archi", true, (i, d) -> 1 + f.corner(i, d));
				if (!f.quadro("regole_arco", 2, (i, d) -> 2 + f.corner(i, d))) {
					f.quadro("regole_arco", 1, (i, d) -> 2 + f.corner(i, d));
				}
				group("tavolo_bianco", "sedia_moderna", Math.clamp(size / 26, 1, 3));
				sit(f.place("divano_verde", true, (i, d) -> 1 + f.corner(i, d)));
				walls("libreria_bianco", 1);
				f.hang("bacheca", 2, (i, d) -> 2);
				alone("distributore_acqua", 1);
				plant();
			}
			case ANZIANI -> {
				club();
				for (int k = 0; k < Math.min(3, size / 14); k++) {
					sit(f.place("poltrona_bordeaux", true, (i, d) -> 1 + f.corner(i, d)));
				}
				plant();
			}
			case COOPERATIVA -> {
				// what the confiscated lands give: oil, wine, pasta, preserves; and the table where they are packed
				Piece[] c = counter(new String[] {"cassa_bar", "banco_panificio", "bancone_bar"}, "scaffale_bottiglie", 2, room ? 4 : 2);
				on(c, 1, "bilancia_bottega");
				walls("scaffale_alimentari", Math.min(8, size / 7));
				f.place("banco_lavoro", true, (i, d) -> f.away(i) * 0.3);
				for (String crate : new String[] {"cassetta_frutta_arance", "cassetta_frutta_limoni", "cassetta_frutta_pomodori"}) {
					alone(crate, 1);
				}
				alone("damigiana", 2);
				alone("scatoloni", 1);
				f.hang("manifesto_comitato", 2, (i, d) -> 1);
			}
			case NEWSROOM -> {
				// the dummy of tomorrow's pages on the wall, a desk for each who writes, the bundles of yesterday's papers
				f.board("menabo");
				office(Math.clamp(size / 10, 1, 5));
				alone("pila_giornali", 3);
				f.hang("orologio_parete", 2, (i, d) -> 1);
				f.hang("carta_geografica", 2, (i, d) -> 1);
			}
			case ARMERIA -> {
				// everything that needs a licence is behind steel; what one sees is what anybody may buy
				Piece[] c = counter(new String[] {"cassa_bar", "banco_armeria", "banco_armeria"}, "armadio_armeria", 2, room ? 5 : 3);
				on(c, 2, "registro_armeria");
				walls("armadio_armeria", Math.min(5, size / 9));
				walls("scaffale_armeria", Math.min(8, size / 6));
				alone("manichino_giubbotto", room ? 2 : 1);
				f.hang("avviso_armeria", 2, (i, d) -> 2);
				f.hang("orologio_parete", 2, (i, d) -> 1);
				seats();
				plant();
			}
			case FESTA -> {
				// what anybody may have is on the shelves; what wants an age and a season is behind the glass, at the back of the counter
				Piece[] c = counter(new String[] {"cassa_bar", "banco_festa", "banco_festa"}, "vetrina_botti", 2, room ? 5 : 3);
				on(c, 1, "espositore_stelline");
				walls("scaffale_festa", Math.min(7, size / 7));
				alone("palloncini_grappolo", room ? 3 : 2);
				alone("cesta_coriandoli", 2);
				f.hang("cartello_botti", 2, (i, d) -> 2);
				f.hang("festone_carta", 2, (i, d) -> 1);
				f.hang("orologio_parete", 2, (i, d) -> 1);
			}
			case ANTIRACKET -> {
				// a table to listen at, before the desk where a complaint is written
				Piece table = f.table("tavolo_fiori", "sedia_moderna", 4);
				for (int n = table == null ? f.pieces.size() : f.pieces.indexOf(table) + 1; n < f.pieces.size(); n++) {
					customer(f.pieces.get(n).cell(), f.pieces.get(n).facing(), true);
				}
				office(1);
				seats();
				f.hang("manifesto_comitato", 2, (i, d) -> 2 + (f.away(i) < 5 ? 1 : 0));
				f.hang("manifesto_comitato", 2, (i, d) -> 1);
				f.hang("bacheca", 2, (i, d) -> 1);
				alone("schedario", 2);
				plant();
			}
			case FLOWERS -> {
				counter(new String[] {"cassa_bar", "bancone_bar"}, null, 2, 2);
				for (int k = 0; k < Math.min(10, size / 3); k++) {
					f.place(k % 3 == 0 ? "pianta_salotto" : "vaso_gerani", k % 2 == 0, (i, d) -> 2 + (f.lit(i) ? 1 : 0));
				}
				alone("fiori_chiesa", 3);
			}
			default -> {
				counter(new String[] {"cassa_bar", "bancone_bar"}, null, 2, 2);
				String[] goods = {"scaffale_alimentari", "scaffale_scarpe", "libreria_bianco"};
				walls(goods[f.taste(23, 3)], Math.min(8, size / 6));
				alone("vetrinetta_gioielli", 1);
				alone("scatoloni", 2);
				f.place("tavolo_libri", false, (i, d) -> d == 0 && size >= 16 ? 1 : -1);
				picture();
			}
		}
		if (in.posts.isEmpty() && (trade == Trade.ANTIRACKET || trade.given())) {
			helper();
		}
	}

	/** Where there was no room for a desk somebody is there all the same: on a free column some steps from the door, looking at who comes in. */
	private void helper() {
		int best = -1, door = f.s.entry >= 0 ? f.s.entry : f.s.cells[0];
		for (int i : f.s.cells) {
			if (f.free(i) && (best < 0 || Math.abs(f.away(i) - 3) < Math.abs(f.away(best) - 3))) {
				best = i;
			}
		}
		if (best >= 0) {
			int dx = door % p.w - best % p.w, dz = door / p.w - best / p.w;
			f.hold(best);
			post(best, Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0);
		}
	}

	/** Some tables with four chairs each, and whoever sits at them. */
	private void group(String table, String chair, int many) {
		for (int k = 0; k < many; k++) {
			Piece t = f.table(table, chair, 4);
			if (t == null) {
				return;
			}
			for (int n = f.pieces.indexOf(t) + 1; n < f.pieces.size(); n++) {
				customer(f.pieces.get(n).cell(), f.pieces.get(n).facing(), true);
			}
		}
	}

	/** The billiard table: three wide and two deep, and a free column all round. */
	private void billiards() {
		f.place("biliardo", false, (i, d) -> {
			int right = p.step[d + 1 & 3], ahead = p.step[d];
			for (int u = -1; u <= 3; u++) {
				for (int v = -1; v <= 2; v++) {
					if (!f.clear(i + u * right + v * ahead)) {
						return -1;
					}
				}
			}
			return 2 + f.away(i) * 0.1;
		});
	}

	/** The pensioners' club: the billiard table where there is room to walk round it, the card tables, coffee and the television. */
	private void club() {
		int size = f.s.size();
		if (size >= 34) {
			billiards();
		}
		Piece[] c = atWall(new String[] {"cassa_bar", "bancone_bar"});
		on(c, 1, "macchina_caffe_leva");
		for (int k = 0; k < Math.min(5, size / 12 + 1); k++) {
			Piece table = f.table("tavolo_carte", "sedia_impagliata", 4);
			if (table == null) {
				break;
			}
			for (int n = f.pieces.indexOf(table) + 1; n < f.pieces.size(); n++) {
				customer(f.pieces.get(n).cell(), f.pieces.get(n).facing(), true);
			}
		}
		if (f.left() >= 6) {
			f.place("televisore", true, (i, d) -> 1 + f.corner(i, d));
		}
		f.hang("orologio_parete", 2, (i, d) -> 1);
		f.hang("bacheca", 2, (i, d) -> 1);
		picture();
		picture();
	}

	/** Shelves back to back in the middle of a large shop, with a way round each; in a supermarket whole rows of them. */
	private void aisles(String shelf) {
		if (f.s.size() >= 90) {
			f.racks(shelf, 160);
			return;
		}
		for (int k = 0; k < 4 && f.left() >= 18; k++) {
			Piece one = f.place(shelf, false, (i, d) -> f.free(i - p.step[d]) && f.free(i - 2 * p.step[d]) && f.free(i + p.step[d]) ? 2 : -1);
			if (one == null) {
				return;
			}
			f.put(shelf, one.cell() - p.step[one.facing()], one.facing() + 2 & 3, false);
		}
	}

	/** The chairs before their mirrors, the customers who wait and talk. */
	private void barber() {
		int size = f.s.size();
		boolean kept = false;
		for (int k = 0; k < Math.min(6, size / 8 + 1); k++) {
			Piece mirror = f.place("specchiera_barbiere", true, (i, d) -> {
				int seat = i + p.step[d];
				return !f.free(seat) ? -1 : (f.free(seat + p.step[d]) ? 3 : 1) + (f.beside(i, d) ? -2 : 0.5);
			});
			if (mirror == null) {
				break;
			}
			if (f.seated(mirror, "poltrona_barbiere")) {
				int seat = mirror.cell() + p.step[mirror.facing()];
				customer(seat, mirror.facing() + 2 & 3, true);
				// the barber behind the chair, or beside it where the shop is narrow
				for (int turn : new int[] {0, 1, 3}) {
					int way = mirror.facing() + turn & 3, at = seat + p.step[way];
					if (!kept && f.free(at)) {
						f.hold(at);
						post(at, way + 2 & 3);
						kept = true;
					}
				}
			}
		}
		if (f.left() >= 6) {
			seats();
		}
		alone("cassa_bar", size >= 14 ? 1 : 0);
		f.hang("calendario", 2, (i, d) -> 1);
		f.hang("quadro_barca", 2, (i, d) -> 1);
	}

	/** A desk by the entrance with who welcomes behind it, the keys on the wall; against the wall where there is no room behind it. */
	private void reception(String hung) {
		Piece desk = f.place("banco_piantone", false, (i, d) -> {
			int behind = i - p.step[d], right = p.step[d + 1 & 3];
			return f.free(behind) && f.free(behind + right) && f.wall(behind, d + 2 & 3, 2) ? 4 - f.away(i) * 0.1 : -1;
		});
		if (desk != null) {
			int behind = desk.cell() - p.step[desk.facing()];
			f.hold(behind);
			post(behind, desk.facing());
			if (hung != null) {
				f.hangAt(hung, behind, desk.facing(), 2);
			}
			return;
		}
		Piece small = f.place("banco_piantone", true, (i, d) -> 3 - f.away(i) * 0.1);
		small = small == null ? f.place("bancone_bar", true, (i, d) -> 3 - f.away(i) * 0.1) : small;
		if (small != null) {
			int before = small.cell() + p.step[small.facing()];
			f.hold(before);
			post(before, small.facing());
			if (hung != null) {
				f.hang(hung, 2, (i, d) -> 1);
			}
		}
	}

	/** Where one queues: the windows in a row across the room, the clerks behind, the machine of the numbers by the door. */
	private void windows(boolean flags) {
		int size = f.s.size();
		for (int k = 0; k < Math.min(6, size / 14 + 1); k++) {
			Piece w = f.place("sportello", false, (i, d) -> {
				int right = p.step[d + 1 & 3], behind = i - p.step[d];
				return f.free(behind) && f.free(behind + right) ? 2 + f.away(i) * 0.15 + (f.beside(i, d) ? 2 : 0) : -1;
			});
			if (w == null) {
				break;
			}
			int behind = w.cell() - p.step[w.facing()];
			f.hold(behind);
			post(behind, w.facing());
			customer(w.cell() + p.step[w.facing()], w.facing() + 2 & 3, false);
		}
		if (in.posts.isEmpty()) {
			reception(null);
		}
		f.place("eliminacode", true, (i, d) -> 6 - f.away(i));
		seats();
		if (flags) {
			alone("bandiere_ufficio", 1);
			f.hang("bacheca", 2, (i, d) -> 1);
		} else if (in.trade == Trade.SPORTELLI) {
			f.hang("bacheca", 2, (i, d) -> 1);
		} else {
			f.place("bancomat", true, (i, d) -> 5 - f.away(i) * 0.5);
		}
		alone("schedario", 2);
		f.hang("orologio_parete", 2, (i, d) -> 1);
	}

	private void police() {
		Piece desk = f.place("banco_piantone", false, (i, d) -> {
			int right = p.step[d + 1 & 3], behind = i - p.step[d];
			return f.free(behind) && f.free(behind + right) ? 3 - Math.abs(f.away(i) - 4) * 0.3 : -1;
		});
		if (desk != null) {
			int behind = desk.cell() - p.step[desk.facing()];
			f.hold(behind);
			post(behind, desk.facing());
		}
		seats();
		office(1);
		alone("bandiere_ufficio", 1);
		alone("schedario", 3);
		f.hang("bacheca", 2, (i, d) -> 1);
	}

	/** Where a bench for three stands best against a wall, and which way it looks, with the whole room before it: {cell, way}; null where there is no room. */
	private int[] cattedra() {
		int best = -1, way = 0;
		double most = 0;
		for (int d = 0; d < 4; d++) {
			int right = p.step[d + 1 & 3], ahead = p.step[d];
			for (int i : f.s.cells) {
				boolean good = true;
				for (int k = -1; k <= 1 && good; k++) {
					int c = i + k * right;
					good = f.free(c) && f.free(c - ahead) && f.wall(c - ahead, d + 2 & 3, 2);
				}
				if (!good) {
					continue;
				}
				int deep = 0, one = 1, other = 1;
				while (deep < 16 && f.free(i + (deep + 1) * ahead)) {
					deep++;
				}
				while (f.free(i + (one + 1) * right)) {
					one++;
				}
				while (f.free(i - (other + 1) * right)) {
					other++;
				}
				double worth = deep * 1.5 - Math.abs(one - other) + Math.min(one + other, 8) * 0.5 + f.away(i) * 0.1;
				if (best < 0 || worth > most) {
					most = worth;
					best = i;
					way = d;
				}
			}
		}
		return best < 0 ? null : new int[] {best, way};
	}

	/**
	 * The room where the council of a town sits (phase 20 [PV-32]): who presides between two others on the bench, the flags beside it, the councillors at their desks in two wings, the public on its
	 * benches behind them.
	 */
	private void council() {
		int[] at = cattedra();
		if (at == null) {
			meeting();
			return;
		}
		int best = at[0], way = at[1], right = p.step[way + 1 & 3], ahead = p.step[way], facing = way + 2 & 3;
		for (int k = -1; k <= 1; k++) {
			Piece bench = f.put("banco_corte", best + k * right, way, false);
			if (bench != null && f.chair("sedia_ufficio", best + k * right - ahead, way)) {
				post(best + k * right - ahead, way);
			}
		}
		if (f.free(best + 3 * right - ahead)) {
			f.put("bandiere_ufficio", best + 3 * right - ahead, way, false);
		}
		int last = 1;
		for (int row = 3; row <= 7; row += 2) {
			for (int wide = 0; wide < 2; wide++) {
				for (int side : new int[] {-1, 1}) {
					// a desk is two wide, to its right as it looks
					int cell = best + side * (1 + 2 * wide + (side > 0 ? 1 : 0)) * right + row * ahead;
					if (cell < 0 || cell >= p.kind.length) {
						continue;
					}
					Piece desk = f.put("scrivania_noce", cell, facing, false);
					if (desk != null && f.chair("sedia_ufficio", desk.cell() + ahead, facing)) {
						customer(desk.cell() + ahead, facing, true);
						last = row;
					}
				}
			}
		}
		pews(best, ahead, right, facing, last + 3, 20);
		picture();
		f.hang("carta_geografica", 1, (i, d) -> 1);
	}

	/**
	 * The hall of a court: the judges on their bench under the words of the law, the witness before them, the two parties at their
	 * tables, the public on benches in rows with a way through the middle.
	 */
	private void court() {
		int[] at = cattedra();
		if (at == null) {
			office(1);
			return;
		}
		int best = at[0], way = at[1];
		int right = p.step[way + 1 & 3], ahead = p.step[way], facing = way + 2 & 3;
		f.board("scritta_legge", best - right - ahead, way, f.rows >= 4 ? 3 : 2);
		for (int k = -1; k <= 1; k++) {
			Piece bench = f.put("banco_corte", best + k * right, way, false);
			if (bench != null && f.chair("sedia_ufficio", best + k * right - ahead, way)) {
				post(best + k * right - ahead, way);
			}
		}
		f.put("banco_testimone", best + 3 * ahead, facing, false);
		for (int side : new int[] {-1, 1}) {
			// a desk is two wide, to its right as it looks
			Piece desk = f.put("scrivania_noce", best + side * 3 * right + (side > 0 ? right : 0) + 4 * ahead, facing, false);
			if (desk != null) {
				f.chair("sedia_ufficio", desk.cell() + ahead, facing);
			}
		}
		pews(best, ahead, right, facing, 7, 16);
		alone("bandiere_ufficio", 1);
	}

	/** Benches in rows turned to something, a way through the middle, as wide and as deep as the room. */
	private void pews(int from, int ahead, int right, int facing, int first, int last) {
		for (int row = first; row <= last; row += 2) {
			for (int wide = 0; wide < 3; wide++) {
				for (int side : new int[] {-1, 1}) {
					int cell = from + row * ahead + side * (1 + 2 * wide + (side > 0 ? 1 : 0)) * right;
					if (cell < 0 || cell >= p.kind.length) {
						continue;
					}
					sit(f.put("banco_chiesa", cell, facing, false));
				}
			}
		}
	}

	// ------------------------------------------------------------------ the rooms behind, and the offices

	private void back(Trade trade) {
		int size = f.s.size();
		switch (trade) {
			case RESTAURANT, TAKEAWAY, BAR, GELATERIA, PASTRY -> {
				int[] run = f.run(2, 6);
				for (int k = 0; run != null && k < run[2]; k++) {
					String id = k == 1 ? "cucina_lavello_bianca" : k % 2 == 0 ? "cucina_fornelli_bianca" : "cucina_piano_bianca";
					Piece piece = f.put(id, run[0] + k * p.step[run[1] + 1 & 3], run[1], true);
					if (piece != null && trade == Trade.RESTAURANT && k >= 3 && k % 2 == 1) {
						f.on(piece, 0, k == 3 ? "cuscusiera" : "mafaradda", piece.facing());
					}
				}
				alone("frigorifero", size >= 12 ? 2 : 1);
				walls("dispensa", Math.min(4, size / 6));
				alone("scatoloni", 2);
			}
			case BAKERY -> {
				f.place("forno_pane", true, (i, d) -> 2 + f.away(i) * 0.1);
				alone("tavolo_noce", 1);
				walls("dispensa", Math.min(3, size / 6));
				alone("cesta_pane", 2);
				alone("cassa_legno", 2);
			}
			case PHARMACY, CLINIC -> {
				walls("scaffale_farmacia", Math.min(8, size / 4));
				alone("scatoloni", 2);
			}
			case OFFICE, COUNTERS, TOWNHALL, POLICE, COURT, SPORTELLI -> {
				if (trade == Trade.POLICE) {
					f.board("lavagna_indagini");
				}
				office(1);
				walls("schedario", Math.min(5, size / 5));
				alone("pila_pratiche", 2);
			}
			case HOTEL -> {
				walls("armadio_bianco", Math.min(4, size / 5));
				alone("lavatrice", 2);
				alone("scatoloni", 1);
			}
			default -> {
				walls("scaffale_attrezzi", Math.min(5, size / 5));
				alone("scatoloni", Math.min(4, size / 4));
				alone("cassa_legno", Math.min(3, size / 6));
			}
		}
	}

	/** Desks with who works behind them and a chair for who comes to ask. */
	private void office(int desks) {
		int size = f.s.size();
		for (int k = 0; k < Math.max(desks, Math.min(4, size / 14)); k++) {
			Piece desk = f.place("scrivania_ufficio", false, (i, d) -> {
				int right = p.step[d + 1 & 3], behind = i - p.step[d];
				return f.free(behind) && f.free(behind + right) ? 2 + (f.wall(behind, d + 2 & 3, 1) ? 2 : 0) + (f.lit(i) ? 0.5 : 0) : -1;
			});
			if (desk == null) {
				break;
			}
			int right = p.step[desk.facing() + 1 & 3], behind = desk.cell() + right - p.step[desk.facing()];
			if (f.chair("sedia_ufficio", behind, desk.facing())) {
				post(behind, desk.facing());
			}
			int before = desk.cell() + p.step[desk.facing()];
			if (f.chair("sedia_moderna", before, desk.facing() + 2 & 3)) {
				customer(before, desk.facing() + 2 & 3, true);
			}
		}
		if (in.trade == Trade.CLINIC || p.building() == BuildingKind.HOSPITAL) {
			f.place("lettino_medico", true, (i, d) -> 2 + f.corner(i, d));
			walls("scaffale_farmacia", 1);
		}
		alone("schedario", size >= 12 ? 2 : 1);
		if (f.left() >= 7) {
			f.place(f.pick(2) == 0 ? "libreria_castagno" : "fotocopiatrice", true, (i, d) -> 1 + f.corner(i, d));
		}
		if (f.left() >= 7 && f.pick(2) == 0) {
			f.place("pila_pratiche", true, (i, d) -> 1 + f.corner(i, d));
		}
		f.hang(f.pick(2) == 0 ? "carta_geografica" : "calendario", 2, (i, d) -> 1);
		if (!old && p.epoch != Epoch.VILLAGE && f.left() >= 5) {
			f.place("termosifone", true, (i, d) -> f.window(i, d + 2 & 3) ? 2 : -1);
		}
	}

	private void waiting() {
		for (int k = 0; k < Math.min(3, f.s.size() / 7 + 1); k++) {
			seats();
		}
		alone("distributore_acqua", 1);
		plant();
		f.hang("orologio_parete", 2, (i, d) -> 1);
		picture();
	}

	private void meeting() {
		f.table("tavolo_lungo", "sedia_ufficio", 6);
		if (f.s.size() >= 26) {
			f.table("tavolo_lungo", "sedia_ufficio", 6);
		}
		alone("bandiere_ufficio", 1);
		plant();
		f.hang("carta_geografica", 2, (i, d) -> 1);
		picture();
	}

	private void archive() {
		walls("schedario", Math.clamp(f.s.size() / 4, 2, 40));
		walls("libreria_castagno", Math.min(16, f.s.size() / 8));
		if (f.s.size() >= 40) {
			f.racks("schedario", 60);
		}
		alone("pila_pratiche", 2);
	}

	/** Desks in rows, all turned to the blackboard. */
	private void classroom() {
		// the wall of the blackboard: the one with the most columns, off the windows
		int best = -1, most = 0;
		for (int d = 0; d < 4; d++) {
			int n = 0;
			for (int i : f.s.cells) {
				n += f.wall(i, d, 2) ? 1 : 0;
			}
			if (n > most) {
				most = n;
				best = d;
			}
		}
		if (best < 0) {
			return;
		}
		int look = best;
		Piece desk = f.place("scrivania_castagno", false, (i, d) -> {
			int behind = i - p.step[d];
			return d == (look + 2 & 3) && f.free(behind) && f.wall(behind, look, 2) ? 3 - (f.corner(i, d)) : -1;
		});
		if (desk == null) {
			desk = f.place("scrivania_castagno", false, (i, d) -> f.free(i - p.step[d]) ? 1 + (d == (look + 2 & 3) ? 2 : 0) : -1);
		}
		if (desk == null) {
			office(1); // too little for a class: lessons for one
			return;
		}
		int teacher = desk.cell() + p.step[desk.facing() + 1 & 3] - p.step[desk.facing()];
		if (f.chair("sedia_impagliata", teacher, desk.facing())) {
			post(teacher, desk.facing());
		}
		if (!f.board("lavagna_scuola", desk.cell() - p.step[desk.facing()], desk.facing())) {
			f.board("lavagna_scuola");
		}
		int along = p.step[look + 1 & 3], row = p.step[look];
		for (int i : f.s.cells) {
			// every other column and every other row, so that one can walk between them
			int u = look % 2 == 0 ? i % p.w : i / p.w, v = look % 2 == 0 ? i / p.w : i % p.w;
			if (u % 2 == 0 && v % 2 == 0 && f.free(i) && f.free(i - row) && far(i, desk.cell()) > 2) {
				if (f.put("banco_scuola", i, look, false) != null) {
					customer(i, look, true);
				}
			}
		}
		alone("libreria_castagno", 1);
		f.hang("carta_geografica", 2, (i, d) -> 1);
		f.hang("orologio_parete", 2, (i, d) -> 1);
	}

	private int far(int a, int b) {
		return Math.max(Math.abs(a % p.w - b % p.w), Math.abs(a / p.w - b / p.w));
	}
}
