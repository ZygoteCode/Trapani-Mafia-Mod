package it.trapanimafia.sanita;

import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;
import java.util.function.Predicate;

/**
 * Who sits in a waiting room, and why (phase 27 [OS-8]): the grandmother who fell, the boy with his wrist, the fisherman with his hand, whoever waits for somebody else. Ordinary people with ordinary
 * troubles; what is graver has gone in already. Pure.
 */
public enum Storie {
	NONNA(r -> r.identity().female() && r.identity().age() >= 70, null, Gesto.GINOCCHIA, 0), POLSO(r -> r.identity().age() >= 16 && r.identity().age() <= 27, Abito.FASCIATO, Gesto.TELEFONO, 0),
	TURISTI(r -> r.identity().age() >= 28 && r.identity().age() <= 45, null, Gesto.GUARDA_OROLOGIO, 1), PESCATORE(r -> r.profession() == Profession.PESCATORE || !r.identity().female() && r.identity().age() >= 35 && r.identity().age() <= 66,
			Abito.FASCIATO, Gesto.QUANTO_ERA_GRANDE, 0), CALDO(r -> r.identity().age() >= 45 && r.identity().age() <= 80, null, Gesto.SVENTOLA, 1), PANCIA(r -> r.identity().age() >= 20 && r.identity().age() <= 60, null, Gesto.GINOCCHIA, 0),
	SCHIENA(r -> r.identity().age() >= 30 && r.identity().age() <= 62 && !r.identity().female(), null, Gesto.GINOCCHIA, 0), CAVIGLIA(r -> r.identity().age() >= 16 && r.identity().age() <= 34, null, Gesto.TELEFONO, 0),
	CONTROLLO(r -> r.identity().age() >= 66, null, Gesto.LEGGE, 0), BOTTONE(r -> r.identity().female() && r.identity().age() >= 24 && r.identity().age() <= 42, null, Gesto.GINOCCHIA, 0),
	CUOCA(r -> r.identity().age() >= 28 && r.identity().age() <= 64, Abito.FASCIATO, Gesto.CHIACCHIERA, 0), PARENTE(r -> r.identity().age() >= 22 && r.identity().age() <= 75, null, Gesto.GUARDA_OROLOGIO, 0),
	/** Only on the night of the fireworks: light things, and a little ashamed. */
	SCINTILLA(r -> r.identity().age() >= 18 && r.identity().age() <= 50, Abito.FASCIATO, Gesto.MANO_A_CARCIOFO, 2), ORECCHIO(r -> r.identity().age() >= 20 && r.identity().age() <= 70, null, Gesto.GINOCCHIA, 2);

	final Predicate<Resident> chi;
	final Abito abito;
	final Gesto gesto;
	/** 1 for what happens only in summer, 2 for the night of the first of the year. */
	private final int estate;

	Storie(Predicate<Resident> who, Abito dress, Gesto habit, int summer) {
		chi = who;
		abito = dress;
		gesto = habit;
		estate = summer;
	}

	/** How many things each of them may say. */
	static final int FRASI = 2;

	String key(int k) {
		return "trapani_mafia.ospedale.storia." + name().toLowerCase(java.util.Locale.ROOT) + "." + Math.floorMod(k, FRASI);
	}

	/** Who has the k-th chair on a day. */
	static Storie di(String presidio, long day, int k, boolean summer) {
		boolean sparks = it.trapanimafia.core.CityCalendar.cycleDay(day) == 0;
		if (sparks && k % 2 == 0) { // every other chair, that night
			return k % 4 == 0 ? SCINTILLA : ORECCHIO;
		}
		List<Storie> all = List.of(values()).stream().filter(s -> s.estate == 0 || s.estate == 1 && summer).toList();
		// everybody once before anybody twice
		int turn = (int) Math.floorMod(CityHash.mix(presidio.hashCode() * 31L + day * 17L + k / all.size()), (long) all.size());
		return all.get(Math.floorMod(turn + k * 5, all.size()) % all.size());
	}
}
