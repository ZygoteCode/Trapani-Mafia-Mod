package it.trapanimafia.realestate.palazzo;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/** A morning in the doorman's lodge (phase 21 [CI-20]): five things that happen, three answers each, one of which is what a doorman does. Pure. */
public final class Portineria {
	/** What happens; which of the three answers is right. */
	public enum Caso {
		PACCO(0), VOLANTINI(2), CHIAVI(1), PERDITA(0), BAMBINI(1), SCONOSCIUTO(2), ASCENSORE(1), GATTO(0);

		public final int giusta;

		Caso(int right) {
			giusta = right;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** How many things happen in a morning; what each done well is worth, in cents, and what one gets in any case. */
	public static final int QUANTI = 5;
	public static final long BENE = 700, FISSO = 1_000;

	private Portineria() {
	}

	/** What happens on a morning in a building: never the same thing twice. */
	public static List<Caso> mattina(String building, long day) {
		List<Caso> all = new ArrayList<>(List.of(Caso.values()));
		all.sort(java.util.Comparator.comparingLong(c -> CityHash.mix(building.hashCode() * 31L ^ day * 7_907L ^ c.ordinal() * 104_729L)));
		return List.copyOf(all.subList(0, QUANTI));
	}

	public static long paga(int right) {
		return FISSO + right * BENE;
	}
}
