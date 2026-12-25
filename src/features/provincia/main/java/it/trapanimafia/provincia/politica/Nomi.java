package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.NomiBloccati;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The other column of the ballot, that of the council (phase 24 [PE-9, PE-42]): the list, and then a name, or two of different gender where there are more than five thousand inhabitants. All of it may
 * be left empty. Nobody ever knows what has been written. Pure.
 *
 * @param lista the list chosen, -1 for none yet; {@code scelti} the names written, by their place
 */
public record Nomi(int lista, List<Integer> scelti, boolean chiusa) {
	private static final String K = "trapani_mafia.urne.nomi.";
	private static final int QUANTI = 4;
	public static final Nomi VUOTA = new Nomi(-1, List.of(), false);

	/** Somebody whose name may be written. */
	public record Nome(String nome, boolean donna, String chi) {
	}

	/** Those who stand on a list, as many women as men; the players among them last. */
	public static List<Nome> candidati(Comuni.Profilo c, int term, int list, List<Aspirante> players) {
		List<Nome> out = new ArrayList<>();
		for (int k = 0; k < QUANTI; k++) {
			SplittableRandom rng = new SplittableRandom(CityHash.mix(c.istat().hashCode() * 211L + term * 19L + list * 7L + k));
			boolean woman = k % 2 == 0;
			String name;
			do {
				name = NameBank.firstName(woman, 40, rng) + " " + NameBank.surname(rng);
			} while (NomiBloccati.contains(name) || Amministrazione.vera(name));
			out.add(new Nome(name, woman, ""));
		}
		for (Aspirante a : players) {
			if (a.lista == list) {
				out.add(new Nome(a.nome, a.donna, a.chi));
			}
		}
		return out;
	}

	/** Whether a name can still be written beside those there are. */
	public boolean puo(Comuni.Profilo c, List<Nome> all, int k) {
		return k >= 0 && k < all.size() && !scelti.contains(k) && (scelti.isEmpty() || Aspirante.dueNomi(c) && scelti.size() == 1 && all.get(scelti.getFirst()).donna() != all.get(k).donna());
	}

	public Nomi dice(Comuni.Profilo c, int term, List<Aspirante> players, String action) {
		if (chiusa) {
			return this;
		}
		if (action.equals("piega")) {
			return new Nomi(lista, scelti, true);
		}
		int k = action.length() == 2 && Character.isDigit(action.charAt(1)) ? action.charAt(1) - '0' : -1;
		if (action.startsWith("l") && lista < 0 && k >= 0 && k < Amministrazione.quanteListe(c)) {
			return new Nomi(k, List.of(), false);
		}
		if (action.startsWith("n") && lista >= 0 && puo(c, candidati(c, term, lista, players), k)) {
			List<Integer> more = new ArrayList<>(scelti);
			more.add(k);
			return new Nomi(lista, List.copyOf(more), false);
		}
		return this;
	}

	void pagina(Pagina.Penna w, Comuni.Profilo c, int term, List<Aspirante> players) {
		w.riga();
		w.titolo(Component.translatable(K + "titolo"));
		if (lista < 0) {
			w.piccolo(Component.translatable(K + "lista"));
			List<Amministrazione.Lista> lists = Amministrazione.liste(c);
			for (int k = 0; k < lists.size(); k++) {
				w.tasto(Component.literal("«" + lists.get(k).nome() + "»"), "scheda:l" + k);
			}
		} else {
			w.piccolo(Component.translatable(K + (Aspirante.dueNomi(c) ? "due" : "uno")));
			List<Nome> all = candidati(c, term, lista, players);
			for (int k = 0; k < all.size() && k < 10; k++) {
				if (scelti.contains(k)) {
					w.buono(Component.literal(all.get(k).nome()));
				} else if (puo(c, all, k)) {
					w.tasto(Component.literal(all.get(k).nome()), "scheda:n" + k);
				}
			}
		}
		w.tasto(Component.translatable(K + "piega"), "scheda:piega");
	}
}
