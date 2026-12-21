package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.concurrent.ConcurrentHashMap;

/**
 * The front of a church of the province that has no plan of its own (phase 20 [PV-4]): a frame of dressed stone round the door with its cornice, pilasters that divide the
 * front in three, a string course half way up, a round window, the cornice of the eaves and over it the gable with its cross; beside it, on the larger ones, the bell
 * tower with its open arches and its little dome. Measured on the side of the outline the main door is on, whichever way it lies. The grammar is ours, the same for all: the real
 * fronts are to be checked on the photographs.
 */
final class Prospetto {
	/** How deep the front goes into the building, in blocks; the side of the bell tower. */
	private static final double DEEP = 1.9, TOWER = 4.4;

	private static final Derivato<ConcurrentHashMap<Integer, Object>> KEPT = new Derivato<>((data, index) -> new ConcurrentHashMap<>());
	private static final Object NONE = new Object();

	/** The first end of the side, the unit vector along it and the one that goes in. */
	private final double ax, az, ux, uz, inX, inZ, length, door;
	/** The height of the eaves over the ground, how much the gable rises over them, how high the tower goes over them. */
	private final int high, rise, bells;
	/** Whether the tower is at the first end of the side or at the other; whether its little dome is of green majolica. */
	private final boolean first, green, grand;

	private Prospetto(double ax, double az, double bx, double bz, double door, int high, boolean grand, long ref, double outX, double outZ) {
		this.ax = ax;
		this.az = az;
		length = Math.hypot(bx - ax, bz - az);
		ux = (bx - ax) / length;
		uz = (bz - az) / length;
		inX = -outX;
		inZ = -outZ;
		this.door = door;
		this.high = high;
		this.grand = grand;
		long h = CityHash.mix(ref);
		rise = (int) Math.max(2, Math.min(5, Math.round(length / 4.5)));
		bells = grand && length >= 11 ? 6 + (int) Math.floorMod(h, 4) : 0;
		first = door > length / 2;
		green = Math.floorMod(h >> 8, 3) == 0;
	}

	/** The front of a building, or null when it is no church, or its door is on no side one could draw. */
	static Prospetto of(CityData data, CityIndex index, int b) {
		Object known = KEPT.of(data).computeIfAbsent(b, k -> {
			Prospetto made = make(data, index, k);
			return made == null ? NONE : made;
		});
		return known == NONE ? null : (Prospetto) known;
	}

	private static Prospetto make(CityData data, CityIndex index, int b) {
		Building bd = data.buildings().get(b);
		if (!bd.kind().isReligious() || bd.kind() == BuildingKind.MONASTERY) {
			return null;
		}
		double px = 0, pz = 0;
		int[] way = null;
		for (Lot l : bd.lots()) {
			int[] out = l.doorX() == Integer.MIN_VALUE ? null : CityTerrain.doorSide(data, index, l.doorX(), l.doorZ());
			if (out != null) {
				px = (l.doorX() + out[0]) / 2.0 + 0.5;
				pz = (l.doorZ() + out[1]) / 2.0 + 0.5;
				way = new int[] {out[0] - l.doorX(), out[1] - l.doorZ()};
				break;
			}
		}
		if (way == null) {
			return null;
		}
		// the way the building lies, all its sides together: the front is the one of its four that the door looks out of, however broken the outline is
		int[] xs = bd.shape().ringX(0), zs = bd.shape().ringZ(0);
		double c = 0, s = 0;
		for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
			double dx = xs[i] - xs[j], dz = zs[i] - zs[j], length = Math.hypot(dx, dz), angle = 4 * Math.atan2(dz, dx);
			c += length * Math.cos(angle);
			s += length * Math.sin(angle);
		}
		double turn = Math.atan2(s, c) / 4, nx = 0, nz = 0, best = -2;
		for (int k = 0; k < 4; k++) {
			double a = turn + k * Math.PI / 2, like = Math.cos(a) * way[0] + Math.sin(a) * way[1];
			if (like > best) {
				best = like;
				nx = Math.cos(a);
				nz = Math.sin(a);
			}
		}
		double ux = -nz, uz = nx, at = px * nx + pz * nz, low = Double.MAX_VALUE, high = -Double.MAX_VALUE;
		for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
			// what of the outline is on the line of the door, or a step behind it
			for (int k = 0; k <= 4; k++) {
				double x = (xs[j] + (xs[i] - xs[j]) * k / 4.0) / 10, z = (zs[j] + (zs[i] - zs[j]) * k / 4.0) / 10, out = x * nx + z * nz - at;
				if (out > -1.7 && out < 1.7) {
					low = Math.min(low, x * ux + z * uz);
					high = Math.max(high, x * ux + z * uz);
				}
			}
		}
		if (high - low < 4) {
			return null;
		}
		boolean grand = bd.kind() != BuildingKind.CHAPEL && bd.shape().areaSquareMetres() >= 190;
		double ax = nx * at + ux * low, az = nz * at + uz * low, bx = nx * at + ux * high, bz = nz * at + uz * high;
		return new Prospetto(ax, az, bx, bz, px * ux + pz * uz - low, bd.height(), grand, bd.osmRef(), nx, nz);
	}

	private double along(int x, int z) {
		return (x + 0.5 - ax) * ux + (z + 0.5 - az) * uz;
	}

	private double in(int x, int z) {
		return (x + 0.5 - ax) * inX + (z + 0.5 - az) * inZ;
	}

	/** Whether a column is of the front. */
	boolean covers(int x, int z) {
		double s = along(x, z), d = in(x, z);
		return s >= -0.6 && s <= length + 0.6 && d >= -1.8 && d <= DEEP;
	}

	/** The block of the front {@code rel} blocks over the ground, up to the eaves; null where it is the wall. */
	BlockState at(int x, int z, int rel, Palette p) {
		double s = along(x, z), u = Math.abs(s - length / 2), gate = Math.abs(s - door);
		int eaves = high;
		// the frame of the door, its architrave and its little cornice
		if (rel <= 5 && gate < 2.3 && eaves >= 6) {
			return rel == 5 ? gate < 2.3 ? Materiali.PIETRA_DA_TAGLIO.defaultBlockState() : null : gate > 0.8 ? gate < 1.8 ? Materiali.PIETRA_DA_TAGLIO.defaultBlockState() : null
					: rel == 3 ? Materiali.PIETRA_DA_TAGLIO.defaultBlockState() : rel == 4 ? Blocks.STAINED_GLASS.pick(net.minecraft.world.item.DyeColor.YELLOW).defaultBlockState() : null;
		}
		int middle = Math.max(6, (int) Math.round(eaves * 0.52));
		if (rel == eaves || rel == middle && eaves >= 9) {
			return p.trim();
		}
		// the pilasters: at the corners, and two more on a front wide enough
		if (rel > 1 && (u > length / 2 - 1.1 || length >= 12 && Math.abs(u - length * 0.25) < 0.55)) {
			return p.trim();
		}
		// the window over the door: round, as far as blocks can be
		int from = eaves >= 9 ? middle + 1 + Math.max(0, (eaves - middle - 5) / 2) : 6;
		if (eaves >= 8 && u < 2.05 && rel >= from - 1 && rel <= from + 3 && rel < eaves) {
			boolean glass = u < 1.4 && rel >= from && rel <= from + 2 && !(u > 0.6 && rel != from + 1);
			boolean ring = u < 1.4 || rel >= from && rel <= from + 2;
			return glass ? Blocks.GLASS.defaultBlockState() : ring ? p.trim() : null;
		}
		return null;
	}

	/** Whether a column is of the bell tower. */
	boolean tower(int x, int z) {
		double s = along(x, z), d = in(x, z);
		return bells > 0 && d >= -1 && d <= TOWER && (first ? s >= -0.6 && s <= TOWER : s <= length + 0.6 && s >= length - TOWER);
	}

	/** What rises over the eaves of the front and of the tower in a column: from the first block over them, null where there is nothing. */
	BlockState[] over(int x, int z, Palette p) {
		double s = along(x, z), d = in(x, z);
		if (tower(x, z)) {
			double t = first ? s : length - s;
			boolean wall = t < 0.95 || t > TOWER - 1 || d < 0.95 || d > TOWER - 1;
			boolean corner = (t < 0.95 || t > TOWER - 1) && (d < 0.95 || d > TOWER - 1);
			BlockState[] out = new BlockState[bells + 5];
			for (int y = 0; y < bells; y++) {
				boolean arch = y >= bells - 4 && y <= bells - 2 && !corner;
				out[y] = !wall ? y == bells - 3 && Math.abs(t - TOWER / 2) < 0.6 && Math.abs(d - TOWER / 2) < 0.6
						? Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.CEILING) : y == bells - 1 || y == bells - 5 ? p.trim() : null
						: arch ? null : y == bells - 1 || y == bells - 5 || corner ? p.trim() : p.wall();
				if (!wall && y == bells - 2) {
					out[y] = Math.abs(t - TOWER / 2) < 0.6 && Math.abs(d - TOWER / 2) < 0.6 ? p.trim() : null; // the beam the bell hangs from
				}
			}
			// the little dome: majolica or tiles
			double r = Math.max(Math.abs(t - TOWER / 2 + 0.1), Math.abs(d - TOWER / 2 + 0.1));
			BlockState cap = green ? Materiali.MAIOLICA_VERDE.defaultBlockState() : p.tiles();
			for (int k = 0; k < 3; k++) {
				out[bells + k] = r < 2.2 - 0.75 * k ? cap : null;
			}
			out[bells + 3] = r < 0.6 ? Blocks.IRON_BARS.defaultBlockState() : null;
			return out;
		}
		if (d < -1.2 || d > 0.95 || s < -0.6 || s > length + 0.6) {
			return new BlockState[0];
		}
		// the gable, and on its top the cross
		double u = Math.abs(s - length / 2);
		int gable = (int) Math.round((1 - u / (length / 2 + 0.6)) * rise);
		boolean cross = u < 0.55, arm = u >= 0.55 && u < 1.55;
		BlockState[] out = new BlockState[gable + (cross || arm ? 5 : 1)];
		for (int y = 0; y < gable; y++) {
			out[y] = y == gable - 1 ? p.trim() : p.wall();
		}
		boolean alongX = Math.abs(ux) >= Math.abs(uz);
		if (cross) {
			for (int y = 0; y < 4; y++) {
				BlockState bar = Blocks.IRON_BARS.defaultBlockState();
				out[gable + y] = y == 2 ? alongX ? bar.setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true) : bar.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true) : bar;
			}
		}
		return out;
	}
}
