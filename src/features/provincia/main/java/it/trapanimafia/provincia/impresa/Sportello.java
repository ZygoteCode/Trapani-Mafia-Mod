package it.trapanimafia.provincia.impresa;

import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The papers of an enterprise at the window of the town hall (phase 25 [IT-35]): who takes a number and waits has them all in a morning, if there is everything; now and then a revenue stamp is missing, or
 * there is a form to fill in, or one has to sign three times. Pure.
 */
final class Sportello {
	/** What the clerk can still want for a paper. */
	static final List<String> MANCA = List.of("niente", "marca", "modulo", "firme");
	/** The answers of the form, in the order they are written: only the first is of any use; how many signatures there are. */
	static final int RISPOSTE = 3, FIRME = 3;

	/** Whether the documents have been handed over for this paper; how many times one has signed; how many times one has filled in the form badly. */
	boolean dati;
	int firme, sbagliate, passo;

	/** What is asked for a paper: always the same for the same enterprise. */
	static String chiede(Impresa i) {
		long t = Math.floorMod(CityHash.mix(i.chi.hashCode() * 31L + i.passi * 7_919L + i.nome.hashCode()), 100L);
		return t < 34 ? "niente" : t < 58 ? "marca" : t < 80 ? "modulo" : "firme";
	}

	/** Where the right answer of the form is this time. */
	int giusta(Impresa i) {
		return (int) Math.floorMod(CityHash.mix(i.chi.hashCode() + i.passi * 101L + sbagliate * 13L), (long) RISPOSTE);
	}

	/**
	 * Something is done at the window.
	 *
	 * @param stamp whether one has a revenue stamp to give
	 * @return whether the paper is done; the stamp is taken by who calls when it was that
	 */
	boolean fa(Impresa i, String what, int k, boolean stamp) {
		if (passo != i.passi) {
			ricomincia(i);
		}
		String wants = chiede(i);
		if (!dati) {
			dati = what.equals("documenti");
			return dati && wants.equals("niente");
		}
		return switch (wants) {
			case "marca" -> what.equals("marca") && stamp;
			case "firme" -> what.equals("firma") && ++firme >= FIRME;
			case "modulo" -> {
				boolean right = what.equals("risposta") && k == giusta(i);
				sbagliate += what.equals("risposta") && !right ? 1 : 0;
				yield right;
			}
			default -> true;
		};
	}

	void ricomincia(Impresa i) {
		passo = i.passi;
		dati = false;
		firme = sbagliate = 0;
	}

	private static Component t(String key, Object... args) {
		return PaginaImpresa.t("sportello." + key, args);
	}

	Pagina pagina(Impresa i, boolean stamp) {
		if (passo != i.passi) {
			ricomincia(i);
		}
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo"));
		if (i.aperta >= 0) {
			return w.buono(t("fatto")).testo(t("saluto")).pagina("impresa_sportello");
		}
		for (int k = 0; k < Impresa.PASSI.length; k++) {
			Component step = PaginaImpresa.t("passo." + Impresa.PASSI[k]);
			if (k < i.passi) {
				w.buono(PaginaImpresa.t("fatto", step));
			} else {
				w.piccolo(step);
			}
		}
		w.riga();
		if (i.inCorso >= 0) {
			return w.testo(t("in_rete")).pagina("impresa_sportello");
		}
		String step = Impresa.PASSI[i.passi];
		if (!dati) {
			return w.testo(t("vuole." + step)).tasto(t("tasto.documenti"), "impresa_sportello:documenti").pagina("impresa_sportello");
		}
		switch (chiede(i)) {
			case "marca" -> {
				w.testo(t("marca"));
				if (stamp) {
					w.tasto(t("tasto.marca"), "impresa_sportello:marca");
				} else {
					w.piccolo(t("marca_dove"));
				}
			}
			case "firme" -> w.testo(t("firme." + Math.min(firme, FIRME - 1))).tasto(t("tasto.firma"), "impresa_sportello:firma");
			case "modulo" -> {
				w.testo(t(sbagliate == 0 ? "modulo" : "modulo_ancora"));
				for (int k = 0, wrong = 1; k < RISPOSTE; k++) {
					w.tasto(k == giusta(i) ? t("risposta." + step) : t("risposta.no." + (i.passi * 2 + wrong++) % 6), "impresa_sportello:risposta:" + k);
				}
			}
			default -> w.tasto(t("tasto.documenti"), "impresa_sportello:documenti");
		}
		return w.pagina("impresa_sportello");
	}
}
