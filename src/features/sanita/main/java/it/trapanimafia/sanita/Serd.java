package it.trapanimafia.sanita;

import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/**
 * The public service for the addictions (phase 27 [OS-33]): a small door on the avenue, somebody who listens, one evening a week a group. One does not have to say one's name. Nothing is told of substances: only that there is a place to
 * go to, that it is free, and that people come out of it. Where it is in the town is a guess of the game.
 */
final class Serd {
	private Serd() {
	}

	private static JsonObject dati() {
		return Territorio.di("serd");
	}

	static int[] porta() {
		return new int[] {dati().get("x").getAsInt(), dati().get("z").getAsInt()};
	}

	private static int way() {
		return dati().get("way").getAsInt();
	}

	static boolean aperto(long day, double hour) {
		return Territorio.feriale(day) && Territorio.dentro(dati().getAsJsonArray("ore"), hour);
	}

	static boolean gruppo(long day, double hour) {
		return CityCalendar.weekday(day) == dati().get("gruppo").getAsInt() && hour >= dati().getAsJsonArray("gruppo_ore").get(0).getAsDouble() && hour < dati().getAsJsonArray("gruppo_ore").get(1).getAsDouble();
	}

	static String orari() {
		return Territorio.orari(dati().getAsJsonArray("ore"));
	}

	static List<SetUps.SetUp> sede(long day) {
		int[] at = porta();
		return List.of(new SetUps.SetUp("118/serd", at[0], at[1], 0, 24, () -> Cabina118.blocchi(at[0], at[1], way(), Cabina118.Casa.SERD)));
	}

	/** Every two seconds. */
	static void presenza(ServerLevel city, long day, double hour) {
		int[] at = porta(), desk = Cabina118.punto(at[0], at[1], way(), 3, 2), by = Cabina118.punto(at[0], at[1], way(), 2, 1);
		double y = CityTerrain.standY(at[0], at[1]);
		if (aperto(day, hour) || gruppo(day, hour)) {
			Custodi.tiene(city, "serd/ascolto", 5_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 32, desk[0], y, desk[1], way() + 1 & 3, null, null, null, Gesto.LEGGE);
		}
		if (gruppo(day, hour)) {
			Custodi.tiene(city, "uscito/gruppo", 5_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 30 && r.identity().age() < 60, by[0], y, by[1], way(), null, null, null, Gesto.BRACCIA_CONSERTE);
		}
	}
}
