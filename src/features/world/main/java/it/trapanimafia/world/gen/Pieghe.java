package it.trapanimafia.world.gen;

import it.trapanimafia.arredi.Appesi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CuneoBlock;
import it.trapanimafia.world.gen.Fronts.Front;
import it.trapanimafia.world.gen.Fronts.Side;
import it.trapanimafia.world.gen.Linea.Cella;
import it.trapanimafia.world.gen.Linea.Lato;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How the blocks of a wall that runs askew are drawn on its true line (phase 32-bis [NC2-12]). Each block stays what it is and where it is; only the four corners of its cell move in the plan, and what
 * is drawn in it moves with them: the wall gets as thick as it has to, the window goes to its place in it, what hangs before it turns with it, the wedges are not needed any more. Where somebody can
 * stand in the notch of a step (before a door, in a lane too narrow for the wedges) nothing moves: one would have one's head in the wall.
 */
public final class Pieghe {
	/**
	 * What becomes of a block.
	 *
	 * @param nascosto it is not drawn at all: a wedge behind the true line
	 * @param angoli   where the corners of the cell go, from its own lowest corner: x0z0, x1z0, x0z1, x1z1, each x and z
	 * @param scoperte the sides, by number, that must be drawn even if a whole block is beside them
	 * @param come     what is drawn in its place; null for the block itself
	 */
	public record Piega(boolean nascosto, float[] angoli, int scoperte, BlockState come) {
		public boolean scoperta(Direction d) {
			return d != null && (scoperte >> d.ordinal() & 1) == 1;
		}

		/** Where a point of the cell goes in the plan: x or z. */
		public float x(float x, float z) {
			return misto(0, x, z);
		}

		public float z(float x, float z) {
			return misto(1, x, z);
		}

		private float misto(int k, float x, float z) {
			return (angoli[k] * (1 - x) + angoli[2 + k] * x) * (1 - z) + (angoli[4 + k] * (1 - x) + angoli[6 + k] * x) * z;
		}
	}

	private static final Piega VIA = new Piega(true, null, 0, null);
	/** What is as wide as the wall, and at a corner of the house goes on as far as the other wall. */
	private static final java.util.Set<String> FASCE = java.util.Set.of("marcapiano", "rivestimento");
	private static final Map<Block, Integer> GENERI = new ConcurrentHashMap<>();
	private static final int ALTRO = 0, APPESO = 1, FASCIA = 2, CORPO = 3, CORNICE = 4;

	private Pieghe() {
	}

	private static int genere(Block b) {
		return GENERI.computeIfAbsent(b, k -> {
			var id = BuiltInRegistries.BLOCK.getKey(k);
			if (!id.getNamespace().equals("trapani_mafia")) {
				return ALTRO;
			}
			if (id.getPath().equals("copertina")) { // the coping of a parapet
				return CORPO;
			}
			if (id.getPath().equals("cornicione")) {
				return CORNICE;
			}
			if (FASCE.contains(id.getPath())) {
				return FASCIA;
			}
			return Appesi.e(id.getPath()) ? APPESO : ALTRO;
		});
	}

	/** Whether a block is part of the body of the wall, and not a hole or something in it. */
	public static boolean corpo(BlockState s) {
		Block b = s.getBlock();
		return s.canOcclude() || b instanceof SlabBlock || b instanceof StairBlock || genere(b) == CORPO;
	}

	private static final Map<Block, Boolean> CHIUSI = new ConcurrentHashMap<>();

	/** Whether a block, in the cell before a wall, can leave no room to stand there: a wedge, or something that hangs in the place of one. */
	private static boolean chiude(Block b) {
		return CHIUSI.computeIfAbsent(b, k -> {
			var id = BuiltInRegistries.BLOCK.getKey(k);
			return k instanceof CuneoBlock || id.getNamespace().equals("trapani_mafia") && (id.getPath().equals("rivestimento") || Appesi.chiude(id.getPath()));
		});
	}

	private static final Map<Block, Boolean> LIBERI = new ConcurrentHashMap<>();

	/** Whether a wall can come forward over what stands before it: nothing, what hangs on it, what has no body. Before a scaffold, or something a player has built, it stays where it is. */
	private static boolean libera(BlockGetter level, int x, int y, int z, BlockState s) {
		return s.isAir() || LIBERI.computeIfAbsent(s.getBlock(), k -> chiude(k) || genere(k) == APPESO || genere(k) == FASCIA || genere(k) == CORNICE || leggero(k)
				|| k instanceof net.minecraft.world.level.block.LeavesBlock || k instanceof it.trapanimafia.world.ChiomaBlock) || balcone(level, x, y - 1, z);
	}

	private static boolean leggero(Block b) {
		BlockState s = b.defaultBlockState();
		return s.getFluidState().isEmpty() && s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
	}

	/** Whether a block is the floor of a balcony: what stands on it goes out with it. */
	private static boolean balcone(BlockGetter level, int x, int y, int z) {
		Block b = level.getBlockState(new BlockPos(x, y, z)).getBlock();
		return genere(b) == APPESO && BuiltInRegistries.BLOCK.getKey(b).getPath().endsWith("_balcone");
	}

	/** Whether a block of this kind may ever have to be drawn elsewhere than in its cell. */
	public static boolean puo(BlockState s) {
		var id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
		return id.getNamespace().equals("trapani_mafia") || s.canOcclude() || s.getBlock() instanceof SlabBlock || s.getBlock() instanceof StairBlock || id.getPath().contains("glass");
	}

	private static BlockState prima(BlockGetter level, Front f, int c, int y) {
		return level.getBlockState(new BlockPos(f.x(c) + f.side.dx, y, f.z(c) + f.side.dz));
	}

	/**
	 * Whether nobody can stand in the notch before a column, down in the street. What hangs there closes it only if there is a wedge over it, under it or a few steps along the wall: in a lane too narrow
	 * for the wedges the wall stays back, and a pipe does not become a pillar.
	 */
	private static boolean chiusa(BlockGetter level, Front f, int c, int y) {
		Block here = prima(level, f, c, y).getBlock();
		if (here instanceof CuneoBlock || !chiude(here)) {
			return here instanceof CuneoBlock;
		}
		if (prima(level, f, c, y + 1).getBlock() instanceof CuneoBlock && y < f.piede(c) + 2 || prima(level, f, c, y - 1).getBlock() instanceof CuneoBlock) {
			return true;
		}
		for (int way = -1; way <= 1; way += 2) {
			for (int k = 1; k <= 3 && f.storto(c + way * k); k++) {
				Block beside = prima(level, f, c + way * k, y).getBlock();
				if (beside instanceof CuneoBlock) {
					return true;
				}
				if (!chiude(beside)) {
					break;
				}
			}
		}
		return false;
	}

	/** Whether the wall is drawn on its line at a column and at a height: over the heads of all, or where nobody can stand in the notch. */
	static boolean mosso(BlockGetter level, Front f, int c, int y) {
		if (!f.storto(c)) {
			return false;
		}
		int base = f.piede(c);
		if (y < base) {
			return false;
		}
		return y >= base + 3 ? libera(level, f.x(c) + f.side.dx, y, f.z(c) + f.side.dz, prima(level, f, c, y)) : corpo(level.getBlockState(new BlockPos(f.x(c), y, f.z(c)))) && chiusa(level, f, c, y);
	}

	/** What becomes of a block of the world; null when it is drawn as it is. */
	public static Piega di(BlockGetter level, int x, int y, int z, BlockState state) {
		CityRepository.Loaded l = CityRepository.ready(x, z);
		Cella cell = l == null ? null : Linea.di(l.data(), l.index(), x, z);
		if (cell == null) {
			return null;
		}
		return cell.muro.length > 0 ? muro(level, l, cell, x, y, z, state) : davanti(level, cell, x, y, z, state);
	}

	// ------------------------------------------------------------------ the wall

	private static Piega muro(BlockGetter level, CityRepository.Loaded l, Cella cell, int x, int y, int z, BlockState state) {
		boolean body = corpo(state);
		float[] to = null;
		int bare = 0;
		for (Lato s : cell.muro) {
			if (!mosso(level, s.fronte(), s.c(), y)) {
				continue;
			}
			double[] t = tratto(level, s, y, body);
			if (to == null) {
				to = new float[] {0, 0, 1, 0, 0, 1, 1, 1};
			}
			Side side = s.side();
			int a = side == Side.SOUTH ? 2 : side == Side.EAST ? 1 : 0, b = side == Side.NORTH ? 1 : side == Side.WEST ? 2 : 3;
			pone(to, a, t[0] - x, t[1] - z);
			pone(to, b, t[2] - x, t[3] - z);
			if (!body) { // a window is as deep as it was, and goes with the outside of the wall
				int back = side.alongX() ? 2 : 1;
				pone(to, a ^ back, t[0] - x - side.dx, t[1] - z - side.dz);
				pone(to, b ^ back, t[2] - x - side.dx, t[3] - z - side.dz);
				return new Piega(false, to, 0, null);
			}
			bare |= 1 << verso(side).ordinal();
			for (int end = 0; end <= 1; end++) {
				if (!continua(level, l, s, end, y)) {
					bare |= 1 << (side.alongX() ? end == 1 ? Direction.EAST : Direction.WEST : end == 1 ? Direction.SOUTH : Direction.NORTH).ordinal();
				}
			}
			if (!mosso(level, s.fronte(), s.c(), y - 1)) {
				bare |= 1 << Direction.DOWN.ordinal();
			}
			if (!mosso(level, s.fronte(), s.c(), y + 1) || !corpo(level.getBlockState(new BlockPos(x, y + 1, z)))) {
				bare |= 1 << Direction.UP.ordinal();
			}
		}
		return to == null ? null : new Piega(false, to, bare, null);
	}

	/**
	 * The stretch of the true wall before a cell, at a height: {xa, za, xb, zb}, from the lower coordinate along the wall to the higher.
	 *
	 * @param corners whether at the corners of the house it goes on as far as the other wall; where that one stays on the grid it ends at it
	 */
	private static double[] tratto(BlockGetter level, Lato l, int y, boolean corners) {
		Front f = l.fronte();
		double[] out = new double[4];
		for (int end = 0; end <= 1; end++) {
			Front g = corners ? Linea.angolo(l.di(), f, l.c(), end) : null;
			double[] at = null;
			if (g != null) {
				int d = g.column(f.x(l.c()), f.z(l.c()));
				at = !g.storto(d) || mosso(level, g, d, y) ? Linea.incontro(f, l.c(), g, d) : null;
			}
			if (at == null) {
				at = Linea.punto(f, l.c(), end);
			}
			out[end * 2] = at[0];
			out[end * 2 + 1] = at[1];
		}
		return out;
	}

	private static void pone(float[] to, int corner, double x, double z) {
		to[corner * 2] = (float) x;
		to[corner * 2 + 1] = (float) z;
	}

	static Direction verso(Side s) {
		return switch (s) {
			case NORTH -> Direction.NORTH;
			case SOUTH -> Direction.SOUTH;
			case WEST -> Direction.WEST;
			case EAST -> Direction.EAST;
		};
	}

	/** Whether beyond an end of a stretch the wall goes on from the same point, drawn on its line too. */
	private static boolean continua(BlockGetter level, CityRepository.Loaded l, Lato s, int end, int y) {
		Front f = s.fronte();
		int next = s.c() + (end == 0 ? -1 : 1);
		if (next >= 0 && next < f.length()) {
			return mosso(level, f, next, y) && Math.abs(f.linea(s.c(), end) - f.linea(next, 1 - end)) < 0.02;
		}
		// another house, or another part of this one: the cell beside, or the one a step out or in
		int along = f.from + next;
		double line = f.linea(s.c(), end);
		for (int off = -1; off <= 1; off++) {
			int across = (f.side.alongX() ? f.z(s.c()) : f.x(s.c())) + off, nx = f.side.alongX() ? along : across, nz = f.side.alongX() ? across : along;
			Cella o = Linea.di(l.data(), l.index(), nx, nz);
			if (o == null) {
				continue;
			}
			for (Lato q : o.muro) {
				if (q.side() == f.side && mosso(level, q.fronte(), q.c(), y) && Math.abs(q.fronte().linea(q.c(), 1 - end) - line) < 0.02) {
					return true;
				}
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ what is before it

	private static Piega davanti(BlockGetter level, Cella cell, int x, int y, int z, BlockState state) {
		boolean wedge = state.getBlock() instanceof CuneoBlock;
		int kind = wedge ? ALTRO : genere(state.getBlock());
		if (kind == CORNICE) {
			return cornice(level, cell, x, y, z, state);
		}
		// a poster, a flag, a string of lamps, a chair on a balcony: over the heads of all they go where the wall goes
		if (!wedge && kind != APPESO && kind != FASCIA && (state.canOcclude() || !leggero(state.getBlock()) && !balcone(level, x, y - 1, z))) {
			return null;
		}
		int k = scelto(cell, state);
		Lato best = k < 0 ? null : cell.davanti[k];
		if (best == null || !mosso(level, best.fronte(), best.c(), y) && !(kind == FASCIA && accanto(level, best, y))) {
			return null;
		}
		if (wedge) {
			return VIA;
		}
		return rigida(tratto(level, best, y, kind == FASCIA), best, cell.lontano[k], x, z, null);
	}

	/** Which of the walls near a cell a piece in it belongs to: the nearest, and of two as near the one it turns its back to; -1 without any. */
	private static int scelto(Cella cell, BlockState state) {
		Direction looks = state.hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) ? state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) : null;
		int best = -1, least = 9;
		for (int k = 0; k < cell.davanti.length; k++) {
			int d = cell.lontano[k] * 2 + (looks == null || looks == verso(cell.davanti[k].side()) ? 0 : 1);
			if (d < least) {
				least = d;
				best = k;
			}
		}
		return best;
	}

	/** Whether a wall that is straight ends at the corner of one that is drawn on its line there. */
	private static boolean accanto(BlockGetter level, Lato l, int y) {
		for (int end = 0; end <= 1; end++) {
			Front g = Linea.angolo(l.di(), l.fronte(), l.c(), end);
			if (g != null && mosso(level, g, g.column(l.fronte().x(l.c()), l.fronte().z(l.c())), y)) {
				return true;
			}
		}
		return false;
	}

	/** What hangs before a wall turns with it, as it is: the cell {@code far} blocks before the wall. */
	private static Piega rigida(double[] t, Lato l, int far, int x, int z, BlockState as) {
		double[] n = Linea.fuori(l.fronte(), l.c());
		Side side = l.side();
		float[] to = new float[8];
		int near = side == Side.NORTH ? 2 : side == Side.WEST ? 1 : 0, next = side.alongX() ? 1 : 2, back = side.alongX() ? 2 : 1;
		pone(to, near, t[0] + n[0] * (far - 1) - x, t[1] + n[1] * (far - 1) - z);
		pone(to, near + next, t[2] + n[0] * (far - 1) - x, t[3] + n[1] * (far - 1) - z);
		pone(to, near ^ back, t[0] + n[0] * far - x, t[1] + n[1] * far - z);
		pone(to, near + next ^ back, t[2] + n[0] * far - x, t[3] + n[1] * far - z);
		return new Piega(false, to, 0, as);
	}

	/**
	 * Where a point of the plan before a wall goes with it: who stands on a balcony, or lets a basket down from it, is where the balcony is drawn. Itself where the wall is on the grid.
	 *
	 * @param at the cell of the balcony, the height of the feet there and the way one looks out from it
	 */
	public static double[] posto(it.trapanimafia.world.signals.Premises.Spot at, double x, double z) {
		int cx = at.x(), y = at.y(), cz = at.z();
		CityRepository.Loaded l = CityRepository.ready(cx, cz);
		Cella cell = l == null ? null : Linea.di(l.data(), l.index(), cx, cz);
		for (int far = 1; far <= 2 && cell != null && cell.muro.length == 0; far++) {
			for (int k = 0; k < cell.davanti.length; k++) {
				Lato s = cell.davanti[k];
				if (cell.lontano[k] == far && s.side().dx == at.dx() && s.side().dz == at.dz() && s.fronte().storto(s.c()) && y >= s.fronte().piede(s.c()) + 3) {
					Piega p = rigida(tratto(null, s, y, false), s, far, cx, cz, null);
					return new double[] {cx + p.x((float) (x - cx), (float) (z - cz)), cz + p.z((float) (x - cx), (float) (z - cz))};
				}
			}
		}
		return new double[] {x, z};
	}

	/** How far, east and south, the portal of a palace whose foot is at a point of the plan has to go to stand on the true line of its wall; null when the wall is drawn on the grid. */
	public static double[] portale(BlockGetter level, BlockPos pos, double x, double z) {
		CityRepository.Loaded l = CityRepository.ready(pos.getX(), pos.getZ());
		Cella cell = l == null ? null : Linea.di(l.data(), l.index(), pos.getX(), pos.getZ());
		if (cell == null || cell.davanti.length == 0 || !mosso(level, cell.davanti[0].fronte(), cell.davanti[0].c(), pos.getY())) {
			return null;
		}
		Front f = cell.davanti[0].fronte();
		double along = f.side.alongX() ? x : z;
		int c = Math.clamp((int) Math.floor(along) - f.from, 0, f.length() - 1);
		double by = f.linea(c, 0) + (f.linea(c, 1) - f.linea(c, 0)) * (along - f.from - c) - (f.side.alongX() ? z : x);
		return Math.abs(by) > 1.5 ? null : f.side.alongX() ? new double[] {0, by} : new double[] {by, 0};
	}

	// ------------------------------------------------------------------ the cornice

	/** The cornice runs along the true wall and goes round the corners of the house: the pieces that carried it round the steps are not needed. */
	private static Piega cornice(BlockGetter level, Cella cell, int x, int y, int z, BlockState state) {
		Linea.Angolo a = cell.angolo;
		if (a != null && (mosso(level, a.uno().fronte(), a.uno().c(), y) || mosso(level, a.altro().fronte(), a.altro().c(), y))) {
			return spigolo(a, x, z);
		}
		Direction to = state.getValue(StairBlock.FACING);
		boolean inner = state.getValue(StairBlock.SHAPE).name().startsWith("INNER"), moved = false;
		for (int k = 0; k < cell.davanti.length; k++) {
			Lato l = cell.davanti[k];
			if (!mosso(level, l.fronte(), l.c(), y) && !accanto(level, l, y)) {
				continue;
			}
			Direction wall = verso(l.side()).getOpposite();
			moved = true;
			if (cell.lontano[k] == 1 && (to == wall || inner && to.getAxis() != wall.getAxis())) {
				return rigida(tratto(level, l, y, true), l, 1, x, z, state.setValue(StairBlock.FACING, wall).setValue(StairBlock.SHAPE, net.minecraft.world.level.block.state.properties.StairsShape.STRAIGHT));
			}
		}
		return moved ? VIA : null;
	}

	// ------------------------------------------------------------------ what one bumps into

	private record Urto(BlockState state, Side side, int from, int to, int far, boolean wall) {
	}

	private static final Map<Urto, VoxelShape> URTI = new ConcurrentHashMap<>();
	/** The line is rounded to so many parts of a block: a shape is worked out once for all the walls of that slope. */
	private static final int PARTI = 32;

	/** What one bumps into in a cell before a wall that is drawn on its true line: the stuff of the wall as far as the line, and what hangs there, which has moved with it. */
	public static VoxelShape urto(BlockGetter level, BlockPos pos, BlockState state, VoxelShape own) {
		if (!(level instanceof net.minecraft.world.level.Level l) || l.dimension() != it.trapanimafia.world.TrapaniWorld.LEVEL || !it.trapanimafia.world.CityTerrain.intorno(l, pos.getX(), pos.getZ(), 4)) {
			return own;
		}
		return spazio(level, pos, state, own);
	}

	/** The same in a town that is not a level of the game: the tests build theirs. */
	public static VoxelShape spazio(BlockGetter level, BlockPos pos, BlockState state, VoxelShape own) {
		CityRepository.Loaded data = CityRepository.ready(pos.getX(), pos.getZ());
		Cella cell = data == null ? null : Linea.di(data.data(), data.index(), pos.getX(), pos.getZ());
		if (cell == null || cell.muro.length > 0) {
			return own;
		}
		int k = scelto(cell, state), y = pos.getY();
		boolean wedge = state.getBlock() instanceof CuneoBlock, moved = k >= 0 && mosso(level, cell.davanti[k].fronte(), cell.davanti[k].c(), y);
		VoxelShape all = moved ? parte(state, own, cell.davanti[k], cell.lontano[k], muro(level, cell.davanti[k], cell.lontano[k], y), !wedge) : own;
		for (int i = 0; i < cell.davanti.length; i++) { // in a corner that goes in there are two walls
			if (i != k && muro(level, cell.davanti[i], cell.lontano[i], y) && mosso(level, cell.davanti[i].fronte(), cell.davanti[i].c(), y)) {
				all = Shapes.or(all, parte(state, own, cell.davanti[i], 1, true, false));
			}
		}
		return all;
	}

	private static boolean muro(BlockGetter level, Lato s, int far, int y) {
		return far == 1 && corpo(level.getBlockState(new BlockPos(s.fronte().x(s.c()), y, s.fronte().z(s.c()))));
	}

	private static VoxelShape parte(BlockState state, VoxelShape own, Lato s, int far, boolean wall, boolean piece) {
		Front f = s.fronte();
		int c = s.c(), out = f.side.dx + f.side.dz;
		int from = (int) Math.round((f.linea(c, 0) - f.faccia(c)) * out * PARTI), to = (int) Math.round((f.linea(c, 1) - f.faccia(c)) * out * PARTI);
		if (URTI.size() > 20_000) {
			URTI.clear();
		}
		return URTI.computeIfAbsent(new Urto(piece ? state : null, f.side, from, to, far, wall), q -> forma(piece ? own : Shapes.empty(), f.side, from / (double) PARTI, to / (double) PARTI, far, wall));
	}

	/**
	 * A shape before a wall whose line stands {@code from} blocks out of the grid at the beginning of the column and {@code to} at its end, in strips a quarter of a block wide.
	 *
	 * @param wall whether the stuff of the wall is there, and not an opening
	 */
	static VoxelShape forma(VoxelShape own, Side side, double from, double to, int far, boolean wall) {
		VoxelShape all = Shapes.empty();
		double n = Math.hypot(1, to - from);
		for (int k = 0; k < 4 && wall; k++) {
			double deep = from + (to - from) * (k + 0.5) / 4;
			if (deep > 0.01) {
				all = Shapes.or(all, scatola(side, k / 4.0, (k + 1) / 4.0, 0, 1, 0, deep));
			}
		}
		for (AABB b : own.toAabbs()) {
			// along the wall, and out of it from the back of the cell
			double a0 = side.alongX() ? b.minX : b.minZ, a1 = side.alongX() ? b.maxX : b.maxZ;
			double z0 = side.dx + side.dz > 0 ? side.alongX() ? b.minZ : b.minX : 1 - (side.alongX() ? b.maxZ : b.maxX), z1 = side.dx + side.dz > 0 ? side.alongX() ? b.maxZ : b.maxX : 1 - (side.alongX() ? b.minZ : b.minX);
			int strips = a1 - a0 > 0.3 ? 4 : 1;
			for (int k = 0; k < strips; k++) {
				double low = 9, high = -9, near = 9, away = -9;
				for (int i = 0; i < 4; i++) { // the box round the strip as it is turned: next to one another they leave no hole
					double p = a0 + (a1 - a0) * (k + (i & 1)) / strips, deep = far - 1 + (i < 2 ? z0 : z1), along = p + (from - to) / n * deep, out = from + (to - from) * p + deep / n - (far - 1);
					low = Math.min(low, along);
					high = Math.max(high, along);
					near = Math.min(near, out);
					away = Math.max(away, out);
				}
				all = Shapes.or(all, scatola(side, low, high, b.minY, b.maxY, near, away));
			}
		}
		return all.optimize();
	}

	private static VoxelShape scatola(Side side, double a0, double a1, double y0, double y1, double out0, double out1) {
		double low = side.dx + side.dz > 0 ? out0 : 1 - out1, high = side.dx + side.dz > 0 ? out1 : 1 - out0;
		return side.alongX() ? Shapes.create(a0, y0, low, a1, y1, high) : Shapes.create(low, y0, a0, high, y1, a1);
	}

	private static Piega spigolo(Linea.Angolo a, int x, int z) {
		Front f = a.uno().fronte(), g = a.altro().fronte();
		int c = a.uno().c(), d = a.altro().c();
		double[] at = Linea.incontro(f, c, g, d), nf = Linea.fuori(f, c), ng = Linea.fuori(g, d);
		if (at == null) {
			double[] p = Linea.punto(f, c, a.capo()), q = Linea.punto(g, d, a.altroCapo());
			at = new double[] {(p[0] + q[0]) / 2, (p[1] + q[1]) / 2};
		}
		at[0] -= x;
		at[1] -= z;
		float[] to = new float[8];
		int first = (g.side == Side.EAST ? 0 : 1) | (f.side == Side.SOUTH ? 0 : 2); // the corner of the cell that touches the house
		pone(to, first, at[0], at[1]);
		if (a.rientrante()) {
			double[] p = Linea.punto(f, c, 1 - a.capo()), q = Linea.punto(g, d, 1 - a.altroCapo());
			pone(to, first ^ 1, p[0] - x, p[1] - z);
			pone(to, first ^ 2, q[0] - x, q[1] - z);
			pone(to, first ^ 3, (p[0] + nf[0] + q[0] + ng[0]) / 2 - x, (p[1] + nf[1] + q[1] + ng[1]) / 2 - z);
		} else {
			double far = 1 / Math.max(0.35, 1 + nf[0] * ng[0] + nf[1] * ng[1]);
			pone(to, first ^ 2, at[0] + nf[0], at[1] + nf[1]);
			pone(to, first ^ 1, at[0] + ng[0], at[1] + ng[1]);
			pone(to, first ^ 3, at[0] + (nf[0] + ng[0]) * far, at[1] + (nf[1] + ng[1]) * far);
		}
		return new Piega(false, to, 0, null);
	}
}
