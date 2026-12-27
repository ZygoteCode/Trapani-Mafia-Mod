package it.trapanimafia.quotidiano.mare;

import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The notebook of who fishes (phase 32 [NC3-119]): what one has caught and let go, the best of each kind with its day and its place, what is in season, and what one has never seen near. Pure. */
final class QuadernoPesca {
	static final String FOGLIO = "quaderno_pesca", K = "trapani_mafia.pesca.quaderno.";

	private QuadernoPesca() {
	}

	/** Whether a fish comes near the quay in a month. */
	static boolean stagione(Pesca.Specie s, int month) {
		return s.dal() <= s.al() ? month >= s.dal() && month <= s.al() : month >= s.dal() || month <= s.al();
	}

	static Pagina pagina(Pescatore.Quaderno q, long day, int month) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo")).dato(Component.translatable(K + "presi"), Component.literal(String.valueOf(q.presi()))).dato(Component.translatable(K + "liberati"), Component.literal(String.valueOf(q.liberati())))
				.dato(Component.translatable(K + "oggi"), Component.literal(Pescatore.chili(q.oggi(day)))).piccolo(Component.translatable(K + "limite"));
		for (Pesca.Specie s : Pesca.specie()) {
			Pescatore.Primato best = q.migliori().get(s.id());
			Component name = Component.translatable("trapani_mafia.pesca.specie." + s.id());
			w.riga();
			if (best == null) {
				w.dato(name, Component.translatable(K + "mai"));
			} else {
				w.dato(name, Component.literal(best.cm() + " cm, " + Pescatore.chili(best.grammi()))).piccolo(Agenda.data(best.giorno()));
			}
			w.piccolo(Component.translatable(K + (stagione(s, month) ? "stagione" : "fuori_stagione"), s.misura()));
		}
		return w.pagina(FOGLIO);
	}
}
