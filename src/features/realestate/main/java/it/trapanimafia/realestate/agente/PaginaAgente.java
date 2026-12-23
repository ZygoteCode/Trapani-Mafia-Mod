package it.trapanimafia.realestate.agente;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.agente.Incarico.Cliente;
import it.trapanimafia.realestate.agente.Incarico.Voglia;
import it.trapanimafia.realestate.compra.Immobile;
import it.trapanimafia.realestate.compra.Immobile.Difetto;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.guide.Orari;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** The page of the estate agent on the phone (phase 21): the course, the examination, the home to be sold. Pure. */
public final class PaginaAgente {
	static final String K = "trapani_mafia.agente.";

	private PaginaAgente() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component comune(String key, Object... args) {
		return Component.translatable("trapani_mafia.compra." + key, args);
	}

	static Component quando(double hours) {
		long day = (long) Math.floor(hours / 24);
		return comune("quando", comune("giorno." + CityCalendar.weekday(day)), Orari.clock(hours - day * 24));
	}

	/** @param a null for who has not begun; {@code offers} the homes one may take on: a name for each */
	public static Pagina di(Agente a, String who, double now, List<Component> offers) {
		long day = (long) Math.floor(now / 24);
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(t("titolo"));
		if (a == null) {
			p.testo(t("presentazione", Esame.LEZIONI, Esame.DOMANDE));
			p.piccolo(t("presentazione.vero"));
			p.tasto(t("tasto.iscriviti", Money.format(Esame.CORSO)), "agente:iscriviti");
			return p.pagina("agente");
		}
		switch (a.stadio()) {
			case CORSO -> {
				p.testo(t("lezioni", a.lezioni(), Esame.LEZIONI));
				if (a.lezione(day)) {
					domanda(p, Esame.lezione(who, a.lezioni()));
				} else {
					p.piccolo(t("lezione_domani"));
				}
			}
			case ESAME -> {
				if (a.esame() != 0) {
					p.testo(t("esame_domanda", a.risposte() + 1, Esame.DOMANDE));
					domanda(p, Esame.domanda(who, a.esame(), a.risposte()));
				} else if (a.puoEsame(day)) {
					p.testo(t("esame", Esame.DOMANDE, Esame.SUFFICIENTE));
					p.tasto(t("tasto.esame", Money.format(Esame.TASSA)), "agente:esame");
				} else {
					p.testo(a.risposte() >= Esame.DOMANDE ? t("bocciato", a.giuste(), Esame.DOMANDE, a.ultima() - day + 1) : t("esame_domani"));
				}
			}
			case ABILITATO -> lavoro(p, a, now, offers);
		}
		return p.pagina("agente");
	}

	private static void domanda(Pagina.Penna p, int q) {
		p.titolo(t("domanda." + (q + 1)));
		for (int k = 1; k <= Esame.RISPOSTE; k++) {
			p.tasto(t("domanda." + (q + 1) + "." + k), "agente:risposta:" + k);
		}
	}

	private static void lavoro(Pagina.Penna p, Agente a, double now, List<Component> offers) {
		p.dato(t("vendute"), Component.literal(String.valueOf(a.vendute())));
		p.dato(t("provvigioni"), Component.literal(Money.format(a.guadagnato())));
		int s = a.stima();
		p.dato(t("stima"), t(s >= 75 ? "stima.ottima" : s >= 50 ? "stima.buona" : s >= 30 ? "stima.cosi" : "stima.pessima"));
		p.riga();
		Incarico k = a.incarico();
		if (k == null) {
			p.titolo(t("incarichi"));
			if (offers.isEmpty()) {
				p.piccolo(t("incarichi.niente"));
			}
			for (int n = 0; n < offers.size(); n++) {
				p.tasto(t("tasto.prendi", offers.get(n)), "agente:prendi:" + n);
			}
			return;
		}
		Immobile h = k.immobile();
		p.titolo(Component.literal(k.casa().label()));
		p.piccolo(t("entro", Math.max(0, k.preso() + Incarico.DURATA - (long) Math.floor(now / 24))));
		if (k.fase() == Incarico.Fase.SOPRALLUOGO) {
			p.testo(t("sopralluogo"));
			p.tasto(t("tasto.restituisci"), "agente:restituisci");
			return;
		}
		p.testo(comune("riassunto", h.metri(), h.piano() == 0 ? comune("terra") : comune("piano", h.piano()), h.anno(), comune("stato." + h.stato().name().toLowerCase(Locale.ROOT))));
		p.dato(comune("classe"), Component.literal(String.valueOf(h.classe())));
		for (Difetto d : h.visibili()) {
			p.avviso(comune("difetto." + d.name().toLowerCase(Locale.ROOT)));
		}
		switch (k.fase()) {
			case STIMA -> {
				p.titolo(t("quanto"));
				p.piccolo(t("quanto.metro", Money.format(Math.round(k.casa().base() / (double) k.casa().metri() / 100) * 100)));
				List<Long> prices = k.prezzi();
				for (int n = 0; n < prices.size(); n++) {
					p.tasto(Component.literal(Money.format(prices.get(n))), "agente:stima:" + n);
				}
			}
			case CLIENTE -> {
				p.dato(t("in_vendita_a"), Component.literal(Money.format(k.stima())));
				p.titolo(t("a_chi"));
				List<Cliente> all = k.clienti();
				boolean faults = !h.visibili().isEmpty();
				for (int n = 0; n < all.size(); n++) {
					Cliente c = all.get(n);
					p.titolo(t("cliente." + (c.nome() + 1)));
					p.testo(voglie(c));
					p.dato(t("budget"), Component.literal(Money.format(c.budget())));
					p.tasto(t(faults ? "tasto.mostra_sincero" : "tasto.mostra"), "agente:mostra:" + n + ":1");
					if (faults) {
						p.tasto(t("tasto.mostra_zitto"), "agente:mostra:" + n + ":0");
					}
				}
			}
			default -> p.testo(t("visita", t("cliente." + (k.clienti().get(k.cliente()).nome() + 1)), quando(k.visita())));
		}
		p.tasto(t("tasto.restituisci"), "agente:restituisci");
	}

	private static Component voglie(Cliente c) {
		Voglia a = c.prima(), b = c.seconda();
		return a == b ? t("voglia", t("voglia." + a.key())) : t("voglie", t("voglia." + a.key()), t("voglia." + b.key()));
	}
}
