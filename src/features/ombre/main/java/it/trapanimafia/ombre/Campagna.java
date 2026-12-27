package it.trapanimafia.ombre;

import it.trapanimafia.events.TeleDrepano;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.vehicles.Radio;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;

import java.util.ArrayList;
import java.util.List;

/**
 * The campaign (phase 30 [DD-29]): posters beside the stops of the bus, a line on Tele Drepano, one on Radio Tramontana, some news of where the van is. A subject for each month: the slogan, a friend who is unwell, the open door, the chairs.
 * Every word of it is of the game: no real campaign is copied. It is there at every level.
 */
final class Campagna {
	private static final String N = "trapani_mafia.news.special.ombre_";

	private Campagna() {
	}

	static void register() {
		SetUps.register(Campagna::manifesti);
		TeleDrepano.SPOT.add(day -> "trapani_mafia.ombre.campagna.tv." + Prevenzione.tema(day));
		Radio.MESSAGGI.add(day -> "trapani_mafia.ombre.campagna.radio." + Prevenzione.tema(day));
		NewsDesk.addSpecial(Campagna::notizia);
	}

	/** What the Gazzetta says of it: the day itself, never an evening. */
	static String notizia(long day) {
		if (Regole.permesso(Regole.Cosa.STORIE) && Perdita.saputo(day)) { // before anything else
			return Notizie.di(day);
		}
		if (Prevenzione.giornata(day)) {
			return N + "giornata";
		}
		Prevenzione.Cortile school = Prevenzione.scuola(day);
		if (school != null) {
			return N + "scuola|" + school.nome();
		}
		Prevenzione.Sosta s = Prevenzione.camper(day);
		return s != null && s.dalle() < 12 ? N + "camper|" + s.nome() : Prevenzione.tema(day) != Prevenzione.tema(day - 1) ? N + "manifesti" : Regole.permesso(Regole.Cosa.STORIE) ? Notizie.di(day) : null;
	}

	static List<SetUps.SetUp> manifesti(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		String piece = "totem_campagna_" + Prevenzione.tema(day);
		for (int[] at : Prevenzione.manifesti()) {
			out.add(new SetUps.SetUp("campagna/" + at[0] + "/" + at[1], at[0], at[1], 0, 24, () -> new Pieces().add(piece, at[0], CityTerrain.standY(at[0], at[1]), at[1], at[2]).blocks()).vicino(2));
		}
		return out;
	}
}
