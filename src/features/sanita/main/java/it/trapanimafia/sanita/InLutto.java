package it.trapanimafia.sanita;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.events.Lutto;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/**
 * The morning after a death, in a corridor of the hospital (phase 27 [OS-45]): the family of who is mourned, the priest who has come, nobody else. The dead are never seen, nor is the room; there is nothing to do but to say a word, or to
 * bring a flower. Nobody jokes, and nothing is given for it. Server thread.
 */
final class InLutto {
	/** From when to when they are there. */
	private static final double DALLE = 8, ALLE = 11.5;
	static final Oggi DETTO = new Oggi("sanita_condoglianze");

	private InLutto() {
	}

	/** Every two seconds. */
	static void tick(ServerLevel city, long day, double hour) {
		if (hour < DALLE || hour >= ALLE || Telefonata.scuola()) {
			return;
		}
		List<Resident> family = Lutto.famiglia(day);
		if (family.isEmpty()) {
			return;
		}
		Presidio p = Presidio.di(Presidio.TRAPANI);
		Sala hall = Reparti.sale(p).stream().filter(s -> s.stanza() == Stanza.ATTESA && s.piano() > 0).findFirst().orElse(null);
		if (hall == null) {
			return;
		}
		int[][] about = {{0, 0}, {1, 0}, {0, 1}, {1, 1}};
		for (int k = 0; k < Math.min(3, family.size()); k++) {
			Custodi.tieni(city, "lutto/" + k, family.get(k), hall.x() + about[k][0], hall.y(), hall.z() + about[k][1], 2, Abito.ABITO_SCURO, null, null, Gesto.MANI_DIETRO);
		}
		Custodi.tiene(city, "lutto/prete", 6_000, r -> r.alive && r.profession() == it.trapanimafia.residents.model.Profession.PRETE, hall.x() + about[3][0], hall.y(), hall.z() + about[3][1], 0, Abito.PRETE, null, null, Gesto.MANI_DIETRO);
	}
}
