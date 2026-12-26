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

	/** The banner, the gazebos of the feasts, the beds of a difficult day; on the day -1 those of the first difficult day there is. */
	public static List<SetUps.SetUp> piazza(long day) {
		long that = day;
		while (day < 0 && Voce.maxi(that) == null) {
			that++;
		}
		return InPiazza.pezzi(that);
	}

	public static List<SetUps.SetUp> sangue(long day) {
		return Donatori.banco(day);
	}
}
