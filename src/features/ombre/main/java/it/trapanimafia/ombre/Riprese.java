package it.trapanimafia.ombre;

import it.trapanimafia.realestate.compra.Disegno.Forma;

import java.util.List;

/** The shots, for whoever draws them (phase 30 [DD-6]). Without the second file of the mod there are none, and it is only black. */
public final class Riprese {
	public static final int LARGO = Ripresa.LARGO, ALTO = Ripresa.ALTO;

	private Riprese() {
	}

	private static Ripresa.Scena di(int which) {
		List<Ripresa.Scena> all = Ripresa.tutte();
		return all.isEmpty() ? null : all.get(Math.floorMod(which, all.size()));
	}

	/** Whether the second file of the mod is there. */
	public static boolean presenti() {
		return Modulo.presente();
	}

	public static List<Forma> quadro(int which, double t) {
		Ripresa.Scena s = di(which);
		return s == null ? List.of() : Ripresa.quadro(s, t);
	}

	/** How black the screen is at a part of the shot, 0 to 1. */
	public static double nero(int which, double t) {
		Ripresa.Scena s = di(which);
		return s == null ? t < 0.9 ? 1 : 1 - (t - 0.9) / 0.1 : s.nero(t);
	}
}
