package it.trapanimafia.realestate.compra;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.Mortgage;
import it.trapanimafia.realestate.compra.Acquisto.Fase;
import it.trapanimafia.realestate.compra.Immobile.Difetto;
import it.trapanimafia.realestate.compra.Immobile.Documento;
import it.trapanimafia.realestate.compra.Immobile.Raggiro;
import it.trapanimafia.world.guide.Orari;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** The sheet of a home on the phone: what is advertised, what one has found out, and what can be done now (phase 21 [CI-2]). Nothing that is hidden is ever written here. Pure. */
public final class PaginaAcquisto {
	static final String K = "trapani_mafia.compra.";

	private PaginaAcquisto() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static String low(Enum<?> e) {
		return e.name().toLowerCase(Locale.ROOT);
	}

	/** "giovedì, 16:30". */
	static Component quando(double hours) {
		long day = (long) Math.floor(hours / 24);
		return t("quando", Component.translatable("trapani_mafia.compra.giorno." + CityCalendar.weekday(day)), Orari.clock(hours - day * 24));
	}

	/** Which comune a place is in: said by who knows the province; until then nobody does. */
	public static volatile java.util.function.BiFunction<Integer, Integer, String> dove = (x, z) -> null;

	/** In how many days, as one says it. */
	private static Component entro(double when, double now) {
		int days = (int) Math.ceil((when - now) / 24);
		return days <= 1 ? t("domani") : t("tra_giorni", days);
	}

	/** @param first whether it would be the first home of who buys */
	public static Pagina di(Acquisto a, double now, boolean first) {
		return di(a, now, first, null);
	}

	/** @param votes what is said of the agency that sells it, in stars, or null */
	public static Pagina di(Acquisto a, double now, boolean first, String votes) {
		Immobile h = a.immobile();
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(Component.literal(a.casa().label()));
		p.testo(t("riassunto", h.metri(), h.piano() == 0 ? t("terra") : t("piano", h.piano()), h.anno(), t("stato." + low(h.stato()))));
		p.piccolo(h.agenzia().isEmpty() ? t("da_privato", h.giorni()) : t("da_agenzia", h.agenzia(), h.giorni()));
		if (votes != null) {
			p.dato(t("voti_agenzia"), Component.literal(votes));
		}
		if ("trapani".equals(dove.apply(a.casa().x(), a.casa().z()))) {
			Quotazioni.Zona q = Quotazioni.zona(a.casa().x(), a.casa().z());
			p.piccolo(t("quotazione", t("zona." + q.id().toLowerCase(java.util.Locale.ROOT)), q.euro(), Quotazioni.CITTA, Quotazioni.ANNO));
		}
		p.dato(t("chiede"), Component.literal(Money.format(h.prezzo())));
		p.dato(t("al_metro"), Component.literal(Money.format(h.prezzo() / Math.max(1, h.metri()))));
		p.dato(t("classe"), Component.literal(String.valueOf(h.classe())));
		for (String sign : h.segnali()) {
			p.avviso(t("segnale." + sign));
		}
		p.riga();
		cosaSiSa(p, a, h, now);
		if (a.fase() == Fase.RAGGIRATO || a.fase() == Fase.DENUNCIATO) {
			raggirato(p, a, now);
			return p.pagina("compra");
		}
		if (a.smascherato(now) && a.fase() != Fase.PRELIMINARE) {
			p.male(t("smascherato." + low(h.raggiro())));
			p.tasto(t("tasto.segnala"), "compra:segnala");
			p.tasto(t("tasto.lascia"), "compra:lascia");
			return p.pagina("compra");
		}
		p.riga();
		switch (a.fase()) {
			case CERCA -> {
				if (a.offerte() > 0) {
					p.male(t("rifiutata", Money.format(a.offerta())));
				}
				offerte(p, h, h.prezzo() + 1);
			}
			case ATTESA -> p.testo(t("attesa", Money.format(a.offerta()), Orari.clock(a.risposta() % 24)));
			case RILANCIO -> {
				p.testo(t("rilancio", Money.format(a.offerta()), Money.format(a.prezzo())));
				p.tasto(t("tasto.accetta", Money.format(a.prezzo())), "compra:accetta");
				if (a.offerte() < 3) {
					offerte(p, h, a.prezzo());
				}
			}
			case ACCORDO -> {
				p.buono(t("accordo", Money.format(a.prezzo())));
				p.testo(t("preliminare", Money.format(Imposte.caparra(a.prezzo())), entro(a.limite(), now)));
				p.tasto(t("tasto.firma_trascritto", Money.format(a.firma(true))), "compra:firma_trascritto");
				p.piccolo(t("trascrivere"));
				p.tasto(t("tasto.firma", Money.format(a.firma(false))), "compra:firma");
			}
			default -> preliminare(p, a, h, now, first);
		}
		p.riga();
		p.tasto(t(a.caparra() > 0 ? "tasto.rinuncia" : "tasto.lascia"), "compra:lascia");
		return p.pagina("compra");
	}

	private static void cosaSiSa(Pagina.Penna p, Acquisto a, Immobile h, double now) {
		p.titolo(t("cosa_si_sa"));
		boolean aperta = a.fase() != Fase.RAGGIRATO && a.fase() != Fase.DENUNCIATO && !a.smascherato(now); // whether there is still something to find out
		if (a.vista()) {
			p.buono(t("vista"));
			if (h.visibili().isEmpty()) {
				p.piccolo(t("vista.niente"));
			}
		} else if (a.visita() > 0) {
			p.testo(t("appuntamento", quando(a.visita())));
			p.piccolo(t("appuntamento.dove"));
		} else if (aperta) {
			p.testo(t("non_vista"));
			p.tasto(t("tasto.visita"), "compra:visita");
		}
		for (Documento paper : Documento.values()) {
			String name = low(paper);
			if (a.ha(paper, now)) {
				List<Difetto> found = h.mostra(paper);
				boolean trick = h.raggiro().carta == paper;
				p.dato(t("carta." + name), t(found.isEmpty() && !trick ? "carta.pulita" : "carta.macchiata"));
			} else if (a.carte().containsKey(paper.name())) {
				p.dato(t("carta." + name), entro(a.carte().get(paper.name()), now));
			} else if (aperta) {
				p.tasto(t("tasto.carta", t("carta." + name), Money.format(paper.costo)), "compra:carta:" + paper.name());
			}
		}
		for (Difetto d : a.noti(now)) {
			p.male(t("difetto." + low(d)));
		}
	}

	/** What one may offer, under a price. */
	private static void offerte(Pagina.Penna p, Immobile h, long under) {
		p.titolo(t("quanto_offri"));
		for (int pct : Trattativa.OFFERTE) {
			if (offerta(h, pct) < under) {
				p.tasto(t("tasto.offri", Money.format(offerta(h, pct)), pct), "compra:offri:" + pct);
			}
		}
	}

	/** An offer of so many hundredths of the price. */
	static long offerta(Immobile h, int pct) {
		return Math.round(h.prezzo() * pct / 100.0 / 100) * 100;
	}

	private static void preliminare(Pagina.Penna p, Acquisto a, Immobile h, double now, boolean first) {
		p.buono(t(a.trascritto() ? "firmato_trascritto" : "firmato", Money.format(a.caparra())));
		p.testo(t("rogito", entro(a.limite(), now)));
		Imposte.Conto c = Imposte.di(a.prezzo(), first, !h.agenzia().isEmpty());
		p.dato(t("conto.resto"), Component.literal(Money.format(a.prezzo() - a.caparra())));
		p.dato(t(first ? "conto.registro_prima" : "conto.registro"), Component.literal(Money.format(c.registro())));
		p.dato(t("conto.fisse"), Component.literal(Money.format(c.fisse())));
		p.dato(t("conto.notaio"), Component.literal(Money.format(c.notaio())));
		if (c.agenzia() > 0) {
			p.dato(t("conto.agenzia"), Component.literal(Money.format(c.agenzia())));
		}
		if (a.noti(now).contains(Difetto.VERANDA)) {
			p.dato(t("conto.sanatoria"), Component.literal(Money.format(h.sanatoria())));
		}
		p.tasto(t("tasto.rogito"), "compra:rogito");
		if (a.perizia() == 0) {
			p.tasto(t("tasto.mutuo"), "compra:mutuo");
		} else if (!a.periziata(now)) {
			p.testo(t("perizia_attesa", entro(a.perizia(), now)));
		} else if (!a.finanziabile()) {
			p.male(t("perizia_no"));
		} else {
			Mortgage.Terms terms = a.mutuo();
			p.testo(t("perizia", Money.format(h.perizia()), Money.format(a.prezzo() - terms.downCents()), Money.format(terms.instalmentCents()), Mortgage.DAYS));
			p.tasto(t("tasto.rogito_mutuo"), "compra:rogito_mutuo");
		}
	}

	private static void raggirato(Pagina.Penna p, Acquisto a, double now) {
		Raggiro r = a.immobile().raggiro();
		if (a.fase() == Fase.RAGGIRATO) {
			p.male(t("raggirato." + low(r), Money.format(a.caparra())));
			p.testo(t("raggirato.che_fare"));
			p.tasto(t("tasto.denuncia"), "compra:denuncia");
		} else {
			p.testo(t("denunciato", entro(a.denuncia(), now)));
		}
	}
}
