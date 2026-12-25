package it.trapanimafia.provincia;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.SemaforoBlock;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.provincia.Strade.Causa;
import it.trapanimafia.vehicles.TrafficDirector;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.StradaBlock;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * What one finds on the road where the bulletin says it is closed (phase 20 [PV-5, PV-7]): the landslide with its earth and its boulders, the water that stands in the lowest
 * place, the carriageway that has sunk, the works with their heaps of earth. Before it, from both sides, the sign of the danger, the closed road, the barriers; where one
 * goes by one at a time, the lights on their trolleys. The cars turn back, or wait for the green.
 */
public final class ChiusureInStrada {
	/** How far from the middle of the trouble the barriers are, by what it is. */
	private static double lontano(Causa c) {
		return switch (c) {
			case FRANA -> 9;
			case ALLAGAMENTO -> 17;
			case CEDIMENTO -> 6;
			case LAVORI -> 13;
		};
	}

	/** Where a stretch shows what it has: the real road of the data, its line in blocks, how far along it the middle of the trouble is, which half is taken (1 right, -1 left). */
	public record Posto(String tratta, Causa causa, boolean chiusa, double[] xs, double[] zs, double[] along, double at, double half, int side) {
		/** The point so far along the road from the middle and so much to its right: {x, z, ux, uz}. */
		public double[] point(double ahead, double right) {
			double s = Math.clamp(at + ahead, 0, along[along.length - 1]);
			int i = 1;
			while (i < along.length - 1 && along[i] < s) {
				i++;
			}
			double d = Math.max(1e-6, along[i] - along[i - 1]), ux = (xs[i] - xs[i - 1]) / d, uz = (zs[i] - zs[i - 1]) / d, t = at + ahead - along[i - 1];
			return new double[] {xs[i - 1] + ux * t - uz * right, zs[i - 1] + uz * t + ux * right, ux, uz};
		}

		int[] cell(double ahead, double right) {
			double[] p = point(ahead, right);
			return new int[] {(int) Math.floor(p[0]), (int) Math.floor(p[1])};
		}

		/** The way of the plans (0 north, 1 east, 2 south, 3 west) one looks going along the road there; the other way with {@code way} -1. */
		int looks(double ahead, int way) {
			double[] p = point(ahead, 0);
			double ux = p[2] * way, uz = p[3] * way;
			return Math.abs(ux) > Math.abs(uz) ? ux > 0 ? 1 : 3 : uz > 0 ? 2 : 0;
		}

		public double x() {
			return point(0, 0)[0];
		}

		public double z() {
			return point(0, 0)[1];
		}
	}

	private static volatile List<Posto> posti = List.of();
	private static volatile int asked;

	private ChiusureInStrada() {
	}

	static void register() {
		SetUps.register(day -> posti.stream().flatMap(p -> cose(p).stream()).toList());
		TrafficDirector.ostacoli = (x, z, fx, fz, second) -> obstacle(posti, x, z, fx, fz, second);
		TrafficDirector.Passo before = TrafficDirector.passo; // what slows it in the city: the speed cameras
		TrafficDirector.passo = (x, z, day, hour) -> before.at(x, z, day, hour) * AsfaltoConsumato.passo(x, z, day, hour);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 5) {
				lights(level);
			}
		});
	}

	public static List<Posto> posti() {
		return posti;
	}

	/** What is put on the road for one place. */
	public static List<SetUps.SetUp> cose(Posto p) {
		List<SetUps.SetUp> out = new ArrayList<>();
		put(out, p);
		return out;
	}

	/** The roads have changed: looks for the places again, aside, then what is to be put there is asked for again. */
	static void aggiorna(MinecraftServer server, StatoProvincia s) {
		int mine = ++asked;
		if (s == null) {
			posti = List.of();
			return;
		}
		record Cosa(String tratta, Causa causa, boolean chiusa, long dal) {
		}
		List<Cosa> all = s.chiusure.stream().map(c -> new Cosa(c.tratta, c.causa, c.chiusa, c.dal)).toList();
		if (all.stream().map(c -> c.tratta + c.causa + c.chiusa).toList().equals(posti.stream().map(p -> p.tratta + p.causa + p.chiusa).toList())) {
			return;
		}
		Util.backgroundExecutor().execute(() -> {
			List<Posto> found = new ArrayList<>();
			for (Cosa c : all) {
				try {
					Posto p = trova(Tratte.of(c.tratta), c.causa, c.chiusa, c.dal);
					if (p != null) {
						found.add(p);
					}
				} catch (RuntimeException e) {
					TrapaniMafiaMod.LOGGER.warn("Strade: niente posto per {}", c.tratta, e);
				}
			}
			server.execute(() -> {
				if (mine == asked) {
					posti = List.copyOf(found);
					SetUps.again();
				}
			});
		});
	}

	// ------------------------------------------------------------------ where

	/** The place of a trouble along its stretch: a straight piece of the real road, away from the houses; under a slope for a landslide, the lowest one for the water. Null when there is none. */
	public static Posto trova(Tratte.Tratta t, Causa why, boolean shut, long since) {
		Mappa m = Mappa.get();
		List<double[]> spots = new ArrayList<>();
		for (int e : t.archi()) {
			int[] p = m.linea(m.strade.get(e));
			double left = 30; // how far the next one is
			for (int i = 0; i + 3 < p.length; i += 2) {
				double dx = p[i + 2] - p[i], dz = p[i + 3] - p[i + 1], d = Math.hypot(dx, dz), s = left;
				for (; s < d; s += 60) {
					spots.add(new double[] {p[i] + dx * s / d, p[i + 1] + dz * s / d});
				}
				left = s - d;
			}
		}
		int seed = (int) CityHash.mix(t.id().hashCode() * 31L + since);
		// far from the houses if it can be, else a little nearer to them
		for (int houses : new int[] {20, 11, 6, 0}) {
			Posto best = null;
			double least = Double.MAX_VALUE;
			for (int k = 0, good = 0; k < Math.min(spots.size(), 90) && good < 14; k++) {
				double[] at = spots.get(Math.floorMod(seed + k * 37, spots.size()));
				Posto p = here(at[0], at[1], t.id(), why, shut, seed >> 4 & 1, houses);
				if (p == null) {
					continue;
				}
				good++;
				double score = steps(p) * (why == Causa.FRANA ? 0.4 : 2) + k * 0.02 + switch (why) {
					case FRANA -> -climb(p);
					case ALLAGAMENTO -> CityTerrain.streetY((int) p.x(), (int) p.z());
					default -> 0;
				};
				if (score < least) {
					least = score;
					best = p;
				}
			}
			if (best != null) {
				return best;
			}
		}
		return null;
	}

	/** How many times the road goes up or down a block where the things are put. */
	private static int steps(Posto p) {
		int n = 0, before = Integer.MIN_VALUE;
		double far = lontano(p.causa) + 3;
		for (double a = -far; a <= far; a += 1) {
			int[] c = p.cell(a, 0);
			int y = CityTerrain.streetY(c[0], c[1]);
			n += before != Integer.MIN_VALUE && y != before ? 1 : 0;
			before = y;
		}
		return n;
	}

	/** How much higher the ground is on the taken side of the road than on it. */
	public static double climb(Posto p) {
		int[] up = p.cell(0, p.side * (p.half + 9)), on = p.cell(0, 0);
		return CityTerrain.streetY(up[0], up[1]) - CityTerrain.streetY(on[0], on[1]);
	}

	private static Posto here(double x, double z, String id, Causa why, boolean shut, int coin, int houses) {
		CityRepository.Loaded data = CityRepository.at((int) x, (int) z);
		if (data == null || houses > 0 && data.index().buildings((int) x - houses, (int) z - houses, (int) x + houses, (int) z + houses).length > 0) {
			return null;
		}
		Road best = null;
		double least = 260;
		for (int r : data.index().roads((int) x - 26, (int) z - 26, (int) x + 26, (int) z + 26)) {
			Road road = data.data().roads().get(r);
			boolean big = road.kind() == RoadKind.TRUNK || road.kind() == RoadKind.PRIMARY || road.kind() == RoadKind.SECONDARY || road.kind() == RoadKind.TERTIARY || road.kind() == RoadKind.UNCLASSIFIED;
			if (big && road.layer() == 0 && !road.hasFlag(CityEnums.FLAG_BRIDGE) && !road.hasFlag(CityEnums.FLAG_TUNNEL) && road.line().distance(x * 10, z * 10) < least) {
				least = road.line().distance(x * 10, z * 10);
				best = road;
			}
		}
		if (best == null) {
			return null;
		}
		Polyline2 l = best.line();
		int n = l.size();
		double[] xs = new double[n], zs = new double[n], along = new double[n];
		double at = 0, near = Double.MAX_VALUE;
		for (int i = 0; i < n; i++) {
			xs[i] = l.x(i) / 10.0;
			zs[i] = l.z(i) / 10.0;
			if (i > 0) {
				double dx = xs[i] - xs[i - 1], dz = zs[i] - zs[i - 1], d = Math.hypot(dx, dz), t = d < 1e-6 ? 0 : Math.clamp(((x - xs[i - 1]) * dx + (z - zs[i - 1]) * dz) / (d * d), 0, 1);
				along[i] = along[i - 1] + d;
				double off = Math.hypot(xs[i - 1] + dx * t - x, zs[i - 1] + dz * t - z);
				if (off < near) {
					near = off;
					at = along[i - 1] + d * t;
				}
			}
		}
		double room = lontano(why) + (houses > 0 ? 8 : 1);
		if (at < room || at > along[n - 1] - room) {
			return null; // too near to the end of the road: there is a crossing
		}
		Posto p = new Posto(id, why, shut, xs, zs, along, at, best.widthDm() / 20.0, coin == 0 ? 1 : -1);
		double[] a = p.point(-room, 0), b = p.point(0, 0), c = p.point(room, 0);
		if (a[2] * c[2] + a[3] * c[3] < (houses > 0 ? 0.86 : 0.5)) {
			return null; // a bend
		}
		if (why == Causa.FRANA && climb(p) < climb(new Posto(id, why, shut, xs, zs, along, at, best.widthDm() / 20.0, -p.side))) {
			return new Posto(id, why, shut, xs, zs, along, at, best.widthDm() / 20.0, -p.side);
		}
		return b == null ? null : p;
	}

	// ------------------------------------------------------------------ what is there

	private static void put(List<SetUps.SetUp> out, Posto p) {
		String id = "strada/" + p.tratta + "/";
		int[] mid = p.cell(0, 0);
		double far = lontano(p.causa);
		switch (p.causa) {
			case FRANA -> out.add(SetUps.SetUp.loose(id + "frana", mid[0], mid[1], 0, 24, () -> slide(p)));
			case ALLAGAMENTO -> out.add(SetUps.SetUp.loose(id + "acqua", mid[0], mid[1], 0, 24, () -> pozza(p, 13)));
			case CEDIMENTO, LAVORI -> {
				out.add(SetUps.SetUp.loose(id + "scavo", mid[0], mid[1], 0, 24, () -> dug(p)));
				if (p.causa == Causa.LAVORI) {
					for (double a = -far + 3; a <= far - 5; a += 2.5) {
						piece(out, id + "terra" + a, "cumulo_terra", p, a, p.side * (p.half + 0.7), 1);
					}
					piece(out, id + "tubi", "tubi_cantiere", p, far - 3, p.side * (p.half - 0.6), 1);
				}
			}
		}
		// across the road, or across the half that is taken: the barriers, looking at who comes
		double lo = p.chiusa ? -p.half + 0.5 : p.side > 0 ? 0.8 : -p.half + 0.4, hi = p.chiusa ? p.half - 0.5 : p.side > 0 ? p.half - 0.4 : -0.8;
		for (int way = 1; way >= -1; way -= 2) {
			// a barrier goes on to the right of who looks out of it: towards the left of who comes
			int n = Math.max(1, (int) Math.round((hi - lo + 0.6) / 2));
			for (int k = 0; k < n; k++) {
				piece(out, id + "transenna" + way + k, "transenna", p, -way * far, way > 0 ? hi - 2 * k : lo + 2 * k, -way);
			}
			if (p.chiusa) {
				sign(out, id + "chiusa" + way, "cartello_strada_chiusa", p, -way * (far + 3), way);
			} else {
				sign(out, id + "semaforo" + way, "semaforo_mobile", p, -way * (far + LINE), way);
				sign(out, id + "alternato" + way, "cartello_alternato", p, -way * (far + LINE + 14), way);
				// the cones in a slant before the taken half, and along the middle beside a hole
				for (int k = 1; k <= 3; k++) {
					piece(out, id + "cono" + way + k, "cono_stradale", p, -way * (far + 1.7 * k), p.side * (0.4 + (p.half - 0.9) * k / 4), way);
				}
				if (p.causa == Causa.LAVORI || p.causa == Causa.CEDIMENTO) {
					for (double a = way > 0 ? 1.5 : 3; a < far - 1; a += 3) {
						piece(out, id + "filo" + way + a, "cono_stradale", p, -way * a, p.side * 0.2, way);
					}
				}
			}
			String danger = switch (p.causa) {
				case FRANA -> "cartello_pericolo_frana";
				case ALLAGAMENTO -> "cartello_pericolo_allagata";
				case CEDIMENTO -> "cartello_pericolo_cedimento";
				case LAVORI -> "cartello_lavori";
			};
			sign(out, id + "pericolo" + way, danger, p, -way * (far + 38), way);
		}
	}

	/** A piece on the road, that looks along it ({@code way} 1 as one goes, -1 against). */
	private static void piece(List<SetUps.SetUp> out, String id, String name, Posto p, double ahead, double right, int way) {
		int[] c = p.cell(ahead, right);
		int looks = p.looks(ahead, way);
		List<Supplier<Map<BlockPos, BlockState>>> others = new ArrayList<>();
		for (double step : new double[] {1, -1, 2, -2}) { // where the road climbs, a step on
			int[] o = p.cell(ahead + step, right);
			others.add(() -> new Pieces().add(name, o[0], CityTerrain.streetY(o[0], o[1]) + 1, o[1], looks).blocks());
		}
		out.add(new SetUps.SetUp(id, c[0], c[1], 0, 24, () -> new Pieces().add(name, c[0], CityTerrain.streetY(c[0], c[1]) + 1, c[1], looks).blocks(), others));
	}

	/** A sign on the right of who goes a way, at the edge of the road, that looks at them; a step on where there is something else. */
	private static void sign(List<SetUps.SetUp> out, String id, String name, Posto p, double ahead, int way) {
		int looks = p.looks(ahead, -way);
		List<Supplier<Map<BlockPos, BlockState>>> all = new ArrayList<>();
		int[] first = null;
		for (double off : new double[] {0.8, 1.7, 2.6}) {
			for (double step : new double[] {0, 1.5, -1.5, 3}) {
				int[] c = p.cell(ahead + step, way * (p.half + off));
				first = first == null ? c : first;
				all.add(() -> new Pieces().add(name, c[0], CityTerrain.streetY(c[0], c[1]) + 1, c[1], looks).blocks());
			}
		}
		out.add(new SetUps.SetUp(id, first[0], first[1], 0, 24, all.getFirst(), List.copyOf(all.subList(1, all.size()))));
	}

	/** Earth, gravel and rock that have come down on the road from its higher side, with what lies at its edges. */
	static Map<BlockPos, BlockState> slide(Posto p) {
		Map<BlockPos, BlockState> out = new LinkedHashMap<>();
		double reach = p.half + 2.5;
		int[] mid = p.cell(0, 0);
		for (int x = mid[0] - 13; x <= mid[0] + 13; x++) {
			for (int z = mid[1] - 13; z <= mid[1] + 13; z++) {
				double[] o = p.point(0, 0);
				double dx = x + 0.5 - o[0], dz = z + 0.5 - o[1], along = dx * o[2] + dz * o[3], across = (-dx * o[3] + dz * o[2]) * p.side; // more than nothing on the side it came from
				if (Math.abs(across) > reach) {
					continue;
				}
				double fan = 3.2 + (across + reach) / (2 * reach) * 3.6, h = 3.4 * (1 - Math.pow(along / fan, 2)) * (0.35 + 0.65 * (across + reach) / (2 * reach)) + (CityHash.at(x, z, 0x5C1) % 100 / 100.0 - 0.5);
				int y = CityTerrain.streetY(x, z), high = p.chiusa || across > 0.4 ? (int) Math.round(h) : 0;
				for (int k = 1; k <= high; k++) {
					int c = CityHash.at(x, z, 0x5C2 + k) % 100;
					out.put(new BlockPos(x, y + k, z), (c < 46 ? Blocks.COARSE_DIRT : c < 68 ? Blocks.GRAVEL : c < 84 ? Materiali.CALCARENITE : Blocks.DIRT).defaultBlockState());
				}
				if (high >= 0 && (p.chiusa || across > 0.4) && Math.abs(along) < fan + 1.5 && CityHash.at(x, z, 0x5C9) % 100 < (high == 0 ? 7 : 15)) {
					out.putAll(new Pieces().add("masso_frana", x, y + Math.max(0, high) + 1, z, CityHash.at(x, z, 0x5CA) % 4).blocks());
				}
			}
		}
		return out;
	}

	/** Water standing on the road, as far as it is level there. */
	static Map<BlockPos, BlockState> pozza(Posto p, double reach) {
		int[] mid = p.cell(0, 0);
		return pozza(mid[0], mid[1], (x, z) -> {
			double[] o = p.point(0, 0);
			double dx = x + 0.5 - o[0], dz = z + 0.5 - o[1], along = Math.abs(dx * o[2] + dz * o[3]), across = Math.abs(-dx * o[3] + dz * o[2]);
			// one way at a time: the other half has come out of the water
			boolean dry = !p.chiusa && (-dx * o[3] + dz * o[2]) * p.side < 0.3;
			return !dry && along < reach - across * 0.4 + CityHash.at(x, z, 0x5D1) % 3 - 1 && across < p.half + 1.2;
		}, (int) reach + 2);
	}

	/** The sheet of water of a place, on the columns that will do, as many as are level with the street in the middle of it. */
	static Map<BlockPos, BlockState> pozza(int cx, int cz, java.util.function.BiPredicate<Integer, Integer> in, int reach) {
		int low = CityTerrain.streetY(cx, cz);
		Map<BlockPos, BlockState> out = new LinkedHashMap<>();
		for (int x = cx - reach; x <= cx + reach; x++) {
			for (int z = cz - reach; z <= cz + reach; z++) {
				if (in.test(x, z) && CityTerrain.streetY(x, z) == low) {
					out.putAll(new Pieces().add("acqua_alta", x, low + 1, z, 0).blocks()); // all the same way: the ripples go on from one to the next
				}
			}
		}
		return out;
	}

	/** The carriageway that is dug, or that has given way: half of it, or the whole. */
	private static Map<BlockPos, BlockState> dug(Posto p) {
		Map<BlockPos, BlockState> out = new LinkedHashMap<>();
		double long_ = p.causa == Causa.CEDIMENTO ? 3.4 : lontano(p.causa) - 4;
		BlockState ground = StradaBlock.at(Materiali.SCAVO.defaultBlockState(), 0);
		for (double a = -long_; a <= long_; a += 0.5) {
			for (double r = p.chiusa ? -p.half + 1 : 1.3; r <= p.half - 0.9; r += 0.5) {
				if (p.causa == Causa.CEDIMENTO && a * a / (long_ * long_) + Math.pow((r - (p.chiusa ? 0 : p.half / 2)) / (p.chiusa ? p.half : p.half / 2), 2) > 1) {
					continue;
				}
				int[] c = p.cell(a, p.chiusa ? r : r * p.side);
				out.put(new BlockPos(c[0], CityTerrain.streetY(c[0], c[1]), c[1]), ground);
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ who goes by

	/** How far before the barriers one waits for the green; how long each side has it, how long nobody goes, in seconds. */
	private static final double LINE = 4;
	static final int GREEN = 18, CLEAR = 12, TURN = 2 * (GREEN + CLEAR);

	/** Whether those who go a way (1 or -1) have the green of a one-way stretch at a second of the game. Pure. */
	static boolean green(Posto p, int way, long second) {
		long t = Math.floorMod(second + p.tratta.hashCode() % 60 + (way > 0 ? 0 : GREEN + CLEAR), (long) TURN);
		return t < GREEN;
	}

	/** What is ahead of who is at (x, z) going (fx, fz): see {@link TrafficDirector.Ostacolo}. */
	public static int obstacle(List<Posto> posti, double x, double z, double fx, double fz, long second) {
		for (Posto p : posti) {
			double px = p.x(), pz = p.z();
			if (Math.abs(px - x) > 60 || Math.abs(pz - z) > 60) {
				continue;
			}
			double[] o = p.point(0, 0);
			double along = (x - o[0]) * o[2] + (z - o[1]) * o[3], across = Math.abs(-(x - o[0]) * o[3] + (z - o[1]) * o[2]), go = fx * o[2] + fz * o[3];
			if (across > p.half + 2 || Math.abs(go) < 0.6) {
				continue;
			}
			int way = go > 0 ? 1 : -1;
			double to = -along * way, far = lontano(p.causa); // how far the middle still is
			if (p.chiusa) {
				if (to > 0 && to < far + 12) {
					return TrafficDirector.CHIUSO;
				}
				continue;
			}
			if (to > far + LINE && to < far + LINE + 5 && !green(p, way, second)) {
				return TrafficDirector.ROSSO;
			}
			if (way == p.side && to < far + LINE + 3 && to > -far - 2) {
				return TrafficDirector.ALTRA_META;
			}
		}
		return TrafficDirector.LIBERO;
	}

	/** The lights on their trolleys, once a second. */
	private static void lights(ServerLevel city) {
		long second = city.getGameTime() / 20;
		for (Posto p : posti) {
			if (p.chiusa || city.players().stream().noneMatch(q -> Math.hypot(q.getX() - p.x(), q.getZ() - p.z()) < 130)) {
				continue;
			}
			for (int way = 1; way >= -1; way -= 2) {
				SemaforoBlock.Luce light = green(p, way, second) ? green(p, way, second + 3) ? SemaforoBlock.Luce.VERDE : SemaforoBlock.Luce.GIALLO : SemaforoBlock.Luce.ROSSO;
				for (double off : new double[] {0.8, 1.7, 2.6}) {
					for (double step : new double[] {0, 1.5, -1.5, 3}) {
						int[] c = p.cell(-way * (lontano(p.causa) + LINE) + step, way * (p.half + off));
						BlockPos at = new BlockPos(c[0], CityTerrain.streetY(c[0], c[1]) + 1, c[1]);
						if (city.isLoaded(at)) {
							SemaforoBlock.show(city, at, light);
						}
					}
				}
			}
		}
	}
}
