package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Messe.Comunita;
import it.trapanimafia.world.live.Concert;
import it.trapanimafia.world.live.SetUps;

import java.util.ArrayList;
import java.util.List;

/**
 * The evenings and the afternoons that come once a year (phase 23 [CC-34, CC-35, CC-36, CC-40]): the organ in the cathedral in Lent and in Advent, the cribs of the parishes, the blessing of the boats at
 * the beginning of the summer, and the supper in the square with which some families end their fast and to which everybody is asked: it is of a lunar year, and so every cycle it comes some days earlier.
 * Of prayers nothing is shown and nothing is heard. Pure but for the map.
 */
public final class Appuntamenti {
	public enum Tipo {
		ORGANO(20.5, 21.8), BARCHE(18, 19.3), CENA(19.6, 22.3),
		/** The evening of the eighth of December: two parishes light the crib they have made, with the children (phase 15). */
		PRESEPE(18, 19.2);

		public final double dalle, alle;

		Tipo(double dalle, double alle) {
			this.dalle = dalle;
			this.alle = alle;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Something that happens on a day at a place. */
	public record Appuntamento(Tipo tipo, int x, int z) {
	}

	/** An evening of Lent and one of Advent; the Sunday of the boats; how many days earlier the supper comes each cycle. */
	public static final int QUARESIMA = CityCalendar.SAN_GIUSEPPE_DAY, AVVENTO = CityCalendar.MORTI_DAY + 2, BARCHE = 13, INDIETRO = 1;
	/** The fishing quay of Via Carolina, where the boats are moored. */
	private static final int[] MOLO = {-1226, 262};
	static final int TAVOLE = 6;
	/** The cribs: from the feast of the Immacolata to the Epiphany; empty until Christmas. */
	private static final String[] PRESEPI = {"paese", "mare", "pane"};

	private Appuntamenti() {
	}

	/** The day of the supper in a cycle: earlier every time, and never on a day of the whole town. */
	public static boolean cena(long day) {
		long cycle = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		int wanted = (int) Math.floorMod(21 - cycle * INDIETRO, (long) CityCalendar.CYCLE);
		for (int k = 0; k < CityCalendar.CYCLE; k++) {
			long d = cycle * CityCalendar.CYCLE + Math.floorMod(wanted - k, CityCalendar.CYCLE);
			if (!CityCalendar.solemn(d) && !CityCalendar.quiet(d) && CityCalendar.cycleDay(d) != CityCalendar.MORTI_DAY) {
				return d == day;
			}
		}
		return false;
	}

	/** What there is in the city on a day. */
	public static List<Appuntamento> di(long day) {
		List<Appuntamento> out = new ArrayList<>();
		int c = CityCalendar.cycleDay(day);
		CityRepository.Loaded city = CityRepository.get();
		if ((c == QUARESIMA || c == AVVENTO) && city != null) {
			for (Poi p : city.data().pois()) {
				String name = p.kind() == PoiKind.PLACE_OF_WORSHIP ? city.data().string(p.name()) : null;
				if (name != null && name.toLowerCase(java.util.Locale.ROOT).contains("cattedrale")) {
					out.add(new Appuntamento(Tipo.ORGANO, p.blockX(), p.blockZ()));
				}
			}
		}
		if (c == BARCHE) {
			out.add(new Appuntamento(Tipo.BARCHE, MOLO[0], MOLO[1]));
		}
		if (cena(day)) {
			out.add(new Appuntamento(Tipo.CENA, Concert.X, Concert.Z));
		}
		if (c == NameDays.cycleDayOf(12, 8) && city != null) {
			out.addAll(accensioni(city, day));
		}
		return out;
	}

	private static volatile long accese = Long.MIN_VALUE;
	private static volatile List<Appuntamento> accensioni = List.of();

	/** The cribs that are lit with the children: two in the city, other ones every year. */
	private static List<Appuntamento> accensioni(CityRepository.Loaded city, long day) {
		if (accese != day) {
			List<Appuntamento> all = new ArrayList<>();
			for (Poi p : city.data().pois()) {
				SetUps.SetUp crib = p.kind() == PoiKind.PLACE_OF_WORSHIP ? presepe(Parrocchie.di(city, p)) : null;
				if (crib != null) {
					all.add(new Appuntamento(Tipo.PRESEPE, crib.x(), crib.z()));
				}
			}
			all.sort(java.util.Comparator.comparingLong(a -> CityHash.mix(a.x * 31L + a.z ^ Math.floorDiv(day, (long) CityCalendar.CYCLE))));
			accensioni = List.copyOf(all.subList(0, Math.min(2, all.size())));
			accese = day;
		}
		return accensioni;
	}

	/** Whether the cribs are out on a day, and whether the manger is still empty. */
	public static boolean presepi(long day) {
		int c = CityCalendar.cycleDay(day);
		return c >= NameDays.cycleDayOf(12, 8) - 1 || c == 0;
	}

	public static boolean vuota(long day) {
		int c = CityCalendar.cycleDay(day);
		return c != 0 && c < CityCalendar.CYCLE - 1;
	}

	/** The crib of a parish, always the same one; two in three make one. Null for the others. */
	public static SetUps.SetUp presepe(Chiesa c) {
		long h = CityHash.mix(c.ref() * 61);
		return c.comunita() != Comunita.PARROCCHIA || Math.floorMod(h, 3L) == 0 ? null
				: Parrocchie.nelSagrato(c, SetUps.FAR + "presepe/" + c.ref(), 0, 24, "presepe_" + PRESEPI[(int) Math.floorMod(h >>> 8, 3L)], 3, 10, true);
	}

	static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (data == null) {
			return null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k : presepi(day) ? data.index().pois(x0, z0, x0 + side - 1, z0 + side - 1) : new int[0]) {
			Poi p = data.data().pois().get(k);
			SetUps.SetUp crib = p.kind() == PoiKind.PLACE_OF_WORSHIP ? presepe(Parrocchie.di(data, p)) : null;
			if (crib != null) {
				out.add(crib);
			}
		}
		for (Appuntamento a : di(day)) {
			for (SetUps.SetUp s : allestimenti(a)) {
				if (s.x() >= x0 && s.x() < x0 + side && s.z() >= z0 && s.z() < z0 + side) {
					out.add(s);
				}
			}
		}
		return out;
	}

	/** What is put up for one of them: the tables of the supper, the flags on the quay. */
	public static List<SetUps.SetUp> allestimenti(Appuntamento a) {
		List<SetUps.SetUp> out = new ArrayList<>();
		double[] at = {a.x + 0.5, a.z + 0.5};
		String name = SetUps.FAR + a.tipo.key() + "/";
		if (a.tipo == Tipo.CENA) {
			for (int n = 0; n < TAVOLE; n++) {
				out.add(FestaPaese.vicino(name + "tavola/" + n, "tavolata_sagra", at, 4 + n * 3, 60, a.tipo.dalle - 1.2, a.tipo.alle + 0.5));
			}
			out.add(FestaPaese.vicino(name + "te", "tavolino_te", at, 5, 40, a.tipo.dalle - 1.2, a.tipo.alle + 0.5));
		} else if (a.tipo == Tipo.BARCHE) { // a line of bunting along the quay, on its poles
			for (int row = 0; row < 3; row++) {
				int z = a.z - 9 + row * 9;
				List<java.util.function.Supplier<java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>>> places = new ArrayList<>();
				for (int shift : new int[] {0, 1, -1, 2, -2, 3, 4}) { // where neither a crate nor a bollard is in the way
					places.add(() -> filo(a.x + shift, z));
				}
				out.add(new SetUps.SetUp(name + "bandierine/" + row, a.x, z, 8, 22, places.getFirst(), List.copyOf(places.subList(1, places.size()))));
			}
		}
		return out;
	}

	/** A string of flags between two poles, from north to south. */
	private static java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> filo(int x, int z) {
		var p = new it.trapanimafia.world.live.Pieces();
		int y = CityTerrain.streetY(x, z) + 1;
		for (int k = 0; k <= 6; k++) {
			for (int h = k % 6 == 0 ? 0 : 3; h < 4; h++) {
				p.add(k % 6 == 0 ? "luminaria_palo" : "bandierine", x, y + h, z + k, 1);
			}
		}
		return p.blocks();
	}

	/** Who goes: from round about, a few in a hundred; the fishermen all to their boats. */
	static Programme.Duty duty(Resident r, long day, double hour) {
		int age = r.identity().age();
		if (hour < 17.5 || age < 6) {
			return null;
		}
		for (Appuntamento a : di(day)) {
			if (hour < a.tipo.dalle - 0.3 || hour >= a.tipo.alle) {
				continue;
			}
			long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 13 ^ a.tipo.ordinal());
			boolean sea = a.tipo == Tipo.BARCHE && r.profession() == it.trapanimafia.residents.model.Profession.PESCATORE;
			if (!sea && (Math.floorMod(h, 100L) >= (a.tipo == Tipo.PRESEPE ? age < 13 ? 34 : 9 : a.tipo == Tipo.ORGANO ? age >= 40 ? 9 : 3 : 7)
					|| Math.hypot(r.home().doorX() - a.x, r.home().doorZ() - a.z) > (a.tipo == Tipo.PRESEPE ? 420 : 1_100))) {
				continue;
			}
			int[] at = posto(a, h >>> 9);
			return new Programme.Duty(a.tipo == Tipo.ORGANO ? Activity.CHURCH : a.tipo == Tipo.CENA ? Activity.LUNCH : Activity.PASSEGGIATA, at[0], at[1]);
		}
		return null;
	}

	/** Where one is: in church wherever there is a pew; by a table; along the quay. */
	public static int[] posto(Appuntamento a, long h) {
		if (a.tipo == Tipo.ORGANO) {
			return new int[] {a.x, a.z};
		}
		if (a.tipo == Tipo.PRESEPE) {
			return Oratorio.accanto(a.x, a.z, h >>> 5, 3);
		}
		if (a.tipo == Tipo.BARCHE) {
			return new int[] {a.x - 5 + (int) Math.floorMod(h, 4L), a.z - 10 + (int) Math.floorMod(h >>> 5, 24L)};
		}
		var table = SetUps.posto(SetUps.FAR + a.tipo.key() + "/tavola/" + Math.floorMod(h, (long) TAVOLE));
		return table == null ? Oratorio.accanto(a.x, a.z, h >>> 5, 4) : Oratorio.accanto(table.getX(), table.getZ(), h >>> 5, 2);
	}
}
