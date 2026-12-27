package it.trapanimafia.armi;

import it.trapanimafia.armi.Calendario.Apertura;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The app of who goes hunting (phase 29 [AR-22, AR-24]): today and here, the calendar of the season, the map with what is forbidden, the card with its crosses. Pure. */
final class PaginaCaccia {
	private static final String K = "trapani_mafia.armi.caccia.";
	/** What each kind of ground is on the map. */
	private static final Map<Zone.Che, Integer> COLORI = new LinkedHashMap<>();

	static {
		COLORI.put(Zone.Che.LIBERA, 0x8FB55C);
		COLORI.put(Zone.Che.RISERVA, 0xC2453A);
		COLORI.put(Zone.Che.CASE, 0xE0A65A);
		COLORI.put(Zone.Che.STRADE, 0xC9C2B0);
		COLORI.put(Zone.Che.ABITATO, 0x8D8478);
		COLORI.put(Zone.Che.ACQUA, 0x6FA6C4);
		COLORI.put(Zone.Che.AMBITO, 0xA8605A);
	}

	private PaginaCaccia() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** An hour as one reads it: 5:24. */
	static String ora(double h) {
		int minutes = (int) Math.round(h * 60);
		return minutes / 60 + ":" + String.format(java.util.Locale.ROOT, "%02d", minutes % 60);
	}

	static Pagina spenta() {
		return new Pagina.Penna().titolo(t("titolo")).testo(t("spenta")).pagina("caccia");
	}

	private static Pagina.Penna tasti(Pagina.Penna w) {
		return w.riga().tasto(t("tasto.uscite"), "caccia:vai/mattina").tasto(t("tasto.associazioni"), "caccia:associazioni").tasto(t("tasto.calendario"), "caccia:vai/calendario").tasto(t("tasto.mappa"), "caccia:vai/mappa").tasto(t("tasto.tesserino"), "caccia:vai/tesserino").tasto(t("tasto.vigilanza"), "caccia:vai/vigilanza").tasto(t("tasto.manuale"), "caccia:manuale");
	}

	/** Today and here. {@code missing} is the end of the key of what is in the way, or nothing. */
	static Pagina oggi(Zone.Dove where, String missing, Tesserino card, Documenti d, Uscita u, long day, double hour, boolean suspended, Component above) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).piccolo(Agenda.data(day));
		if (missing.isEmpty()) {
			w.buono(t("si"));
		} else if (missing.startsWith("zona.")) {
			w.male(where.nome().isEmpty() ? Component.translatable("trapani_mafia.armi." + missing) : t("nome", Component.translatable("trapani_mafia.armi." + missing), where.nome()));
		} else {
			w.avviso(Component.translatable("trapani_mafia.armi." + missing));
		}
		if (u.fase() == Uscita.Fase.INVITO || u.giorno() == day && (u.fase() == Uscita.Fase.VIENE || u.fase().fuori())) {
			w.tasto(Component.translatable("trapani_mafia.armi.uscite.tasto." + (u.fase() == Uscita.Fase.INVITO ? "invito" : "oggi")), "caccia:vai/mattina");
		}
		if (above != null) {
			w.avviso(above); // what the helicopter has seen, as long as nobody has been there
		}
		w.dato(t("ambito"), where.ambito() == null ? t("nessuno") : Component.translatable(where.ambito().key()));
		boolean open = Calendario.giornata(day, suspended).si();
		if (open) {
			double[] h = Calendario.ore(null, day);
			w.dato(t("ore"), Component.literal(ora(h[0]) + " - " + ora(h[1])));
		}
		w.dato(t("settimana"), Component.literal(card.settimana(day) + "/" + Calendario.A_SETTIMANA));
		if (open && card.di(day) == null) {
			if (!d.ha(Documento.TESSERINO, day)) {
				w.piccolo(t("senza_tesserino"));
			} else if (card.puo(day)) {
				w.tasto(t("segna"), "caccia:segna");
			} else {
				w.piccolo(t("settimana_piena"));
			}
		} else if (card.di(day) != null) {
			w.dato(t("capi"), Component.literal(card.di(day).tutti() + "/" + Calendario.CAPI));
		}
		if (Calendario.stagione(day)) {
			w.riga().avviso(t("aperte"));
			int n = 0;
			for (String s : Calendario.specie()) {
				Apertura a = where.ambito() == null ? Calendario.di(s) : Calendario.di(s, where.ambito().id());
				Calendario.Perche why = Calendario.consentito(s, where.ambito(), day, 12, suspended);
				if (why != Calendario.Perche.SPECIE && why != Calendario.Perche.AMBITO && why != Calendario.Perche.SOSPESA) {
					int taken = card.di(day) == null ? 0 : card.di(day).capi().getOrDefault(s, 0);
					w.dato(Component.translatable(Fauna.di(s).key()), Fauna.di(s).stato() == Fauna.Stato.SQUADRA ? t("in_squadra") : Component.literal(taken + "/" + a.giorno()));
					n++;
				}
			}
			if (n == 0) {
				w.piccolo(t("niente"));
			}
		}
		return tasti(w).pagina("caccia");
	}

	/** The season as strips: a row for each species, a column for each day of the game. */
	static Pagina calendario(long day, boolean suspended) {
		List<String> all = Calendario.specie();
		int first = Calendario.DAL, days = Math.floorMod(Calendario.AL - Calendario.DAL, CityCalendar.CYCLE) + 1, left = 18, cell = (Disegno.LARGO - left - 2) / days, row = 11, top = 14;
		Disegno d = new Disegno(top + row * all.size() + 4);
		d.pieno(0, 0, Disegno.LARGO, d.alto, 0xF8F4E8);
		int month = -1;
		for (int k = 0; k < days; k++) {
			int c = Math.floorMod(first + k, CityCalendar.CYCLE), m = Calendario.mese(c), x = left + k * cell;
			if (m != month) {
				int run = 0;
				while (k + run < days && Calendario.mese(Math.floorMod(first + k + run, CityCalendar.CYCLE)) == m) {
					run++;
				}
				d.pieno(x, 0, x + run * cell - 1, 11, m % 2 == 0 ? 0xD9CFB4 : 0xE8E0CA).scritta(x + run * cell / 2, 6, String.valueOf(m), 0x4A4234);
				month = m;
			}
			if (CityCalendar.cycleDay(day) == c) {
				d.pieno(x, 12, x + cell - 1, d.alto - 2, 0xF1D9A0);
			}
		}
		for (int r = 0; r < all.size(); r++) {
			Apertura a = Calendario.di(all.get(r));
			boolean team = Fauna.di(all.get(r)).stato() == Fauna.Stato.SQUADRA;
			int y = top + r * row;
			d.scritta(left / 2, y + row / 2, String.valueOf(r + 1), 0x4A4234);
			for (int k = 0; k < days; k++) {
				int c = Math.floorMod(first + k, CityCalendar.CYCLE), x = left + k * cell;
				d.pieno(x, y + 2, x + cell - 1, y + row - 2, a.dentro(c) ? suspended ? 0xB9AE92 : team ? 0xC9A24A : 0x6E9A4E : 0xE6DFCB);
			}
		}
		Pagina.Penna w = new Pagina.Penna().titolo(t("calendario")).testo(t("calendario.testo")).disegno(d);
		for (int r = 0; r < all.size(); r++) {
			Apertura a = Calendario.di(all.get(r));
			w.dato(Component.literal(r + 1 + ". ").append(Component.translatable(Fauna.di(all.get(r)).key())), t(a.stagione() > 0 ? "limite.stagione" : "limite", a.giorno(), a.stagione()));
		}
		if (suspended) {
			w.male(t("perche.sospesa"));
		}
		return w.piccolo(t("calendario.nota")).tasto(t("tasto.indietro"), "caccia:vai/").pagina("caccia/calendario");
	}

	/** The numbers of the rows go on the drawing itself, where the names would not fit. */
	static Pagina mappa(Zone.Che[][] map, int cx, int cz, double px, double pz) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("mappa"));
		if (map == null) {
			return w.testo(t("mappa.arriva")).tasto(t("tasto.indietro"), "caccia:vai/").pagina("caccia/mappa");
		}
		int high = map.length, wide = map[0].length, cell = 3, x0 = (Disegno.LARGO - wide * cell) / 2;
		Disegno d = new Disegno(high * cell + 2);
		for (int j = 0; j < high; j++) {
			for (int i = 0; i < wide; ) {
				int run = i;
				while (run < wide && map[j][run] == map[j][i]) {
					run++;
				}
				d.pieno(x0 + i * cell, 1 + j * cell, x0 + run * cell, 1 + (j + 1) * cell, COLORI.get(map[j][i]));
				i = run;
			}
		}
		int mx = x0 + (int) Math.round(((px - cx) / Caccia.PASSO + wide / 2.0 + 0.5) * cell), my = 1 + (int) Math.round(((pz - cz) / Caccia.PASSO + high / 2.0 + 0.5) * cell);
		if (mx > x0 + 2 && mx < x0 + wide * cell - 3 && my > 3 && my < high * cell - 2) {
			d.pieno(mx - 3, my - 3, mx + 3, my + 3, 0xFFFFFF).pieno(mx - 2, my - 2, mx + 2, my + 2, 0x23262A);
		}
		w.disegno(d);
		COLORI.forEach((che, rgb) -> {
			if (java.util.Arrays.stream(map).flatMap(java.util.Arrays::stream).anyMatch(c -> c == che)) {
				w.dato(Component.translatable(che.key()), che == Zone.Che.LIBERA ? t("mappa.si") : t("mappa.no"), rgb);
			}
		});
		return w.piccolo(t("mappa.nota", Calendario.CASE, Calendario.STRADE)).tasto(t("tasto.indietro"), "caccia:vai/").pagina("caccia/mappa");
	}

	/** The card itself: its crosses, week by week, and what was taken. */
	static Pagina tesserino(Tesserino card, boolean good, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("tesserino")).testo(t(good ? "tesserino.testo" : "tesserino.manca"));
		if (good) {
			int days = Math.floorMod(Calendario.AL - Calendario.DAL, CityCalendar.CYCLE) + 1, cell = 16, x0 = (Disegno.LARGO - days * cell) / 2;
			long start = day - Math.floorMod(CityCalendar.cycleDay(day) - Calendario.DAL, CityCalendar.CYCLE);
			Disegno d = new Disegno(34);
			d.pieno(0, 0, Disegno.LARGO, 34, 0xE9EFDC).cornice(1, 1, Disegno.LARGO - 2, 32, 0x7C9464);
			for (int k = 0; k < days; k++) {
				long on = start + k;
				int x = x0 + k * cell;
				d.pieno(x + 1, 12, x + cell - 1, 28, on == day ? 0xF1D9A0 : 0xFBFBF4).scritta(x + cell / 2, 7, String.valueOf(Calendario.mese(CityCalendar.cycleDay(on))), 0x66735A);
				if (card.di(on) != null) {
					d.linea(0x2B4A86, x + 4, 13, x + cell - 5, 25).linea(0x2B4A86, x + cell - 5, 13, x + 4, 25);
				} else if (!Calendario.GIORNATE.contains(CityCalendar.weekday(on))) {
					d.pieno(x + 4, 18, x + cell - 4, 20, 0xC9C2B0);
				}
			}
			w.disegno(d);
		}
		if (card.uscite().isEmpty()) {
			w.piccolo(t("tesserino.vuoto"));
		}
		for (int k = card.uscite().size() - 1; k >= Math.max(0, card.uscite().size() - 8); k--) {
			Tesserino.Uscita u = card.uscite().get(k);
			w.dato(Agenda.data(u.giorno()), t(u.tutti() == 1 ? "tesserino.capo" : "tesserino.capi", u.tutti()));
			u.capi().forEach((s, n) -> w.piccolo(t("tesserino.voce", Component.translatable(Fauna.di(s).key()), n)));
		}
		return w.piccolo(t("tesserino.nota")).tasto(t("tasto.indietro"), "caccia:vai/").pagina("caccia/tesserino");
	}

	/** At the window of a town hall. */
	static Pagina rilascio(Documenti d, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("rilascio")).testo(t("rilascio.testo"));
		if (d.ha(Documento.TESSERINO, day)) {
			w.buono(t("rilascio.fatto"));
		} else {
			w.tasto(t("rilascio.ritira", Money.format(Dati.prezzo("tesserino"))), "caccia:ritira");
		}
		return w.piccolo(t("rilascio.nota")).pagina("caccia/rilascio");
	}
}
