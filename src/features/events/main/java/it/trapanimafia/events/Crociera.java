package it.trapanimafia.events;

import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.mare.Navigazione;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The quay on the days of the cruise ship (phase 9 [9]): the gangway from the side of the ship, the barriers that lead to the banner of welcome, an officer of the
 * Capitaneria at its foot, the men of the port who take the ropes in the morning and cast them off in the afternoon, and two people of the town who have found a job as
 * guides for the day.
 */
public final class Crociera {
	/** A place where somebody stands: which trade, from when to when, which way they look (0 north, 1 east, 2 south, 3 west). */
	private record Post(Spot spot, Profession trade, double from, double to) {
	}

	private static Object of;
	private static List<Post> posts = List.of();
	private static long chosenFor = Long.MIN_VALUE;
	private static Census chosenOf;
	private static final Map<UUID, Post> WHO = new HashMap<>();

	private Crociera() {
	}

	static void register() {
		SetUps.register(Crociera::setUps);
		Premises.open(Crociera::place);
		Programme.register(Crociera::duty);
	}

	private static boolean on(long day) {
		return DailyEvents.of(day) == DailyEvents.Event.CROCIERA;
	}

	/** The far end of the gangway, at the side of the ship: its first block, {x, z}. The other end is four blocks to the north. */
	public static int[] gangway() {
		double[] foot = Navigazione.gangway();
		return new int[] {(int) Math.floor(foot[0] - 0.5), (int) Math.floor(foot[1]) + 4};
	}

	private static List<SetUps.SetUp> setUps(long day) {
		if (!on(day) || CityRepository.get() == null) {
			return List.of();
		}
		int[] g = gangway();
		int x = g[0], z = g[1], foot = z - 4, y = CityTerrain.streetStandY(x, foot);
		double from = Navigazione.CRUISE_IN + 0.02, to = Navigazione.CRUISE_OUT - 0.1;
		List<SetUps.SetUp> out = new ArrayList<>();
		out.add(new SetUps.SetUp("crociera/passerella", x, foot, from, to, () -> new Pieces().add("passerella_nave", x, y, z, 0).blocks()));
		out.add(new SetUps.SetUp("crociera/benvenuti", x, foot - 9, from - 0.5, to, () -> new Pieces().add("striscione_benvenuti", x - 1, CityTerrain.streetStandY(x, foot - 9), foot - 9, 0).blocks()));
		for (int k = 0; k < 3; k++) {
			for (int side : new int[] {-3, 4}) {
				int bx = x + side, bz = foot - 2 - 2 * k;
				out.add(new SetUps.SetUp("crociera/transenna/" + k + "/" + side, bx, bz, from - 0.5, to, () -> new Pieces().add("transenna", bx, CityTerrain.streetStandY(bx, bz), bz, side < 0 ? 1 : 3).blocks()).vicino(2));
			}
		}
		return out;
	}

	/** Where they stand, worked out once. */
	private static synchronized List<Post> posts() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || of == city.data()) {
			return posts;
		}
		of = city.data();
		int[] g = gangway();
		int x = g[0], foot = g[1] - 4;
		List<Post> out = new ArrayList<>();
		double in = Navigazione.CRUISE_IN, off = Navigazione.CRUISE_OUT;
		post(out, city, x - 2, foot - 1, 1, Profession.GUARDIA_COSTIERA, in, off);
		// who takes the ropes: at the two ends of the ship
		for (int dx : new int[] {-52, -44, 46, 54}) {
			post(out, city, x + dx, foot, 2, Profession.PORTUALE, in - 0.5, in + 0.6);
			post(out, city, x + dx, foot, 2, Profession.PORTUALE, off - 0.5, off + 0.4);
		}
		post(out, city, x - 3, foot - 11, 2, Profession.DISOCCUPATO, in + 0.2, 13);
		post(out, city, x + 5, foot - 11, 2, Profession.DISOCCUPATO, in + 0.2, 13);
		return posts = List.copyOf(out);
	}

	/** The nearest free place to a point of the quay. */
	private static void post(List<Post> out, CityRepository.Loaded city, int x, int z, int way, Profession trade, double from, double to) {
		for (int r = 0; r < 6; r++) {
			for (int dz = -r; dz <= r; dz++) {
				for (int dx = -r; dx <= r; dx++) {
					int px = x + dx, pz = z + dz;
					if (Math.max(Math.abs(dx), Math.abs(dz)) == r && OpenGround.free(city.data(), city.index(), px, pz, OpenGround.Where.ANYWHERE)
							&& out.stream().noneMatch(p -> p.spot.x() == px && p.spot.z() == pz && p.from < to && from < p.to)) {
						out.add(new Post(new Spot(px, CityTerrain.streetStandY(px, pz), pz, way, false), trade, from, to));
						return;
					}
				}
			}
		}
	}

	private static Premises.Place place(int x, int z) {
		for (Post p : posts()) {
			if (p.spot.x() == x && p.spot.z() == z) {
				return new Premises.Place(0, List.of(p.spot), List.of());
			}
		}
		return null;
	}

	/** Who has which place today: for each trade, one of those who do it, another every time a ship comes. */
	private static void choose(long day) {
		Census census = Programme.census();
		if (census == null || census == chosenOf && chosenFor == day) {
			return;
		}
		chosenOf = census;
		chosenFor = day;
		WHO.clear();
		List<Resident> all = new ArrayList<>(census.residents());
		all.removeIf(r -> !r.alive || r.identity().age() < 19 || r.identity().age() > 64);
		all.sort(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day * 31)));
		for (Post p : posts()) {
			for (Resident r : all) {
				if (r.profession() == p.trade && !WHO.containsKey(r.id())) {
					WHO.put(r.id(), p);
					break;
				}
			}
		}
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!on(day)) {
			return null;
		}
		choose(day);
		Post p = WHO.get(r.id());
		return p == null || hour < p.from || hour >= p.to ? null : new Programme.Duty(Activity.WORK, p.spot.x(), p.spot.z());
	}
}
