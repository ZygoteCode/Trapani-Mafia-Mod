package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** The map on the table of a search (phase 26 [VF-28]): who is lost, what they had gone for, what people know, which rules out two sides; the third is for the drone to see, or, when the wind keeps it on the ground, for the shepherd to tell. The side to begin from is the one that is left. Pure. */
final class PaginaRicerca {
	private static final String K = Pompieri.K + "ricerca.";

	private PaginaRicerca() {
	}

	/** By the pad of the drone, for who has done the course: to fly it, or to let it fly. */
	static Pagina drone() {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(Component.translatable(K + "drone.titolo"));
		w.testo(Component.translatable(K + "drone.come"));
		w.riga();
		w.tasto(Component.translatable("trapani_mafia.grande.tasto.pilota"), "vvf_drone:pilota");
		w.tasto(Component.translatable("trapani_mafia.grande.tasto.drone"), "vvf_drone:solo");
		return w.pagina("vvf_drone");
	}

	/**
	 * @param nome     who is lost, and how old they are
	 * @param drone    whether the drone has looked
	 * @param vento    whether there is too much wind for it
	 */
	static Pagina di(Ricerca.Chi chi, String nome, int anni, Ricerca via, boolean drone, boolean vento) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(Component.translatable(K + "titolo"));
		if (!nome.isEmpty()) {
			w.dato(Component.translatable(K + "chi"), Component.translatable(K + "anni", nome, anni));
		}
		w.testo(Component.translatable(K + "storia." + chi.name().toLowerCase(Locale.ROOT)));
		w.riga();
		for (Ricerca.Fatto f : vento ? via.fatti() : via.fatti().subList(0, 2)) {
			w.piccolo(Component.translatable(K + "fatto." + f.perche(), Component.translatable(K + "a." + f.lato().id())));
		}
		if (drone) {
			w.buono(Component.translatable(K + "drone.visto", Component.translatable(K + "a." + via.fatti().getLast().lato().id())));
		} else if (!vento) {
			w.avviso(Component.translatable(K + "drone.chiedi"));
		}
		w.riga();
		w.testo(Component.translatable(K + "da_dove"));
		for (Ricerca.Lato l : Ricerca.Lato.values()) {
			w.tasto(Component.translatable(K + "lato." + l.id()), "vvf_ricerca:" + l.id());
		}
		return w.pagina("vvf_ricerca");
	}
}
