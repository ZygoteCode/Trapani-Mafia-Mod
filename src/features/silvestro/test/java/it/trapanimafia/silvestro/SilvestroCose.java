package it.trapanimafia.silvestro;

import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;

import java.util.ArrayList;
import java.util.List;

/** What stands in the streets in those days, without a game: for the previews (phase 31). */
public final class SilvestroCose {
	private SilvestroCose() {
	}

	/** Everything of a day in a rectangle. */
	public static List<SetUp> di(long day, int x0, int z0, int x1, int z1) {
		List<SetUp> out = new ArrayList<>(Barca.cose(day));
		out.addAll(Cordone.cose(day));
		boolean wide = (x1 - x0) * (long) (z1 - z0) > 1_000_000; // a whole town: only what stands by its doors
		for (SetUps.Around one : wide ? List.<SetUps.Around>of(Esposti::intorno) : List.<SetUps.Around>of(Palchi::intorno, Esposti::intorno, Mattino::intorno, Comitato::intorno, Marina::intorno)) {
			for (int x = Math.floorDiv(x0, 128) * 128; x < x1; x += 128) {
				for (int z = Math.floorDiv(z0, 128) * 128; z < z1; z += 128) {
					List<SetUp> some = null;
					for (int t = 0; t < 200 && some == null; t++) { // it looks for them aside
						some = one.of(day, x, z, 128);
						if (some == null) {
							java.util.concurrent.locks.LockSupport.parkNanos(25_000_000);
						}
					}
					out.addAll(some == null ? List.of() : some);
				}
			}
		}
		out.removeIf(s -> s.x() < x0 || s.x() >= x1 || s.z() < z0 || s.z() >= z1);
		return out;
	}
}
