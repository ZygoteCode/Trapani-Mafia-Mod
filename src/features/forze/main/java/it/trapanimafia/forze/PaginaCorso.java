package it.trapanimafia.forze;

import it.trapanimafia.forze.Corso.Ramo;
import it.trapanimafia.forze.Corso.Tappa;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The sheet of a course (phase 28 [FA-49]): its eight steps, those that have been passed, the one that comes now, or what one may do when all are. Pure. */
final class PaginaCorso {
	static final String K = "trapani_mafia.forze.corso.";

	/** Why the step cannot be tried now. */
	enum Perche {
		SI, GRADO, DOMANI, ORA, OCCUPATO
	}

	private PaginaCorso() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** @param turni how many paid turns one still has today, for when the course is over */
	static Pagina pagina(Ramo r, Corso c, Perche why, int turni) {
		String id = r.id();
		Pagina.Penna w = new Pagina.Penna().titolo(t(id)).piccolo(t(id + ".nota"));
		List<Tappa> all = Corso.tappe(r);
		for (int k = 0; k < all.size(); k++) {
			Component name = t(id + "." + all.get(k).id());
			if (k < c.fatte(r)) {
				w.buono(name);
			} else if (k == c.fatte(r)) {
				w.avviso(name);
			} else {
				w.piccolo(name);
			}
		}
		w.riga();
		if (why == Perche.OCCUPATO) {
			return w.testo(t("finisci")).tasto(t("basta"), "corso:" + id + ":basta").pagina("corso");
		}
		if (c.finito(r)) {
			w.testo(t(id + ".finito"));
			if (why == Perche.ORA) {
				w.piccolo(t("ora"));
			} else if (turni > 0) {
				w.tasto(t(id + ".turno"), "corso:" + id + ":turno");
			} else {
				w.piccolo(t("niente_turni"));
			}
			return w.pagina("corso");
		}
		w.testo(t(id + "." + c.ora(r).id() + ".testo"));
		return (why == Perche.SI ? w.tasto(t("prova"), "corso:" + id + ":prova") : w.piccolo(t(why.name().toLowerCase(java.util.Locale.ROOT)))).pagina("corso");
	}
}
