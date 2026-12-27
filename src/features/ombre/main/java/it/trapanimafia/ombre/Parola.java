package it.trapanimafia.ombre;

import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Trait;
import it.trapanimafia.world.gen.CityHash;

/**
 * What people make of the house on the avenue (phase 30 [DD-35]): somebody helps, somebody crosses the street, somebody talks behind one's back. It comes from who they are, what they do and how they are made, never from where they live; whoever
 * sees people for their trade, or has been through it, knows better. Nobody is stuck with it: one may be given something to think about. Pure.
 */
final class Parola {
	enum Modo {
		AIUTA, EVITA, SPARLA;

		String topic() {
			return "ombre_" + name().toLowerCase(java.util.Locale.ROOT);
		}

		/** After somebody has said the right thing to them: one step. */
		Modo meglio() {
			return this == SPARLA ? EVITA : AIUTA;
		}
	}

	/** Those who see people as they are, for their trade. */
	private static final java.util.Set<Profession> SANNO = java.util.Set.of(Profession.PRETE, Profession.MEDICO, Profession.INFERMIERE, Profession.FARMACISTA, Profession.INSEGNANTE);
	private static final long SALE = 0x7A1EB0CCAL;

	private Parola() {
	}

	/** Null for whoever has nothing to say about it: the young, whoever is here for a week, those of the organisations. */
	static Modo di(Resident r, long day) {
		if (r.identity().age() < 18 || r.profession() == Profession.TURISTA || !r.faction.isEmpty()) {
			return null;
		}
		if (SANNO.contains(r.profession()) || Cammino.di(r, day) != null) {
			return Modo.AIUTA;
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ SALE);
		int kind = 50 + v(r, Trait.GENEROSO, 16) + v(r, Trait.SOCIEVOLE, 8) + v(r, Trait.ONESTO, 8) + v(r, Trait.ROMANTICO, 6) - v(r, Trait.DIFFIDENTE, 14) - v(r, Trait.PAUROSO, 12) - v(r, Trait.PETTEGOLO, 16) - v(r, Trait.PERMALOSO, 10) - v(r, Trait.OPPORTUNISTA, 10);
		int sharp = 26 + v(r, Trait.PETTEGOLO, 34) + v(r, Trait.IRACONDO, 18) + v(r, Trait.PERMALOSO, 12) + v(r, Trait.OPPORTUNISTA, 10) - v(r, Trait.RISERVATO, 16) - v(r, Trait.GENEROSO, 14);
		return Math.floorMod(h, 100L) < kind ? Modo.AIUTA : Math.floorMod(h >>> 16, 100L) < sharp ? Modo.SPARLA : Modo.EVITA;
	}

	private static int v(Resident r, Trait t, int much) {
		return r.has(t) ? much : 0;
	}

	/** Whether a word is enough for them to think again: the more they trust who says it, and how they are made. {@code trust} from 0 to 100. */
	static boolean ripensa(Resident r, int trust) {
		int chance = 45 + trust / 2 - v(r, Trait.TESTARDO, 30) + v(r, Trait.CURIOSO, 15) + v(r, Trait.GENEROSO, 10);
		return Math.floorMod(CityHash.mix(r.id().getMostSignificantBits() ^ SALE * 3), 100L) < chance;
	}
}
