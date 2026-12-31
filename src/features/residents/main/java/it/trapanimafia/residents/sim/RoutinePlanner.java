package it.trapanimafia.residents.sim;

import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook.Place;

import java.util.UUID;

/**
 * Daily routines of Trapani: early bars, shops closed for the afternoon "controra" (13-16:30),
 * evening passeggiata on the Corso and the sea front, Sunday mass, fishermen out before dawn.
 * Deterministic per (resident, day): the same resident does the same thing on reload.
 */
public final class RoutinePlanner {
	private RoutinePlanner() {
	}

	/** Hour of day (0-24) from the overworld clock (tick 0 = 06:00). */
	public static double hour(long clockTime) {
		return it.trapanimafia.core.CityCalendar.hour(clockTime);
	}

	public static long day(long clockTime) {
		return it.trapanimafia.core.CityCalendar.day(clockTime);
	}

	/** 0 = Monday ... 6 = Sunday. */
	public static int weekday(long day) {
		return it.trapanimafia.core.CityCalendar.weekday(day);
	}

	private static int roll(Resident r, long day, int salt) {
		long h = r.id().getMostSignificantBits() ^ (r.id().getLeastSignificantBits() * 31) ^ (day * 0x9E3779B97F4A7C15L) ^ salt;
		h ^= h >>> 33;
		h *= 0xff51afd7ed558ccdL;
		h ^= h >>> 33;
		return (int) Math.floorMod(h, 100L);
	}

	/**
	 * The activity of a resident now. On scirocco days the controra lasts until six: whoever is free stays home with
	 * the shutters closed (walks, errands and visits wait for the evening); work and school go on.
	 */
	public static Activity activity(Resident r, long clockTime) {
		Activity a = plannedActivity(r, clockTime);
		if (a == Activity.WORK && r.work().poiRef() != 0 && !Turni.propri(r, day(clockTime))) { // the shop is shut for holidays, for rest, for a mourning (phase 22 [CO-2])
			it.trapanimafia.world.city.CityFeatures.Poi shop = it.trapanimafia.world.guide.Luoghi.di(r.work().poiRef(), r.work().x(), r.work().z());
			if (shop != null && it.trapanimafia.world.guide.Bottega.chiusa(shop.kind(), shop.osmRef(), day(clockTime))) {
				a = hour(clockTime) >= 10 && hour(clockTime) < 12 || hour(clockTime) >= 17.5 ? Activity.PASSEGGIATA : Activity.HOME;
			}
		}
		if ((a == Activity.PASSEGGIATA || a == Activity.MARKET || a == Activity.VISIT)
				&& it.trapanimafia.core.CityWeather.sciroccoAfternoon(day(clockTime), hour(clockTime))) {
			return Activity.HOME;
		}
		// when it rains most put off what can wait; the others go with the umbrella (phase 20 [PV-40])
		if (a == Activity.PASSEGGIATA || a == Activity.MARKET || a == Activity.VISIT) {
			int mm = it.trapanimafia.core.provincia.Allerte.piove(day(clockTime), hour(clockTime));
			if (mm > 0 && roll(r, day(clockTime), 57) < (mm >= 28 ? 90 : mm >= 10 ? 68 : 35)) {
				return Activity.HOME;
			}
		}
		return a;
	}

	private static Activity plannedActivity(Resident r, long clockTime) {
		long day = day(clockTime);
		int wd = weekday(day);
		// the patron saint's day is lived like a Sunday: mass, lunch with the family, the evening walk
		boolean sunday = wd == 6 || it.trapanimafia.core.CityCalendar.holiday(day);
		boolean saturday = wd == 5;
		double h = (hour(clockTime) + r.habits().scheduleOffsetMinutes() / 60.0 + 24.0) % 24.0;
		Profession job = r.profession();
		boolean male = !r.identity().female();
		int age = r.identity().age();

		if (Turni.alBanco(r, day, hour(clockTime))) {
			return Activity.WORK; // before the sleep: the pub shuts at two
		}
		boolean own = Turni.propri(r, day); // when they work the place has just said
		if (own && h >= 6 && h < 13.5 && Turni.diNotte(r, day)) {
			return Activity.SLEEP;
		}
		if (job.schedule() != Profession.Schedule.BAKERY && job.schedule() != Profession.Schedule.FISHING
				&& job.schedule() != Profession.Schedule.SHIFT && (h >= 23.5 || h < 6.5)) {
			if (saturday && age >= 16 && age < 40 && h >= 23.5 && roll(r, day, 1) < 50) {
				return Activity.PASSEGGIATA; // Saturday night out
			}
			return Activity.SLEEP;
		}
		switch (job.schedule()) {
			case CHILD -> {
				if (age >= 3 && !sunday && !saturday && h >= 8.5 && h < 13 && it.trapanimafia.core.DailyEvents.school(day)) {
					return Activity.SCHOOL;
				}
				if (h >= 17.5 && h < 19.5 && roll(r, day, 2) < 60) {
					return Activity.PASSEGGIATA;
				}
				return h >= 21 ? Activity.SLEEP : Activity.HOME;
			}
			case STUDENT -> {
				if (!sunday && h >= 8 && h < 13.5 && (!saturday || age < 14) && it.trapanimafia.core.DailyEvents.school(day)) {
					return Activity.SCHOOL;
				}
				if (h >= 13.5 && h < 16) {
					return Activity.LUNCH;
				}
				if (h >= 16.5 && h < 20 && roll(r, day, 3) < (sunday || saturday ? 80 : 55)) {
					return roll(r, day, 4) < 25 ? Activity.BAR : Activity.PASSEGGIATA;
				}
				if (h >= 21 && h < 23.5 && (saturday || sunday) && roll(r, day, 5) < 60) {
					return Activity.PASSEGGIATA;
				}
				return Activity.HOME;
			}
			case RETIRED -> {
				if (sunday && h >= 10 && h < 12 && roll(r, day, 6) < 65) {
					return Activity.CHURCH;
				}
				if (h >= 8 && h < 10.5) {
					return male ? (roll(r, day, 7) < 70 ? Activity.BAR : Activity.MARKET) : (roll(r, day, 7) < 50 ? Activity.MARKET : Activity.HOME);
				}
				if (h >= 10.5 && h < 12.5) {
					return roll(r, day, 8) < 40 ? Activity.PASSEGGIATA : (!male && roll(r, day, 9) < 25 ? Activity.CHURCH : Activity.HOME);
				}
				if (h >= 12.5 && h < 16.5) {
					return Activity.LUNCH;
				}
				if (h >= 16.5 && h < 19.5) {
					return male ? (roll(r, day, 10) < 65 ? Activity.BAR : Activity.PASSEGGIATA)
							: (roll(r, day, 10) < 35 ? Activity.VISIT : roll(r, day, 11) < 50 ? Activity.PASSEGGIATA : Activity.HOME);
				}
				return h >= 22 ? Activity.SLEEP : Activity.HOME;
			}
			case HOME -> {
				if (h >= 9 && h < 11) {
					return job == Profession.CASALINGO ? Activity.MARKET : (roll(r, day, 12) < 50 ? Activity.BAR : Activity.HOME);
				}
				if (h >= 13 && h < 16) {
					return Activity.LUNCH;
				}
				if (h >= 17.5 && h < 20.5 && roll(r, day, 13) < 45) {
					return Activity.PASSEGGIATA;
				}
				return Activity.HOME;
			}
			case FISHING -> {
				if (h >= 3.5 && h < 11) {
					return Activity.FISHING;
				}
				if (h >= 11 && h < 13) {
					return Activity.MARKET;
				}
				if (h >= 13 && h < 17) {
					return Activity.SLEEP;
				}
				if (h >= 17 && h < 20) {
					return Activity.BAR;
				}
				return h >= 21.5 || h < 3.5 ? Activity.SLEEP : Activity.HOME;
			}
			case FIELD -> {
				// with the light: early and late in the hot months, the middle of the day in winter; on Sunday the mass or the bar
				int month = it.trapanimafia.core.provincia.Tempo.mese(day);
				boolean summer = month >= 5 && month <= 9;
				if (sunday) {
					return h >= 10 && h < 11.5 && roll(r, day, 33) < 45 ? Activity.CHURCH : h >= 12.5 && h < 16 ? Activity.LUNCH : h >= 17 && h < 20 ? roll(r, day, 34) < 60 ? Activity.BAR : Activity.PASSEGGIATA : Activity.HOME;
				}
				if (summer ? h >= 6.5 && h < 11.5 || h >= 17 && h < 19.5 : h >= 7.2 && h < 12.3 || h >= 13.8 && h < 16.8) {
					return Activity.CAMPI;
				}
				return h >= 11.5 && h < 16 ? Activity.LUNCH : h >= 19.5 && h < 21.5 && roll(r, day, 35) < 55 ? Activity.BAR : h >= 22 ? Activity.SLEEP : Activity.HOME;
			}
			case BAKERY -> {
				if (!own && h >= 3 && h < 11) {
					return Activity.WORK;
				}
				if (h >= 13 && h < 17) {
					return Activity.SLEEP;
				}
				if (h >= 17 && h < 20 && roll(r, day, 14) < 50) {
					return Activity.BAR;
				}
				return h >= 20.5 || h < (own ? 6.5 : 3) ? Activity.SLEEP : Activity.HOME;
			}
			case SHIFT -> {
				int shift = (int) Math.floorMod(r.id().getLeastSignificantBits() + day, 3L);
				boolean on = switch (shift) {
					case 0 -> h >= 6 && h < 14;
					case 1 -> h >= 14 && h < 22;
					default -> h >= 22 || h < 6;
				};
				if (on) {
					return Activity.WORK;
				}
				boolean night = shift == 2 ? (h >= 7 && h < 14) : (h >= 23.5 || h < 6.5);
				return night ? Activity.SLEEP : (h >= 18 && h < 20 && roll(r, day, 15) < 40 ? Activity.PASSEGGIATA : Activity.HOME);
			}
			case CHURCH -> {
				if ((h >= 7 && h < 12) || (h >= 17 && h < 20) || (sunday && h >= 8 && h < 13)) {
					return Activity.WORK;
				}
				return h >= 13 && h < 16 ? Activity.LUNCH : Activity.HOME;
			}
			case SHOP_EARLY -> {
				if (!own && Math.floorMod(r.id().getMostSignificantBits(), 2L) == 0 ? h >= 6 && h < 14 : !own && h >= 14 && h < 22) {
					return Activity.WORK;
				}
				return h >= 13 && h < 16 ? Activity.LUNCH : (h >= 18 && h < 20 && roll(r, day, 16) < 40 ? Activity.PASSEGGIATA : Activity.HOME);
			}
			case RESTAURANT -> {
				if (!own && ((h >= 11 && h < 15) || (h >= 19 && h < 23.5))) {
					return sunday && roll(r, day, 17) < 20 ? Activity.HOME : Activity.WORK;
				}
				return h >= 0 && h < 9 ? Activity.SLEEP : Activity.HOME;
			}
			case MARKET -> {
				if (!own && !sunday && h >= 5.5 && h < 13) {
					return Activity.WORK;
				}
				if (h >= 13 && h < 16) {
					return Activity.LUNCH;
				}
				return h >= 16.5 && h < 19 && roll(r, day, 18) < 50 ? Activity.BAR : Activity.HOME;
			}
			case SCHOOL -> {
				if (!sunday && h >= 8 && h < 13.5 || Turni.guardia(r, day, hour(clockTime))) {
					return Activity.WORK;
				}
				if (h >= 13.5 && h < 16) {
					return Activity.LUNCH;
				}
				return h >= 18 && h < 20 && roll(r, day, 19) < 35 ? Activity.PASSEGGIATA : Activity.HOME;
			}
			case SHOP -> {
				if (sunday) {
					if (h >= 10 && h < 11 && roll(r, day, 20) < 30) {
						return Activity.CHURCH;
					}
					return h >= 11 && h < 13 && roll(r, day, 21) < 50 ? Activity.PASSEGGIATA
							: h >= 13 && h < 16.5 ? Activity.LUNCH : h >= 18 && h < 21 && roll(r, day, 22) < 60 ? Activity.PASSEGGIATA : Activity.HOME;
				}
				if (!own && ((h >= 8.5 && h < 13) || (h >= 16.5 && h < 20))) {
					return Activity.WORK;
				}
				if (own && (h >= 10 && h < 12 || h >= 17.5 && h < 19.5) && roll(r, day, 58) < 55) {
					return Activity.PASSEGGIATA; // the day of rest, or the other half of the day
				}
				if (h >= 13 && h < 16.5) {
					return Activity.LUNCH;
				}
				return h >= 21 && h < 22.5 && roll(r, day, 23) < 30 ? Activity.PASSEGGIATA : Activity.HOME;
			}
			case CASERMA -> {
				// in at half past seven, out at half past four; in the evening the young ones go for a walk in the centre, longer on Saturdays (phase 28 [FA-6, FA-9])
				if (!sunday && !saturday && h >= 7.5 && h < 16.6) {
					return Activity.WORK;
				}
				double late = saturday ? 24 : 22.8;
				if (h >= 18.5 && h < late && roll(r, day, 41) < (age < 32 ? saturday ? 62 : 44 : 16)) {
					return h >= 20 && h < 21.4 && roll(r, day, 42) < 45 ? Activity.RESTAURANT : roll(r, day, 43) < 30 ? Activity.BAR : Activity.PASSEGGIATA;
				}
				if ((sunday || saturday) && h >= 10 && h < 12.5) {
					return roll(r, day, 44) < 45 ? Activity.BAR : roll(r, day, 45) < 30 ? Activity.MARKET : Activity.HOME;
				}
				return h >= 13 && h < 15 ? Activity.LUNCH : Activity.HOME;
			}
			case OFFICE -> {
				if (Turni.guardia(r, day, hour(clockTime))) {
					return Activity.WORK;
				}
				if (sunday || saturday) {
					if (h >= 10 && h < 12.5) {
						return roll(r, day, 24) < 40 ? Activity.BAR : roll(r, day, 25) < 40 ? Activity.MARKET : Activity.HOME;
					}
					if (h >= 13 && h < 15.5 && sunday && roll(r, day, 30) < 25 || h >= 20 && h < 22.5 && roll(r, day, 31) < 30) {
						return Activity.RESTAURANT; // the Sunday lunch, the trattoria of the Saturday night
					}
					return h >= 13 && h < 16 ? Activity.LUNCH : h >= 18 && h < 21 && roll(r, day, 26) < 55 ? Activity.PASSEGGIATA : Activity.HOME;
				}
				if (h >= 7.5 && h < 8 && roll(r, day, 27) < 50) {
					return Activity.BAR;
				}
				if ((h >= 8 && h < 13.5) || (h >= 15.5 && h < 18.5 && roll(r, day, 28) < 60)) {
					return Activity.WORK;
				}
				if (h >= 13.5 && h < 15.5) {
					return roll(r, day, 32) < 12 ? Activity.RESTAURANT : Activity.LUNCH;
				}
				return h >= 18.5 && h < 20.5 && roll(r, day, 29) < 40 ? Activity.PASSEGGIATA : Activity.HOME;
			}
		}
		return Activity.HOME;
	}

	/** Block column where the resident should be for an activity. */
	public static int[] target(Resident r, Activity a, PlaceBook places, Census census) {
		int[] away = Programme.altrove.apply(r);
		int hx = away != null ? away[0] : r.home().doorX(), hz = away != null ? away[1] : r.home().doorZ();
		switch (a) {
			case WORK, FISHING, CAMPI -> {
				if (r.profession() == Profession.GIORNALISTA && !places.newsrooms.isEmpty()) {
					return new int[]{places.newsrooms.getFirst().x(), places.newsrooms.getFirst().z()};
				}
				if (r.work().hasPlace()) {
					return new int[]{r.work().x(), r.work().z()};
				}
				return new int[]{hx, hz};
			}
			case SCHOOL -> {
				Place s = PlaceBook.nearest(places.schools, hx, hz);
				return s == null ? new int[]{hx, hz} : new int[]{s.x(), s.z()};
			}
			case BAR -> {
				// half of the old men go to the club rather than to the bar, where there is one in the neighbourhood
				Place club = r.profession() == Profession.PENSIONATO && !r.identity().female() && Math.floorMod(r.id().getLeastSignificantBits(), 2L) == 0
						? PlaceBook.nearest(places.clubs, hx, hz) : null;
				if (club != null && club.distanceSq(hx, hz) < 500 * 500) {
					return new int[]{club.x(), club.z()};
				}
				return new int[]{r.habits().barX(), r.habits().barZ()};
			}
			case PASSEGGIATA -> {
				return new int[]{r.habits().strollX(), r.habits().strollZ()};
			}
			case CHURCH -> {
				return new int[]{r.habits().churchX(), r.habits().churchZ()};
			}
			case MARKET -> {
				// the market for some, for the others the shops near home: everybody has a favourite
				int habit = (int) Math.floorMod(r.id().getLeastSignificantBits(), 30L);
				Place m = habit % 3 == 0 || places.shops.isEmpty() ? PlaceBook.nearest(places.markets, hx, hz) : PlaceBook.nearAmong(places.shops, hx, hz, 10, habit / 3);
				return m == null ? new int[]{r.habits().strollX(), r.habits().strollZ()} : new int[]{m.x(), m.z()};
			}
			case RESTAURANT -> {
				Place t = PlaceBook.nearAmong(places.restaurants, hx, hz, 8, (int) Math.floorMod(r.id().getMostSignificantBits(), 8L));
				return t == null ? new int[]{r.habits().barX(), r.habits().barZ()} : new int[]{t.x(), t.z()};
			}
			case VISIT -> {
				for (UUID id : r.family().children()) {
					Resident c = census.get(id);
					if (c != null && c.home().household() != r.home().household()) {
						return new int[]{c.home().doorX(), c.home().doorZ()};
					}
				}
				for (UUID id : r.family().friends()) {
					Resident f = census.get(id);
					if (f != null) {
						return new int[]{f.home().doorX(), f.home().doorZ()};
					}
				}
				return new int[]{r.habits().strollX(), r.habits().strollZ()};
			}
			default -> {
				return new int[]{hx, hz};
			}
		}
	}

	/** How far from its target a resident roams while there (passeggiata = along the street). */
	public static int roamRadius(Activity a) {
		return switch (a) {
			case PASSEGGIATA -> 14;
			case MARKET -> 7;
			case BAR, CHURCH, VISIT, RESTAURANT -> 4;
			case FISHING -> 6;
			case CAMPI -> 9;
			default -> 3;
		};
	}
}
