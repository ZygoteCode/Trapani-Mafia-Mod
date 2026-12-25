package it.trapanimafia.provincia.impresa;

import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The sheet of those who own an enterprise together (phase 25 [IT-52]): the parts, what is being voted, what can be proposed, how one goes away. Pure. */
final class PaginaSoci {
	private static final int[] TINTE = {0x3E6A8A, 0xC07A2A, 0x5C8A4A, 0x8A2E4A, 0x8A7A3E};

	private PaginaSoci() {
	}

	private static Component t(String key, Object... args) {
		return PaginaImpresa.t(key, args);
	}

	/** @param near the names of the players who stand near and could come in */
	static Pagina di(Impresa i, String who, List<String> near, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("soci")).piccolo(t(i.teste() ? "soci_teste" : "soci_quote"));
		Societa s = i.societa;
		if (i.forma() == Forma.INDIVIDUALE) {
			return w.testo(t("soci_uno_solo")).riga().tasto(t("tasto.torna"), "impresa_soci:torna").pagina("impresa_soci");
		}
		Disegno d = new Disegno(18);
		int x = 0, first = s.quota(i.chi, i.chi, i.teste());
		d.pieno(0, 3, x += Math.round(180 * first / 100f), 15, TINTE[0]);
		for (int k = 0; k < s.altri.size(); k++) {
			int wide = Math.round(180 * s.quota(s.altri.get(k).chi, i.chi, i.teste()) / 100f);
			d.pieno(x, 3, Math.min(180, x + wide), 15, TINTE[(k + 1) % TINTE.length]);
			x += wide;
		}
		w.disegno(d);
		w.dato(Component.literal(i.nomeDi(i.chi)), Component.literal(first + "%"), TINTE[0]);
		for (int k = 0; k < s.altri.size(); k++) {
			w.dato(Component.literal(s.altri.get(k).nome), Component.literal(s.quota(s.altri.get(k).chi, i.chi, i.teste()) + "%"), TINTE[(k + 1) % TINTE.length]);
		}
		w.dato(t("amministra"), Component.literal(i.nomeDi(s.guida.isEmpty() ? i.chi : s.guida)));
		w.riga().titolo(t("si_vota"));
		if (s.mozione != null) {
			Societa.Mozione m = s.mozione;
			w.testo(t("mozione", i.nomeDi(m.da), t("tema." + m.che, m.nome)));
			w.dato(t("voti"), t("si_no", m.voti.values().stream().filter(v -> v).count(), m.voti.values().stream().filter(v -> !v).count()));
			w.piccolo(t("voto_entro", Math.max(1, Societa.VOTO - (day - m.giorno))));
			if (!Boolean.TRUE.equals(m.voti.get(who))) {
				w.tasto(t("tasto.voto_si"), "impresa_soci:si");
			}
			if (!Boolean.FALSE.equals(m.voti.get(who))) {
				w.tasto(t("tasto.voto_no"), "impresa_soci:no");
			}
		} else {
			w.piccolo(t(s.altri.isEmpty() ? "solo_tu" : "niente_da_votare"));
			if (i.prelevabile() >= 1_000 && !s.altri.isEmpty()) {
				w.tasto(t("tasto.proponi", t("tema.utile", "")), "impresa_soci:utile");
			}
			if (i.fido() > 0 && !s.altri.isEmpty()) {
				w.tasto(t("tasto.proponi", t("tema.prestito", "")), "impresa_soci:prestito");
			}
			for (int k = 0; k <= s.altri.size() && !s.altri.isEmpty(); k++) {
				String one = k == 0 ? i.chi : s.altri.get(k - 1).chi;
				if (!i.guida(one)) {
					w.tasto(t("tasto.proponi", t("tema.guida", i.nomeDi(one))), "impresa_soci:guida:" + k);
				}
			}
			for (int k = 0; k < near.size() && s.altri.size() < Societa.SOCI - 1; k++) {
				w.tasto(t("tasto.invita", near.get(k), Money.format(i.ingresso())), "impresa_soci:invita:" + k);
			}
			if (near.isEmpty() && s.altri.size() < Societa.SOCI - 1) {
				w.piccolo(t("invita_come"));
			}
		}
		if (s.di(who) != null) {
			w.riga().piccolo(t("recede_come")).tasto(t("tasto.recede"), "impresa_soci:recede");
		}
		return w.riga().tasto(t("tasto.torna"), "impresa_soci:torna").pagina("impresa_soci");
	}
}
