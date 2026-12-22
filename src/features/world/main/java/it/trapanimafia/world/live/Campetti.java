package it.trapanimafia.world.live;

import com.mojang.serialization.Codec;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.Polygon2;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The pitches given back with a confiscated property (phase 16 [NC-93]): when the town turns what an organisation owned into the seat of a football
 * school for the children of the quarter, the nearest pitch gets two five-a-side goals, one at each end, their mouths looking at each other. They are
 * put there once, when somebody is near enough to see it done, and stay. Where the boys play and who teaches them is said by the feature of the
 * confiscations.
 */
public final class Campetti {
	/** A goal: the column of its middle on the goal line, and where its mouth looks (a step east-west or north-south). */
	public record Porta(int x, int z, int dx, int dz) {
		Direction facing() {
			return dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
		}
	}

	/** A pitch given back: its middle, how far the goals are from it, how far one can go to either side of it, and the two goals. */
	public record Campo(int x, int z, int half, int wide, Porta a, Porta b) {
		String key() {
			return x + ":" + z;
		}

		/** A point of the pitch: {@code along} blocks from the middle towards goal b, {@code across} to its side. */
		public int[] at(int along, int across) {
			int ax = Integer.signum(b.x - a.x), az = Integer.signum(b.z - a.z);
			return new int[] {x + ax * along + az * across, z + az * along + ax * across};
		}
	}

	/** A piece of the white lines: where, which piece (riga_campo, riga_campo_angolo, riga_campo_t) and how it is turned. */
	public record Riga(int x, int z, String piece, Direction facing) {
	}

	/** How far from the property a pitch may be, in blocks. */
	static final double WITHIN = 300;
	/** From goal line to goal line, in blocks: a five-a-side pitch is 25-42 m long, a full one up to a hundred; a court of a school is smaller. */
	static final int SHORTEST = 14, LONGEST = 110;

	private static final class Saved {
		/** The pitches whose goals are in place: once and for all. */
		static final AttachmentType<List<String>> DONE = AttachmentRegistry.create(TrapaniIds.id("campetti"), b -> b.persistent(Codec.STRING.listOf()));
	}

	/** How near a player must be for the goals to be put there. */
	private static final double NEAR = 90;

	private static volatile List<Campo> given = List.of();

	private Campetti() {
	}

	public static void init() {
		Saved.DONE.identifier();
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 17 && !given.isEmpty()) {
				tick(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> given = List.of());
	}

	/** The pitches that are the town's now, all of them. Server thread. */
	public static void set(List<Campo> all) {
		if (!all.equals(given)) {
			given = List.copyOf(all);
		}
	}

	/** The nearest pitch to a property that can take two goals, and has no house standing on it; null when there is none within reach. Pure. */
	public static Campo campo(CityData data, CityIndex index, int x, int z) {
		return campo(data, index, x, z, WITHIN);
	}

	/** The same, as far as one says. */
	public static Campo campo(CityData data, CityIndex index, int x, int z, double within) {
		Campo best = null;
		double nearest = within;
		for (Area a : data.areas()) {
			if (a.kind() != AreaKind.PITCH) {
				continue;
			}
			double[] c = a.shape().centroid();
			double far = Math.hypot(c[0] / 10 - x, c[1] / 10 - z);
			if (far < nearest) {
				Campo k = of(a.shape());
				if (k != null && !built(data, index, k)) {
					best = k;
					nearest = far;
				}
			}
		}
		return best;
	}

	/** The goals of a pitch: along the way (east-west or north-south) it is longest through its middle, two blocks in from its ends. Pure. */
	static Campo of(Polygon2 shape) {
		double[] c = shape.centroid();
		int cx = (int) Math.floor(c[0] / 10), cz = (int) Math.floor(c[1] / 10);
		if (!shape.containsBlock(cx, cz)) {
			return null;
		}
		boolean alongX = reach(shape, cx, cz, 1, 0) + reach(shape, cx, cz, -1, 0) >= reach(shape, cx, cz, 0, 1) + reach(shape, cx, cz, 0, -1);
		int ax = alongX ? 1 : 0, az = alongX ? 0 : 1;
		int back = reach(shape, cx, cz, -ax, -az), ahead = reach(shape, cx, cz, ax, az);
		// the middle of the length, so that the goals are as far from it each way
		int shift = (ahead - back) / 2, mx = cx + ax * shift, mz = cz + az * shift;
		int half = (back + ahead) / 2 - 2;
		int wide = Math.min(reach(shape, mx, mz, az, ax), reach(shape, mx, mz, -az, -ax)) - 1;
		if (2 * half + 1 < SHORTEST || 2 * half + 1 > LONGEST || wide < 3) {
			return null;
		}
		Porta a = new Porta(mx - ax * half, mz - az * half, ax, az), b = new Porta(mx + ax * half, mz + az * half, -ax, -az);
		for (Porta p : List.of(a, b)) {
			for (int k = -1; k <= 1; k++) {
				if (!shape.containsBlock(p.x + az * k, p.z + ax * k)) {
					return null; // the goal would stand out of the pitch
				}
			}
		}
		return new Campo(mx, mz, half, wide, a, b);
	}

	/** The two goals of a pitch as blocks, every part with its facing, standing on the ground {@code ground} gives: for who draws the pitch without the game. */
	public static Map<BlockPos, net.minecraft.world.level.block.state.BlockState> blocks(Campo c, java.util.function.IntBinaryOperator ground) {
		Map<BlockPos, net.minecraft.world.level.block.state.BlockState> out = new LinkedHashMap<>();
		if (!(BuiltInRegistries.BLOCK.getValue(TrapaniIds.id("porta_calcetto")) instanceof MultiArredoBlock goal)) {
			return out;
		}
		for (Porta p : List.of(c.a, c.b)) {
			Direction facing = p.facing(), east = facing.getClockWise();
			BlockPos origin = new BlockPos(p.x - east.getStepX(), ground.applyAsInt(p.x, p.z), p.z - east.getStepZ());
			for (int k = 0; k < goal.parts(); k++) {
				out.put(goal.partPos(origin, facing, k), goal.stateOf(facing, k));
			}
		}
		for (Riga r : righe(c)) {
			net.minecraft.world.level.block.state.BlockState s = state(r);
			if (s != null) {
				out.putIfAbsent(new BlockPos(r.x, ground.applyAsInt(r.x, r.z), r.z), s);
			}
		}
		return out;
	}

	/** Whether houses stand on a pitch: the outline of the map says pitch, but a school or a block of flats covers more than a twentieth of it. Pure. */
	static boolean built(CityData data, CityIndex index, Campo c) {
		int samples = 0, covered = 0;
		for (int along = -c.half; along <= c.half; along += 2) {
			for (int across = -c.wide; across <= c.wide; across += 2) {
				int[] at = c.at(along, across);
				samples++;
				for (int b : index.buildings(at[0], at[1], at[0], at[1])) {
					if (data.buildings().get(b).shape().containsBlock(at[0], at[1])) {
						covered++;
						break;
					}
				}
			}
		}
		return covered * 20 > samples;
	}

	/** How many blocks one can go from a column in a direction and still be inside. */
	private static int reach(Polygon2 shape, int x, int z, int dx, int dz) {
		int n = 0;
		while (n < 200 && shape.containsBlock(x + dx * (n + 1), z + dz * (n + 1))) {
			n++;
		}
		return n;
	}

	/** The way of a step, east-west or north-south. */
	private static Direction way(int dx, int dz) {
		return dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
	}

	/** A straight line running along a way: the piece is drawn east-west facing north. */
	private static Direction straight(Direction along) {
		return along.getAxis() == Direction.Axis.X ? Direction.NORTH : Direction.EAST;
	}

	/**
	 * The white lines of a pitch: the two sides, the two goal lines (where there is no goal), the four corners and the halfway line meeting the sides. The
	 * corner is drawn with its arms east and south facing north, the T with the line east-west and the halfway line south. Pure.
	 */
	public static List<Riga> righe(Campo c) {
		int ax = Integer.signum(c.b.x - c.a.x), az = Integer.signum(c.b.z - c.a.z);
		Direction along = way(ax, az), across = way(az, ax);
		List<Riga> out = new ArrayList<>();
		for (int k = -c.half + 1; k < c.half; k++) {
			for (int side : new int[] {-1, 1}) {
				int[] at = c.at(k, side * c.wide);
				// the halfway line meets the side: the T, with its stem towards the middle
				out.add(k == 0 ? new Riga(at[0], at[1], "riga_campo_t", side < 0 ? across : across.getOpposite())
						: new Riga(at[0], at[1], "riga_campo", straight(along)));
			}
		}
		for (int k = -c.wide + 1; k < c.wide; k++) {
			for (int end : new int[] {-1, 0, 1}) {
				if (end != 0 && Math.abs(k) <= 1) {
					continue; // the goal stands there
				}
				int[] at = c.at(end * c.half, k);
				out.add(new Riga(at[0], at[1], "riga_campo", straight(across)));
			}
		}
		for (int end : new int[] {-1, 1}) {
			for (int side : new int[] {-1, 1}) {
				int[] at = c.at(end * c.half, side * c.wide);
				Direction in1 = end < 0 ? along : along.getOpposite(), in2 = side < 0 ? across : across.getOpposite();
				for (Direction f : Direction.Plane.HORIZONTAL) {
					java.util.Set<Direction> arms = java.util.Set.of(f.getClockWise(), f.getOpposite());
					if (arms.equals(java.util.Set.of(in1, in2))) {
						out.add(new Riga(at[0], at[1], "riga_campo_angolo", f));
					}
				}
			}
		}
		return out;
	}

	/** The block of a piece of the lines, or null where the game does not have it. */
	private static net.minecraft.world.level.block.state.BlockState state(Riga r) {
		Block block = BuiltInRegistries.BLOCK.getValue(TrapaniIds.id(r.piece));
		net.minecraft.world.level.block.state.BlockState s = block.defaultBlockState();
		return s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
				? s.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, r.facing) : null;
	}

	/** The three columns a goal stands on, from the one the player would place to the last. Pure. */
	static List<int[]> cells(Porta p) {
		Direction east = p.facing().getClockWise();
		List<int[]> out = new ArrayList<>();
		for (int k = -1; k <= 1; k++) {
			out.add(new int[] {p.x + east.getStepX() * k, p.z + east.getStepZ() * k});
		}
		return out;
	}

	private static void tick(ServerLevel city) {
		List<String> done = city.getAttachedOrElse(Saved.DONE, List.of());
		for (Campo c : given) {
			if (done.contains(c.key()) || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - c.x, p.getZ() - c.z) < NEAR)) {
				continue;
			}
			boolean loaded = true;
			for (Porta p : List.of(c.a, c.b)) {
				for (int[] cell : cells(p)) {
					loaded &= city.getChunkSource().getChunkNow(cell[0] >> 4, cell[1] >> 4) != null;
				}
			}
			if (!loaded) {
				continue;
			}
			int placed = place(city, c.a) + place(city, c.b);
			int painted = 0;
			for (Riga r : righe(c)) {
				BlockPos at = new BlockPos(r.x, CityTerrain.standY(r.x, r.z), r.z);
				net.minecraft.world.level.block.state.BlockState s = state(r);
				if (s != null && city.getBlockState(at).canBeReplaced() && !city.getBlockState(at.below()).isAir()) {
					city.setBlock(at, s, Block.UPDATE_ALL);
					painted++;
				}
			}
			List<String> more = new ArrayList<>(done);
			more.add(c.key());
			city.setAttached(Saved.DONE, List.copyOf(more));
			TrapaniMafiaMod.LOGGER.info("Campetto restituito: {} porte e {} pezzi di riga in {},{}", placed, painted, c.x, c.z);
			return; // one at a time
		}
	}

	/** Puts a goal on its line, if its six cells are free. */
	private static int place(ServerLevel city, Porta p) {
		Block block = BuiltInRegistries.BLOCK.getValue(TrapaniIds.id("porta_calcetto"));
		if (!(block instanceof MultiArredoBlock goal)) {
			return 0;
		}
		Direction facing = p.facing(), east = facing.getClockWise();
		BlockPos origin = new BlockPos(p.x - east.getStepX(), CityTerrain.standY(p.x, p.z), p.z - east.getStepZ());
		if (!goal.fits(city, origin, facing)) {
			return 0;
		}
		goal.placeWhole(city, origin, facing, Block.UPDATE_ALL);
		return 1;
	}
}
