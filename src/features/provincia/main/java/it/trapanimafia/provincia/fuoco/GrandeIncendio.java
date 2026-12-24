package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityLocator.StreetHit;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.gen.Campagna;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.OpenGround;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The great fire of the summer (phase 26 [VF-12]): at the most one in a cycle, on its most dangerous day, in one of the woods of the province; two or three fronts that begin one after the other. Which day, which wood: the same for
 * everybody. No fire that has really been is told again here. Pure.
 *
 * @param ora      the hour the first front begins at; {@code fronti} how many there are
 */
public record GrandeIncendio(long giorno, double ora, Bosco bosco, int fronti, long seme) {
	/** How much longer than the others these last; the least danger there must be; in how many cycles of a hundred there is one. */
	public static final double FORTE = 2.1;
	static final int PERICOLO = 62, SU_CENTO = 80;
	/** How many steps after the call each team is at a front: later than at an ordinary fire, for there are not enough of them for all. How many patches a team puts out in a step. */
	public static final int[] SQUADRE = {16, 44, 84};
	public static final int CHIAZZE = 2;

	/** That of a cycle, or null. */
	public static GrandeIncendio delCiclo(long cycle) {
		long h = CityHash.mix(cycle * 0x9E3779B97F4A7C15L ^ 0xB05C0L);
		if (Math.floorMod(h, 100L) >= SU_CENTO) {
			return null;
		}
		long best = -1;
		int most = PERICOLO - 1;
		for (long day = cycle * CityCalendar.CYCLE; day < (cycle + 1) * CityCalendar.CYCLE; day++) {
			int m = Tempo.mese(day), danger = m < 6 || m > 9 || Allerte.piove(day, 14) > 0 ? 0 : Rischio.di(day);
			if (danger > most) {
				most = danger;
				best = day;
			}
		}
		List<Bosco> woods = Bosco.tutti();
		return best < 0 ? null : new GrandeIncendio(best, 11.4 + Math.floorMod(h >>> 12, 100L) / 100.0 * 2.4, woods.get((int) Math.floorMod(h >>> 24, (long) woods.size())), 2 + (int) Math.floorMod(h >>> 40, 2L), h);
	}

	/** The one of a day, or null. */
	public static GrandeIncendio del(long day) {
		GrandeIncendio g = delCiclo(Math.floorDiv(day, (long) CityCalendar.CYCLE));
		return g != null && g.giorno == day ? g : null;
	}

	/**
	 * Where everything stands.
	 *
	 * @param inneschi the points the fronts begin at; {@code x, z, way} the command post and the way it looks; {@code mezzi} the vehicles by the road: x, z, yaw
	 * @param vedetta  a high place from which one sees it all, out of the way of the fire
	 */
	public record Campo(List<int[]> inneschi, int x, int z, int way, List<double[]> mezzi, int[] vedetta) {
	}

	/** Looks for the places round a wood with the wind of the day; null where there is no road to stand by. To be asked aside. */
	public static Campo campo(CityRepository.Loaded data, Bosco b, int fronti, double wx, double wz, long seed) {
		SplittableRandom rng = new SplittableRandom(seed);
		List<int[]> begin = new ArrayList<>();
		begin.add(new int[] {b.x(), b.z()});
		double wind = Math.atan2(wz, wx);
		for (int k = 1; k < fronti; k++) {
			for (int n = 0; n < 240 && begin.size() == k; n++) { // across the wind first, then all round, farther and farther
				double a = wind + (k == 1 ? 1 : -1) * (Math.PI / 2 + n % 40 * 0.157), far = 210 + n / 40 * 40;
				int x = (int) (b.x() + Math.cos(a) * far), z = (int) (b.z() + Math.sin(a) * far);
				if (Campagna.fuel(data.data(), data.index(), x, z, false) >= (n < 120 ? 74 : 60) && data.index().buildings(x - 60, z - 60, x + 60, z + 60).length == 0 && begin.stream().allMatch(i -> Math.hypot(i[0] - x, i[1] - z) > 170)) {
					begin.add(new int[] {x, z});
				}
			}
		}
		int[] post = null;
		double least = Double.MAX_VALUE;
		StreetHit by = null;
		for (int r = 240; r <= 1_500; r += 30) {
			for (int k = 0; k < 40; k++) {
				double a = k * Math.PI / 20;
				int x = (int) (b.x() + Math.cos(a) * r), z = (int) (b.z() + Math.sin(a) * r);
				double with = Math.cos(a) * wx + Math.sin(a) * wz, cost = Math.abs(r - 340) + 260 * Math.max(0, with); // not where the smoke goes
				if (cost >= least || begin.stream().anyMatch(i -> Math.hypot(i[0] - x, i[1] - z) < 210)) {
					continue;
				}
				StreetHit hit = CityLocator.nearestStreet(data, x, z, 16);
				if (hit == null || hit.distance() < hit.road().widthDm() / 20.0 + 3.5 || hit.distance() > 14 || OpenGround.level(data.data(), data.index(), x - 2, z - 2, x + 2, z + 2, OpenGround.Where.ANYWHERE) == Integer.MIN_VALUE) {
					continue;
				}
				// on a pasture or on untilled ground: not in somebody's wheat, nor among the bushes
				int ground = Math.max(Campagna.fuel(data.data(), data.index(), x, z, false), Campagna.fuel(data.data(), data.index(), x + 5, z + 5, false));
				cost += ground == 62 ? 0 : ground == 74 ? 30 : ground == 0 ? 90 : ground > 74 ? 160 : 420;
				if (cost >= least) {
					continue;
				}
				least = cost;
				post = new int[] {x, z};
				by = hit;
			}
			if (post != null && r > least + 340) {
				break;
			}
		}
		if (post == null) {
			return null;
		}
		double sx = by.x() - post[0], sz = by.z() - post[1];
		int way = Math.abs(sx) > Math.abs(sz) ? sx > 0 ? 1 : 3 : sz > 0 ? 2 : 0;
		List<double[]> cars = new ArrayList<>();
		for (int off : new int[] {-9, 9, -18, 18, -27, 27}) {
			double[] axis = RoadWalk.park(by.road(), by.x(), by.z());
			double[] p = axis == null ? null : RoadWalk.park(by.road(), (int) Math.round(axis[0] + axis[3] * off), (int) Math.round(axis[1] + axis[4] * off));
			if (p != null && cars.size() < 4 && cars.stream().allMatch(c -> Math.hypot(c[0] - p[0], c[1] - p[1]) > 7.5)) {
				cars.add(new double[] {p[0], p[1], p[2]});
			}
		}
		int[] high = null;
		double most = -Double.MAX_VALUE;
		for (int k = 0; k < 160; k++) {
			double a = rng.nextDouble() * Math.PI * 2, r = 330 + rng.nextDouble() * 420;
			int x = (int) (b.x() + Math.cos(a) * r), z = (int) (b.z() + Math.sin(a) * r);
			boolean free = begin.stream().allMatch(i -> Math.hypot(i[0] - x, i[1] - z) > 240) && CityTerrain.land(data, x, z) && !CityTerrain.built(data.data(), data.index(), x, z) && data.data().inRegion(x, z);
			double worth = CityTerrain.terrainY(x, z) - 0.03 * Math.hypot(x - post[0], z - post[1]) - 40 * Math.max(0, Math.cos(a) * wx + Math.sin(a) * wz);
			if (free && worth > most) {
				most = worth;
				high = new int[] {x, z};
			}
		}
		return high == null ? null : new Campo(List.copyOf(begin), post[0], post[1], way, List.copyOf(cars), high);
	}
}
