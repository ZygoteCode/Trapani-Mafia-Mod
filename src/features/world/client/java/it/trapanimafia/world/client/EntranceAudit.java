package it.trapanimafia.world.client;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.pathfinder.Path;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Every entrance reachable on foot (NC-10): for each door of the lots around a point, in loaded chunks, the threshold is
 * level with the street in front, the doorway is open to walk through and the cell in front is walkable; for the
 * nearest doors, a walker finds a path from the street to the front of the door. Results go to
 * {@code accessibilita-ingressi.csv} in the game folder of the autotest.
 */
final class EntranceAudit {
	private static final int[][] SIDES = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}}; // as CityTerrain opens a door

	static final List<String> CSV = new ArrayList<>();
	/** The ground around each door the walker did not reach, drawn in text (accessibilita-mappe.txt). */
	static final List<String> MAPS = new ArrayList<>();

	/** Counts for one area. */
	record Result(int buildings, int lots, int checked, int ok, int notLoaded, int sampled, int reached, int courtyards, String firstProblem) {
	}

	private EntranceAudit() {
	}

	static Result audit(ServerLevel level, String area, int cx, int cz, int radius, BlockPos start, int paths) {
		CityRepository.Loaded city = CityRepository.get();
		CityData data = city.data();
		CityIndex index = city.index();
		record Door(int building, int lot, int x, int z, int ox, int oz, int lotY, int streetY, boolean street) {
		}
		List<Door> doors = new ArrayList<>();
		int checked = 0, ok = 0, notLoaded = 0, buildings = 0, lots = 0;
		String firstProblem = null;
		for (int b : index.buildings(cx - radius, cz - radius, cx + radius, cz + radius)) {
			Building bd = data.buildings().get(b);
			it.trapanimafia.world.gen.monument.Monument monument = it.trapanimafia.world.gen.monument.Monument.ofBuilding(data, b);
			if (monument != null && monument.index() != b) {
				continue; // part of a monument (the tower of the Colombaia): one enters by the monument's door
			}
			buildings++;
			for (int li = 0; li < bd.lots().size(); li++) {
				Lot l = bd.lots().get(li);
				if (l.doorX() == Integer.MIN_VALUE || Math.abs(l.doorX() - cx) > radius || Math.abs(l.doorZ() - cz) > radius) {
					continue;
				}
				lots++;
				if (level.getChunkSource().getChunkNow(l.doorX() >> 4, l.doorZ() >> 4) == null) {
					notLoaded++;
					continue;
				}
				int[] out = outside(data, index, l.doorX(), l.doorZ());
				if (out == null) {
					continue; // a door between two buildings: no street to reach it from
				}
				if (level.getChunkSource().getChunkNow(out[0] >> 4, out[1] >> 4) == null) {
					notLoaded++;
					continue;
				}
				int lotY = CityTerrain.lotY(data, index, b, li), streetY = CityTerrain.streetY(out[0], out[1]);
				String problem = null;
				if (lotY != streetY) {
					problem = "threshold " + (lotY - streetY) + " from the street";
				} else if (murata(level, new BlockPos(l.doorX(), lotY + 1, l.doorZ()), out, streetY)) {
					lots--; // nobody lives there: the door is walled up, or has boards nailed across it
					continue;
				} else if (!through(level, new BlockPos(l.doorX(), lotY + 1, l.doorZ()))) {
					problem = "doorway closed by " + name(level, new BlockPos(l.doorX(), lotY + 1, l.doorZ()));
				} else if (!walkable(level, out[0], streetY, out[1])) {
					problem = "in front of the door: " + name(level, new BlockPos(out[0], streetY + 1, out[1]));
				}
				checked++;
				if (problem == null) {
					ok++;
					StreetLevels.Pick front = StreetLevels.pick(data, index, out[0], out[1], CityTerrain.land(data, out[0], out[1]));
					doors.add(new Door(b, li, l.doorX(), l.doorZ(), out[0], out[1], lotY, streetY, front.road() >= 0 || front.pavementOf() >= 0));
				} else if (firstProblem == null) {
					firstProblem = problem + " at " + l.doorX() + "," + l.doorZ();
				}
				CSV.add(String.format(Locale.ROOT, "%s,%d,%d,%d,%d,%d,%d,%s", area, bd.osmRef(), li, l.doorX(), l.doorZ(), lotY, streetY,
						problem == null ? "OK" : "BLOCCATO: " + problem.replace(',', ';')));
			}
		}
		// the nearest doors, reached on foot from the street by a walker that opens no door
		doors.sort(Comparator.comparingDouble(d -> Math.hypot(d.x() - start.getX(), d.z() - start.getZ())));
		int sampled = 0, reached = 0, courtyards = 0;
		Villager walker = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
		if (walker != null) {
			walker.snapTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0f, 0f);
			CSV.add(String.format(Locale.ROOT, "%s-partenza,0,0,%d,%d,%d,%d,START", area, start.getX(), start.getZ(), start.getY() - 1, start.getY() - 1));
			walker.setOnGround(true);
			for (Door d : doors) {
				if (sampled >= paths || Math.hypot(d.x() - start.getX(), d.z() - start.getZ()) > 28) {
					break;
				}
				sampled++;
				BlockPos target = new BlockPos(d.ox(), d.streetY() + 1, d.oz());
				Path path = walker.getNavigation().createPath(target, 0);
				boolean ok2 = path != null && path.canReach();
				String how = "RAGGIUNTO";
				if (!ok2) {
					// a wider search: in a maze of steep lanes the walker may need more steps to find the way
					walker.getNavigation().setMaxVisitedNodesMultiplier(4f);
					path = walker.getNavigation().createPath(target, 0);
					walker.getNavigation().resetMaxVisitedNodesMultiplier();
					ok2 = path != null && path.canReach();
					how = "RAGGIUNTO (ricerca larga)";
				}
				if (ok2) {
					reached++;
				} else if (!d.street()) {
					// a door that OSM puts inside a courtyard closed by the houses: the passage to it is not drawn yet
					sampled--;
					courtyards++;
					how = "CORTILE: la porta dà solo su un cortile chiuso";
				} else {
					var end = path == null ? null : path.getEndNode();
					how = "NON RAGGIUNTO: " + (end == null ? "nessun percorso" : "si ferma a " + end.x + " " + end.y + " " + end.z + ", a "
							+ Math.round(Math.sqrt(end.distanceToSqr(target))) + " blocchi; " + blocker(level, end.x, end.y, end.z, target)) + "; quote intorno N S O E "
							+ CityTerrain.streetY(d.ox(), d.oz() - 1) + " " + CityTerrain.streetY(d.ox(), d.oz() + 1) + " "
							+ CityTerrain.streetY(d.ox() - 1, d.oz()) + " " + CityTerrain.streetY(d.ox() + 1, d.oz());
					if (firstProblem == null) {
						firstProblem = "no path on foot to the door at " + d.x() + "," + d.z();
					}
					MAPS.addAll(map(level, area + " " + data.buildings().get(d.building()).osmRef() + "/" + d.lot(), d.x(), d.z(), target, end));
				}
				CSV.add(String.format(Locale.ROOT, "%s-percorso,%d,%d,%d,%d,%d,%d,%s", area, data.buildings().get(d.building()).osmRef(), d.lot(),
						d.x(), d.z(), d.lotY(), d.streetY(), how.replace(',', ';')));
			}
			walker.discard();
		}
		return new Result(buildings, lots, checked, ok, notLoaded, sampled, reached, courtyards, firstProblem);
	}

	/**
	 * What stands between where a walk stopped and its target, on the straight line between them: the first step of
	 * two blocks or more between neighbouring columns, or the first solid block at the feet or at the head.
	 */
	private static String blocker(ServerLevel level, int x, int y, int z, BlockPos target) {
		double dx = target.getX() - x, dz = target.getZ() - z, len = Math.max(1, Math.hypot(dx, dz));
		int px = x, pz = z, py = y;
		for (double t = 0.5; t <= len; t += 0.5) {
			int cx = (int) Math.floor(x + 0.5 + dx * t / len), cz = (int) Math.floor(z + 0.5 + dz * t / len);
			if (cx == px && cz == pz) {
				continue;
			}
			// the standing height of the next column: the first air with something solid under it, near the last one
			int stand = Integer.MIN_VALUE;
			for (int yy = py - 3; yy <= py + 3; yy++) {
				BlockPos feet = new BlockPos(cx, yy, cz);
				if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
						&& level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
						&& !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()) {
					stand = yy;
					break;
				}
			}
			if (stand == Integer.MIN_VALUE) {
				BlockPos at = new BlockPos(cx, py, cz);
				return "ostacolo a " + cx + " " + py + " " + cz + ": " + name(level, at) + " / " + name(level, at.above());
			}
			if (Math.abs(stand - py) >= 2) {
				return "salto di " + (stand - py) + " blocchi a " + cx + " " + cz;
			}
			px = cx;
			pz = cz;
			py = stand;
		}
		return "nessun ostacolo sulla linea retta";
	}

	/** The side the door opens onto, as the generator opens it (CityTerrain.doorSide). */
	private static int[] outside(CityData data, CityIndex index, int x, int z) {
		return CityTerrain.doorSide(data, index, x, z);
	}

	/** A doorway one walks through: open air or a door, at the feet and at the head. */
	/** The door of a house that has been left: stone in its place, or boards before it. */
	private static boolean murata(ServerLevel level, BlockPos door, int[] out, int street) {
		String front = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(out[0], street + 1, out[1])).getBlock()).getPath();
		BlockState in = level.getBlockState(door), over = level.getBlockState(door.above());
		return front.contains("assi") || in.isCollisionShapeFullBlock(level, door) && over.isCollisionShapeFullBlock(level, door.above());
	}

	private static boolean through(ServerLevel level, BlockPos feet) {
		return passable(level, feet) && passable(level, feet.above());
	}

	private static boolean passable(ServerLevel level, BlockPos pos) {
		BlockState s = level.getBlockState(pos);
		boolean openLeaf = s.getProperties().stream().anyMatch(p -> p.getName().equals("open")) && s.getBlock().getStateDefinition().getProperty("open")
				instanceof net.minecraft.world.level.block.state.properties.BooleanProperty open && s.getValue(open);
		return s.getBlock() instanceof DoorBlock || openLeaf || s.getCollisionShape(level, pos).isEmpty();
	}

	/** The street in front: something to stand on and room for a body (a half slab of a step counts as ground). */
	private static boolean walkable(ServerLevel level, int x, int ground, int z) {
		BlockPos feet = new BlockPos(x, ground + 1, z);
		BlockState at = level.getBlockState(feet);
		if (at.getBlock() instanceof SlabBlock && at.getValue(SlabBlock.TYPE) == SlabType.BOTTOM) {
			return level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
					&& level.getBlockState(feet.above(2)).getCollisionShape(level, feet.above(2)).isEmpty();
		}
		return !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty() && room(level, feet);
	}

	/** Whether a body fits somewhere in a column: the facing of a wall is a hand thick and one stands beside it. */
	private static boolean room(ServerLevel level, BlockPos feet) {
		for (double ox = 0.3; ox < 0.71; ox += 0.1) {
			for (double oz = 0.3; oz < 0.71; oz += 0.1) {
				if (level.noCollision(new net.minecraft.world.phys.AABB(feet.getX() + ox - 0.3, feet.getY() + 0.01, feet.getZ() + oz - 0.3, feet.getX() + ox + 0.3, feet.getY() + 1.8, feet.getZ() + oz + 0.3))) {
					return true;
				}
			}
		}
		return false;
	}

	private static String name(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).getBlock().getName().getString();
	}

	/**
	 * The ground around a door the walker did not reach, 15 x 15 columns centred on the place in front of it, north at
	 * the top: for each column where one can stand nearest to the level of that place, how many blocks higher ("0" to
	 * "9") or lower ("a" one, "b" two ... "i" nine), "#" nowhere to stand within four (a wall); D the door, T the
	 * place in front of it, S where the walk stopped. A walker climbs one block between neighbouring columns.
	 */
	private static List<String> map(ServerLevel level, String what, int doorX, int doorZ, BlockPos target, net.minecraft.world.level.pathfinder.Node end) {
		List<String> out = new ArrayList<>();
		int ref = target.getY();
		out.add(String.format(Locale.ROOT, "%s: porta %d %d, davanti %d %d %d, x da %d, z da %d", what, doorX, doorZ, target.getX(), target.getY(),
				target.getZ(), target.getX() - 7, target.getZ() - 7));
		for (int dz = -7; dz <= 7; dz++) {
			StringBuilder row = new StringBuilder();
			for (int dx = -7; dx <= 7; dx++) {
				int x = target.getX() + dx, z = target.getZ() + dz;
				char c;
				if (x == doorX && z == doorZ) {
					c = 'D';
				} else if (dx == 0 && dz == 0) {
					c = 'T';
				} else if (end != null && end.x == x && end.z == z) {
					c = 'S';
				} else {
					int best = Integer.MAX_VALUE;
					for (int y = ref - 4; y <= ref + 4; y++) {
						BlockPos feet = new BlockPos(x, y, z);
						if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
								&& level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
								&& !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()
								&& Math.abs(y - ref) < Math.abs(best)) {
							best = y - ref;
						}
					}
					c = best == Integer.MAX_VALUE ? '#' : best >= 0 ? (char) ('0' + Math.min(9, best)) : (char) ('a' + Math.min(8, -best - 1));
				}
				row.append(c);
			}
			out.add("  " + row);
		}
		return out;
	}

	/** Writes the rows gathered so far to the game folder of the autotest. */
	static String write() {
		var file = FabricLoader.getInstance().getGameDir().resolve("accessibilita-ingressi.csv");
		List<String> lines = new ArrayList<>();
		lines.add("zona,edificio_osm,lotto,porta_x,porta_z,quota_soglia,quota_strada,esito");
		lines.addAll(CSV);
		try {
			Files.write(file, lines, StandardCharsets.UTF_8);
			Files.write(file.resolveSibling("accessibilita-mappe.txt"), MAPS, StandardCharsets.UTF_8);
			return file.toString();
		} catch (IOException e) {
			return "not written: " + e.getMessage();
		}
	}
}
