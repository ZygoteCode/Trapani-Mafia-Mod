package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;

import java.util.ArrayList;
import java.util.List;

/**
 * The leaf of the gates (phase 28 [FA-5]): by day it stands along the wall, at night it is drawn across the lane, a quarter of an hour after the last of those on leave are back; beside the sentry a step stays open for who goes on foot.
 * Pure but for the ground.
 */
final class Cancelli {
	/** When it opens in the morning; when it shuts, and on the night between Saturday and Sunday. */
	static final double APRE = 6, CHIUDE = LiberaUscita.ALLE + 0.25, SABATO = LiberaUscita.SABATO - 24 + 0.25;
	/** How many steps of it there are: across the lane from the third column on the right to the fourth on the left; the row it runs in. */
	static final int PASSI = 8, PRIMO = 3, V = 1, RACCOLTA = 3;

	private Cancelli() {
	}

	/** Whether it is drawn at an hour of a day. */
	static boolean chiuso(long day, double hour) {
		boolean after = CityCalendar.weekday(day) == 6, before = CityCalendar.weekday(day) == 5;
		return hour < APRE && (!after || hour >= SABATO) || !before && hour >= CHIUDE;
	}

	private static SetUps.SetUp anta(Zona z, String when, boolean shut, double from, double to) {
		return new SetUps.SetUp("cancello/" + z.id() + "/" + when, z.x(0, V), z.z(0, V), from, to, () -> {
			Pieces p = new Pieces();
			int y = CityTerrain.standY(z.varco()[0], z.varco()[1]);
			for (int k = 0; k < (shut ? PASSI : RACCOLTA); k++) { // drawn back, one sees the end of it along the wall
				int u = shut ? PRIMO - k : -6 - k;
				p.add("anta_caserma", z.x(u, V), y, z.z(u, V), z.way(2));
			}
			return p.blocks();
		});
	}

	static List<SetUps.SetUp> cose(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		boolean after = CityCalendar.weekday(day) == 6, before = CityCalendar.weekday(day) == 5;
		for (Zona z : ZoneMilitari.aperte()) {
			if (after) {
				out.add(anta(z, "festa", false, 0, SABATO));
			}
			out.add(anta(z, "notte", true, after ? SABATO : 0, APRE));
			out.add(anta(z, "giorno", false, APRE, before ? 24 : CHIUDE));
			if (!before) {
				out.add(anta(z, "sera", true, CHIUDE, 24));
			}
		}
		return out;
	}
}
