package it.trapanimafia.realestate.uso;

import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** The pages of the owner on the phone (phase 21): what a home can be used for, the tenant and what to do with them, the guests, the sale. Pure. */
public final class PaginaUso {
	static final String K = "trapani_mafia.uso.";

	private PaginaUso() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component eur(long cents) {
		return Component.literal(Money.format(cents));
	}

	/** All that a page is written from. {@code scelto} the contract one is choosing a tenant for, or null; {@code trend} how the prices of the area have moved, in hundredths. */
	public record Dati(String label, long today, long rent, long worth, int trend, Uso uso, Contratto scelto, List<Inquilino> candidati) {
	}

	public static Pagina di(Dati d) {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(Component.literal(d.label));
		p.dato(t("vale"), eur(d.worth));
		p.piccolo(t(d.trend > 0 ? "salgono" : d.trend < 0 ? "scendono" : "fermi", Math.abs(d.trend)));
		p.riga();
		if (d.uso.vendita() != null) {
			vendita(p, d, d.uso.vendita());
		}
		if (d.uso.affitto() != null) {
			affitto(p, d, d.uso.affitto());
		} else if (d.uso.vacanze() != null) {
			vacanze(p, d, d.uso.vacanze());
		} else if (d.scelto != null) {
			candidati(p, d);
		} else {
			scelte(p, d);
		}
		p.riga();
		p.tasto(Component.translatable("trapani_mafia.abitare.tasto.torna"), "uso:torna");
		return p.pagina("uso");
	}

	private static void scelte(Pagina.Penna p, Dati d) {
		p.titolo(t("affittare"));
		for (Contratto c : Contratto.values()) {
			long rent = c.chiede(d.rent);
			p.tasto(t("tasto.contratto", t("contratto." + c.key()), Money.format(rent)), "uso:contratto:" + c.name());
			p.piccolo(t("contratto." + c.key() + ".che", c.giorni, c.cedolare));
		}
		p.titolo(t("vacanze"));
		p.piccolo(t("vacanze.che", Money.format(CasaVacanze.notte(d.rent, d.today))));
		p.tasto(t("tasto.vacanze_cin", Money.format(CasaVacanze.COSTO_SICUREZZA)), "uso:vacanze");
		p.tasto(t("tasto.vacanze_senza"), "uso:vacanze_senza");
		if (d.uso.vendita() == null) {
			p.titolo(t("vendere"));
			for (int pct : InVendita.PREZZI) {
				long asks = InVendita.nuova(false, pct, 0).chiede(d.worth);
				p.tasto(t("tasto.vendi_agenzia", Money.format(asks), InVendita.PROVVIGIONE), "uso:vendi:1:" + pct);
				p.tasto(t("tasto.vendi_solo", Money.format(asks)), "uso:vendi:0:" + pct);
			}
		}
	}

	private static void candidati(Pagina.Penna p, Dati d) {
		p.titolo(t("chi_risponde", t("contratto." + d.scelto.key())));
		long rent = d.scelto.chiede(d.rent);
		for (int k = 0; k < d.candidati.size(); k++) {
			Inquilino q = d.candidati.get(k);
			p.titolo(Component.literal(q.nome()));
			p.testo(t("candidato", t("lavoro." + q.lavoro()), t(q.persone() == 1 ? "persona" : "persone", q.persone())));
			p.dato(t("guadagna"), t("al_giorno", Money.format(q.guadagna())));
			p.dato(t("canone"), t("al_giorno", Money.format(rent)));
			p.piccolo(t("referenze." + q.referenze()));
			p.tasto(t("tasto.scegli", q.nome()), "uso:scegli:" + d.scelto.name() + ":" + k);
		}
		p.tasto(t("tasto.altri"), "uso:contratto:");
	}

	private static void affitto(Pagina.Penna p, Dati d, Locazione l) {
		p.titolo(t("inquilino", l.chi().nome()));
		p.testo(t("candidato", t("lavoro." + l.chi().lavoro()), t(l.chi().persone() == 1 ? "persona" : "persone", l.chi().persone())));
		p.dato(t("contratto." + l.contratto().key()), t("al_giorno", Money.format(l.canone())));
		p.dato(t("netto"), t("al_giorno", Money.format(l.contratto().netto(l.canone()))));
		p.dato(t("scade"), t("tra_giorni", Math.max(0, l.fine() - d.today)));
		p.dato(t("deposito"), eur(l.deposito()));
		if (!l.registrato()) {
			p.avviso(t("non_registrato"));
			p.tasto(t("tasto.registra"), "uso:registra");
		}
		if (l.arretrati() == 0) {
			p.buono(t("in_pari"));
			return;
		}
		p.male(t("arretrati", l.arretrati(), Money.format(l.credito())));
		if (l.difficolta() > 0) {
			p.testo(t("in_difficolta", l.chi().nome()));
		}
		switch (l.stadio()) {
			case REGOLARE -> {
				if (l.piano() > 0) {
					p.piccolo(t("piano"));
				}
			}
			case DIFFIDA -> p.testo(l.puoConvalidare(d.today) ? t("diffida_finita") : t("diffida", l.dal() + Locazione.GIORNI_DIFFIDA - d.today));
			case CONVALIDA -> p.testo(t("convalida", Math.max(1, l.dal() + Locazione.GIORNI_CONVALIDA - d.today)));
			case SFRATTO -> p.testo(t("sfratto", Math.max(1, l.dal() + Locazione.GIORNI_SFRATTO - d.today)));
		}
		if (l.arretrati() >= 2 && l.piano() == 0) {
			p.tasto(t("tasto.accordo"), "uso:accordo");
		}
		if (l.fondo()) {
			p.tasto(t("tasto.fondo", Money.format(l.fondoPaga())), "uso:fondo");
		}
		if (l.puoDiffidare()) {
			p.tasto(t("tasto.diffida", Money.format(Locazione.COSTO_DIFFIDA)), "uso:diffida");
		}
		if (l.puoConvalidare(d.today)) {
			p.tasto(t("tasto.convalida", Money.format(Locazione.COSTO_CONVALIDA)), "uso:convalida");
		}
	}

	private static void vacanze(Pagina.Penna p, Dati d, CasaVacanze c) {
		p.titolo(t("vacanze"));
		if (c.cinDal() < 0) {
			p.male(t("senza_cin", Money.format(CasaVacanze.MULTA)));
			p.tasto(t("tasto.in_regola", Money.format(CasaVacanze.COSTO_SICUREZZA)), "uso:in_regola");
		} else if (!c.cin(d.today)) {
			p.testo(t("cin_attesa", c.cinDal() - d.today));
		} else {
			p.buono(t("cin"));
		}
		p.testo(c.occupata(d.today) ? t("ospiti", c.ospiti(), c.ospitiFino() - d.today) : t("libera"));
		p.dato(t("notte"), eur(CasaVacanze.notte(d.rent, d.today) * c.prezzo() / 100));
		p.dato(t("voto"), c.recensioni() == 0 ? t("nessuna_recensione") : t("stelle", String.format(Locale.ITALY, "%.1f", c.voto()), c.recensioni()));
		for (int pct : CasaVacanze.PREZZI) {
			if (pct != c.prezzo()) {
				p.tasto(t(pct < 100 ? "tasto.abbassa" : pct > 100 ? "tasto.alza" : "tasto.normale", Money.format(CasaVacanze.notte(d.rent, d.today) * pct / 100)), "uso:prezzo:" + pct);
			}
		}
		p.tasto(t("tasto.chiudi"), "uso:chiudi");
	}

	private static void vendita(Pagina.Penna p, Dati d, InVendita v) {
		p.titolo(t("in_vendita"));
		p.testo(t(v.agenzia() ? "vende_agenzia" : "vende_solo", Money.format(v.chiede(d.worth)), Math.max(0, d.today - v.dal())));
		if (v.offerta() > 0) {
			p.buono(t("offerta", Money.format(v.offerta()), Math.max(1, v.scade() - d.today)));
			if (d.uso.data()) {
				p.avviso(t("occupata"));
			}
			p.tasto(t("tasto.accetta", Money.format(v.netto(v.offerta()))), "uso:accetta");
			p.tasto(t("tasto.rifiuta"), "uso:rifiuta");
		}
		p.tasto(t("tasto.ritira"), "uso:ritira");
		p.riga();
	}
}
