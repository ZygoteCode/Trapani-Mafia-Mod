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
		List<Spot> all = new ArrayList<>();
		for (int[] box : new int[][] {{270, 300, 800, 530}, {-1480, 190, -1200, 520}}) {
			for (int z = box[1]; z < box[3]; z += 2) {
				for (int x = box[0]; x < box[2]; x += 2) {
					if (!HarbourWorks.fishermen(x, z) || !data.landMask().isLand(x, z)) {
						continue;
					}
					for (int way = 0; way < 4; way++) {
						int dx = way == 1 ? 1 : way == 3 ? -1 : 0, dz = way == 2 ? 1 : way == 0 ? -1 : 0;
						if (data.landMask().isLand(x + dx * 2, z + dz * 2) && !data.landMask().isLand(x + dx * 5, z + dz * 5) && !data.landMask().isLand(x + dx * 9, z + dz * 9)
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
		all.sort(Comparator.comparingInt((Spot s) -> CityHash.at(s.x(), s.z(), 0x4E7)));
		List<Spot> out = new ArrayList<>();
		for (Spot s : all) {
			if (out.size() < PLACES && out.stream().allMatch(o -> Math.hypot(o.x() - s.x(), o.z() - s.z()) > APART)) {
				out.add(s);
			}
		}
		of = data;
		spots = List.copyOf(out);
		return spots;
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
