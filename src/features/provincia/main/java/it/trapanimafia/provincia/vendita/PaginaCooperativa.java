package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.podere.PaginaTerre;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The sheet of the section of the cooperative in a town (phase 25 [IT-32]). Pure. */
public final class PaginaCooperativa {
	static final String K = "trapani_mafia.cooperativa.";

	private PaginaCooperativa() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/**
	 * @param who    the player, or somebody who is not a member
	 * @param grower whether they have something of their own to bring: only who grows comes in
	 * @param bag    what the goods in the bag would be worth, in cents; -1 when one is not at the counter
	 * @param here   whether one is at the assembly now
	 */
	static Pagina di(Cooperativa c, String who, boolean grower, long bag, boolean here, long day, double hour) {
		Cooperativa.Socio me = c.soci.get(who);
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo", Comuni.of(c.comune).nome()));
		w.piccolo(t("come"));
		w.dato(t("soci"), Component.literal(String.valueOf(c.altri.size() + c.soci.size())));
		w.dato(t("acconto"), Component.literal(c.acconto + "%"));
		w.dato(t("riserva"), t("riserva_e", c.riserva, Money.format(c.fondo)));
		if (!c.opere.isEmpty()) {
			w.piccolo(t("opere"));
			c.opere.forEach(o -> w.piccolo(t("opera." + o)));
		}
		if (c.resa > 0) {
			w.piccolo(t("anno_scorso", c.resa));
		}
		if (me == null) {
			w.riga();
			if (grower) {
				w.testo(t("entra_come", c.acconto)).tasto(t("tasto.entra", Money.format(Tabella.cents("cooperativa.quota"))), "cooperativa:entra");
			} else {
				w.avviso(t("solo_chi_coltiva"));
			}
			return w.pagina("cooperativa");
		}
		w.riga().titolo(t("mio"));
		w.dato(t("conferito"), Component.literal(Money.format(me.conferito)));
		w.dato(t("anticipato"), Component.literal(Money.format(me.anticipato)));
		if (me.conferito > 0) {
			w.dato(t("stima"), t("tra", Money.format(c.stima(me, 92)), Money.format(c.stima(me, 112))));
			w.piccolo(t("a_fine_anno", PaginaTerre.giorni(CityCalendar.CYCLE - CityCalendar.cycleDay(day))));
		}
		if (bag > 0) {
			w.tasto(t("tasto.conferisci", Money.format(bag), Money.format(bag * c.acconto / 100)), "cooperativa:conferisci");
		} else {
			w.piccolo(t(bag < 0 ? "al_banco" : "niente_da_portare"));
		}
		assemblea(w, c, me, here, day, hour);
		return w.riga().tasto(t("tasto.esci"), "cooperativa:esci").pagina("cooperativa");
	}

	private static void assemblea(Pagina.Penna w, Cooperativa c, Cooperativa.Socio me, boolean here, long day, double hour) {
		int today = CityCalendar.cycleDay(day);
		w.riga().titolo(t("assemblea"));
		if (c.votata >= 0 && day - c.votata < 7) {
			for (int k = 0; k < 3; k++) {
				w.testo(t("proposta." + c.proposte[k]));
				w.disegno(mani(c.conta[k * 2], c.conta[k * 2 + 1]));
				w.piccolo(t(c.passata(k) ? "passata" : "respinta", c.conta[k * 2], c.conta[k * 2 + 1]));
			}
			return;
		}
		if (!Cooperativa.seNeParla(day)) {
			w.testo(t("prossima", PaginaTerre.giorni(Math.floorMod(Cooperativa.ASSEMBLEA - today, CityCalendar.CYCLE)), CityCalendar.clock(Cooperativa.DALLE)));
			return;
		}
		w.testo(today == Cooperativa.ASSEMBLEA ? t("stasera", CityCalendar.clock(Cooperativa.DALLE), CityCalendar.clock(Cooperativa.CONTA)) : t("prossima", PaginaTerre.giorni(Cooperativa.ASSEMBLEA - today), CityCalendar.clock(Cooperativa.DALLE)));
		w.piccolo(t("una_testa"));
		for (int k = 0; k < 3; k++) {
			w.testo(t("proposta." + c.proposta(k, day)));
			w.piccolo(t("perche." + c.proposta(k, day)));
			if (here) {
				if (me.voto[k] != 0) {
					w.buono(t(me.voto[k] > 0 ? "voti_si" : "voti_no"));
				}
				if (me.voto[k] <= 0) {
					w.tasto(t("tasto.si"), "cooperativa:vota:" + k + ":si");
				}
				if (me.voto[k] >= 0) {
					w.tasto(t("tasto.no"), "cooperativa:vota:" + k + ":no");
				}
			}
		}
		if (!here) {
			w.piccolo(t("si_vota_li"));
		}
		w.riga().titolo(t("i_soci")).piccolo(t("parole", Cooperativa.PAROLE - me.parole));
		for (int k = 0; k < c.altri.size(); k++) {
			Cooperativa.Membro m = c.altri.get(k);
			w.dato(Component.literal(m.nome), t("indole." + Cooperativa.INDOLI[m.indole]));
			if (m.sentito) {
				w.piccolo(t(m.con.isEmpty() ? "non_ci_sta" : "ci_sta"));
			} else if (me.parole < Cooperativa.PAROLE) {
				w.tasto(t("tasto.telefona"), "cooperativa:parla:" + k);
			}
		}
	}

	/** The hands that were raised: green for, red against. */
	private static Disegno mani(int yes, int no) {
		Disegno d = new Disegno(16);
		int all = Math.max(1, yes + no);
		for (int k = 0; k < all; k++) {
			int x = k * 14, c = k < yes ? 0x5C8A4A : 0xB3402A;
			d.pieno(x + 2, 6, x + 10, 14, c).pieno(x + 2, 2, x + 3, 6, c).pieno(x + 4, 1, x + 5, 6, c).pieno(x + 6, 1, x + 7, 6, c).pieno(x + 8, 2, x + 9, 6, c).pieno(x + 10, 8, x + 12, 10, c);
		}
		return d;
	}
}
