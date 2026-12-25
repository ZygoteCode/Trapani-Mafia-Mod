package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Filiera;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.prevenzione.Divieto;
import it.trapanimafia.provincia.prevenzione.Pulizia;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The pages of the land (phase 25 [IT-9 to IT-18]): the list of a town, the sheet of a piece of land, the farm one works. Pure. */
public final class PaginaTerre {
	static final String K = "trapani_mafia.podere.";

	private PaginaTerre() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	public static Component nome(Particella p) {
		return t("nome." + p.coltura().id(), numero(p.mq()), Comuni.of(p.comune()).nome());
	}

	public static String numero(long n) {
		return String.format(Locale.ITALY, "%,d", n);
	}

	private static Component perc(double v) {
		return Component.literal(Math.round(v) + "%");
	}

	/** What there is in a town: one's own first. @param taken the farms that somebody has, by their name */
	static Pagina lista(String town, Map<String, Podere> taken, String who, Affare deal, long day) {
		Pagina.Penna w = new Pagina.Penna();
		List<Podere> mine = taken.values().stream().filter(o -> o.chi.equals(who)).toList();
		if (!mine.isEmpty()) {
			w.titolo(t("miei"));
			mine.forEach(o -> w.tasto(nome(o.dove()), "terre:apri:" + o.id));
			w.riga();
		}
		if (deal != null) {
			w.avviso(t("in_corso", nome(Particella.di(deal.id))));
			w.tasto(t("tasto.vedi"), "terre:apri:" + deal.id);
			w.riga();
		}
		w.titolo(t("lista", Comuni.of(town).nome()));
		List<Particella> here = Particella.del(town);
		if (here.isEmpty()) {
			w.testo(t("nessuna"));
		} else {
			w.disegno(Mappale.paese(Comuni.of(town), here, taken, who, "terre:apri:"));
			w.piccolo(t("mappa_legenda"));
		}
		for (Particella p : here) {
			Podere o = taken.get(p.id());
			if (o != null && o.chi.equals(who)) {
				continue;
			}
			w.testo(nome(p));
			if (o != null) {
				w.piccolo(t("presa"));
				continue;
			}
			switch (p.come()) {
				case VENDITA -> w.dato(t("come.vendita"), Component.literal(Money.format(p.valore(day))));
				case AFFITTO -> w.dato(t("come.affitto"), t("canone", Money.format(p.canone(day))));
				case BANDO -> w.dato(t("come.bando"), t("gratis"));
			}
			w.tasto(t("tasto.scheda"), "terre:apri:" + p.id());
		}
		w.piccolo(t("catasto"));
		return w.pagina("terre");
	}

	/** @param o the farm, or null when it is free; {@code deal} what one is after, or null; {@code notary} where one signs */
	static Pagina scheda(Particella p, Podere o, Affare deal, boolean mine, boolean full, boolean farmer, int[] notary, long day, double hour) {
		return scheda(p, o, deal, mine, full, farmer, notary, day, hour, null, null);
	}

	/** @param burnt the fire that has been over it, as the register of the comune has it, or null; {@code map} the extract of the land register, or null while the map is not there */
	static Pagina scheda(Particella p, Podere o, Affare deal, boolean mine, boolean full, boolean farmer, int[] notary, long day, double hour, it.trapanimafia.provincia.fuoco.Catasto.Area burnt, Disegno map) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(nome(p));
		w.piccolo(t("dati", p.foglio(), p.mappale(), p.strada()));
		if (map != null) {
			w.disegno(map);
		}
		w.dato(t("varieta"), t("varieta." + p.varieta().id()));
		if (burnt != null) { // whoever sells it must say so, or the deed is void
			w.avviso(t("bruciata", burnt.restano(it.trapanimafia.provincia.fuoco.Catasto.USO, day), Math.max(1, burnt.restano(it.trapanimafia.provincia.fuoco.Catasto.COSTRUIRE, day))));
		}
		if (mine) {
			gestione(w, p, o, day, hour);
		} else if (o != null) {
			w.testo(t(o.titolo.equals(Podere.VICINO) ? "del_vicino" : "di_altri", o.nome));
		} else if (deal != null && deal.id.equals(p.id())) {
			trattativa(w, p, deal, farmer, notary, day);
		} else {
			offerta(w, p, deal, full, day);
		}
		w.riga();
		w.tasto(t("tasto.portami"), "podere:portami");
		w.tasto(t("tasto.lista"), "podere:lista");
		return w.pagina("podere");
	}

	/** How the price of this kind of land has gone in the town. */
	private static void andamento(Pagina.Penna w, Particella p, long day) {
		double[] years = PrezzoTerra.anni(p.coltura(), p.comune(), day, 8);
		w.piccolo(t("andamento", Comuni.of(p.comune()).nome()));
		w.disegno(Mappale.andamento(years, 0xB3271E));
		double last = years[years.length - 1] / years[years.length - 2] - 1;
		w.piccolo(t(last > 0.02 ? "andamento.sale" : last < -0.02 ? "andamento.scende" : "andamento.fermo", Math.round(Math.abs(last) * 100)));
	}

	private static void offerta(Pagina.Penna w, Particella p, Affare deal, boolean full, long day) {
		w.testo(t("descrive." + p.coltura().id()));
		w.dato(t("resa"), t("chili", numero(Math.round(p.mq() / 10_000.0 * p.coltura().resa / 100) * 100)));
		boolean may = deal == null && !full;
		switch (p.come()) {
			case VENDITA -> {
				w.dato(t("prezzo"), Component.literal(Money.format(p.valore(day))));
				andamento(w, p, day);
				w.testo(t("prelazione", (int) Coltura.numero("prelazione_giorni")));
				if (may) {
					w.tasto(t("tasto.proponi", Money.format(Affare.compra(p, "", day).caparra)), "podere:proponi");
				}
			}
			case AFFITTO -> {
				w.dato(t("canone_anno"), Component.literal(Money.format(p.canone(day))));
				w.testo(t(p.coltura() == Coltura.AGRUMI ? "affitto_giardino" : "affitto_come"));
				if (may) {
					w.tasto(t("tasto.affitta", Money.format(p.canone(day))), "podere:affitta");
				}
			}
			case BANDO -> {
				w.testo(t("bando_come", Affare.GRADUATORIA));
				if (may) {
					for (String plan : Affare.PIANI) {
						w.testo(t("piano." + plan));
						w.tasto(t("tasto.piano." + plan), "podere:bando:" + plan);
					}
				}
			}
		}
		if (full) {
			w.avviso(t("troppi", Terreni.MASSIMO));
		} else if (deal != null) {
			w.avviso(t("uno_alla_volta"));
		}
	}

	private static void trattativa(Pagina.Penna w, Particella p, Affare deal, boolean farmer, int[] notary, long day) {
		if (deal.tipo.equals(Affare.BANDO) && deal.posto > 1) {
			w.male(t("perso", deal.posto, deal.punti, deal.rivali()[0]));
			if (deal.riesame >= 0) {
				w.testo(t("riesame_attesa", giorni(Math.max(1, deal.riesame + Affare.RICORSO - day))));
			} else {
				w.testo(t("riesame_come", giorni(Math.max(1, deal.da + Affare.RICORSO + 1 - day))));
				w.tasto(t("tasto.riesame", Money.format(Tabella.cents("terra.riesame"))), "podere:riesame");
				w.tasto(t("tasto.rinuncia"), "podere:rinuncia");
			}
			return;
		}
		if (deal.tipo.equals(Affare.BANDO)) {
			w.testo(t("domanda", t("tasto.piano." + deal.piano), giorni(Math.max(1, deal.da + Affare.GRADUATORIA - day))));
			return;
		}
		if (!deal.libero) {
			w.testo(t("attesa_vicino", giorni(Math.max(1, deal.da + (long) Coltura.numero("prelazione_giorni") - day))));
			w.dato(t("caparra"), Component.literal(Money.format(deal.caparra)));
			return;
		}
		Affare.Conto c = deal.conto(farmer);
		w.buono(t("libera"));
		w.dato(t("resto"), Component.literal(Money.format(c.resto())));
		w.dato(t(farmer ? "registro_coltivatore" : "registro"), Component.literal(Money.format(c.registro())));
		w.dato(t("fisse"), Component.literal(Money.format(c.fisse())));
		w.dato(t("notaio"), Component.literal(Money.format(c.notaio())));
		w.dato(t("totale"), Component.literal(Money.format(c.totale())));
		if (notary == null) {
			w.testo(t("notaio_attesa"));
			return;
		}
		w.testo(t("dal_notaio", notary[0], notary[1], giorni(Math.max(0, deal.da + Affare.ROGITO - day))));
		w.tasto(t("tasto.rogito", Money.format(c.totale())), "podere:rogito");
	}

	public static Component giorni(long n) {
		return n == 1 ? t("giorno") : t("giorni", n);
	}

	private static void gestione(Pagina.Penna w, Particella p, Podere o, long day, double hour) {
		Coltura c = p.coltura();
		int month = Tempo.mese(day);
		Filiera f = Filiera.di(c.filiera);
		w.dato(t("titolo_di"), o.titolo.equals(Podere.PROPRIETA) ? t("titolo.proprieta") : t("titolo.fino", t("titolo." + o.titolo), giorni(Math.max(0, o.fino - day))));
		if (o.minaccia.richiesta >= 0) {
			w.male(t(o.minaccia.danno == 0 ? "minaccia" : "minaccia." + o.minaccia.che));
			w.piccolo(t("minaccia_nessuno_paga")).tasto(t("tasto.denuncia"), "podere:denuncia");
		} else if (day < o.minaccia.protetta) {
			w.buono(t("sorvegliato"));
		}
		w.dato(t("salute"), perc(o.salute));
		w.dato(t("acqua"), perc(o.acqua));
		w.dato(t("erba"), perc(o.erba));
		if (!o.malanno.isEmpty()) {
			w.male(t("malanno." + o.malanno));
			w.tasto(t("tasto.tratta", euro("trattamento_euro")), "podere:tratta");
		}
		if (o.erba > 60) {
			w.avviso(t("erba_alta"));
		}
		if (Divieto.vale(day) || Divieto.mancano(day) <= Pulizia.PRIMA) { // the summer: what the Comune asks of who has a field
			w.dato(t("fasce"), t(o.pulito || o.erba <= Pulizia.ERBA ? "fasce.si" : "fasce.no"));
		}
		if (o.erba >= 20) {
			w.tasto(t("tasto.fresa", euro("fresatura_euro")), "podere:fresa");
		}
		if (o.acqua < 20) {
			w.male(t("sete"));
		}
		w.riga();
		w.titolo(t("stagione"));
		if (o.siPota(month)) {
			w.testo(t("pota", o.potate, Podere.POTATE));
			w.tasto(t("tasto.potatore", euro("potatore_euro")), "podere:potatore");
		} else if (o.potate >= Podere.POTATE) {
			w.buono(t("potato"));
		} else {
			w.piccolo(t("pota_quando", Component.translatable("trapani_mafia.mese." + c.potaDa), Component.translatable("trapani_mafia.mese." + c.potaA)));
		}
		if (f.raccoglie(day) && o.attesi > 0) {
			w.testo(t("raccogli." + c.id(), numero(o.attesi)));
			if (c == Coltura.VITE) { // early it is fresher, late it is stronger
				w.piccolo(t(o.tardi(day) < 2 ? "matura.presto" : o.tardi(day) < 4 ? "matura.giusta" : "matura.tardi"));
			}
			if (o.squadra >= 0) {
				w.buono(t("squadra_arriva", o.squadra == day ? t("oggi") : giorni(o.squadra - day)));
			} else {
				w.testo(t("squadra", Podere.SQUADRA, numero((long) Podere.SQUADRA * c.aPersona)));
				w.tasto(t("tasto.squadra", Money.format(giornata())), "podere:squadra");
			}
		} else if (!f.raccoglie(day)) {
			w.piccolo(t("raccolta_quando." + c.id()));
		}
		if (o.cassette > 0) {
			w.dato(t("cassette"), t("chili", numero(o.cassette)));
			if (day > o.colte + 1) {
				w.avviso(t("aspettano"));
			}
			if (p.alCancello()) {
				w.tasto(t("tasto.grossista", Money.format(grossista(o, day))), "podere:grossista");
			} else if (c == Coltura.VITE) {
				w.tasto(t("tasto.cantina"), "podere:porta:vendi");
			} else {
				w.tasto(t("tasto.frantoio_vendi"), "podere:porta:vendi");
				w.tasto(t("tasto.frantoio_olio"), "podere:porta:olio");
			}
		}
		if (o.cassette > 0 && o.acconto > 0) {
			w.tasto(t("tasto.cooperativa", Money.format(alla(o, day)), Money.format(alla(o, day) * o.acconto / 100)), "podere:cooperativa");
		}
		if (c == Coltura.VITE) {
			w.tasto(t(o.cantina == null ? "tasto.cantina_apri" : "tasto.cantina_vedi"), "podere:cantina");
		}
		if (c == Coltura.OLIVO && !p.alCancello()) {
			w.tasto(t(o.frantoio == null ? "tasto.frantoio_apri" : "tasto.frantoio_vedi"), "podere:frantoio");
		}
		w.tasto(Component.translatable("trapani_mafia.campagna.tasto.banchetto"), "podere:banchetto");
		if (o.titolo.equals(Podere.PROPRIETA)) {
			w.tasto(Component.translatable("trapani_mafia.campagna.tasto.agriturismo"), "podere:agriturismo");
		}
		w.riga();
		w.titolo(t("acqua_titolo"));
		if (o.pozzo) {
			w.testo(t("pozzo_c_e", euro("corrente_pozzo_euro")));
		} else if (o.pozzoScavo >= 0) {
			w.testo(t("pozzo_scavo", giorni(Math.max(1, o.pozzoScavo + Podere.SCAVO - day))));
		} else if (o.pozzoChiesto < 0) {
			w.tasto(t("tasto.pozzo_chiedi"), "podere:pozzo");
		} else if (!o.autorizzato(day)) {
			w.testo(t("pozzo_attesa", giorni(o.pozzoChiesto + Podere.ISTRUTTORIA - day)));
		} else {
			w.tasto(t("tasto.pozzo_scava", euro("pozzo_euro")), "podere:pozzo");
		}
		if (o.consorzio) {
			w.testo(t("turno", Component.translatable("trapani_mafia.giorno." + o.turno()), CityCalendar.clock(o.turnoDalle()), CityCalendar.clock(o.turnoDalle() + 4)));
		} else {
			w.testo(t("consorzio"));
			w.tasto(t("tasto.consorzio", euro("consorzio_euro")), "podere:consorzio");
		}
		w.riga();
		if (o.titolo.equals(Podere.AFFITTO) && o.fino - day <= 7) {
			w.tasto(t("tasto.rinnova", Money.format(p.canone(day))), "podere:rinnova");
		}
		if (o.titolo.equals(Podere.PROPRIETA)) {
			andamento(w, p, day);
			w.tasto(t("tasto.vendi", Money.format(p.valore(day) * 9 / 10)), "podere:vendi");
		} else {
			w.tasto(t("tasto.lascia"), "podere:lascia");
		}
	}

	public static long cents(String name) {
		return Math.round(Coltura.numero(name) * 100);
	}

	private static String euro(String name) {
		return Money.format(cents(name));
	}

	static long giornata() {
		return Podere.SQUADRA * cents("giornata_euro");
	}

	/** What a wholesaler gives for the crates at the gate: a little under the market, but he comes for them. */
	/** What the cooperative writes down for what stands in the crates (phase 25 [IT-32]): as the winery or the mill would pay it, or the wholesaler where one takes nothing anywhere. */
	static long alla(Podere o, long day) {
		return o.dove().alCancello() ? grossista(o, day) : it.trapanimafia.provincia.Conferimento.Bolletta.mia(Filiera.di(o.coltura().filiera), day, o.cassette, o.qualita(day), o.dove().varieta().prezzo, 0).valore();
	}

	static long grossista(Podere o, long day) {
		return Math.round(o.cassette * Filiera.di(o.coltura().filiera).quota(day) * o.dove().varieta().prezzo * 0.88 * (0.7 + o.salute / 330));
	}
}
