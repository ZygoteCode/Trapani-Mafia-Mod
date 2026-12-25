package it.trapanimafia.personaggi.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.HarbourWorks;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The fishermen who mend their nets on the quay (P-25): a straw chair, the heap of nets before it, the needle going in and out. Ashore, late in the morning and before supper; when the maestrale
 * keeps the boats in, all morning long.
 */
public final class Reti {
	private static final int PLACES = 6, APART = 16;
	private static CityData of;
	private static List<Spot> spots = List.of();
	private static final Map<UUID, Integer> WHO = new HashMap<>();
	private static long shift = Long.MIN_VALUE;
	private static Object census;

	private Reti() {
	}

	static void register() {
		SetUps.register(Reti::setUps);
		Premises.open(Reti::place);
		Programme.register(Reti::duty);
	}

	/** Whether somebody is mending at that hour. */
	public static boolean hours(long day, double hour) {
		if (CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day) || CityCalendar.quiet(day)) {
			return false;
		}
		boolean blows = CityWeather.of(day) == CityWeather.Wind.MAESTRALE;
		return hour >= (blows ? 8 : 10.8) && hour < 12.8 || hour >= 17 && hour < 19.2;
	}

	/** The chairs on the fishermen's quays: their backs to the town, the water three or four steps before them. */
	public static synchronized List<Spot> spots(CityData data, CityIndex index) {
		if (of == data) {
			return spots;
		}
		spots = cerca(data, index, new int[][] {{270, 300, 800, 530}, {-1480, 190, -1200, 520}}, HarbourWorks::fishermen, 2, 5, 0x4E7, PLACES, APART);
		of = data;
		return spots;
	}

	/** A place where one may sit. */
	@FunctionalInterface
	interface Dove {
		boolean qui(int x, int z);
	}

	/** Chairs looking at the water from the quays of some boxes: the land goes on for {@code land} steps before them, the water is there from {@code water} on. */
	static List<Spot> cerca(CityData data, CityIndex index, int[][] boxes, Dove where, int land, int water, int salt, int places, int apart) {
		List<Spot> all = new ArrayList<>();
		for (int[] box : boxes) {
			for (int z = box[1]; z < box[3]; z += 2) {
				for (int x = box[0]; x < box[2]; x += 2) {
					if (!data.landMask().isLand(x, z) || !where.qui(x, z)) {
						continue;
					}
					for (int way = 0; way < 4; way++) {
						int dx = way == 1 ? 1 : way == 3 ? -1 : 0, dz = way == 2 ? 1 : way == 0 ? -1 : 0;
						if (data.landMask().isLand(x + dx * land, z + dz * land) && !data.landMask().isLand(x + dx * water, z + dz * water) && !data.landMask().isLand(x + dx * (water + 4), z + dz * (water + 4))
								&& data.landMask().isLand(x - dx * 4, z - dz * 4)) {
							int y = OpenGround.level(data, index, x - 1 + Math.min(0, dx), z - 1 + Math.min(0, dz), x + 1 + Math.max(0, dx), z + 1 + Math.max(0, dz), OpenGround.Where.PEOPLE);
							if (y != Integer.MIN_VALUE) {
								all.add(new Spot(x, y + 1, z, way, true));
								break;
							}
						}
					}
				}
			}
		}
		all.sort(Comparator.comparingInt((Spot s) -> CityHash.at(s.x(), s.z(), salt)));
		List<Spot> out = new ArrayList<>();
		for (Spot s : all) {
			if (out.size() < places && out.stream().allMatch(o -> Math.hypot(o.x() - s.x(), o.z() - s.z()) > apart)) {
				out.add(s);
			}
		}
		return List.copyOf(out);
	}

	private static List<Spot> spots() {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? List.of() : spots(city.data(), city.index());
	}

	private static List<SetUps.SetUp> setUps(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		if (!hours(day, 12)) {
			return out;
		}
		List<Spot> all = spots();
		for (int k = 0; k < all.size(); k++) {
			Spot s = all.get(k);
			out.add(new SetUps.SetUp("reti/" + k, s.x(), s.z(), 7.5, 20,
					() -> new Pieces().add("sedia_impagliata", s.x(), s.y(), s.z(), s.way()).add("rete_pesca", s.x() + s.dx(), s.y(), s.z() + s.dz(), s.way()).blocks()));
			// the nets hung to dry, behind the chair or beside it, where there is room
			List<java.util.function.Supplier<Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>>> places = new ArrayList<>();
			for (int[] at : new int[][] {{-1, -2}, {2, 0}, {-4, 0}, {-1, -3}}) {
				int x = s.x() - s.dz() * at[0] + s.dx() * at[1], z = s.z() + s.dx() * at[0] + s.dz() * at[1];
				places.add(() -> new Pieces().add("stenditoio_reti", x, s.y(), z, s.way()).blocks());
			}
			out.add(new SetUps.SetUp("reti/stese/" + k, s.x(), s.z(), 7.5, 20, places.getFirst(), List.copyOf(places.subList(1, places.size()))));
		}
		return out;
	}

	private static Premises.Place place(int x, int z) {
		for (Spot s : spots()) {
			if (s.x() == x && s.z() == z) {
				return new Premises.Place(0, List.of(s), List.of());
			}
		}
		return null;
	}

	/** Whether somebody is mending the nets on the quay today, at this hour. */
	public static boolean rammenda(Resident r, long day, double hour) {
		return duty(r, day, hour) != null;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (r.profession() != Profession.PESCATORE || !hours(day, hour)) {
			return null;
		}
		if (census != ResidentsFeature.census() || shift != day) {
			census = ResidentsFeature.census();
			shift = day;
			WHO.clear();
			List<Resident> men = new ArrayList<>();
			for (Resident m : ResidentsFeature.census() == null ? List.<Resident>of() : ResidentsFeature.census().residents()) {
				if (m.alive && m.profession() == Profession.PESCATORE) {
					men.add(m);
				}
			}
			men.sort(Comparator.comparingLong(m -> CityHash.mix(m.id().getLeastSignificantBits() ^ day * 911)));
			for (int k = 0; k < Math.min(men.size(), spots().size()); k++) {
				WHO.put(men.get(k).id(), k);
			}
		}
		Integer k = WHO.get(r.id());
		return k == null ? null : new Programme.Duty(Activity.WORK, spots().get(k).x(), spots().get(k).z());
	}
}
