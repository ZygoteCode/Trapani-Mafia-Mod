package it.trapanimafia.vehicles.client;

import it.trapanimafia.vehicles.Torretta;
import it.trapanimafia.vehicles.VehicleEntity;

/** Where a turret points on the screen, for who draws a sight over it (phase 28 [FA-47]). */
public final class PuntaTorre {
	private PuntaTorre() {
	}

	public static Torretta di(VehicleEntity v, float partial) {
		Cingoli.Moto m = Cingoli.Moto.di(v);
		return new Torretta(m.giro(partial), m.alza(partial));
	}
}
