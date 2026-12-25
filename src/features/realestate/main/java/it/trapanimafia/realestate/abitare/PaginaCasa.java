package it.trapanimafia.realestate.abitare;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.abitare.Abitazione.Bolletta;
import it.trapanimafia.realestate.abitare.Abitazione.Rotto;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.guide.Orari;
import net.minecraft.network.chat.Component;

/** The page of one's home on the phone (phase 21): what there is to pay, what is broken, the works, the building. Pure. */
public final class PaginaCasa {
	static final String K = "trapani_mafia.abitare.";

	private PaginaCasa() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component eur(long cents) {
		return Component.literal(Money.format(cents));
	}

	static Component quando(double hours) {
		long day = (long) Math.floor(hours / 24);
		return Component.translatable("trapani_mafia.compra.quando", Component.translatable("trapani_mafia.compra.giorno." + CityCalendar.weekday(day)), Orari.clock(hours - day * 24));
	}

	static Component tra(long day, long today) {
		return day <= today ? t("oggi") : day == today + 1 ? t("domani") : t("tra_giorni", day - today);
	}

	/** The three offices that manage the buildings of the city: invented. */
	static final String[] AMMINISTRATORI = {"Studio Millesimi e Pazienza", "Studio Scala C", "Amministrazioni Zerbino e Citofono"};

	static String amministratore(String key) {
		return AMMINISTRATORI[Math.floorMod(Condominio.palazzo(key).hashCode(), AMMINISTRATORI.length)];
	}

	/** @param door whether one stands before the front door of the building */
	public static Pagina di(Abitazione a, String key, String label, double now, boolean first, boolean door) {
		return di(a, key, label, now, first, door, null, "", null, false, null);
	}

	/** @param managed how the building is managed, when it is one of the players who does; {@code me} who reads */
	public static Pagina di(Abitazione a, String key, String label, double now, boolean first, boolean door, it.trapanimafia.realestate.palazzo.Gestione managed, String me, Contratti contracts, boolean move,
			it.trapanimafia.realestate.vicini.Convivenza.Patto together) {
		long today = (long) Math.floor(now / 24);
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(Component.literal(label));
		p.testo(t(a.affitto() ? "riassunto_affitto" : "riassunto", a.metri(), String.valueOf(a.classeOra())));
		if (move) {
			p.tasto(t("tasto.trasloco"), "casa:trasloco");
		}
		p.tasto(t("tasto.arreda"), "casa:arreda");
		if (contracts != null) {
			contratti(p, contracts, today);
		}
		if (together != null) {
			p.titolo(t("insieme"));
			int k = 0;
			for (String who : together.parti().keySet().stream().sorted().toList()) {
				long due = together.debiti().getOrDefault(who, 0L);
				p.testo(t(due > 0 ? "insieme_deve" : "insieme_chi", together.nomi().get(who), together.parti().get(who), Money.format(due)));
				p.tasto(t("tasto.esce", together.nomi().get(who)), "casa:esce:" + k++);
			}
			p.riga();
		}
		bollette(p, a, today, contracts);
		p.riga();
		if (a.unita() > 1) {
			p.tasto(t("tasto.vicini"), "casa:vicini");
		}
		guasti(p, a, now);
		if (!a.affitto()) {
			p.riga();
			p.tasto(t("tasto.uso"), "casa:uso");
			cantiere(p, a, today);
			if (a.unita() > 1) {
				p.riga();
				condominio(p, a, key, today, now - today * 24, door, managed, me);
			}
		}
		return p.pagina("casa");
	}

	/** The supplies that are not in one's name yet. */
	private static void contratti(Pagina.Penna p, Contratti c, long today) {
		p.titolo(t("contratti"));
		for (Utenze u : Utenze.values()) {
			Component what = t("voce." + u.key());
			if (c.di(u) == Contratti.Come.FATTO) {
				p.buono(t("contratto_fatto", what));
			} else if (c.quando(u) > 0) {
				p.testo(t(c.di(u) == Contratti.Come.VOLTURA ? "voltura_attesa" : "tecnico_atteso", what, tra(c.quando(u), today)));
			} else if (c.di(u) == Contratti.Come.VOLTURA) {
				p.avviso(t("contratto_altrui", what, Math.max(0, c.dal() + Contratti.ENTRO - today)));
				p.tasto(t("tasto.voltura", what, Money.format(c.costo(u))), "casa:contratto:" + u.name());
			} else {
				p.male(t("contratto_chiuso", what));
				p.tasto(t("tasto.attiva", what, Money.format(c.costo(u))), "casa:contratto:" + u.name());
			}
		}
		p.riga();
	}

	private static void bollette(Pagina.Penna p, Abitazione a, long today, Contratti contracts) {
		p.titolo(t("da_pagare"));
		if (a.bollette().isEmpty()) {
			p.buono(t("tutto_pagato"));
		}
		long all = 0;
		boolean late = false;
		for (int k = 0; k < a.bollette().size(); k++) {
			Bolletta b = a.bollette().get(k);
			long due = a.dovuto(k);
			all += due;
			if (k >= 8) {
				continue; // the rest is in the sum
			}
			p.tasto(t(b.mora() ? "tasto.paga_mora" : "tasto.paga", t("voce." + b.voce()), Money.format(due), tra(b.scade(), today)), "casa:paga:" + k);
			late |= b.mora();
		}
		if (late) {
			p.male(t("scaduta"));
		}
		if (a.bollette().size() > 1) {
			p.tasto(t("tasto.paga_tutto", Money.format(all)), "casa:paga_tutto");
		}
		for (Utenze u : Utenze.values()) {
			if (!a.attiva(u) && (contracts == null || contracts.di(u) != Contratti.Come.CHIUSO)) {
				p.male(t("staccata." + u.key()));
			}
		}
		double day = 0;
		for (Utenze u : Utenze.values()) {
			day += a.attiva(u) ? u.giorno(a.metri(), a.classeOra(), a.persone(), today) : 0;
		}
		p.dato(t("consumo"), eur(Math.round(day / 10) * 10));
	}

	private static void guasti(Pagina.Penna p, Abitazione a, double now) {
		p.titolo(t("guasti"));
		if (a.rotti().isEmpty()) {
			p.buono(t("niente_guasti"));
		}
		for (Rotto r : a.rotti()) {
			p.male(t("rotto." + r.che().key()));
			boolean mine = r.che() != Guasto.INFILTRAZIONE || a.unita() <= 1;
			if (r.viene() > 0) {
				p.testo(t("arriva", t("artigiano." + r.che().chi.key()), quando(r.viene())));
				continue;
			}
			long price = r.che().prezzo(Guasto.viene(now), r.dal());
			if (!mine) {
				p.tasto(t("tasto.chiama_amministratore"), "casa:chiama:" + r.che().name());
			} else if (a.affitto() && r.che().proprietario) {
				p.tasto(t("tasto.chiama_padrone"), "casa:chiama:" + r.che().name());
			} else {
				p.tasto(t("tasto.chiama", t("artigiano." + r.che().chi.key()), Money.format(price)), "casa:chiama:" + r.che().name());
			}
			if (r.che().kit != null) {
				p.tasto(t("tasto.faida", Component.translatable("item.trapani_mafia." + r.che().kit)), "casa:faida:" + r.che().name());
			}
			if (r.che().peggiora) {
				p.piccolo(t("peggiora"));
			}
		}
	}

	private static void cantiere(Pagina.Penna p, Abitazione a, long today) {
		p.titolo(t("lavori"));
		if (a.cantiere() != null) {
			var c = a.cantiere();
			p.testo(today < c.comincia() ? t("cantiere_attesa", t("lavoro." + c.che().key()), tra(c.comincia(), today)) : t("cantiere_in_corso", t("lavoro." + c.che().key()), tra(c.finisce(), today)));
			if (!c.carte()) {
				p.avviso(t("senza_carte"));
			}
		} else {
			p.tasto(t("tasto.lavori"), "casa:lavori");
		}
		for (var q : a.quote().subList(0, Math.min(4, a.quote().size()))) {
			p.dato(t("quota", q.restano()), eur(q.cents()));
		}
		if (a.irregolari() != 0) {
			p.avviso(t("irregolare"));
		}
	}

	/** The page of the works one can have done: what each costs, which papers it wants. */
	public static Pagina lavori(Abitazione a, String label, boolean first) {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(Component.literal(label));
		p.piccolo(t(first ? "bonus_prima" : "bonus_altra"));
		p.riga();
		for (Lavoro w : Lavoro.values()) {
			if (!a.puo(w)) {
				continue;
			}
			long cost = w.costo(a.metri());
			p.titolo(t("lavoro." + w.key()));
			p.piccolo(t("titolo." + w.titolo.name().toLowerCase(java.util.Locale.ROOT), w.giorni));
			if (w.classi > 0) {
				p.piccolo(t("guadagna", w.classi));
			}
			if (w.titolo == Lavoro.Titolo.LIBERA) {
				p.tasto(t("tasto.comincia", Money.format(cost)), "lavori:lavoro:" + w.name());
			} else {
				p.tasto(t("tasto.geometra", Money.format(cost + w.titolo.geometra)), "lavori:lavoro:" + w.name());
				p.tasto(t("tasto.di_nascosto", Money.format(cost)), "lavori:nascosto:" + w.name());
			}
		}
		p.riga();
		p.tasto(t("tasto.torna"), "lavori:torna");
		return p.pagina("lavori");
	}

	private static void condominio(Pagina.Penna p, Abitazione a, String key, long today, double hour, boolean door, it.trapanimafia.realestate.palazzo.Gestione managed, String me) {
		p.titolo(t("condominio"));
		p.testo(t("palazzo", a.unita(), a.millesimi()));
		p.piccolo(managed != null ? t("amministratore", managed.nome()) : Condominio.amministrato(a.unita()) ? t("amministratore", amministratore(key)) : t("senza_amministratore"));
		if (managed != null && managed.chi().equals(me)) {
			p.tasto(t("tasto.palazzo"), "casa:palazzo");
		} else if (managed == null && door && a.unita() >= it.trapanimafia.realestate.palazzo.Gestione.DA && Condominio.assemblea(key, today) && hour >= Condominio.DALLE && hour < Condominio.ALLE) {
			p.tasto(t("tasto.candido"), "casa:candido");
		}
		int s = a.condominio().stima();
		p.dato(t("stima"), t(s >= 75 ? "stima.ottima" : s >= 55 ? "stima.buona" : s >= 35 ? "stima.cosi" : "stima.pessima"));
		long when = Condominio.prossima(key, today);
		if (when > today + Condominio.AVVISO) {
			p.dato(t("assemblea"), tra(when, today));
			return;
		}
		Condominio.Punto what = Condominio.ordine(key, when, a.condominio().fatti());
		p.testo(t("ordine_del_giorno", quando(when * 24 + Condominio.DALLE), t("punto." + what.key())));
		p.piccolo(t("parte", Money.format(Condominio.parte(what.aCasa * a.unita(), a.millesimi())), what.soglia));
		int vote = a.condominio().voto();
		if (vote > 0) {
			p.buono(t("votato." + vote));
		} else if (when == today && hour >= Condominio.DALLE && hour < Condominio.ALLE) {
			if (door) {
				p.tasto(t("tasto.voto_si"), "casa:voto:1");
				p.tasto(t("tasto.voto_no"), "casa:voto:2");
			} else {
				p.avviso(t("vieni_al_portone"));
			}
		} else if (when > today || hour < Condominio.DALLE) {
			p.tasto(t("tasto.delega"), "casa:voto:3");
		}
	}
}
