package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/** Where the parcels between the towns go and what they are paid (phase 20 [PV-34]); {@link Commissioni} has them carried. Pure. */
public final class PacchiPaesi {
	private PacchiPaesi() {
	}

	/** Where the parcel that waits in a town goes: another every two hours of the day, neither the next street nor the other end of the province, no island. Null for the islands and by night. Pure. */
	public static Comuni.Profilo destinazione(String da, long day, double hour) {
		Comuni.Profilo from = Comuni.of(da);
		if (from == null || from.isola() || hour < 8 || hour >= 17 || CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day)) {
			return null;
		}
		int[] a = Piazze.centro(da);
		List<Comuni.Profilo> far = Comuni.all().stream().filter(c -> {
			int[] b = Piazze.centro(c.id());
			double d = Math.hypot(a[0] - b[0], a[1] - b[1]);
			return !c.isola() && d > 4_000 && d < 26_000;
		}).toList();
		return far.isEmpty() ? null : far.get((int) Math.floorMod(CityHash.mix(day * 131 + (int) (hour / 2) * 17L + Comuni.IDS.indexOf(da) * 7919L), (long) far.size()));
	}

	/** What it is paid, in cents: by the way there, more on the days when some road is closed and one has to go round. Pure. */
	public static long compenso(StatoProvincia s, String da, String a) {
		int[] p = Piazze.centro(da), q = Piazze.centro(a);
		double base = 900 + Math.hypot(p[0] - q[0], p[1] - q[1]) * 0.14;
		return Math.round(base * (s != null && s.chiusure.stream().anyMatch(c -> c.chiusa) ? 1.25 : 1) / 10) * 10;
	}
}
