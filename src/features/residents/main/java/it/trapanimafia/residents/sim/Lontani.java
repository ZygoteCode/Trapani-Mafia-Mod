package it.trapanimafia.residents.sim;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The children who have gone away (phase 9 [20]): the province loses forty-one young graduates in a thousand every year, and in many houses there is a room kept as it
 * was. Who they are, where they live and what they do follows from their parents alone, so it is always the same and nobody has to keep it; they come home in August
 * and for Christmas (Visitors). Pure.
 */
public final class Lontani {
	/**
	 * A child who lives far away.
	 *
	 * @param job the last part of the key of what they do: trapani_mafia.lontano.lavoro.<job>
	 */
	public record Figlio(String name, String surname, boolean female, int age, String city, String job) {
	}

	private static final List<String> CITIES = List.of("Milano", "Milano", "Milano", "Torino", "Torino", "Bologna", "Bologna", "Roma", "Firenze", "Londra", "Berlino", "Monaco", "Parigi", "Dublino", "Barcellona", "Bruxelles");
	public static final List<String> JOBS = List.of("ingegnere", "infermiere", "ricerca", "insegnante", "cucina", "informatica", "architetto", "medico", "contabile", "treni");
	/** What goes into the parcel from home: three of these, things of the mod by their names. */
	public static final List<String> GOODS = List.of("busiate", "olive_condite", "pecorino", "sale_trapani", "torrone", "mandorle", "pomodori", "aglio_nubia", "calia_simenza", "semola");
	/** Of a hundred households with parents of that age, how many have one. */
	private static final int SHARE = 24;

	private Lontani() {
	}

	/** The child of a parent who lives far away, or null. Both parents have the same one. */
	public static Figlio of(Resident parent) {
		int age = parent.identity().age();
		if (age < 50 || age > 79 || parent.home().household() < 0) {
			return null;
		}
		SplittableRandom rng = new SplittableRandom(CityHash.mix(parent.home().household() * 2_147_483_629L + parent.home().buildingRef()));
		if (rng.nextInt(100) >= SHARE) {
			return null;
		}
		boolean female = rng.nextBoolean();
		int years = 24 + rng.nextInt(8);
		String name = NameBank.firstName(female, years, rng), city = CITIES.get(rng.nextInt(CITIES.size())), job = JOBS.get(rng.nextInt(JOBS.size()));
		return new Figlio(name, parent.identity().lastName(), female, years, city, job);
	}

	/** The three things a household still needs for the parcel, the same all day. */
	public static List<String> parcel(int household, long day) {
		List<String> all = new ArrayList<>(GOODS), out = new ArrayList<>();
		long h = CityHash.mix(household * 1_299_709L + day);
		for (int k = 0; k < 3; k++) {
			out.add(all.remove((int) Math.floorMod(h >>> 9 * k, (long) all.size())));
		}
		return out;
	}

	/** Whether those who are away are at home on a day: the middle of August, with the Madonna, and Christmas; each comes and leaves on a day of their own. */
	public static boolean home(Resident parent, long day) {
		int cycle = CityCalendar.cycleDay(day), own = (int) Math.floorMod(CityHash.mix(parent.home().household() * 31L + 7), 100L);
		if (cycle >= CityCalendar.FESTA_DAY - 3 && cycle <= CityCalendar.FESTA_DAY + 2) {
			return own < 80 && cycle >= CityCalendar.FESTA_DAY - 3 + own % 3 && cycle <= CityCalendar.FESTA_DAY + own % 3;
		}
		return DailyEvents.christmas(day) && cycle != DailyEvents.CHRISTMAS_FROM && own % 2 == 0;
	}

	/** Whether they arrive on a day, and whether they leave. */
	public static boolean arrives(Resident parent, long day) {
		return home(parent, day) && !home(parent, day - 1);
	}

	public static boolean leaves(Resident parent, long day) {
		return home(parent, day) && !home(parent, day + 1);
	}
}
