package it.trapanimafia.personaggi;

import com.google.gson.GsonBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Aspetto;
import it.trapanimafia.residents.model.Parte;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Vestire;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.RoutinePlanner;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes who is about in a place of the province at a day and an hour, for the previews without the game (tools/preview_gente.py): the people the game itself would put there,
 * with the look, the things in the hands and the gestures it would give them. {@code TRAPANI_GENTE="name:x0,z0,x1,z1@day:hour;..."}, into build/anteprime-gente.
 */
class GenteAnteprimaTest {
	private static final Path OUT = Path.of(System.getProperty("user.dir")).resolve(Path.of("build", "anteprime-gente"));

	@Test
	void writesWhoIsAbout() throws Exception {
		String asked = System.getenv("TRAPANI_GENTE");
		for (String one : (asked == null || asked.isBlank() ? "salemi:-14000,0,-13000,1000@8:19" : asked).split(";")) {
			String[] parts = one.trim().split("[:@,]");
			int x0 = Integer.parseInt(parts[1]), z0 = Integer.parseInt(parts[2]), x1 = Integer.parseInt(parts[3]), z1 = Integer.parseInt(parts[4]);
			long clock = Math.round((Integer.parseInt(parts[5]) * 24 + Double.parseDouble(parts[6]) - 6) * 1000);
			it.trapanimafia.world.Colture.day(Integer.parseInt(parts[5])); // the work of the fields in its month
			List<Map<String, Object>> people = people(x0, z0, x1, z1, clock);
			Files.createDirectories(OUT);
			Files.writeString(OUT.resolve(parts[0] + ".json"), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(people));
			System.out.println("gente a " + parts[0] + ": " + people.size());
			assertTrue(asked == null || !people.isEmpty(), "nobody at " + parts[0]);
		}
	}

	private static List<Map<String, Object>> people(int x0, int z0, int x1, int z1, long clock) {
		List<Map<String, Object>> out = new ArrayList<>();
		long day = CityCalendar.day(clock);
		char weather = Aspetto.weather(NameDays.dayOfYear(CityCalendar.cycleDay(day)));
		for (Paesani.Gente g : Paesani.around((x0 + x1) / 2, (z0 + z1) / 2, 42)) {
			for (Resident r : g.census().residents()) {
				Activity doing = RoutinePlanner.activity(r, clock);
				int[] at = RoutinePlanner.target(r, doing, g.places(), g.census());
				if (at[0] < x0 || at[0] >= x1 || at[1] < z0 || at[1] >= z1 || !doing.outdoors()) {
					continue;
				}
				Resident.Identity who = r.identity();
				Abitudini.Abitudine habit = Abitudini.of(new Abitudini.Momento(r.profession(), doing, who.female(), who.age(), who.index(), false, true, weather, CityCalendar.weekday(day) == 6,
						CityCalendar.hour(clock), clock / 600, CityCalendar.festa(day)));
				Aspetto look = Aspetto.of(Vestire.look(r, Vestire.per(r.profession(), doing, who.female(), who.age(), who.index()), day));
				Map<String, Object> o = new LinkedHashMap<>();
				o.put("nome", who.firstName() + " " + who.lastName());
				o.put("eta", who.age());
				o.put("donna", who.female());
				o.put("mestiere", r.profession().name());
				o.put("fa", doing.name());
				o.put("x", at[0]);
				o.put("z", at[1]);
				o.put("strati", look.layers().stream().map(l -> List.of(l.name(), l.a(), l.b())).toList());
				o.put("tinte", Map.of("skin", look.skin(), "hair", look.hair(), "eyes", look.eyes(), "lips", look.lips()));
				o.put("parti", look.parts().stream().map(Parte::bones).flatMap(List::stream).toList());
				o.put("largo", look.breadth());
				o.put("testa", habit.head() == null ? null : habit.head().id());
				o.put("mano", habit.hand() == null ? null : habit.hand().id());
				o.put("altra", habit.other() == null ? null : habit.other().id());
				o.put("gesto", habit.habit() == null ? habit.act() == null ? null : habit.act().name() : habit.habit().name());
				out.add(o);
			}
		}
		return out;
	}
}
