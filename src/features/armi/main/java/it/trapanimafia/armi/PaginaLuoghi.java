package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.Classifica.Gara;
import it.trapanimafia.armi.Vendita.Esito;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.ToIntFunction;

/** The sheets of the places (phase 29 [AR-12…AR-15]): the counter of the gunsmith and the register, the line and the sheet that comes back, the clays, the board of the races. Pure. */
final class PaginaLuoghi {
	private static final String K = "trapani_mafia.armi.";

	private PaginaLuoghi() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	// ------------------------------------------------------------------ the gunsmith's

	/** What is sold and what is not, to whom has these papers. {@code carried} how many boxes of a kind are in their pockets. */
	static Pagina armeria(String shop, Documenti d, long day, ToIntFunction<String> carried) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(shop)).testo(t("armeria.testo"));
		w.riga().avviso(t("armeria.licenza"));
		for (Arma a : Catalogo.tutte()) {
			if (a.inVendita()) {
				voce(w, Component.translatable(a.key()), a.id(), Vendita.arma(d, a, day));
			}
		}
		w.riga().avviso(t("armeria.scatole"));
		for (Catalogo.Scatola b : Catalogo.scatole()) {
			voce(w, Component.translatable("item.trapani_mafia." + b.id()), b.id(), Vendita.scatola(d, b.id(), carried.applyAsInt(b.id()), day));
		}
		voce(w, Component.translatable("item.trapani_mafia.caricatore_tiro"), "caricatore_tiro", Vendita.scatola(d, "scatola_tiro", 0, day));
		w.riga().avviso(t("armeria.per_tutti"));
		for (String one : Armerie.PER_TUTTI) {
			voce(w, t("armeria.cosa." + one), one, Esito.SI);
		}
		return w.piccolo(t("armeria.nota")).pagina("armeria");
	}

	private static void voce(Pagina.Penna w, Component name, String id, Esito how) {
		if (how == Esito.SI) {
			if (Armerie.PER_TUTTI.contains(id)) {
				w.tasto(t("armeria.breve", name, Money.format(Armerie.prezzo(id))), "armeria:compra/" + id);
			} else {
				w.dato(name, Component.literal(Money.format(Armerie.prezzo(id)))).tasto(t("armeria.compra"), "armeria:compra/" + id);
			}
		} else {
			w.dato(name, Component.literal(Money.format(Armerie.prezzo(id)))).piccolo(how.dice(id));
		}
	}

	/** The register as anybody may read it: what has gone out, on which day; whose name it is only the one who reads. */
	static Pagina registro(String shop, List<Vendita.Riga> lines, String reader, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("registro.titolo")).piccolo(Component.literal(shop));
		if (lines.isEmpty()) {
			w.testo(t("registro.vuoto"));
		}
		for (Vendita.Riga r : lines) {
			long ago = day - r.giorno();
			w.dato(Component.translatable("item.trapani_mafia." + r.cosa()), r.matricola() > 0 ? Component.literal(Carica.scritta(r.matricola())) : t("registro.colpi", r.quanti()));
			w.piccolo(t(r.chi().equals(reader) ? "registro.tua" : "registro.altri", ago == 0 ? t("registro.oggi") : t(ago == 1 ? "registro.ieri" : "registro.fa", ago)));
		}
		return w.pagina("armeria/registro");
	}

	// ------------------------------------------------------------------ the line

	static Pagina linea(Documenti d, Quaderno q, long day, boolean lent) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("linea.titolo")).testo(t("linea.testo"));
		if (q.fuori() == day) {
			return w.male(t("linea.oggi_no")).pagina("linea");
		}
		boolean card = d.ha(Documento.TESSERA, day), course = d.ha(Documento.MANEGGIO, day);
		if (!card || !course) {
			return w.avviso(t(card ? "linea.senza_corso" : "linea.senza_tessera")).pagina("linea");
		}
		if (lent) {
			w.buono(t("linea.hai")).tasto(t("linea.rendi"), "linea:rendi");
		}
		w.riga();
		for (String gun : List.of("carabina_tiro", "pistola_tiro")) {
			w.tasto(t("linea.noleggia", Component.translatable("item.trapani_mafia." + gun), Money.format(Dati.prezzo("linea"))), "linea:noleggia/" + gun);
			if (q.migliore(gun) > 0) {
				w.piccolo(t("linea.migliore", q.migliore(gun)));
			}
		}
		return w.piccolo(t("linea.nota", Linea.CARICATORI * Catalogo.CARICATORE)).pagina("linea");
	}

	/** The sheet that comes back. */
	static Pagina foglio(List<FoglioTiro.Colpo> shots, String gun, Quaderno q) {
		int points = FoglioTiro.punti(shots);
		Pagina.Penna w = new Pagina.Penna().titolo(t("foglio.titolo")).disegno(FoglioTiro.disegno(shots)).dato(t("foglio.punti"), Component.literal(points + "/100"));
		long tens = shots.stream().filter(c -> c.punti() == 10).count();
		if (tens > 0) {
			w.dato(t("foglio.dieci"), Component.literal(String.valueOf(tens)));
		}
		boolean best = points > 0 && points == q.migliore(gun) && q.fogli() > 1;
		(best ? w.buono(t("foglio.migliore")) : w.testo(t("foglio." + (points >= 85 ? "bene" : points >= 60 ? "discreto" : points >= 30 ? "cosi" : "male")))).dato(t("foglio.quanti"), Component.literal(String.valueOf(q.fogli())));
		return w.piccolo(t("foglio.nota")).pagina("linea/foglio");
	}

	// ------------------------------------------------------------------ the clays

	static Pagina ventobasso(Documenti d, Quaderno q, long day, boolean on) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("ventobasso.nome")).testo(t("ventobasso.testo")).dato(t("sezione.orari"), t("ventobasso.orari"));
		if (q.migliore("piattelli") > 0) {
			w.dato(t("ventobasso.migliore"), Component.literal(q.migliore("piattelli") + "/25")).dato(t("ventobasso.categoria"), t("ventobasso.categoria." + Classifica.categoria(q.migliore("piattelli"))));
		}
		w.riga();
		if (on) {
			return w.testo(t("ventobasso.in_corso")).tasto(t("ventobasso.basta"), "piattelli:basta").pagina("piattelli");
		}
		if (!d.ha(Documento.PORTO_SPORTIVO, day) && !d.ha(Documento.PORTO_CACCIA, day)) {
			return w.avviso(t("ventobasso.senza")).pagina("piattelli");
		}
		return w.tasto(t("ventobasso.serie", Money.format(Dati.prezzo("piattelli"))), "piattelli:comincia").piccolo(t("ventobasso.nota")).pagina("piattelli");
	}

	/** The twenty-five of a series, plate by plate. */
	static Disegno griglia(List<Integer> hits) {
		Disegno d = new Disegno(92);
		d.pieno(0, 0, 180, 92, 0x1E2124).cornice(0, 0, 179, 91, 0x5E6266);
		for (int row = 0; row < Volo.PEDANE; row++) {
			int y = 12 + 17 * row, sum = 0;
			d.pieno(8, y - 6, 22, y + 7, 0xF2C530).scritta(15, y, String.valueOf(row + 1), 0x1E2124);
			for (int k = 0; k < Volo.PER_PEDANA; k++) {
				int n = row * Volo.PER_PEDANA + k, x = 42 + 22 * k;
				boolean shot = n < hits.size(), hit = shot && hits.get(n) == 1;
				sum += hit ? 1 : 0;
				if (hit) { // in pieces
					for (int[] p : new int[][] {{-6, -3}, {3, -5}, {-2, 1}, {5, 2}, {-5, 4}, {1, 5}}) {
						d.pieno(x + p[0], y + p[1], x + p[0] + 3, y + p[1] + 2, 0xF0883A);
					}
				} else {
					d.poligono(shot ? 0x5E6266 : 0x34383C, x - 8, y, x - 5, y - 4, x + 5, y - 4, x + 8, y, x + 6, y + 3, x - 6, y + 3);
				}
			}
			if (hits.size() > row * Volo.PER_PEDANA) {
				d.scritta(164, y, String.valueOf(sum), 0xF2C530);
			}
		}
		return d;
	}

	static Pagina serie(List<Integer> hits, Quaderno q) {
		int points = hits.stream().mapToInt(k -> k).sum();
		Pagina.Penna w = new Pagina.Penna().titolo(t("serie.titolo")).disegno(griglia(hits)).dato(t("serie.rotti"), Component.literal(points + "/25")).dato(t("ventobasso.categoria"), t("ventobasso.categoria." + Classifica.categoria(points)));
		return (points > 0 && points == q.migliore("piattelli") && q.serie() > 1 ? w.buono(t("foglio.migliore")) : w.testo(t("serie." + (points >= 21 ? "bene" : points >= 12 ? "cosi" : "male")))).pagina("piattelli/esito");
	}

	// ------------------------------------------------------------------ the races

	static Pagina classifica(Gara g, long day, boolean on, List<Classifica.Riga> all, String reader, Quaderno q) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("gara.titolo." + g.name().toLowerCase(java.util.Locale.ROOT)));
		if (day < 0 || all.isEmpty()) {
			return w.testo(t("gara.nessuna")).pagina("gara");
		}
		w.piccolo(on ? t("gara.in_corso") : it.trapanimafia.phone.Agenda.data(day));
		for (int k = 0; k < Math.min(10, all.size()); k++) {
			Classifica.Riga r = all.get(k);
			Component line = Component.literal((k + 1) + ". " + r.nome());
			w.dato(r.gioca() && r.nome().equals(reader) ? line.copy().withStyle(net.minecraft.ChatFormatting.BOLD) : line, Component.literal(String.valueOf(r.punti())), k == 0 ? 0xE2B93C : k == 1 ? 0xB8BEC2 : k == 2 ? 0xB5713C : 0x6E767B);
		}
		if (q.gare() > 0) {
			w.riga().dato(t("gara.fatte"), Component.literal(String.valueOf(q.gare()))).dato(t("gara.podi"), Component.literal(String.valueOf(q.podi())));
		}
		return w.piccolo(t("gara.nota")).pagina("gara");
	}

	/** One enters a race, or is told why not. */
	static Pagina iscrizione(Gara g, Documenti d, long day, boolean on, boolean done, boolean inside) {
		String which = g.name().toLowerCase(java.util.Locale.ROOT);
		Pagina.Penna w = new Pagina.Penna().titolo(t("gara.titolo." + which)).testo(t("gara.come." + which));
		if (!on) {
			return w.avviso(t("gara.quando." + which)).pagina("gara/iscrizione");
		}
		if (done || inside) {
			return w.buono(t(done ? "gara.gia" : "gara.dentro")).pagina("gara/iscrizione");
		}
		if (g == Gara.PIATTELLI) {
			return (d.ha(Documento.PORTO_SPORTIVO, day) || d.ha(Documento.PORTO_CACCIA, day) ? w.tasto(t("gara.iscrivi"), "gara:iscrive/piattelli") : w.avviso(t("ventobasso.senza"))).pagina("gara/iscrizione");
		}
		if (!d.ha(Documento.TESSERA, day) || !d.ha(Documento.MANEGGIO, day)) {
			return w.avviso(t(d.ha(Documento.TESSERA, day) ? "linea.senza_corso" : "linea.senza_tessera")).pagina("gara/iscrizione");
		}
		for (String gun : List.of("carabina_tiro", "pistola_tiro")) {
			w.tasto(t("gara.con", Component.translatable("item.trapani_mafia." + gun)), "gara:iscrive/carta/" + gun);
		}
		if (d.ha(Documento.PORTO_SPORTIVO, day)) {
			w.tasto(t("gara.mia"), "gara:iscrive/carta/mia");
		}
		return w.pagina("gara/iscrizione");
	}

	/** The notebook, on the phone. */
	static Pagina quaderno(Quaderno q) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("quaderno.titolo"));
		if (q.vuoto()) {
			return w.testo(t("quaderno.vuoto")).pagina("documenti/quaderno");
		}
		for (String gun : List.of("carabina_tiro", "pistola_tiro")) {
			if (q.migliore(gun) > 0) {
				w.dato(Component.translatable("item.trapani_mafia." + gun), Component.literal(q.migliore(gun) + "/100"));
			}
		}
		if (q.migliore("piattelli") > 0) {
			w.dato(t("quaderno.piattelli"), Component.literal(q.migliore("piattelli") + "/25")).dato(t("ventobasso.categoria"), t("ventobasso.categoria." + Classifica.categoria(q.migliore("piattelli"))));
		}
		w.riga().dato(t("foglio.quanti"), Component.literal(String.valueOf(q.fogli()))).dato(t("quaderno.serie"), Component.literal(String.valueOf(q.serie()))).dato(t("gara.fatte"), Component.literal(String.valueOf(q.gare()))).dato(t("gara.podi"), Component.literal(String.valueOf(q.podi())));
		if (q.note() > 0) {
			w.male(t(q.note() == 1 ? "quaderno.nota" : "quaderno.note", q.note()));
		}
		return w.piccolo(t("quaderno.fine")).pagina("documenti/quaderno");
	}
}
