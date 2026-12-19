package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The calendar of the fields in the things of the houses (phase 11 [16], phase 12 [AE 12-13]): in summer the plaits of a hundred heads of red garlic of Nubia hang
 * by the doors of the houses of Nubia and Paceco to dry; from October to Christmas the yellow melons of Paceco hang in their nets, because they keep. Beside one door
 * in three, near who is there to see them; taken down when their season is over.
 */
final class Campagna {
	/** The seasons, by the days of the cycle: the garlic from June to August, the melons from October to Christmas. */
	static final int GARLIC_FROM = 11, GARLIC_TO = 17, MELON_FROM = 21, MELON_TO = 27;
	/** What hangs where: the cell, the piece. */
	private static final Map<Long, String> HUNG = new HashMap<>();

	private Campagna() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 200 == 91) {
				tick(level);
			}
		});
	}

	/** What hangs by the doors today, or null. */
	static String season(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return cycle >= GARLIC_FROM && cycle <= GARLIC_TO ? "treccia_aglio" : cycle >= MELON_FROM && cycle <= MELON_TO ? "melone_appeso" : null;
	}

	private static void tick(ServerLevel city) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		String piece = season(day);
		Block garlic = it.trapanimafia.arredi.ArrediInterni.all().get("treccia_aglio"), melon = it.trapanimafia.arredi.ArrediInterni.all().get("melone_appeso");
		if (garlic == null || melon == null) {
			return;
		}
		// out of season, or another season: down
		HUNG.entrySet().removeIf(e -> {
			if (e.getValue().equals(piece)) {
				return false;
			}
			BlockPos pos = BlockPos.of(e.getKey());
			if (city.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
				return false;
			}
			if (city.getBlockState(pos).is(garlic) || city.getBlockState(pos).is(melon)) {
				city.removeBlock(pos, false);
			}
			return true;
		});
		if (piece == null) {
			return;
		}
		Block block = piece.equals("treccia_aglio") ? garlic : melon;
		for (ServerPlayer p : city.players()) {
			for (Spot s : spots()) {
				if (Math.hypot(s.x() - p.getX(), s.z() - p.getZ()) > 64 || city.getChunkSource().getChunkNow(s.x() >> 4, s.z() >> 4) == null) {
					continue;
				}
				hang(city, block, piece, s);
			}
		}
	}

	/** The places of the garlic and the melons: Paceco, Nubia, Dattilo, by the place that stands for each and how far its houses go. */
	private static final String[] PLACES = {"Paceco", "Nubia", "Dattilo"};
	private static final int[] REACH = {520, 300, 260};

	/** Points along the streets of the country, a few blocks apart, with the way across the street: where to look for a wall. */
	record Spot(int x, int z, double nx, double nz) {
	}

	private static List<Spot> spots = List.of();
	private static Object spotsOf;

	static synchronized List<Spot> spots() {
		it.trapanimafia.world.CityRepository.Loaded city = it.trapanimafia.world.CityRepository.get();
		if (city == null) {
			return List.of();
		}
		if (spotsOf != city.data()) {
			spotsOf = city.data();
			List<int[]> centres = new ArrayList<>();
			for (int k = 0; k < PLACES.length; k++) {
				CityPlaces.Target t = CityPlaces.quarter(city, PLACES[k]);
				if (t != null) {
					centres.add(new int[] {t.x(), t.z(), REACH[k]});
				}
			}
			List<Spot> out = new ArrayList<>();
			for (var road : city.data().roads()) {
				int[] xs = road.line().xs(), zs = road.line().zs();
				double carried = 0;
				for (int i = 1; i < xs.length; i++) {
					double ax = xs[i - 1] / 10.0, az = zs[i - 1] / 10.0, bx = xs[i] / 10.0, bz = zs[i] / 10.0, len = Math.hypot(bx - ax, bz - az);
					for (double s = 18 - carried; s < len; s += 18) {
						double x = ax + (bx - ax) * s / len, z = az + (bz - az) * s / len;
						for (int[] c : centres) {
							if (Math.hypot(x - c[0], z - c[1]) < c[2] && Math.floorMod(CityHash.mix((long) x * 31 + (long) z), 2L) == 0) {
								out.add(new Spot((int) Math.floor(x), (int) Math.floor(z), -(bz - az) / len, (bx - ax) / len));
								break;
							}
						}
					}
					carried = (carried + len) % 18;
				}
			}
			spots = List.copyOf(out);
		}
		return spots;
	}

	/** From the street sideways to the first wall, on either side: there, at the height of a raised hand, looking at the street. */
	private static void hang(ServerLevel city, Block block, String piece, Spot s) {
		for (int side = -1; side <= 1; side += 2) {
			for (int k = 2; k <= 8; k++) {
				int x = (int) Math.floor(s.x() + s.nx() * side * k), z = (int) Math.floor(s.z() + s.nz() * side * k);
				int nx = (int) Math.floor(s.x() + s.nx() * side * (k + 1)), nz = (int) Math.floor(s.z() + s.nz() * side * (k + 1));
				int y = CityTerrain.standY(x, z);
				BlockPos cell = new BlockPos(x, y + 1, z), wall = new BlockPos(nx, y + 1, nz);
				if (HUNG.containsKey(cell.asLong())) {
					return;
				}
				if (!city.getBlockState(cell).isAir()) {
					break; // something in the way on this side
				}
				if (city.getBlockState(wall).isCollisionShapeFullBlock(city, wall)) {
					Direction out = Direction.getApproximateNearest(x - nx, 0, z - nz);
					if (out.getAxis().isHorizontal()) {
						city.setBlock(cell, block.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, out), Block.UPDATE_ALL);
						HUNG.put(cell.asLong(), piece);
					}
					return;
				}
			}
		}
	}
}
