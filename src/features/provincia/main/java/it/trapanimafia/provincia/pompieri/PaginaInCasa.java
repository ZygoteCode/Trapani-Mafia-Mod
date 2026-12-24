package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** The sheet before one goes into a flat on fire (phase 26 [VF-9, VF-20]): what burns and where, who is still inside, how much air there is, and what one takes along. Pure. */
final class PaginaInCasa {
	private static final String K = Pompieri.K + "casa.";
	/** What one may take: the foam stays on the truck, it is for petrol. */
	static final List<Estinguente> SCELTE = List.of(Estinguente.ACQUA, Estinguente.POLVERE, Estinguente.COPERTA);

	private PaginaInCasa() {
	}

	static Pagina di(Appartamento a, int inside) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(Component.translatable(K + "titolo"));
		w.testo(Component.translatable(K + "brucia." + a.classe().name().toLowerCase(Locale.ROOT), Component.translatable(K + "piano", a.piano()), Component.translatable(K + "stanza." + a.stanze().get(a.inizio()).uso().name().toLowerCase(Locale.ROOT))));
		w.testo(Component.translatable(K + (inside == 0 ? "nessuno" : inside == 1 ? "uno" : "alcuni"), inside));
		w.dato(Component.translatable(K + "aria"), Component.translatable(K + "secondi", InCasa.ARIA));
		w.piccolo(Component.translatable(K + "regole"));
		w.riga();
		w.testo(Component.translatable(K + "che_porti"));
		for (Estinguente e : SCELTE) {
			String name = e.name().toLowerCase(Locale.ROOT);
			w.tasto(Component.translatable(K + "porta." + name), "vvf_dentro:" + name);
		}
		return w.pagina("vvf_dentro");
	}
}
