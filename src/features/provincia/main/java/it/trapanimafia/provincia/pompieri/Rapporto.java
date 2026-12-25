package it.trapanimafia.provincia.pompieri;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The report of a call, that who is in charge of the crew writes before going to sleep (phase 26 [VF-38, VF-46]): what it was, whom it is sent to, what is recommended to who lives there. Three answers each, one is right. Pure.
 */
public final class Rapporto {
	/** What it was. */
	public enum Natura {
		INCENDIO, PERSONA, ANIMALE, DISSESTO, ACQUA, STRADA
	}

	/** Who gets a copy. */
	public enum Copia {
		COMUNE, POLIZIA_LOCALE, VETERINARIO, GAS, CAPITANERIA, PREFETTURA, ARCHIVIO
	}

	/** What is told to who lives there. */
	public enum Consiglio {
		FORNELLO, MOTORE, CHIAVI, POMPA, CINTURE, CONTATORE, TRANSENNE, POTATURA, BRACI, ASCENSORE, CORRENTE, PIANO, ACQUA_FRESCA, TELEFONO, VENTO
	}

	/** The three questions, in their order. */
	public enum Domanda {
		NATURA, COPIA, CONSIGLIO;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final int RISPOSTE = 3, BASTA = 3;

	private Rapporto() {
	}

	public static Natura natura(Caso c) {
		return switch (c) {
			case PENTOLA, AUTO, CASSONETTO, APPARTAMENTO -> Natura.INCENDIO;
			case PORTA, ASCENSORE, CHIUSA, DISPERSO, MARE, FONDALE -> Natura.PERSONA;
			case GATTO, POZZO, CAVALLO, RICCIO, BISCIA, GABBIANO, SCIAME -> Natura.ANIMALE;
			case CORNICIONE, GAS, CREPA -> Natura.DISSESTO;
			case CANTINA -> Natura.ACQUA;
			case RAMO, ALBERO, INCIDENTE -> Natura.STRADA;
		};
	}

	public static Copia copia(Caso c) {
		return switch (c) {
			case RAMO, ALBERO, CORNICIONE, CANTINA, CREPA -> Copia.COMUNE;
			case INCIDENTE, AUTO, CASSONETTO, CHIUSA -> Copia.POLIZIA_LOCALE;
			case GATTO, POZZO, CAVALLO, RICCIO, BISCIA, GABBIANO, SCIAME -> Copia.VETERINARIO;
			case GAS -> Copia.GAS;
			case MARE, FONDALE -> Copia.CAPITANERIA;
			case DISPERSO -> Copia.PREFETTURA;
			case PENTOLA, PORTA, ASCENSORE, APPARTAMENTO -> Copia.ARCHIVIO;
		};
	}

	public static Consiglio consiglio(Caso c) {
		return switch (c) {
			case PENTOLA -> Consiglio.FORNELLO;
			case AUTO -> Consiglio.MOTORE;
			case PORTA, CHIUSA -> Consiglio.CHIAVI;
			case CANTINA -> Consiglio.POMPA;
			case INCIDENTE -> Consiglio.CINTURE;
			case GAS -> Consiglio.CONTATORE;
			case CORNICIONE, CREPA -> Consiglio.TRANSENNE;
			case RAMO, ALBERO -> Consiglio.POTATURA;
			case CASSONETTO -> Consiglio.BRACI;
			case ASCENSORE -> Consiglio.ASCENSORE;
			case APPARTAMENTO -> Consiglio.CORRENTE;
			case GATTO, BISCIA, RICCIO, GABBIANO, SCIAME -> Consiglio.PIANO;
			case CAVALLO, POZZO -> Consiglio.ACQUA_FRESCA;
			case DISPERSO -> Consiglio.TELEFONO;
			case MARE, FONDALE -> Consiglio.VENTO;
		};
	}

	private static Enum<?> giusta(Caso c, Domanda d) {
		return switch (d) {
			case NATURA -> natura(c);
			case COPIA -> copia(c);
			case CONSIGLIO -> consiglio(c);
		};
	}

	/** The answers to choose from, by the end of their keys: the right one is somewhere among them. */
	public static List<String> risposte(Caso c, long seed, Domanda d) {
		Enum<?> right = giusta(c, d);
		List<Enum<?>> all = new ArrayList<>(List.of(right.getDeclaringClass().getEnumConstants()));
		all.remove(right);
		List<String> out = new ArrayList<>();
		long s = seed * 31 + d.ordinal() * 7_919L + c.ordinal() * 104_729L;
		for (int k = 1; k < RISPOSTE; k++) {
			out.add(id(all.remove((int) Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(s + k), (long) all.size()))));
		}
		out.add((int) Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(s), (long) RISPOSTE), id(right));
		return out;
	}

	private static String id(Enum<?> e) {
		return e.name().toLowerCase(Locale.ROOT);
	}

	public static boolean bene(Caso c, long seed, Domanda d, int answer) {
		List<String> all = risposte(c, seed, d);
		return answer >= 0 && answer < all.size() && all.get(answer).equals(id(giusta(c, d)));
	}
}
