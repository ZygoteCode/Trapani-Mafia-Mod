package it.trapanimafia.sanita;

import it.trapanimafia.world.live.SetUps;

import java.util.List;

/** The set-ups of the care near home, for the previews of the city. */
public final class VentoAmicoSede {
	private VentoAmicoSede() {
	}

	public static List<SetUps.SetUp> di(long day) {
		return VentoAmico.sede(day);
	}

	public static List<SetUps.SetUp> serd(long day) {
		return Serd.sede(day);
	}

	public static List<SetUps.SetUp> sangue(long day) {
		return Donatori.banco(day);
	}
}
