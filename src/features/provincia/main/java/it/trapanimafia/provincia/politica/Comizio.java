package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A quarter of an hour on the platform (phase 24 [PE-12], and the debate on the radio [PE-15]): three voices from the square, each about something that hurts, and one answers. People like who says what
 * they have written on the leaflet, and who owns that something is not on it; not who blames the others, nor who promises on the spot what they have not promised. A joke never loses and never wins. Pure.
 *
 * @param radio whether it is the debate: two questions more, and the points of the debate
 */
public record Comizio(String comune, long seme, List<Problema> promesse, int numero, int punti, String ultima, boolean radio) {
	public static final int DOMANDE = 3, RADIO = 4;
	private static final String K = "trapani_mafia.comizio.";
	private static final String[] RISPOSTE = {"concreto", "onesto", "altri", "battuta"};

	public static Comizio nuovo(Comuni.Profilo c, long seed, Corsa who, boolean radio) {
		return new Comizio(c.id(), seed, List.copyOf(who.promesse), 0, 0, "", radio);
	}

	public int quante() {
		return radio ? RADIO : DOMANDE;
	}

	public boolean finito() {
		return numero >= quante();
	}

	/** What the next voice is about: what weighs in the town, most of all; never the same twice in a row. */
	public Problema domanda() {
		Comuni.Profilo c = Comuni.of(comune);
		List<Problema> all = new ArrayList<>(List.of(Problema.values()));
		all.sort(Comparator.comparingDouble(p -> -c.problema(p) - Math.floorMod(CityHash.mix(seme * 31 + p.ordinal()), 100L) / 45.0));
		return all.get(numero % all.size());
	}

	/** Whether the next voice asks about the hospitals (phase 27 [OS-44]): it is not for a mayor to decide, and the best answer says so. */
	public boolean sanita() {
		return numero == quante() - 1 && Math.floorMod(seme, 3L) == 0;
	}

	private String tema() {
		return sanita() ? "sanita" : domanda().name().toLowerCase(java.util.Locale.ROOT);
	}

	/** What an answer is worth. */
	int vale(String answer) {
		boolean promised = !sanita() && promesse.contains(domanda());
		return switch (answer) {
			case "concreto" -> promised ? 3 : 0; // promising on the spot what is not on the leaflet: nobody believes it
			case "onesto" -> promised ? 1 : 3;
			case "battuta" -> 1;
			default -> 0;
		};
	}

	public Comizio risponde(String answer) {
		return finito() || !List.of(RISPOSTE).contains(answer) ? this : new Comizio(comune, seme, promesse, numero + 1, punti + vale(answer), answer + "." + vale(answer), radio);
	}

	/** The points for the campaign: of a rally, or of the debate. */
	public double valore() {
		double part = punti / (3.0 * quante());
		return part * (radio ? Corsa.CONFRONTO : Corsa.COMIZI / Regole.get().comizi());
	}

	public Pagina pagina() {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(Component.translatable(K + (radio ? "radio" : "titolo")));
		if (!ultima.isEmpty()) {
			boolean good = ultima.endsWith("3"), bad = ultima.endsWith("0");
			Component echo = Component.translatable(K + "eco." + ultima);
			if (good) {
				p.buono(echo);
			} else if (bad) {
				p.male(echo);
			} else {
				p.avviso(echo);
			}
		}
		if (finito()) {
			p.testo(Component.translatable(K + (punti >= quante() * 2.4 ? "fine.bene" : punti >= quante() * 1.3 ? "fine.cosi" : "fine.male")));
			p.tasto(Component.translatable(K + "scendi"), "comizio:fine");
			return p.pagina("comizio");
		}
		p.piccolo(Component.translatable(K + "voce", numero + 1, quante()));
		p.testo(Component.translatable(K + "domanda." + tema() + "." + Math.floorMod(seme + numero, 2L)));
		int turn = (int) Math.floorMod(seme / 3 + numero, 4L);
		for (int k = 0; k < RISPOSTE.length; k++) {
			String a = RISPOSTE[(k + turn) % RISPOSTE.length];
			p.tasto(Component.translatable(K + "risposta." + a + "." + tema()), "comizio:" + a);
		}
		return p.pagina("comizio");
	}
}
