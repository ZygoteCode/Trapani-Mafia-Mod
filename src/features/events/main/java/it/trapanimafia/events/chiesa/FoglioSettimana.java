package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.Lutto;
import it.trapanimafia.events.Nascite;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** What is written on the sheet of a parish for the week, on the board and on the telephone. */
public final class FoglioSettimana {
	private static final String K = PaginaParrocchia.K;

	private FoglioSettimana() {
	}

	/**
	 * The sheet of the week of a parish (phase 23 [CC-48]): who is mourned and when the funeral is, the masses that families have asked for, a child born in the quarter, what is being looked for. All
	 * people of the census; for a death nothing but the name and the hour.
	 */
	public static List<Component> di(Chiesa c, long day) {
		List<Component> out = new ArrayList<>();
		long monday = day - CityCalendar.weekday(day);
		Component mourned = Lutto.annuncio(c.ref(), day);
		if (mourned != null) {
			out.add(mourned);
		}
		Census people = Programme.census();
		List<Resident> about = people == null ? List.of() : people.residents().stream().filter(r -> r.alive && r.identity().age() >= 55 && Math.hypot(r.home().doorX() - c.x(), r.home().doorZ() - c.z()) < 420).limit(40).toList();
		for (int k = 0; k < 2 && about.size() > 6; k++) {
			Resident r = about.get((int) Math.floorMod(CityHash.mix(c.ref() ^ monday * 31 ^ k * 977L), (long) about.size()));
			out.add(Component.translatable(K + "foglio.intenzione", PaginaParrocchia.giorno(monday + 1 + k * 2), r.identity().lastName()));
		}
		Component born = Nascite.annuncio(c.x(), c.z(), day);
		if (born != null) {
			out.add(born);
		}
		out.add(Component.translatable(K + "foglio.cerca." + Math.floorMod(CityHash.mix(c.ref() * 7 ^ monday), 8L)));
		return out;
	}
}
