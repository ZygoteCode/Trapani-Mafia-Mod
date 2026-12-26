package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * The streets that go under water when it rains hard (phase 20 [PV-5, PV-40]), in the city and in the towns: always the same ones, where a street is lowest or lies hardly
 * higher than the sea, as whoever lives there knows. The water comes about an hour after the rain and goes away some hours after it; before it the volunteers have put
 * the sandbags beside the doors, the signs and the barriers, and a heap of bags for whoever gives a hand ({@link Sacchi}).
 */
public final class Allagamenti {
	/** From how many millimetres the streets go under water, and nearly all of those that can. */
	static final int PIOGGIA = 28, TANTA = 45;
	static final int SIDE = 128;
	/** How wide the squares are in each of which there can be one. */
	public static final int LATO = SIDE;
	/** How high the ground of the sea level is, in blocks. */
	private static final int SEA = 62;
	/** How many doors get their bags. */
	static final int PORTE = 8;

	/** A low place of a street: where, how wide the street is there, which way it goes, how far the water reaches along it on the worst days, how low it is. */
	public record Pozza(int x, int z, double half, double ux, double uz, double deep) {
		String id() {
			return SetUps.FAR + "acqua/" + x + "," + z;
		}

		public int[] cell(double along, double across) {
			return new int[] {(int) Math.floor(x + 0.5 + ux * along - uz * across), (int) Math.floor(z + 0.5 + uz * along + ux * across)};
		}

		/** The way of the plans one looks going along the street, or against. */
		public int looks(int way) {
			return Math.abs(ux) > Math.abs(uz) ? ux * way > 0 ? 1 : 3 : uz * way > 0 ? 2 : 0;
		}
	}

	/** A door to keep the water from: its column, the one before it, the way out of it. */
	public record Porta(int x, int z, int outX, int outZ) {
		public String id() {
			return x + "," + z;
		}
	}

	private static final Map<Long, Optional<Pozza>> LOW = new ConcurrentHashMap<>();

	/** Whether one waits for a square to be read: only in the previews and in the tests. */
	public static boolean attesa;

	private Allagamenti() {
	}

	static void register() {
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> {
			if (Tempo.di(day).pioggia() < PIOGGIA) {
				return List.of();
			}
			CityRepository.Loaded data = attesa ? CityRepository.at(x0 + side / 2, z0 + side / 2) : CityRepository.ready(x0 + side / 2, z0 + side / 2);
			return data == null ? null : cose(data, day, x0, z0);
		});
	}

	// ------------------------------------------------------------------ where

	/** The street that goes under water in a square of {@link #SIDE} blocks, or null when none ever does. */
	public static Pozza basso(CityRepository.Loaded data, int x0, int z0) {
		return LOW.computeIfAbsent((long) x0 << 32 | z0 & 0xFFFFFFFFL, k -> Optional.ofNullable(find(data, x0, z0))).orElse(null);
	}

	private static Pozza find(CityRepository.Loaded data, int x0, int z0) {
		Pozza best = null;
		double most = 2.1;
		for (int r : data.index().roads(x0, z0, x0 + SIDE, z0 + SIDE)) {
			Road road = data.data().roads().get(r);
			boolean street = switch (road.kind()) {
				case PRIMARY, SECONDARY, TERTIARY, UNCLASSIFIED, RESIDENTIAL, LIVING_STREET -> true;
				default -> false;
			};
			if (!street || road.layer() != 0 || road.widthDm() < 40 || road.hasFlag(CityEnums.FLAG_BRIDGE) || road.hasFlag(CityEnums.FLAG_TUNNEL) || road.hasFlag(CityEnums.FLAG_PASSAGE)) {
				continue;
			}
			// the street every six blocks: where it is and how high
			List<double[]> at = new ArrayList<>();
			Polyline2 l = road.line();
			double left = 3;
			for (int i = 0; i + 1 < l.size(); i++) {
				double ax = l.x(i) / 10.0, az = l.z(i) / 10.0, dx = l.x(i + 1) / 10.0 - ax, dz = l.z(i + 1) / 10.0 - az, len = Math.hypot(dx, dz), s = left;
				for (; s < len; s += 6) {
					double x = ax + dx * s / len, z = az + dz * s / len;
					at.add(new double[] {x, z, dx / len, dz / len, CityTerrain.streetY((int) Math.floor(x), (int) Math.floor(z))});
				}
				left = s - len;
			}
			for (int i = 1; i + 1 < at.size(); i++) {
				double[] p = at.get(i);
				int x = (int) Math.floor(p[0]), z = (int) Math.floor(p[1]);
				// the bottom must be level for a dozen blocks, or there is nowhere for the water to stand
				if (x < x0 || z < z0 || x >= x0 + SIDE || z >= z0 + SIDE || p[4] < SEA + 1 || at.get(i - 1)[4] != p[4] || at.get(i + 1)[4] != p[4]) {
					continue;
				}
				double up = p[4], down = p[4];
				for (int k = 1; k <= 6; k++) {
					up = i + k < at.size() ? Math.max(up, at.get(i + k)[4]) : up;
					down = i - k >= 0 ? Math.max(down, at.get(i - k)[4]) : down;
				}
				double deep = Math.min(up, down) - p[4], low = Math.max(0, SEA + 4 - p[4]);
				double score = deep * 1.3 + low + CityHash.at(x, z, 0xACC) % 100 / 160.0;
				if (score > most && data.index().buildings(x - 24, z - 24, x + 24, z + 24).length > 1) {
					most = score;
					best = new Pozza(x, z, road.widthDm() / 20.0, p[2], p[3], score);
				}
			}
		}
		return best;
	}

	/** Whether a low place is under water on a day: the heavier the rain the more of them. */
	static boolean allagata(Pozza p, long day) {
		int mm = Tempo.di(day).pioggia();
		return mm >= PIOGGIA && CityHash.at(p.x, p.z, (int) day * 31 + 7) % 100 < (mm >= TANTA ? 85 : 50);
	}

	/** From when to when the water stands on a day of heavy rain, or null. */
	public static double[] ore(long day) {
		double[] r = Allerte.pioggia(day);
		return r == null || Tempo.di(day).pioggia() < PIOGGIA ? null : new double[] {Math.min(23, r[0] + 0.8), Math.min(24, r[1] + 3)};
	}

	/** How far the water reaches along the street. */
	public static double fin(long day) {
		return Math.min(14, 5 + Tempo.di(day).pioggia() / 8.0);
	}

	/** The street under water of today near a place, within its square; null when there is none. */
	public static Pozza oggi(double x, double z, long day) {
		if (Tempo.di(day).pioggia() < PIOGGIA) {
			return null;
		}
		int x0 = Math.floorDiv((int) Math.floor(x), SIDE) * SIDE, z0 = Math.floorDiv((int) Math.floor(z), SIDE) * SIDE;
		CityRepository.Loaded data = attesa ? CityRepository.at(x0 + SIDE / 2, z0 + SIDE / 2) : CityRepository.ready(x0 + SIDE / 2, z0 + SIDE / 2);
		Pozza p = data == null ? null : basso(data, x0, z0);
		return p != null && allagata(p, day) ? p : null;
	}

	/** Whether a point is in the water now. */
	static boolean sotto(double x, double z, long day, double hour) {
		double[] h = ore(day);
		if (h == null || hour < h[0] || hour >= h[1]) {
			return false;
		}
		Pozza p = oggi(x, z, day);
		return p != null && Math.hypot(x - p.x, z - p.z) < fin(day);
	}

	/** The doors near the water, the nearest first: on the ground floor, on a street. */
	public static List<Porta> porte(CityRepository.Loaded data, Pozza p, long day) {
		double reach = fin(day) + 9;
		List<Porta> out = new ArrayList<>();
		for (int b : data.index().buildings((int) (p.x - reach), (int) (p.z - reach), (int) (p.x + reach), (int) (p.z + reach))) {
			Building house = data.data().buildings().get(b);
			for (Lot lot : house.lots()) {
				if (lot.doorX() == Integer.MIN_VALUE || Math.hypot(lot.doorX() - p.x, lot.doorZ() - p.z) > reach || Math.abs(CityTerrain.lotY(data.data(), data.index(), b, house.lots().indexOf(lot)) - CityTerrain.streetY(p.x, p.z)) > 1) {
					continue;
				}
				int[] side = CityTerrain.doorSide(data.data(), data.index(), lot.doorX(), lot.doorZ());
				if (side != null) {
					out.add(new Porta(lot.doorX(), lot.doorZ(), side[0], side[1]));
				}
			}
		}
		out.sort(java.util.Comparator.comparingDouble(d -> Math.hypot(d.x - p.x, d.z - p.z)));
		return out.subList(0, Math.min(PORTE, out.size()));
	}

	// ------------------------------------------------------------------ what is there

	/** What the rain and the volunteers put in a square on a day of heavy rain. */
	public static List<SetUps.SetUp> cose(CityRepository.Loaded data, long day, int x0, int z0) {
		Pozza p = basso(data, x0, z0);
		double[] h = ore(day);
		if (p == null || h == null || !allagata(p, day)) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		double reach = fin(day);
		out.add(SetUps.SetUp.loose(p.id(), p.x, p.z, h[0], h[1], () -> ChiusureInStrada.pozza(p.x, p.z, (x, z) -> {
			double dx = x - p.x, dz = z - p.z, along = Math.abs(dx * p.ux + dz * p.uz), across = Math.abs(-dx * p.uz + dz * p.ux);
			return across < p.half + 1.4 && along < reach - across * 0.5 + CityHash.at(x, z, 0x5D1) % 3 - 1;
		}, (int) reach + 2)));
		for (int way = 1; way >= -1; way -= 2) {
			sign(out, p, "cartello_pericolo_allagata", -way * (reach + 9), way, h);
			for (int k = 0; k < Math.max(1, (int) Math.round(p.half * 2 / 2 - 0.4)); k++) {
				double across = way > 0 ? p.half - 0.5 - 2 * k : -p.half + 0.5 + 2 * k;
				piece(out, p, "transenna", -way * (reach + 3), across, p.looks(-way), h[0], h[1]);
			}
		}
		// the heap of bags, from the morning, and those beside the doors one after the other
		int[] heap = mucchio(p, day);
		double from = prima(h);
		for (int k = 0; k < 3; k++) {
			int[] c = p.cell(reach + 6 + k * 1.05, p.half + 1.2);
			out.add(new SetUps.SetUp(SetUps.FAR + "mucchio/" + heap[0] + "," + heap[1] + "/" + k, c[0], c[1], from, 24, at("sacchi_sabbia", c, p.looks(1) + 1 & 3)).vicino(1));
		}
		List<Porta> doors = porte(data, p, day);
		for (int k = 0; k < doors.size(); k++) {
			out.add(sacco(doors.get(k), SetUps.FAR + "sacco/", Math.min(23.5, from + 1 + k * 0.7)));
		}
		return out;
	}

	/** From when the volunteers are there: three hours before the water, not before six. */
	static double prima(double[] hours) {
		return Math.clamp(hours[0] - 3, 6, 22);
	}

	/** Where the heap of bags is. */
	public static int[] mucchio(Pozza p, long day) {
		return p.cell(fin(day) + 6, p.half + 1.2);
	}

	/** The bags of a door, beside it: on its left, or on its right when there is something. */
	static SetUps.SetUp sacco(Porta d, String prefix, double from) {
		int dx = d.outX - d.x, dz = d.outZ - d.z, looks = dx > 0 ? 1 : dx < 0 ? 3 : dz > 0 ? 2 : 0;
		int[] a = {d.outX - dz, d.outZ + dx}, b = {d.outX + dz, d.outZ - dx};
		// and where there is something on both sides, a step on
		int[] a2 = {a[0] - dz, a[1] + dx}, b2 = {b[0] + dz, b[1] - dx};
		return new SetUps.SetUp(prefix + d.id(), d.outX, d.outZ, from, 24, at("sacchi_sabbia", a, looks), List.of(at("sacchi_sabbia", b, looks), at("sacchi_sabbia", a2, looks), at("sacchi_sabbia", b2, looks)));
	}

	private static Supplier<Map<BlockPos, BlockState>> at(String name, int[] c, int way) {
		return () -> new Pieces().add(name, c[0], CityTerrain.streetY(c[0], c[1]) + 1, c[1], way).blocks();
	}

	private static void piece(List<SetUps.SetUp> out, Pozza p, String name, double along, double across, int looks, double from, double to) {
		int[] c = p.cell(along, across);
		List<Supplier<Map<BlockPos, BlockState>>> others = new ArrayList<>();
		for (double step : new double[] {1, -1, 2}) {
			others.add(at(name, p.cell(along + step, across), looks));
		}
		out.add(new SetUps.SetUp(p.id() + "/" + out.size(), c[0], c[1], from, to, at(name, c, looks), others));
	}

	private static void sign(List<SetUps.SetUp> out, Pozza p, String name, double along, int way, double[] h) {
		List<Supplier<Map<BlockPos, BlockState>>> all = new ArrayList<>();
		for (double off : new double[] {0.8, 1.6, 2.4}) {
			for (double step : new double[] {0, 1.5, -1.5, 3}) {
				all.add(at(name, p.cell(along + step, way * (p.half + off)), p.looks(-way)));
			}
		}
		int[] c = p.cell(along, way * (p.half + 0.8));
		out.add(new SetUps.SetUp(p.id() + "/" + out.size(), c[0], c[1], h[0], h[1], all.getFirst(), List.copyOf(all.subList(1, all.size()))));
	}

	/** Whether the volunteers are at a place now: from when the bags come to when the water goes. */
	public static boolean lavorano(long day, double hour) {
		double[] h = ore(day);
		return h != null && hour >= prima(h) && hour < h[1] && hour < 23;
	}

	static long oggi(net.minecraft.world.level.Level level) {
		return CityCalendar.day(level.getOverworldClockTime());
	}
}
