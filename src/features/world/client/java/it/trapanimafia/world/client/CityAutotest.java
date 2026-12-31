package it.trapanimafia.world.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.GenerationStats;
import it.trapanimafia.world.gen.SeaWalls;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.signals.Benches;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Autotest "city": enters Trapani in a fresh world, verifies generated blocks against the dataset and
 * captures screenshots from several viewpoints (run/autotest/screenshots/autotest-*.png).
 */
final class CityAutotest {
	private CityAutotest() {
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.onServer(server -> {
				run(server, "time set 6000");
				run(server, "gamerule advance_time false");
				run(server, "weather clear");
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				CityRepository.Loaded city = CityRepository.get();
				ctx.check(city != null, "city dataset loaded");
				int[] arrival = city == null ? new int[]{0, 0} : city.streetMidpoint(TrapaniWorld.ARRIVAL_STREET);
				ctx.check(arrival != null, "arrival street '" + TrapaniWorld.ARRIVAL_STREET + "' present in data");
				if (arrival == null) {
					arrival = new int[]{0, 0};
				}
				ctx.check(TrapaniWorld.enter(player, arrival[0], arrival[1], -90f), "player teleported into Trapani");
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
			});
			if (!ctx.mc.gui.hud.isHidden()) {
				ctx.mc.gui.hud.toggle();
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		steps.add(ctx -> {
			ctx.onServer(server -> verifyBlocks(ctx, server));
			return true;
		});
		steps.add(ctx -> {
			ctx.screenshot("01-corso-vittorio-emanuele");
			return true;
		});
		addViewpoint(steps, "02-centro-storico-dall-alto", Landmark.CATTEDRALE_SAN_LORENZO, 60, 55, 70, 135f, 30f);
		addViewpoint(steps, "03-torre-di-ligny", Landmark.TORRE_DI_LIGNY, 40, 20, 35, 130f, 15f);
		addViewpoint(steps, "04-colombaia-e-porto", Landmark.COLOMBAIA, 70, 30, 60, 130f, 15f);
		addViewpoint(steps, "05-strada-centro-storico", Landmark.CHIESA_PURGATORIO, 0, 1, 0, 0f, 0f);
		addViewpoint(steps, "06-santuario-annunziata", Landmark.SANTUARIO_ANNUNZIATA, -50, 30, 50, -135f, 20f);
		// inside a building: the spiral staircase found near the arrival
		steps.add(ctx -> {
			ctx.onServer(server -> {
				if (stairSeen == null) {
					return;
				}
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				player.teleportTo(TrapaniWorld.level(server), stairSeen.getX() + 0.5, it.trapanimafia.world.CityTerrain.standY(stairSeen.getX() + 0.5, stairSeen.getZ() - 1.5), stairSeen.getZ() - 1.5,
						Set.of(), 0f, -25f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			if (stairSeen != null) {
				ctx.screenshot("06b-scala-interna");
			}
			return true;
		});
		// evening passeggiata on the Corso: residents must be materialized around the player
		steps.add(ctx -> {
			ctx.onServer(server -> {
				run(server, "time set 13000");
				CityRepository.Loaded city = CityRepository.get();
				int[] p = city.streetMidpoint(TrapaniWorld.ARRIVAL_STREET);
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo(TrapaniWorld.level(server), p[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(p[0] + 0.5, p[1] + 0.5), p[1] + 0.5, Set.of(), 90f, 5f, true);
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(500));
		steps.add(ctx -> {
			ctx.onServer(server -> {
				var census = it.trapanimafia.residents.ResidentsFeature.census();
				ctx.check(census != null && census.size() >= 1500, "census generated: " + (census == null ? 0 : census.size()) + " residents");
				var director = it.trapanimafia.residents.ResidentsFeature.director();
				ctx.check(director.activeCount() >= 5, "citizens materialized near the player: " + director.activeCount()
						+ " (spawned " + director.spawned + ", removed " + director.despawned + ")");
				ServerLevel level = TrapaniWorld.level(server);
				var npcs = level.getEntitiesOfClass(it.trapanimafia.residents.entity.CittadinoEntity.class,
						server.getPlayerList().getPlayers().getFirst().getBoundingBox().inflate(96), e -> true);
				boolean bound = !npcs.isEmpty() && npcs.stream().allMatch(e -> e.resident() != null && e.hasCustomName());
				ctx.check(bound, "every visible citizen is bound to a census resident with a name (" + npcs.size() + ")");
				if (!npcs.isEmpty()) {
					var r = npcs.getFirst().resident();
					ctx.log("sample citizen: " + r.displayName() + ", " + r.identity().age() + " anni, " + r.profession()
							+ ", abita in " + r.home().street() + " " + r.home().number() + ", ora: " + r.activity);
				}
				ctx.log(String.format(Locale.ROOT, "population director: avg %.2f ms, max %.2f ms per run",
						director.runs == 0 ? 0 : director.totalRunNanos / 1e6 / director.runs, director.maxRunNanos / 1e6));
				ctx.check(director.longRuns * 500 <= director.runs + 499, "population director does not block the game: " + director.longRuns + " runs of " + director.runs + " over 50 ms");
				long[] ticks = server.getTickTimesNanos();
				long worst = 0;
				for (long t : ticks) {
					worst = Math.max(worst, t);
				}
				double mspt = server.getAverageTickTimeNanos() / 1e6;
				ctx.log(String.format(Locale.ROOT, "server tick: average %.2f ms (%.1f TPS possible), worst of the last %d ticks %.2f ms, %d citizens active",
						mspt, Math.min(20.0, 1000.0 / Math.max(mspt, 0.001)), ticks.length, worst / 1e6, director.activeCount()));
				ctx.check(mspt < 50, "server keeps 20 TPS with the city and the population (average tick < 50 ms)");
			});
			return true;
		});
		steps.add(ctx -> {
			ctx.screenshot("07-passeggiata-sul-corso");
			return true;
		});
		steps.add(ctx -> {
			ctx.log(String.format(Locale.ROOT, "chunk generation: %d chunks, avg %.2f ms, max %.2f ms",
					GenerationStats.chunks(), GenerationStats.averageMillis(), GenerationStats.maxMillis()));
			ctx.check(GenerationStats.chunks() > 50, "chunks generated by the Trapani generator");
			long folded = MuriSbiechi.PIEGATI.sum();
			ctx.log(String.format(Locale.ROOT, "walls on their true line: %d blocks folded, %.1f us each", folded, folded == 0 ? 0 : MuriSbiechi.TEMPO.sum() / 1e3 / folded));
			ctx.check(GenerationStats.averageMillis() < 40, "average chunk generation below 40 ms");
			return true;
		});
		addHarbourBoats(steps);
		addPort(steps);
		addBench(steps);
		addVilla(steps);
		addErice(steps);
		addHorizon(steps);
		addGoAndHud(steps);
		addSeaWalls(steps);
		addTerrain(steps);
		addTrees(steps);
		ClientAutotest.scenario("city", steps);
		List<Step> views = new ArrayList<>();
		// from where the photographs were taken (TF-1): to be put beside them, and beside those of the version before
		for (it.trapanimafia.world.guide.Viste.Vista v : it.trapanimafia.world.guide.Viste.tutte()) {
			views.add(ctx -> {
				ctx.onServer(server -> {
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					player.teleportTo(TrapaniWorld.level(server), v.x(), v.y() - 1.6, v.z(), Set.of(), v.yaw(), v.pitch(), true);
				});
				return true;
			});
			views.add(ClientAutotest.waitTicks(140));
			views.add(ctx -> {
				ctx.screenshot("vista-" + v.id());
				return true;
			});
		}
		ClientAutotest.parte("city", "Viste", views);
		List<Step> rooms = new ArrayList<>();
		addInteriors(rooms);
		ClientAutotest.parte("city", "Stanze", rooms);
		List<Step> monuments = new ArrayList<>();
		addMonuments(monuments);
		ClientAutotest.parte("city", "Monumenti", monuments);
	}

	/**
	 * The city on the real terrain (TF-16): the dimension is tall enough for Erice, a new world holds the terrain era,
	 * the generated ground stands where {@link it.trapanimafia.world.CityTerrain} says, on the foot of Monte Erice and on
	 * its summit; then a view from the town up the slope of the mountain.
	 */
	/** Where the slope test looks at the doors, and where the camera looks up the mountain (set by the first step). */
	private static double[] slopeAt, flankCamera;

	private static void addTerrain(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ServerLevel level = TrapaniWorld.level(server);
				ctx.check(level.getMinY() == -64 && level.getHeight() == 960, "the dimension reaches Y " + level.getMaxY() + " (960 blocks tall)");
				ctx.check(it.trapanimafia.world.TerrainEra.of(server) == it.trapanimafia.world.TerrainEra.TERRAIN,
						"a new world holds the city on the real terrain (no warning of a flat city)");
				double[] centre = TrapaniGrid.toBlock(38.0172, 12.5145); // Piazza Vittorio Veneto
				double[] summit = TrapaniGrid.toBlock(38.0376, 12.5870); // the top of Monte Erice
				// the foot of the mountain: the first point on the way from the centre to Erice where the land is 40 m up,
				// and where its flank begins, 100 m up
				double dx = summit[0] - centre[0], dz = summit[1] - centre[1], length = Math.hypot(dx, dz);
				int[] foot = firstAbove(centre, dx, dz, length, 40, summit), flank = firstAbove(centre, dx, dz, length, 100, summit);
				int fx = foot[0], fz = foot[1];
				int footGround = it.trapanimafia.world.CityTerrain.groundY(fx, fz);
				level.getChunk(fx >> 4, fz >> 4); // generated now if nobody has been there
				ctx.check(footGround >= TrapaniGrid.SEA_SURFACE_Y + 38 && !level.getBlockState(new BlockPos(fx, footGround, fz)).isAir()
						&& level.getBlockState(new BlockPos(fx, footGround + 3, fz)).getFluidState().isEmpty(),
						"the ground rises with the foot of Monte Erice at " + fx + "," + fz + ": Y " + footGround);
				int sx = (int) summit[0], sz = (int) summit[1];
				int summitGround = it.trapanimafia.world.CityTerrain.groundY(sx, sz);
				level.getChunk(sx >> 4, sz >> 4);
				ctx.check(summitGround >= TrapaniGrid.SEA_SURFACE_Y + 650 && !level.getBlockState(new BlockPos(sx, summitGround, sz)).isAir(),
						"Erice stands on its mountain: ground at Y " + summitGround + " (" + level.getBlockState(new BlockPos(sx, summitGround, sz)).getBlock().getName().getString() + ")");
				// the doors of Erice, the town on the summit, with its steep streets
				slopeAt = new double[]{sx + 0.5, sz + 0.5};
				// the camera: 80 blocks back from the flank, a little above the ground, looking up the slope
				double cx = flank[0] - dx / length * 80, cz = flank[1] - dz / length * 80;
				flankCamera = new double[]{cx, it.trapanimafia.world.CityTerrain.standY(cx, cz) + 8, cz, Math.toDegrees(Math.atan2(-dx, dz))};
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				run(server, "time set 4000");
				// above the roofs of Erice, south-west of the summit, looking down on the town
				player.teleportTo(level, slopeAt[0] - 34, it.trapanimafia.world.CityTerrain.standY(slopeAt[0], slopeAt[1]) + 42, slopeAt[1] - 34, Set.of(),
						-45f, 38f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		steps.add(ctx -> {
			ctx.screenshot("71-erice-sulla-vetta");
			return true;
		});
		// every entrance reachable on foot (NC-10) in the steep streets of Erice
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ServerLevel level = TrapaniWorld.level(server);
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				int cx = (int) Math.floor(slopeAt[0]), cz = (int) Math.floor(slopeAt[1]);
				BlockPos start = streetNear(level, cx, cz, 14);
				EntranceAudit.Result doors = EntranceAudit.audit(level, "erice", cx, cz, 48, start == null ? player.blockPosition() : start,
						start == null ? 0 : 25);
				ctx.log("Erice: " + doors.buildings() + " buildings, " + doors.lots() + " lots with a door around the summit");
				ctx.check(doors.checked() >= 10 && doors.ok() >= doors.checked() * 90 / 100, "entrances in the steep streets of Erice level with the street and open: "
						+ doors.ok() + " of " + doors.checked() + " (" + doors.notLoaded() + " not loaded)" + (doors.firstProblem() == null ? "" : "; first: " + doors.firstProblem()));
				if (start != null) {
					ctx.check(doors.sampled() >= 5 && doors.reached() >= doors.sampled() * 85 / 100,
							"doors on the streets of Erice reached on foot: " + doors.reached() + " of " + doors.sampled()
									+ (doors.courtyards() > 0 ? " (" + doors.courtyards() + " more open only on a closed courtyard)" : ""));
				}
				ctx.log("street steps softened with half slabs so far: " + GenerationStats.stepSlabsLaid());
				ctx.log("entrances: " + EntranceAudit.write());
				player.teleportTo(level, flankCamera[0], flankCamera[1], flankCamera[2], Set.of(), (float) flankCamera[3], -18f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(260));
		steps.add(ctx -> {
			ctx.screenshot("70-rilievo-verso-erice");
			return true;
		});
		addArchway(steps);
		addFishMarket(steps);
	}

	/**
	 * The Torre di Ligny as it is (TF-19): every column as its plan has it (LignyTower), the wall drawing in with two
	 * rings of sloping steps, a balustrade and no merlons round the terrace, a garitta at each corner; the door open
	 * through the thickness of the wall, the ladder up to the terrace; the walkway round its foot free.
	 */
	private static void checkLigny(ClientAutotest.Context ctx, ServerLevel level, CityRepository.Loaded city) {
		var tower = it.trapanimafia.world.gen.LignyTower.of(city.data(), city.index());
		Building b = city.data().buildings().stream().filter(x -> x.landmark() == Landmark.TORRE_DI_LIGNY).findFirst().orElse(null);
		if (tower == null || b == null) {
			ctx.fail("landmark TORRE_DI_LIGNY missing from data");
			return;
		}
		int[] in = tower.middle();
		int ground = it.trapanimafia.world.CityTerrain.groundY(in[0], in[1]), roof = ground + b.height();
		int columns = 0, right = 0, steps = 0, rail = 0, garitte = 0;
		String wrong = "";
		for (int x = tower.minX(); x <= tower.maxX(); x++) {
			for (int z = tower.minZ(); z <= tower.maxZ(); z++) {
				int ring = tower.ring(x, z);
				if (ring < 0) {
					continue;
				}
				columns++;
				BlockState first = level.getBlockState(new BlockPos(x, ground + it.trapanimafia.world.gen.LignyTower.FIRST_STEP, z));
				BlockState second = level.getBlockState(new BlockPos(x, ground + it.trapanimafia.world.gen.LignyTower.SECOND_STEP, z));
				BlockState top = level.getBlockState(new BlockPos(x, roof, z));
				BlockState over = level.getBlockState(new BlockPos(x, roof + 1, z));
				boolean ok = switch (ring) {
					case 0 -> first.is(Blocks.SMOOTH_SANDSTONE_STAIRS) && second.isAir() && top.isAir();
					case 1 -> second.is(Blocks.SMOOTH_SANDSTONE_STAIRS) && top.isAir();
					case 2 -> !top.isAir() && (tower.garitta(x, z) ? over.is(it.trapanimafia.world.Materiali.TUFO)
							: tower.rail(x, z) ? over.is(Blocks.SANDSTONE_WALL) : over.isAir());
					default -> !top.isAir() && over.isAir();
				};
				steps += ring < 2 ? 1 : 0;
				garitte += tower.garitta(x, z) ? 1 : 0;
				rail += tower.rail(x, z) && !tower.garitta(x, z) ? 1 : 0;
				if (ok) {
					right++;
				} else if (wrong.isEmpty()) {
					wrong = "; first different at " + x + " " + z + ", ring " + ring + ": " + first + ", " + second + ", " + top + ", " + over;
				}
			}
		}
		ctx.check(columns > 0 && right == columns && b.height() == 12, "the Torre di Ligny as it is, " + b.height() + " blocks tall, no merlons: "
				+ right + " of " + columns + " columns as planned, " + steps + " sloping steps, " + rail + " of balustrade, " + garitte + " garitte" + wrong);
		int open = 0, rungs = 0;
		for (int[] c : tower.passage()) {
			BlockState feet = level.getBlockState(new BlockPos(c[0], ground + 1, c[1])), head = level.getBlockState(new BlockPos(c[0], ground + 2, c[1]));
			open += (feet.isAir() || feet.is(Blocks.SPRUCE_DOOR)) && (head.isAir() || head.is(Blocks.SPRUCE_DOOR)) ? 1 : 0;
		}
		int[] ladder = tower.ladder();
		for (int y = ground + 1; y <= roof; y++) {
			rungs += level.getBlockState(new BlockPos(ladder[0], y, ladder[1])).is(Blocks.LADDER) ? 1 : 0;
		}
		ctx.check(!tower.passage().isEmpty() && open == tower.passage().size() && rungs == b.height(),
				"the way into the Torre di Ligny and up to its terrace: " + open + " of " + tower.passage().size() + " columns through the wall, "
						+ rungs + " rungs");
	}

	/**
	 * The old Mercato del Pesce (TF-19): seen from the square, behind its fountain, as in the photographs (screenshot
	 * 78); every column of the exedra as its plan has it (FishMarket), the arches open from the square into the porch,
	 * the counters of the fish under it, the fountain of the Venere Anadiomene standing in the middle.
	 */
	private static void addFishMarket(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(server -> {
				var market = it.trapanimafia.world.gen.FishMarket.of(CityRepository.get().data());
				ctx.check(market != null, "the Mercato del Pesce and its fountain are in the data");
				if (market != null) {
					int[] f = market.fountain();
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					player.teleportTo(TrapaniWorld.level(server), f[0] - 4.5, it.trapanimafia.world.CityTerrain.standY(f[0], f[1]) + 1.5, f[1] + 13.5, Set.of(),
							-163f, -6f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(140));
		steps.add(ctx -> {
			ctx.screenshot("78-esedra-del-mercato-del-pesce");
			ctx.onServer(server -> {
				var market = it.trapanimafia.world.gen.FishMarket.of(CityRepository.get().data());
				if (market == null) {
					return;
				}
				ServerLevel level = TrapaniWorld.level(server);
				int[] inside = market.bayCentres().get(market.exedra()[0]);
				int ground = it.trapanimafia.world.CityTerrain.groundY(inside[0], inside[1]), columns = 0, right = 0, counters = 0, crates = 0;
				var plan = it.trapanimafia.world.gen.FishMarket.Part.class;
				java.util.Map<it.trapanimafia.world.gen.FishMarket.Part, Integer> parts = new java.util.EnumMap<>(plan);
				String wrong = "";
				for (int x = market.minX(); x <= market.maxX(); x++) {
					for (int z = market.minZ(); z <= market.maxZ(); z++) {
						var part = market.part(x, z);
						if (part == it.trapanimafia.world.gen.FishMarket.Part.NONE) {
							continue;
						}
						columns++;
						parts.merge(part, 1, Integer::sum);
						BlockState feet = level.getBlockState(new BlockPos(x, ground + 1, z)), head = level.getBlockState(new BlockPos(x, ground + 2, z));
						BlockState impost = level.getBlockState(new BlockPos(x, ground + it.trapanimafia.world.gen.FishMarket.IMPOST, z));
						BlockState over = level.getBlockState(new BlockPos(x, ground + it.trapanimafia.world.gen.FishMarket.CORNICE - 1, z));
						BlockState cornice = level.getBlockState(new BlockPos(x, ground + it.trapanimafia.world.gen.FishMarket.CORNICE, z));
						String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(feet.getBlock()).getPath();
						counters += id.equals("banco_pesce") ? 1 : 0;
						crates += id.equals("cassetta_pesce") ? 1 : 0;
						boolean ok = !over.isAir() && !cornice.isAir() && switch (part) {
							case PILLAR -> feet.is(it.trapanimafia.world.Materiali.PIETRA_DA_TAGLIO) && impost.is(Blocks.SMOOTH_SANDSTONE);
							case ARCH -> feet.isAir() && head.isAir() && impost.isAir();
							case PORCH -> impost.isAir() && (market.stall(x, z) == null ? feet.isAir() && head.isAir() : !feet.isAir());
							case ROOM -> impost.isAir();
							default -> !impost.isAir();
						};
						if (ok) {
							right++;
						} else if (wrong.isEmpty()) {
							wrong = "; first different at " + x + " " + z + " (" + part + "): " + feet + ", " + head + ", " + impost + ", " + over;
						}
					}
				}
				ctx.check(columns > 400 && right == columns && market.bays().stream().mapToInt(Integer::intValue).sum() == 15,
						"the exedra of the Mercato del Pesce, arches " + market.bays() + ": " + right + " of " + columns + " columns as planned " + parts + wrong);
				ctx.check(counters + crates == market.stalls() && counters >= 6, "the fish on sale under the porch: " + counters + " counters, " + crates + " crates");
				int[] f = market.fountain();
				int base = it.trapanimafia.world.CityTerrain.streetY(f[0], f[1]), iron = 0;
				for (int k = 1; k <= 5; k++) {
					iron += net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(f[0], base + k, f[1])).getBlock())
							.getPath().equals("fontana_venere") ? 1 : 0;
				}
				ctx.check(iron == 5, "the fountain of the Venere Anadiomene in the middle of the square: " + iron + " of 5 blocks");
			});
			return true;
		});
	}

	/** The way through a building chosen for the archway step, and how many the data have. */
	private static it.trapanimafia.world.city.CityFeatures.Road archway;
	private static int archways;

	/**
	 * The archways (FLAG_PASSAGE, OSM tunnel=building_passage): the way through a building nearest to the summit of
	 * Erice (screenshot 76) and Via Arco dell'Orologio under the Torre dell'Orologio, the Porta Oscura of Trapani
	 * (screenshot 77), can be walked through under their buildings; each seen from in front of its entrance.
	 */
	private static void addArchway(List<Step> steps) {
		visitArchway(steps, "the archway nearest to Erice", data -> {
			it.trapanimafia.world.city.CityFeatures.Road best = null;
			double bestD = Double.MAX_VALUE;
			int count = 0;
			for (var r : data.roads()) {
				if (!r.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_PASSAGE) || r.line().size() < 2) {
					continue;
				}
				count++;
				int n = r.line().size() - 1;
				double d = Math.hypot((r.line().x(0) + r.line().x(n)) / 20.0 - slopeAt[0], (r.line().z(0) + r.line().z(n)) / 20.0 - slopeAt[1]);
				if (d < bestD) {
					bestD = d;
					best = r;
				}
			}
			archways = count;
			return best;
		}, "76-arco-di-erice");
		visitArchway(steps, "the Porta Oscura, Via Arco dell'Orologio under the clock tower", data -> {
			for (var r : data.roads()) {
				if (r.hasFlag(it.trapanimafia.world.city.CityEnums.FLAG_PASSAGE) && r.line().size() >= 2
						&& "Via Arco dell'Orologio".equals(data.string(r.name()))) {
					return r;
				}
			}
			return null;
		}, "77-arco-della-porta-oscura");
	}

	private static void visitArchway(List<Step> steps, String what, java.util.function.Function<it.trapanimafia.world.city.CityData,
			it.trapanimafia.world.city.CityFeatures.Road> choose, String shot) {
		steps.add(ctx -> {
			ctx.onServer(server -> {
				archway = choose.apply(CityRepository.get().data());
				ctx.check(archway != null, what + " is in the data among the ways through buildings (" + archways + ")");
				if (archway == null) {
					return;
				}
				int n = archway.line().size() - 1;
				double ax = archway.line().x(0) / 10.0, az = archway.line().z(0) / 10.0;
				double dx = archway.line().x(n) / 10.0 - ax, dz = archway.line().z(n) / 10.0 - az, len = Math.max(0.1, Math.hypot(dx, dz));
				// five blocks out of the entrance, looking in along the way
				double cx = ax - dx / len * 5, cz = az - dz / len * 5;
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo(TrapaniWorld.level(server), cx, it.trapanimafia.world.CityTerrain.standY(cx, cz) + 0.2, cz, Set.of(),
						(float) Math.toDegrees(Math.atan2(-dx, dz)), 6f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(100));
		steps.add(ctx -> {
			ctx.onServer(server -> {
				if (archway == null) {
					return;
				}
				ServerLevel level = TrapaniWorld.level(server);
				// along the way from one end to the other, through the fronts of the building: every column has room to
				// walk (two blocks of air over a floor), and the building stands over some of them
				var line = archway.line();
				String found = null;
				int covered = 0, columns = 0;
				java.util.Set<Long> seen = new java.util.HashSet<>();
				for (int sgm = 1; sgm < line.size() && found == null; sgm++) {
					for (double t = 0; t <= 1.0001 && found == null; t += 0.1) {
						int cx = (int) Math.floor((line.x(sgm - 1) + t * (line.x(sgm) - line.x(sgm - 1))) / 10.0);
						int cz = (int) Math.floor((line.z(sgm - 1) + t * (line.z(sgm) - line.z(sgm - 1))) / 10.0);
						if (!seen.add(BlockPos.asLong(cx, 0, cz))) {
							continue;
						}
						columns++;
						int ref = it.trapanimafia.world.CityTerrain.streetY(cx, cz);
						int walk = Integer.MIN_VALUE;
						for (int y = ref - 6; y <= ref + 6 && walk == Integer.MIN_VALUE; y++) {
							BlockPos floor = new BlockPos(cx, y, cz);
							if (!level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()
									&& level.getBlockState(floor.above()).getCollisionShape(level, floor.above()).isEmpty()
									&& level.getBlockState(floor.above(2)).getCollisionShape(level, floor.above(2)).isEmpty()) {
								walk = y;
							}
						}
						if (walk == Integer.MIN_VALUE) {
							StringBuilder column = new StringBuilder("no room to walk at " + cx + " " + cz + "; the column from " + (ref - 3) + ":");
							for (int y = ref - 3; y <= ref + 8; y++) {
								column.append(' ').append(level.getBlockState(new BlockPos(cx, y, cz)).getBlock().getName().getString());
							}
							found = column.toString();
							break;
						}
						for (int k = 3; k <= 6; k++) {
							if (!level.getBlockState(new BlockPos(cx, walk + k, cz)).isAir()) {
								covered++;
								break;
							}
						}
					}
				}
				if (found == null && covered == 0) {
					found = "the way is open but no building stands over it (" + columns + " columns)";
				}
				ctx.check(found == null, what + " can be walked through under its building"
						+ (found == null ? " (OSM way " + archway.osmRef() + ", " + covered + " of " + columns + " columns under the building)" : ": " + found));
			});
			ctx.screenshot(shot);
			return true;
		});
	}

	private static it.trapanimafia.world.city.CityFeatures.Tree ficus;

	/**
	 * The trees of OpenStreetMap with their species (TF-13): the great ficus of a park (the first ficus standing alone
	 * in one, as in the Villa Margherita) and the mapped trees around it stand where OSM puts them; a view of them.
	 */
	private static void addTrees(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(server -> {
				CityRepository.Loaded city = CityRepository.get();
				ficus = null;
				for (var t : city.data().trees()) {
					if ((t.flags() & it.trapanimafia.world.city.CityFeatures.Tree.ROW) == 0
							&& it.trapanimafia.world.city.TreeKind.of(city.data().string(t.species()), false, inPark(city, t.blockX(), t.blockZ()))
							== it.trapanimafia.world.city.TreeKind.FICUS_GRANDE) {
						ficus = t;
						break;
					}
				}
				ctx.check(ficus != null, "a great ficus in a park among the trees of OSM (" + city.data().trees().size() + " trees)");
				if (ficus == null) {
					return;
				}
				int fx = ficus.blockX(), fz = ficus.blockZ();
				int ground = it.trapanimafia.world.CityTerrain.streetY(fx, fz);
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				run(server, "time set 5000");
				player.teleportTo(TrapaniWorld.level(server), fx - 20.5, ground + 9, fz - 20.5, Set.of(), -45f, 12f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		steps.add(ctx -> {
			ctx.onServer(server -> {
				if (ficus == null) {
					return;
				}
				ServerLevel level = TrapaniWorld.level(server);
				CityRepository.Loaded city = CityRepository.get();
				int fx = ficus.blockX(), fz = ficus.blockZ();
				int ground = it.trapanimafia.world.CityTerrain.streetY(fx, fz);
				int leaves = 0;
				for (BlockPos pos : BlockPos.betweenClosed(fx - 12, ground + 4, fz - 12, fx + 12, ground + 24, fz + 12)) {
					if (level.getBlockState(pos).is(it.trapanimafia.world.Verde.FOGLIE_FICUS)) {
						leaves++;
					}
				}
				BlockState trunk = level.getBlockState(new BlockPos(fx, ground + 1, fz));
				ctx.check(wood(trunk) && leaves >= 150, "the great ficus stands with its trunk and a vast crown: "
						+ trunk.getBlock().getName().getString() + ", " + leaves + " leaves");
				// the mapped trees around it, where one can stand: a trunk or leaves above the ground
				int standing = 0, mapped = 0;
				for (int t : city.index().trees(fx - 60, fz - 60, fx + 60, fz + 60)) {
					var tree = city.data().trees().get(t);
					int tx = tree.blockX(), tz = tree.blockZ();
					if (Math.abs(tx - fx) > 60 || Math.abs(tz - fz) > 60 || level.getChunkSource().getChunkNow(tx >> 4, tz >> 4) == null
							|| it.trapanimafia.world.CityTerrain.groundY(tx, tz) != it.trapanimafia.world.CityTerrain.streetY(tx, tz)) {
						continue; // not loaded, or inside a building
					}
					var pick = it.trapanimafia.world.StreetLevels.pick(city.data(), city.index(), tx, tz, true);
					if (pick.road() >= 0 && it.trapanimafia.world.StreetLevels.carriageway(city.data().roads().get(pick.road()))) {
						continue; // mapped on the carriageway: the generator leaves the road free
					}
					mapped++;
					BlockState at = level.getBlockState(new BlockPos(tx, it.trapanimafia.world.CityTerrain.streetY(tx, tz) + 1, tz));
					if (wood(at)) {
						standing++;
					} else if (mapped - standing <= 6) {
						ctx.log("no tree at " + tx + " " + tz + ": " + at + ", " + city.data().string(tree.species()));
					}
				}
				ctx.check(mapped >= 5 && standing >= mapped * 85 / 100, "trees of OSM standing where they are mapped, around the ficus: "
						+ standing + " of " + mapped);
				ctx.log("trees of OSM planted so far: " + GenerationStats.treesPlanted());
			});
			ctx.screenshot("72-il-grande-ficus");
			return true;
		});
	}

	/** The foot of a tree: a trunk of the game or of ours, a shrub that begins at the ground. */
	private static boolean wood(BlockState at) {
		String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(at.getBlock()).getPath();
		return at.is(net.minecraft.tags.BlockTags.LOGS) || at.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock || id.startsWith("tronco_") || id.startsWith("corteccia_") || id.startsWith("palma_");
	}

	private static boolean inPark(CityRepository.Loaded city, int x, int z) {
		for (int a : city.index().areas(x, z, x, z)) {
			var area = city.data().areas().get(a);
			if (area.kind() == it.trapanimafia.world.city.CityEnums.AreaKind.PARK && area.shape().containsBlock(x, z)) {
				return true;
			}
		}
		return false;
	}

	/** The first point on the way from the centre to the summit where the land is {@code metres} above the sea. */
	private static int[] firstAbove(double[] centre, double dx, double dz, double length, int metres, double[] summit) {
		for (double t = 0; t < length; t += 8) {
			int x = (int) (centre[0] + dx / length * t), z = (int) (centre[1] + dz / length * t);
			if (it.trapanimafia.world.CityTerrain.terrainY(x, z) >= TrapaniGrid.SEA_SURFACE_Y + metres) {
				return new int[]{x, z};
			}
		}
		return new int[]{(int) summit[0], (int) summit[1]};
	}

	/** The nearest street column (a road, not a building) around (x, z), with the place to stand on it. */
	private static BlockPos streetNear(ServerLevel level, int x, int z, int radius) {
		CityRepository.Loaded city = CityRepository.get();
		for (int r = 0; r <= radius; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					int px = x + dx, pz = z + dz;
					if (!it.trapanimafia.world.CityTerrain.land(city, px, pz) || it.trapanimafia.world.StreetLevels.pick(city.data(), city.index(), px, pz, true).road() < 0
							|| it.trapanimafia.world.CityTerrain.groundY(px, pz) != it.trapanimafia.world.CityTerrain.streetY(px, pz)) {
						continue; // not a road, or a building stands there
					}
					BlockPos feet = new BlockPos(px, it.trapanimafia.world.CityTerrain.streetY(px, pz) + 1, pz);
					if (level.getChunkSource().getChunkNow(px >> 4, pz >> 4) != null && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
							&& level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
						return feet;
					}
				}
			}
		}
		return null;
	}

	/** Teleports above a landmark (offsets in blocks), waits for chunks to render, takes a screenshot. */
	private static void addViewpoint(List<Step> steps, String name, Landmark landmark, int dx, int dy, int dz, float yaw, float pitch) {
		steps.add(ctx -> {
			ctx.onServer(server -> {
				CityRepository.Loaded city = CityRepository.get();
				int[] p = city == null ? null : CityLocator.landmarkCentroid(city, landmark);
				if (p == null) {
					ctx.fail("landmark " + landmark + " not found for viewpoint " + name);
					return;
				}
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				ServerLevel level = TrapaniWorld.level(server);
				player.teleportTo(level, p[0] + dx + 0.5, it.trapanimafia.world.CityTerrain.standY(p[0] + dx + 0.5, p[1] + dz + 0.5) + dy, p[1] + dz + 0.5, Set.of(), yaw, pitch, true);
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(160));
		steps.add(ctx -> {
			ctx.screenshot(name);
			return true;
		});
	}

	private static String nome(BlockState s) {
		return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
	}

	/** The commonest of a list of reasons. */
	private static String some(java.util.Map<String, Integer> why) {
		return why.entrySet().stream().sorted(java.util.Map.Entry.<String, Integer>comparingByValue().reversed()).limit(14).map(e -> e.getValue() + " " + e.getKey()).toList().toString();
	}

	private static boolean hudWasHidden;

	/** A journey by a command: one is there as soon as the place is, and then it has to be the right one. */
	private static void goes(List<Step> steps, String command, java.util.function.Supplier<CityPlaces.Target> where, double within) {
		steps.add(ctx -> {
			ctx.onServer(server -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withEntity(server.getPlayerList().getPlayers().getFirst()), command));
			return true;
		});
		steps.add(ctx -> {
			if (ctx.stepTicks % 5 != 0) {
				return false;
			}
			boolean[] there = {false};
			String[] name = {"-"};
			ctx.onServer(server -> {
				CityPlaces.Target t = where.get();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				there[0] = t != null && player.distanceToSqr(t.x() + 0.5, player.getY(), t.z() + 0.5) < within * within;
				name[0] = t == null ? "-" : t.label();
			});
			if (!there[0] && ctx.stepTicks < 400) {
				return false;
			}
			ctx.check(there[0], "/" + command + " leads to " + name[0]);
			return true;
		});
	}

	/** {@code /trapani vai} to a house number, a square and a neighbourhood; the location panel on the screen. */
	private static void addGoAndHud(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				run(server, "time set 6000");
			});
			return true;
		});
		goes(steps, "trapani vai via Fardella 159", () -> CityPlaces.street(CityRepository.get(), "Fardella 159"), 4);
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			List<String> text = LocationHud.lines().stream().map(c -> c.getString()).toList();
			ctx.check(!text.isEmpty() && text.getFirst().contains("Fardella"), "the location panel shows the street and number: " + text);
			ctx.check(text.size() >= 2 && text.get(1).contains("Trapani"), "and the neighbourhood and the comune: " + (text.size() > 1 ? text.get(1) : "-"));
			ctx.onServer(server -> {
				// three steps back from the door, still facing it, for the picture
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				var look = player.getLookAngle();
				player.teleportTo(TrapaniWorld.level(server), player.getX() - look.x * 3, player.getY(), player.getZ() - look.z * 3, Set.of(),
						player.getYRot(), 0f, true);
			});
			return true;
		});
		steps.add(ctx -> {
			// the city scenario hides the HUD for its panoramic pictures: show it for this one, then hide it again
			if (ctx.mc.gui.hud.isHidden()) {
				ctx.mc.gui.hud.toggle();
				hudWasHidden = true;
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			List<String> text = LocationHud.lines().stream().map(c -> c.getString()).toList();
			ctx.check(text.size() >= 3 && !text.get(2).startsWith("zona"), "from the street the panel names the shop or building you look at: "
					+ (text.size() >= 3 ? text.get(2) : "-"));
			ctx.screenshot("58-luogo-nella-hud");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(5));
		steps.add(ctx -> {
			if (hudWasHidden && !ctx.mc.gui.hud.isHidden()) {
				ctx.mc.gui.hud.toggle();
			}
			return true;
		});
		goes(steps, "trapani vai piazza vittorio emanuele", () -> CityPlaces.square(CityRepository.get(), "vittorio emanuele"), 3);
		goes(steps, "trapani vai quartiere Il Palazzo", () -> CityPlaces.quarter(CityRepository.get(), "Il Palazzo"), 3);
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				// back on the Corso, where the next steps expect the town around the player
				int[] arrival = CityRepository.get().streetMidpoint(TrapaniWorld.ARRIVAL_STREET);
				player.teleportTo(TrapaniWorld.level(server), arrival[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(arrival[0] + 0.5, arrival[1] + 0.5), arrival[1] + 0.5, Set.of(), 90f, 5f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
	}

	private static Benches.Bench seaBench;

	/**
	 * The Mura di Tramontana (TF-20): the promenade runs six metres over the sea with its full parapet, the beach well below it,
	 * the Porta delle Botteghelle goes through under it, the steps of OSM climb up to it, a bench looks at the sea; pictures at
	 * sunset from the promenade, from the beach in front of the gate and of the Bastione Conca.
	 */
	private static void addSeaWalls(List<Step> steps) {
		addPhoto(steps, "59-mura-di-tramontana", -662, 130, 0, -700, 112, 6f, () -> 12300);
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ServerLevel level = TrapaniWorld.level(server);
				CityRepository.Loaded city = CityRepository.get();
				it.trapanimafia.world.WallWalk walls = it.trapanimafia.world.WallWalk.of(city.data());
				int paved = 0, wrong = 0, parapet = 0, holes = 0;
				java.util.Map<String, Integer> why = new java.util.TreeMap<>();
				for (int x = -760; x <= -560; x++) {
					for (int z = 60; z <= 140; z++) {
						int deck = walls.block(x, z);
						if (deck == Integer.MIN_VALUE || it.trapanimafia.world.CityTerrain.built(city.data(), city.index(), x, z)) {
							continue;
						}
						level.getChunk(x >> 4, z >> 4);
						// what hangs on the houses along it (plates, pipes, pilasters) is in nobody's way; a crown at the height of the face is
						BlockState face = level.getBlockState(new BlockPos(x, deck + 2, z));
						boolean solid = !level.getBlockState(new BlockPos(x, deck, z)).isAir() && !(face.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock)
								&& !face.isCollisionShapeFullBlock(level, new BlockPos(x, deck + 2, z));
						paved += solid ? 1 : 0;
						wrong += solid ? 0 : 1;
						if (!solid) {
							BlockState floor = level.getBlockState(new BlockPos(x, deck, z)), over = level.getBlockState(new BlockPos(x, deck + 2, z));
							why.merge(floor.isAir() ? "a hole at " + x + " " + deck + " " + z : nome(over), 1, Integer::sum);
						}
						if (walls.shore(x, z - 1) && !walls.onWay(x, z)) {
							boolean there = level.getBlockState(new BlockPos(x, deck + 1, z)).is(it.trapanimafia.world.Materiali.PARAPETTO_MURA);
							parapet += there ? 1 : 0;
							holes += there ? 0 : 1;
						}
					}
				}
				ctx.check(paved > 800 && wrong * 50 <= paved, "the promenade of the Mura at its height: " + paved + " columns, " + wrong + " wrong");
				ctx.log("on the promenade: " + some(why));
				ctx.check(parapet > 150 && holes * 8 <= parapet, "the parapet over the beach: " + parapet + " blocks, " + holes + " holes");
				// through the gate, from the street to the beach
				int through = 0, shut = 0;
				for (int x = -694; x <= -684; x++) {
					for (int z = 119; z <= 128; z++) {
						if (walls.gate(x, z) < 0 || walls.gate(x, z) > 0.8) {
							continue;
						}
						int floor = walls.gateFloor(x, z);
						boolean free = level.getBlockState(new BlockPos(x, floor + 1, z)).isAir() && level.getBlockState(new BlockPos(x, floor + 2, z)).isAir();
						through += free ? 1 : 0;
						shut += free ? 0 : 1;
					}
				}
				ctx.check(through >= 8 && shut == 0, "Porta delle Botteghelle goes through under the promenade: " + through + " columns free, " + shut + " shut");
				seaBench = null;
				SeaWalls.Plan plan = SeaWalls.of(city.data(), city.index());
				for (Benches.Bench b : Benches.of(city.data(), city.index())) {
					if (SeaWalls.towardsSea(city.data(), city.index(), plan, b.ax() + 0.5, b.az() + 0.5) != null) {
						seaBench = b;
						break;
					}
				}
				if (seaBench == null) {
					ctx.fail("no bench on the Mura di Tramontana");
					return;
				}
				// a seat (tag sedute: the bench of the Villa, or the stairs of the first benches), turned towards the sea
				level.getChunk(seaBench.ax() >> 4, seaBench.az() >> 4);
				BlockState seat = level.getBlockState(new BlockPos(seaBench.ax(), it.trapanimafia.world.CityTerrain.streetStandY(seaBench.ax(), seaBench.az()), seaBench.az()));
				net.minecraft.core.Direction sea = net.minecraft.core.Direction.getApproximateNearest(seaBench.fx(), 0, seaBench.fz());
				boolean facing = seat.hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)
						&& (seat.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) == sea || seat.getBlock() instanceof net.minecraft.world.level.block.StairBlock);
				ctx.check(Benches.seat(seat) && facing, "a bench on the Mura looks at the sea, at " + seaBench.ax() + "," + seaBench.az() + ": " + seat.getBlock().getName().getString());
			});
			return true;
		});
		// the fronts of each quarter (TF-3...TF-6): the second enlargement, the blocks of flats, the stone lanes of Erice, Paceco,
		// the rampart behind the sea walls
		addPhoto(steps, "93-ottocento-e-condominio", 662, -197, 0.1, 640, -165, -8f, () -> 4000);
		addPhoto(steps, "93b-via-orlandini", 664, -160, 0.1, 664, -200, -8f, () -> 4000);
		addPhoto(steps, "93c-palazzine", 3196, -20, 0.1, 3166, -31, -8f, () -> 4000);
		addPhoto(steps, "93d-vicolo-di-erice", 6549, -2099, 0.1, 6520, -2091, -10f, () -> 4000);
		addPhoto(steps, "93e-paceco", 3833, 4104, 0.1, 3848, 4130, -10f, () -> 4000);
		addPhoto(steps, "93f-terrapieno-delle-mura", -930, 17, 0.1, -900, 6, 2f, () -> 4000);
		addPhoto(steps, "93g-via-liberta-di-notte", -552, 150, 0.1, -520, 145, -6f, () -> 15000);
		addPhoto(steps, "59b-porta-delle-botteghelle", -686, 104, 1, -689, 122, -8f, () -> 4000);
		addPhoto(steps, "59c-bastione-conca", -752, 14, 4, -786, -18, -2f, () -> 11800);
		steps.add(ctx -> {
			ctx.onServer(server -> {
				run(server, "time set 6000");
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				int[] arrival = CityRepository.get().streetMidpoint(TrapaniWorld.ARRIVAL_STREET);
				player.teleportTo(TrapaniWorld.level(server), arrival[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(arrival[0] + 0.5, arrival[1] + 0.5), arrival[1] + 0.5, Set.of(), 90f, 5f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
	}

	/**
	 * The insides (TF-24, phase 15): a trattoria at noon with who serves behind the counter and the customers at the tables, the bar
	 * beside it, a home over them, the hall of the courts, a church; one sits down on a chair, and the lift goes up.
	 */
	private static void addInteriors(List<Step> steps) {
		addRoom(steps, "94-trattoria", 273, -135, it.trapanimafia.world.gen.interior.Use.SHOP, 6500, true);
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ServerLevel level = TrapaniWorld.level(server);
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos chair = null;
				for (BlockPos at : BlockPos.betweenClosed(player.blockPosition().offset(-12, 0, -12), player.blockPosition().offset(12, 0, 12))) {
					if (it.trapanimafia.residents.sim.Seating.height(level.getBlockState(at)) > 0 && (chair == null || at.distSqr(player.blockPosition()) < chair.distSqr(player.blockPosition()))) {
						chair = at.immutable();
					}
				}
				ctx.check(chair != null, "a chair near the door of the trattoria");
				if (chair != null) {
					ctx.check(it.trapanimafia.residents.sim.Seating.sit(level, chair, player, 0.1) && player.isPassenger(), "the player sits down at a table, at " + chair.toShortString());
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.screenshot("94b-seduto-a-tavola");
			ctx.onServer(server -> server.getPlayerList().getPlayers().getFirst().stopRiding());
			return true;
		});
		addRoom(steps, "94c-bar", 259, -107, it.trapanimafia.world.gen.interior.Use.SHOP, 3000, true);
		steps.add(ctx -> {
			ctx.onServer(server -> {
				// the lift of the same house: its door on the ground floor takes to the first
				ServerLevel level = TrapaniWorld.level(server);
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos door = null;
				for (BlockPos at : BlockPos.betweenClosed(new BlockPos(235, player.getBlockY(), -130), new BlockPos(285, player.getBlockY(), -95))) {
					BlockState st = level.getBlockState(at);
					if (st.getBlock() instanceof it.trapanimafia.arredi.AscensoreBlock) {
						door = at.immutable();
					}
				}
				ctx.check(door != null, "a lift in the houses over the bar");
				if (door != null) {
					player.teleportTo(level, door.getX() + 0.5, door.getY(), door.getZ() + 0.5, Set.of(), 0f, 0f, true);
					BlockState st = level.getBlockState(door);
					st.useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(door), net.minecraft.core.Direction.UP, door, false));
					ctx.check(player.getBlockY() > door.getY() + 2, "the lift goes up from " + door.getY() + " to " + player.getBlockY());
				}
			});
			return true;
		});
		addRoom(steps, "94d-casa", 259, -107, it.trapanimafia.world.gen.interior.Use.LIVING, 12500, false);
		addRoom(steps, "94e-cucina", 259, -107, it.trapanimafia.world.gen.interior.Use.KITCHEN, 12500, false);
		addRoom(steps, "94f-aula-di-tribunale", 192, 265, it.trapanimafia.world.gen.interior.Use.SHOP, 4000, true);
		addPhoto(steps, "94g-chiesa", -75.5, -19.5, 1, -76, -34, 2f, () -> 4000);
	}

	/**
	 * A room from its door: the largest one for a use, as low as there is, in the house that stands at (x, z). What the plan puts in
	 * it must be there; where somebody serves, somebody must be at his place after a while.
	 */
	private static void addRoom(List<Step> steps, String name, int x, int z, it.trapanimafia.world.gen.interior.Use use, long time, boolean kept) {
		it.trapanimafia.world.gen.interior.Space[] seen = new it.trapanimafia.world.gen.interior.Space[1];
		it.trapanimafia.world.gen.interior.Interior[] inside = new it.trapanimafia.world.gen.interior.Interior[1];
		int[] level0 = new int[1];
		steps.add(ctx -> {
			ctx.onServer(server -> {
				// a Wednesday or a Thursday like any other: on Mondays the trattorie are shut
				long day = it.trapanimafia.core.CityCalendar.day(server.overworld().getOverworldClockTime());
				while (it.trapanimafia.core.CityCalendar.weekday(day) < 2 || it.trapanimafia.core.CityCalendar.weekday(day) > 3 || it.trapanimafia.core.CityCalendar.holiday(day) || it.trapanimafia.core.CityCalendar.quiet(day)
						|| it.trapanimafia.core.DailyEvents.of(day) != it.trapanimafia.core.DailyEvents.Event.NONE) {
					day++;
				}
				run(server, "time set " + (day * 24000 + time));
				CityRepository.Loaded city = CityRepository.get();
				for (int b : city.index().buildings(x, z, x, z)) {
					var building = city.data().buildings().get(b);
					var house = building.shape().containsBlock(x, z) ? it.trapanimafia.world.gen.Houses.of(city.data(), city.index(), b) : null;
					if (house == null) {
						continue;
					}
					int lot = building.lotAt(x, z);
					level0[0] = it.trapanimafia.world.CityTerrain.lotY(city.data(), city.index(), b, lot);
					for (var in : house.lot(lot).inside()) {
						for (var s : in.spaces) {
							if (s.use == use && (seen[0] == null || s.storey < seen[0].storey || s.storey == seen[0].storey && s.size() > seen[0].size())) {
								seen[0] = s;
								inside[0] = in;
							}
						}
					}
				}
				ctx.check(seen[0] != null, name + ": a room for " + use + " in the house at " + x + "," + z);
				if (seen[0] == null) {
					return;
				}
				if (kept) { // one comes along the street, and does not fall out of the sky: who serves is to be there when one opens the door
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					player.getAbilities().flying = false;
					player.onUpdateAbilities();
					for (int k = 0; k < 64; k++) {
						int far = 30 - k / 16 * 3, px = x + (int) Math.round(Math.cos(k * Math.PI / 8) * far), pz = z + (int) Math.round(Math.sin(k * Math.PI / 8) * far);
						if (it.trapanimafia.world.CityTerrain.land(city.data(), px, pz) && !it.trapanimafia.world.CityTerrain.built(city.data(), city.index(), px, pz)) {
							player.teleportTo(TrapaniWorld.level(server), px + 0.5, it.trapanimafia.world.CityTerrain.standY(px, pz), pz + 0.5, Set.of(), (float) Math.toDegrees(Math.atan2(px - x, z - pz)), 0f, true);
							break;
						}
					}
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(kept ? 200 : 1));
		steps.add(ctx -> {
			if (seen[0] == null) {
				return true;
			}
			ctx.onServer(server -> {
				var columns = seen[0].columns(inside[0]);
				double mx = columns.stream().mapToInt(c -> c[0]).average().orElse(x) + 0.5, mz = columns.stream().mapToInt(c -> c[1]).average().orElse(z) + 0.5;
				int[] from = seen[0].entryX(inside[0]) == Integer.MIN_VALUE ? columns.getFirst() : new int[] {seen[0].entryX(inside[0]), seen[0].entryZ(inside[0])};
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				player.teleportTo(TrapaniWorld.level(server), from[0] + 0.5, level0[0] + inside[0].plot.floors[seen[0].storey] + 1, from[1] + 0.5, Set.of(),
						(float) Math.toDegrees(Math.atan2(from[0] + 0.5 - mx, mz - from[1] - 0.5)), 12f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(kept ? 300 : 200));
		steps.add(ctx -> {
			ctx.screenshot(name);
			ctx.onServer(server -> {
				if (seen[0] == null) {
					return;
				}
				ServerLevel level = TrapaniWorld.level(server);
				int asked = 0, there = 0;
				final int row = inside[0].plot.floors[seen[0].storey];
				for (int[] c : seen[0].columns(inside[0])) {
					for (int y = 1; y <= 2; y++) {
						String block = inside[0].block(c[0], c[1], row + y);
						if (block == null || block.startsWith("@") || block.equals("minecraft:air")) {
							continue;
						}
						asked++;
						String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(c[0], level0[0] + row + y, c[1])).getBlock()).toString();
						there += block.startsWith(id) ? 1 : 0;
					}
				}
				ctx.check(asked >= 3 && there >= asked * 98 / 100, name + ": the furniture of the plan stands there: " + there + " of " + asked + " blocks");
				long wet = seen[0].columns(inside[0]).stream().filter(c -> level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, c[0], c[1]) <= level0[0] + row + 2).count();
				ctx.check(wet == 0, name + ": it does not rain in here: " + wet + " columns without a roof");
				if (kept) {
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					var people = level.getEntitiesOfClass(it.trapanimafia.residents.entity.CittadinoEntity.class, player.getBoundingBox().inflate(24), e -> e.place() != null && inside[0].at(e.place().x(), e.place().z(), seen[0].storey) == seen[0]); // in this room, not in the offices beside it
					long settled = people.stream().filter(it.trapanimafia.residents.entity.CittadinoEntity::inPlace).count(), seated = people.stream().filter(e -> e.place().seat() && e.seated()).count();
					if (people.stream().noneMatch(e -> e.activity() == it.trapanimafia.residents.model.Activity.WORK && e.inPlace())) { // who should be there, and what they do instead
						ctx.log(name + ": " + it.trapanimafia.residents.ResidentsFeature.census().residents().stream().filter(r -> r.alive && Math.hypot(r.work().x() - player.getX(), r.work().z() - player.getZ()) < 45).limit(8)
								.map(r -> r.fullName() + " " + r.profession() + " " + r.activity + " a " + r.targetX + " " + r.targetZ + (r.onDuty ? " di turno" : "")).toList() + "; " + it.trapanimafia.residents.ResidentsFeature.director().comparse());
					}
					long serving = people.stream().filter(e -> e.activity() == it.trapanimafia.residents.model.Activity.WORK && e.inPlace()).count();
					ctx.check(serving >= 1, name + ": who serves is there: " + serving + "; " + people.size() + " with a place, " + settled + " in it, " + seated + " sitting");
				}
			});
			return true;
		});
	}

	/** The monument being looked at, and how many the steps can show. */
	private static it.trapanimafia.world.gen.monument.Monument monument;
	private static final int MONUMENTS = 100;

	/** Every monument, and of the small ones that are many of a kind only the first. */
	private static List<it.trapanimafia.world.gen.monument.Monument> monumentsToSee(CityRepository.Loaded city) {
		List<it.trapanimafia.world.gen.monument.Monument> see = new ArrayList<>();
		for (var m : it.trapanimafia.world.gen.monument.Monument.all(city.data())) {
			if (!m.minor() || see.stream().noneMatch(o -> o.getClass() == m.getClass())) {
				see.add(m);
			}
		}
		return see;
	}

	/**
	 * The monuments built by hand (TF-19, gen/monument): for each one the player goes in front of its main door, then every
	 * block of its plan must stand in the world, and the front is photographed.
	 */
	private static void addMonuments(List<Step> steps) {
		for (int k = 0; k < MONUMENTS; k++) {
			int number = k;
			steps.add(ctx -> {
				CityRepository.Loaded city = CityRepository.get();
				var all = monumentsToSee(city);
				monument = number < all.size() ? all.get(number) : null; // here and not on the server: the next steps read it at once
				ctx.onServer(server -> {
					if (number == 0) {
						ctx.check(all.size() >= 7 && all.size() <= MONUMENTS, "monuments built by hand: " + all.size());
						run(server, "time set 4000");
					}
					if (monument == null) {
						return;
					}
					run(server, "time set 6000"); // at noon, all of them
					int[] door = monument.entrance(), side = monumentSide(city, monument);
					// the castles of Erice from farther and higher: they stand over a cliff
					int back = monument.onCrag() ? 52 : 26, up = monument.onCrag() ? 20 : 9;
					see(server, door[0] + side[0] * back + 0.5, monument.level(city.data(), city.index()) + up, door[1] + side[1] * back + 0.5,
							net.minecraft.core.Direction.getApproximateNearest(-side[0], 0, -side[1]).toYRot(), -8f);
				});
				return true;
			});
			steps.add(ctx -> monument == null || ctx.stepTicks >= 140);
			steps.add(ctx -> {
				ctx.onServer(server -> {
					if (monument != null) {
						checkMonument(ctx, TrapaniWorld.level(server), CityRepository.get(), monument);
						bestView(server, CityRepository.get(), monument);
					}
				});
				return true;
			});
			steps.add(ctx -> monument == null || ctx.stepTicks >= 30);
			steps.add(ctx -> {
				if (monument != null) {
					ctx.screenshot("80-monumento-" + monument.name());
				}
				return true;
			});
		}
	}

	private static void see(net.minecraft.server.MinecraftServer server, double x, double y, double z, float yaw, float pitch) {
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		player.teleportTo(TrapaniWorld.level(server), x, y, z, Set.of(), yaw, pitch, true);
		player.getAbilities().flying = true;
		player.onUpdateAbilities();
	}

	/** Which way the main door of a monument looks, {dx, dz}. */
	private static int[] monumentSide(CityRepository.Loaded city, it.trapanimafia.world.gen.monument.Monument m) {
		int[] door = m.entrance(), out = it.trapanimafia.world.CityTerrain.doorSide(city.data(), city.index(), door[0], door[1]);
		return out == null ? new int[] {0, 1} : new int[] {out[0] - door[0], out[1] - door[1]};
	}

	/**
	 * Where one sees a monument best: of the points in the air before its door, nearer and farther, lower and higher, a little to the side, the one from which the most of it is in the picture,
	 * with nothing else close to the eyes (phase 33: half of the photographs were of the inside of the house on the other side of the street).
	 */
	private static void bestView(net.minecraft.server.MinecraftServer server, CityRepository.Loaded city, it.trapanimafia.world.gen.monument.Monument m) {
		ServerLevel level = TrapaniWorld.level(server);
		int ground = m.level(city.data(), city.index());
		int[] door = m.entrance(), side = monumentSide(city, m);
		var column = new it.trapanimafia.world.gen.monument.Column();
		// as high as it is over its door, or in the middle of it when it is small
		boolean small = m.maxX() - m.minX() < 24 && m.maxZ() - m.minZ() < 24;
		double tx = small ? (m.minX() + m.maxX()) / 2.0 + 0.5 : door[0] + 0.5, tz = small ? (m.minZ() + m.maxZ()) / 2.0 + 0.5 : door[1] + 0.5;
		int top = 3;
		for (int z = Math.max(m.minZ(), door[1] - 8); z <= Math.min(m.maxZ(), door[1] + 8); z += 2) {
			for (int x = Math.max(m.minX(), door[0] - 8); x <= Math.min(m.maxX(), door[0] + 8); x += 2) {
				m.plan(x, z, column);
				for (int y = it.trapanimafia.world.gen.monument.Column.MAX - 1; y > top; y--) {
					if (column.solid(y)) {
						top = y;
					}
				}
			}
		}
		net.minecraft.world.phys.Vec3 target = new net.minecraft.world.phys.Vec3(tx, ground + Math.min(top, 24) * 0.45 + 0.5, tz), best = null;
		int most = 0;
		for (int far : small ? new int[] {9, 14, 20, 28} : new int[] {18, 26, 34, 44, 56}) {
			for (int turn = -75; turn <= 75; turn += 15) {
				for (int up : new int[] {2, 5, 9, 14, 20}) {
					double a = Math.atan2(side[1], side[0]) + Math.toRadians(turn);
					var eye = new net.minecraft.world.phys.Vec3(tx + Math.cos(a) * far, ground + up + 1.62, tz + Math.sin(a) * far);
					if (!level.isLoaded(BlockPos.containing(eye)) || !level.getBlockState(BlockPos.containing(eye)).isAir() || !level.canSeeSky(BlockPos.containing(eye))) {
						continue; // in the open, not in the house over the way, nor in the church itself
					}
					int seen = seen(level, m, column, ground, side, eye, target) * 40 - Math.abs(turn) * 6 - up * 8;
					if (seen > most) {
						most = seen;
						best = eye;
					}
				}
			}
		}
		if (best != null) {
			var look = target.subtract(best);
			see(server, best.x, best.y - 1.62, best.z, (float) Math.toDegrees(Math.atan2(-look.x, look.z)), (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z))));
		}
	}

	/** How many different pieces of a monument, two blocks wide, are in a picture taken from there, those of its front three times; none when something else fills it. */
	private static int seen(ServerLevel level, it.trapanimafia.world.gen.monument.Monument m, it.trapanimafia.world.gen.monument.Column column, int ground, int[] side, net.minecraft.world.phys.Vec3 eye,
							net.minecraft.world.phys.Vec3 target) {
		var ahead = target.subtract(eye).normalize();
		var right = ahead.cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize();
		var over = right.cross(ahead);
		Set<Long> pieces = new java.util.HashSet<>(), front = new java.util.HashSet<>();
		int near = 0;
		for (int b = -4; b <= 4; b++) {
			for (int a = -8; a <= 8; a++) {
				var way = ahead.add(right.scale(a * 0.14)).add(over.scale(b * 0.15)).normalize();
				var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(way.scale(80)), net.minecraft.world.level.ClipContext.Block.VISUAL,
						net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
				if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
					continue;
				}
				BlockPos at = hit.getBlockPos();
				boolean own = at.getX() >= m.minX() && at.getX() <= m.maxX() && at.getZ() >= m.minZ() && at.getZ() <= m.maxZ();
				if (own) {
					m.plan(at.getX(), at.getZ(), column);
					int y = at.getY() - ground;
					own = y > 0 && y < it.trapanimafia.world.gen.monument.Column.MAX && column.solid(y);
				}
				if (own) {
					(hit.getDirection().getStepX() * side[0] + hit.getDirection().getStepZ() * side[1] > 0 ? front : pieces).add(BlockPos.asLong(at.getX() >> 1, at.getY() >> 1, at.getZ() >> 1));
				} else if (hit.getLocation().distanceTo(eye) < 6) {
					near++;
				}
			}
		}
		return near > 12 ? 0 : pieces.size() + front.size() * 3;
	}

	/**
	 * The garden of the Villa Margherita (TF-19): its lamps, benches and busts stand where the plan has them, the four gates
	 * are open between their pillars, the palms line their avenue, the parrots are in the aviaries; seen along the Viale
	 * delle Palme and from above.
	 */
	private static void addVilla(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(server -> {
				int[] ground = {243, -6};
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo(TrapaniWorld.level(server), ground[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(ground[0], ground[1]) + 0.2, ground[1] + 0.5,
						Set.of(), 174f, 0f, true);
				run(server, "time set 3000");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		steps.add(ctx -> {
			ctx.screenshot("81-villa-viale-delle-palme");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo(TrapaniWorld.level(server), 248.5, 130, 98.5, Set.of(), 180f, 48f, true);
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ServerLevel level = TrapaniWorld.level(server);
				CityRepository.Loaded city = CityRepository.get();
				it.trapanimafia.world.gen.VillaMargherita villa = it.trapanimafia.world.gen.VillaMargherita.of(city.data());
				int there = 0, missing = 0, palms = 0;
				String first = "";
				for (var p : villa.pieces()) {
					if (level.getChunkSource().getChunkNow(p.x() >> 4, p.z() >> 4) == null) {
						continue;
					}
					BlockState s = level.getBlockState(new BlockPos(p.x(), it.trapanimafia.world.CityTerrain.groundY(p.x(), p.z()) + 1, p.z()));
					if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().equals(p.id())) {
						there++;
					} else if (missing++ == 0) {
						first = " (the first: " + p + ", found " + s + ")";
					}
				}
				for (int[] p : villa.palms()) {
					// where the map has a tree of its own beside the place, the palm is that one
					boolean found = false;
					for (BlockPos at : BlockPos.betweenClosed(p[0] - 6, it.trapanimafia.world.CityTerrain.groundY(p[0], p[1]) + 2, p[1] - 6, p[0] + 6, it.trapanimafia.world.CityTerrain.groundY(p[0], p[1]) + 2, p[1] + 6)) {
						BlockState s = level.getBlockState(at);
						found |= s.is(it.trapanimafia.world.Verde.TRONCO_CANARIE) || s.is(it.trapanimafia.world.Verde.TRONCO_WASHINGTONIA) || s.is(it.trapanimafia.world.Verde.TRONCO_DATTERO);
					}
					palms += found ? 1 : 0;
				}
				ctx.check(there >= 30 && missing * 8 <= there, "furniture of the Villa Margherita: " + there + " pieces in place, " + missing + " missing" + first);
				ctx.check(palms >= 12, "palms along the Viale delle Palme: " + palms + " of " + villa.palms().size());
				int closed = 0, open = 0;
				for (double[] g : villa.gates()) {
					int gx = (int) Math.floor(g[0]), gz = (int) Math.floor(g[1]);
					if (level.getChunkSource().getChunkNow(gx >> 4, gz >> 4) == null) {
						continue;
					}
					int y = it.trapanimafia.world.CityTerrain.groundY(gx, gz) + 1;
					if (level.getBlockState(new BlockPos(gx, y, gz)).isAir() && level.getBlockState(new BlockPos(gx, y + 1, gz)).isAir()) {
						open++;
					} else {
						closed++;
					}
				}
				ctx.check(closed == 0 && open >= 2, "gates of the Villa: " + open + " open, " + closed + " closed");
				int birds = level.getEntitiesOfClass(net.minecraft.world.entity.animal.parrot.Parrot.class,
						new net.minecraft.world.phys.AABB(260, 0, 117, 283, 300, 143)).size();
				ctx.check(birds >= 4, "parrots in the aviaries: " + birds);
			});
			return true;
		});
		steps.add(ctx -> {
			ctx.screenshot("82-villa-dall-alto");
			return true;
		});
	}

	/** A photograph from a point {@code up} blocks over the ground, looking towards another one, at an hour of the day. */
	private static void addPhoto(List<Step> steps, String name, double x, double z, double up, double atX, double atZ, float pitch, java.util.function.LongSupplier time) {
		steps.add(ctx -> {
			ctx.onServer(server -> {
				run(server, "time set " + time.getAsLong());
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleportTo(TrapaniWorld.level(server), x, it.trapanimafia.world.CityTerrain.standY(x, z) + up, z, Set.of(),
						(float) Math.toDegrees(Math.atan2(x - atX, atZ - z)), pitch, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(220));
		steps.add(ctx -> {
			ctx.screenshot(name);
			return true;
		});
	}

	/**
	 * The port (TF-21): the ferry and the hydrofoils at the Stazione Marittima, the trawlers on the point, the pontoons with
	 * their gozzi, the floating dock with its ships, the crane and the containers; the gozzi are ours, the boards hold who
	 * walks on them and the quays have their bollards.
	 */
	private static void addPort(List<Step> steps) {
		addPhoto(steps, "91-porto-traghetto", -292, 548, 16, -312, 478, 6f, () -> 4000);
		addPhoto(steps, "91b-porto-aliscafi", -168, 534, 7, -184, 490, 6f, () -> 4000);
		addPhoto(steps, "91c-porto-peschereccio", -1282, 446, 12, -1312, 395, 12f, () -> 2000);
		addPhoto(steps, "91d-pontili-e-gozzi", -928, 420, 6, -956, 388, 10f, () -> 4000);
		steps.add(ctx -> {
			ctx.onServer(server -> {
				CityRepository.Loaded city = CityRepository.get();
				ServerLevel level = TrapaniWorld.level(server);
				it.trapanimafia.world.gen.HarbourWorks works = it.trapanimafia.world.gen.HarbourWorks.of(city.data());
				int boards = 0, wrong = 0, bollards = 0;
				var bollard = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(it.trapanimafia.core.TrapaniIds.id("bitta")).orElse(null);
				for (int z = 320; z < 420; z++) {
					for (int x = -1000; x < -900; x++) {
						int floor = works.floor(x, z);
						if (floor > 0) {
							boards++;
							wrong += level.getBlockState(new BlockPos(x, TrapaniGrid.SEA_SURFACE_Y + 1 + (floor - 1) / 2, z)).is(net.minecraft.world.level.block.Blocks.SPRUCE_SLAB) ? 0 : 1;
						}
						for (int y = TrapaniGrid.SEA_SURFACE_Y; bollard != null && y < TrapaniGrid.SEA_SURFACE_Y + 6; y++) {
							bollards += level.getBlockState(new BlockPos(x, y, z)).is(bollard) ? 1 : 0;
						}
					}
				}
				ctx.check(boards > 100 && wrong == 0, "the pontoons of the marina: " + boards + " columns of boards, " + wrong + " missing");
				ctx.check(bollard == null || bollards > 2, "bollards along the quay: " + bollards);
				var gozzi = level.getEntitiesOfClass(net.minecraft.world.entity.vehicle.boat.AbstractBoat.class, new net.minecraft.world.phys.AABB(-1000, 60, 320, -900, 66, 420),
						b -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(b.getType()).getPath().startsWith("gozzo_"));
				ctx.check(gozzi.size() >= 3, "gozzi moored along the pontoons: " + gozzi.size());
			});
			return true;
		});
		addPhoto(steps, "91e-bacino-galleggiante", 436, 806, 24, 500, 850, 18f, () -> 4000);
		addPhoto(steps, "91f-banchina-dei-container", 566, 640, 16, 520, 600, 10f, () -> 4000);
	}

	/** The far horizon (TF-17): the Egadi from the point of Ligny, Erice from the Corso, the plain from Erice by day and by night. */
	private static void addHorizon(List<Step> steps) {
		addPhoto(steps, "92-orizzonte-egadi-da-ligny", -1636, 182, 14, -3000, 360, -1f, () -> 4000);
		steps.add(ctx -> {
			ctx.check(FarBackdrop.corners() > 20000, "the far horizon is drawn: " + FarBackdrop.corners() + " corners");
			return true;
		});
		addPhoto(steps, "92b-orizzonte-monte-erice", 420, -60, 34, 1400, -330, -2f, () -> 8000);
		addPhoto(steps, "92c-orizzonte-trapani-da-erice", 6330, -1700, 30, 4000, -1200, 9f, () -> 8000);
		addPhoto(steps, "92d-orizzonte-luci-di-notte", 6330, -1700, 30, 4000, -1200, 9f, () -> 17000);
	}

	/**
	 * Erice (TF-23) from where the photographs of reference were taken: the castles from the road and from the air, the Duomo
	 * with its tower, the walls, Porta Trapani, a lane with its pots of geraniums, the garden; and the fog of a morning.
	 */
	private static void addErice(List<Step> steps) {
		addPhoto(steps, "83-erice-castello-di-venere", 6868, -1789, 3, 6945, -1765, -6f, () -> 4000);
		addPhoto(steps, "84-erice-torri-del-balio", 6925, -1892, 72, 6850, -1822, 24f, () -> 4000);
		addPhoto(steps, "85-erice-duomo-e-campanile", 6222, -1922, 4, 6252, -1944, -14f, () -> 8000);
		addPhoto(steps, "86-erice-mura-elimo-puniche", 6462, -2204, 3, 6486, -2206, -8f, () -> 8000);
		addPhoto(steps, "87-erice-porta-trapani", 6212, -1878, 2, 6227, -1886, -4f, () -> 8000);
		addPhoto(steps, "88-erice-tetti-di-coppi", 6590, -2030, 34, 6540, -2080, 32f, () -> 4000);
		addPhoto(steps, "89-erice-giardino-del-balio", 6752, -1826, 5, 6741, -1810, 12f, () -> 4000);
		addPhoto(steps, "90-erice-nebbia-del-mattino", 6558, -2108, 2, 6540, -2118, 0f, () -> {
			for (long day = 1; day < 40; day++) {
				if (it.trapanimafia.world.Nebbia.density(6558, 62 + 750, -2108, day * 24000, 0) > 0.95) {
					return day * 24000; // six in the morning of a day of fog
				}
			}
			return 24000;
		});
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ServerLevel level = TrapaniWorld.level(server);
				CityRepository.Loaded city = CityRepository.get();
				// one walks through a postern of the ancient walls, and the crest is where the plan has it
				var plan = it.trapanimafia.world.gen.EriceWalls.of(city.data(), it.trapanimafia.world.gen.SeaWalls.of(city.data(), city.index()));
				int open = 0, closed = 0, crest = 0, low = 0;
				java.util.Map<String, Integer> why = new java.util.TreeMap<>();
				for (int w = 0; w < city.data().barriers().size(); w++) {
					if (!plan.wall(w)) {
						continue;
					}
					var line = city.data().barriers().get(w).line();
					for (int x = line.minX / 10 - 1; x <= line.maxX / 10 + 1; x++) {
						for (int z = line.minZ / 10 - 1; z <= line.maxZ / 10 + 1; z++) {
							if (line.distance(x * 10.0 + 5, z * 10.0 + 5) > 12 || it.trapanimafia.world.CityTerrain.built(city.data(), city.index(), x, z)) {
								continue; // a house leans on it there
							}
							var way = CityLocator.nearestStreet(city, x, z, 6);
							if (way != null && way.road().kind().carriesCars()) {
								continue; // and there a street goes through
							}
							level.getChunk(x >> 4, z >> 4);
							var cell = it.trapanimafia.world.gen.EriceWalls.cell(city.data(), plan, w, x, z);
							int ground = it.trapanimafia.world.CityTerrain.groundY(x, z);
							if (cell.postern() && it.trapanimafia.world.gen.monument.Monument.near(city.data(), x, z, x, z).isEmpty()) { // where a gate stands on it, one goes through the gate
								// the paving of the way through may lie a step higher than the ground of the map
								boolean above = level.getBlockState(new BlockPos(x, ground + 2, z)).isAir();
								boolean free = above && (level.getBlockState(new BlockPos(x, ground + 1, z)).isAir() || level.getBlockState(new BlockPos(x, ground + 3, z)).isAir());
								open += free ? 1 : 0;
								closed += free ? 0 : 1;
								if (!free) {
									int px = x, pz = z;
									why.merge("in a postern at " + x + " " + z + ", from the ground " + ground + ": " + java.util.stream.IntStream.rangeClosed(ground, ground + 5).mapToObj(y -> nome(level.getBlockState(new BlockPos(px, y, pz)))).toList(), 1, Integer::sum);
								}
							} else if (level.getBlockState(new BlockPos(x, cell.crest(), z)).isAir()) {
								low++;
								int top = cell.crest();
								while (top > ground - 4 && level.getBlockState(new BlockPos(x, top, z)).isAir()) {
									top--;
								}
								why.merge("low by " + (cell.crest() - top) + ", ends in " + nome(level.getBlockState(new BlockPos(x, top, z))) + (low < 6 ? " at " + x + " " + top + " " + z : ""), 1, Integer::sum);
							} else {
								crest++;
							}
						}
					}
				}
				ctx.check(open > 20 && closed * 10 <= open, "posterns of the walls of Erice: " + open + " columns open, " + closed + " closed");
				ctx.check(crest > 500 && low * 10 <= crest, "walls of Erice as high as planned: " + crest + " columns, " + low + " lower");
				ctx.log("on the walls of Erice: " + some(why));
			});
			return true;
		});
	}

	/**
	 * Compares the loaded columns of a monument with its plan, block by block (the kind of block, not how it is turned):
	 * those on ground of its own, and every one of what has none (a ship, a crane, a slipway).
	 */
	private static void checkMonument(ClientAutotest.Context ctx, ServerLevel level, CityRepository.Loaded city, it.trapanimafia.world.gen.monument.Monument m) {
		int ground = m.level(city.data(), city.index()), right = 0, wrong = 0;
		String first = "";
		var column = new it.trapanimafia.world.gen.monument.Column();
		boolean grounded = false;
		for (int z = m.minZ(); z <= m.maxZ() && !grounded; z++) {
			for (int x = m.minX(); x <= m.maxX() && !grounded; x++) {
				grounded = m.covers(x, z);
			}
		}
		for (int z = m.minZ(); z <= m.maxZ(); z++) {
			for (int x = m.minX(); x <= m.maxX(); x++) {
				if (grounded && !m.covers(x, z) || level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null || serviceDoor(m, x, z) || !m.covers(x, z) && house(city, m, x, z)) {
					continue;
				}
				m.plan(x, z, column);
				for (int y = it.trapanimafia.world.gen.monument.Column.MIN; y < it.trapanimafia.world.gen.monument.Column.MAX; y++) {
					if (!column.solid(y)) {
						continue;
					}
					String id = column.get(y).split("\\[")[0];
					BlockState there = level.getBlockState(new BlockPos(x, ground + y, z));
					if (id.equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(there.getBlock()).toString())) {
						right++;
					} else if (wrong++ == 0) {
						first = " (the first at " + x + "," + (ground + y) + "," + z + ": " + id + " wanted, " + there + " found)";
					}
				}
			}
		}
		ctx.check(right > 0 && wrong * 200 <= right, "monument " + m.name() + ": " + right + " blocks as planned, " + wrong + " different" + first);
	}

	/** Whether one of the other doors of a monument may have changed a column: they are cut in it afterwards, at the level of their own street. */
	private static boolean serviceDoor(it.trapanimafia.world.gen.monument.Monument m, int x, int z) {
		var lots = m.building() == null || !m.whole() ? List.<it.trapanimafia.world.city.CityFeatures.Lot>of() : m.building().lots();
		for (int k = 1; k < lots.size(); k++) {
			var l = lots.get(k);
			if (l.doorX() != Integer.MIN_VALUE && m.keepsDoor(l.doorX(), l.doorZ()) && Math.abs(l.doorX() - x) + Math.abs(l.doorZ() - z) <= 3) {
				return true;
			}
		}
		return false;
	}

	/** Whether the house next door has a column: a gate never cuts into it. */
	private static boolean house(CityRepository.Loaded city, it.trapanimafia.world.gen.monument.Monument m, int x, int z) {
		for (int b : city.index().buildings(x, z, x, z)) {
			if (b != m.index() && city.data().buildings().get(b).shape().containsBlock(x, z)) {
				return true;
			}
		}
		return false;
	}

	private static it.trapanimafia.world.signals.Benches.Bench bench;
	private static it.trapanimafia.residents.entity.CittadinoEntity sitter;

	/** A real bench near the arrival: built by the generator, a citizen sits on it facing the street. */
	private static void addBench(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(server -> {
				CityRepository.Loaded city = CityRepository.get();
				int[] at = city.streetMidpoint(TrapaniWorld.ARRIVAL_STREET);
				var all = it.trapanimafia.world.signals.Benches.of(city.data(), city.index());
				ctx.check(all.size() >= 50, "benches at the real benches of the map: " + all.size());
				bench = it.trapanimafia.world.signals.Benches.nearest(all, at[0], at[1], 5000);
				if (bench != null) {
					run(server, "time set 12000"); // 18:00, time of the passeggiata
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					player.teleportTo(TrapaniWorld.level(server), bench.ax() + 0.5 + bench.fx() * 5,
							it.trapanimafia.world.CityTerrain.standY(bench.ax() + 0.5 + bench.fx() * 5, bench.az() + 0.5 + bench.fz() * 5),
							bench.az() + 0.5 + bench.fz() * 5, Set.of(), bench.yaw() + 180f, 12f, true);
					player.getAbilities().flying = false;
					player.onUpdateAbilities();
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		steps.add(ctx -> {
			// the nearest bench actually built among those around (a lamp post or a tree may take a seat's place)
			ctx.onServer(server -> {
				ServerLevel level = TrapaniWorld.level(server);
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				CityRepository.Loaded city = CityRepository.get();
				var built = it.trapanimafia.world.signals.Benches.of(city.data(), city.index()).stream()
						.filter(b -> b.ax() > player.getX() - 150 && b.ax() < player.getX() + 150 && b.az() > player.getZ() - 150 && b.az() < player.getZ() + 150)
						.filter(b -> level.getChunkSource().getChunkNow(b.ax() >> 4, b.az() >> 4) != null)
						.filter(b -> it.trapanimafia.world.signals.Benches.seat(level.getBlockState(new BlockPos(b.ax(), it.trapanimafia.world.CityTerrain.standY(b.ax(), b.az()), b.az()))))
						.min(java.util.Comparator.comparingDouble(b -> player.distanceToSqr(b.ax() + 0.5, player.getY(), b.az() + 0.5)));
				if (built.isPresent()) {
					bench = built.get();
					player.teleportTo(level, bench.ax() + 0.5 + bench.fx() * 5, it.trapanimafia.world.CityTerrain.standY(bench.ax() + 0.5 + bench.fx() * 5, bench.az() + 0.5 + bench.fz() * 5), bench.az() + 0.5 + bench.fz() * 5, Set.of(),
							bench.yaw() + 180f, 12f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(120));
		steps.add(ctx -> {
			ctx.onServer(server -> {
				if (bench == null) {
					return;
				}
				ServerLevel level = TrapaniWorld.level(server);
				BlockState a = level.getBlockState(new BlockPos(bench.ax(), it.trapanimafia.world.CityTerrain.standY(bench.ax(), bench.az()), bench.az()));
				BlockState arm = level.getBlockState(new BlockPos(bench.ax() - bench.axisX(), it.trapanimafia.world.CityTerrain.standY(bench.ax() - bench.axisX(), bench.az() - bench.axisZ()), bench.az() - bench.axisZ()));
				ctx.check(it.trapanimafia.world.signals.Benches.seat(a), "the bench seat is built: " + a.getBlock().getName().getString()
						+ ", armrest: " + arm.getBlock().getName().getString());
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				var npcs = level.getEntitiesOfClass(it.trapanimafia.residents.entity.CittadinoEntity.class, player.getBoundingBox().inflate(64),
						e -> !e.isOfficer() && e.following() == null && !e.seated());
				sitter = npcs.stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
				ctx.check(sitter != null, "a citizen near the bench: " + npcs.size());
				if (sitter != null) {
					sitter.teleportTo(bench.ax() + 0.5 + bench.fx(), it.trapanimafia.world.CityTerrain.streetStandY(bench.ax() + 0.5 + bench.fx(), bench.az() + 0.5 + bench.fz()), bench.az() + 0.5 + bench.fz());
					sitter.pinnedUntil = level.getGameTime() + 200; // nobody calls them elsewhere meanwhile
					boolean sat = sitter.sitOn(bench, 0);
					double expected = it.trapanimafia.world.CityTerrain.streetStandY(bench.seatX(0), bench.seatZ(0)) + 0.5 - 0.58 * sitter.visualScale();
					ctx.check(sat && sitter.seated(), "the citizen sits on the bench: " + sitter.getName().getString());
					ctx.check(Math.abs(sitter.getY() - expected) < 0.2, String.format(Locale.ROOT, "sitting height %.2f (expected %.2f)", sitter.getY(), expected));
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.screenshot("47-panchina");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(server -> {
				if (sitter != null) {
					ctx.check(sitter.seated(), "still sitting two seconds later (the seat holds)");
					sitter.standUp();
					ctx.check(!sitter.seated(), "the citizen stands up");
				}
			});
			return true;
		});
	}

	/** Mooring spot chosen for the harbour check: x, z, yaw. */
	private static double[] berth;

	/** Fishing boats moored along the real piers: fly over a pier with berths, count the boats, take a picture. */
	private static void addHarbourBoats(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(server -> {
				CityRepository.Loaded city = CityRepository.get();
				var data = city.data();
				// the chunk with the most berths gives the best picture
				int best = 0;
				for (int cx = Math.floorDiv(data.regionMinX(), 16); cx <= Math.floorDiv(data.regionMaxX(), 16); cx++) {
					for (int cz = Math.floorDiv(data.regionMinZ(), 16); cz <= Math.floorDiv(data.regionMaxZ(), 16); cz++) {
						List<double[]> spots = it.trapanimafia.world.gen.HarbourBoats.spots(data, city.index(), cx * 16, cz * 16);
						if (spots.size() > best) {
							best = spots.size();
							berth = spots.getFirst();
						}
					}
				}
				ctx.check(berth != null, "berths along the piers of the harbour: up to " + best + " in one chunk");
				if (berth != null) {
					run(server, "time set 6000");
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					double yaw = Math.toRadians(berth[2] + 90);
					player.teleportTo(TrapaniWorld.level(server), berth[0] - Math.sin(yaw) * -14, TrapaniGrid.GROUND_Y + 7, // the harbour keeps the sea level
							berth[1] + Math.cos(yaw) * -14, Set.of(), (float) (berth[2] + 90), 25f, true);
					player.getAbilities().flying = true;
					player.onUpdateAbilities();
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(160));
		steps.add(ctx -> {
			ctx.onServer(server -> {
				if (berth == null) {
					return;
				}
				ServerLevel level = TrapaniWorld.level(server);
				var boats = level.getEntitiesOfClass(net.minecraft.world.entity.vehicle.boat.AbstractBoat.class,
						new net.minecraft.world.phys.AABB(berth[0] - 40, TrapaniGrid.SEA_SURFACE_Y - 2, berth[1] - 40,
								berth[0] + 40, TrapaniGrid.SEA_SURFACE_Y + 4, berth[1] + 40), e -> true);
				ctx.check(boats.size() >= 2, "fishing boats moored by the pier: " + boats.size() + " (" + GenerationStats.boatsMoored() + " in the harbour so far)");
				boolean afloat = boats.stream().allMatch(b -> Math.abs(b.getY() - (TrapaniGrid.SEA_SURFACE_Y + 1)) < 1.0);
				ctx.check(!boats.isEmpty() && afloat, "the boats float on the water of the harbour");
				// the great lamp standards of the quays (E-03), where the data has harbour land around the berth
				CityRepository.Loaded city = CityRepository.get();
				int bx0 = (int) berth[0], bz0 = (int) berth[1];
				// the berths lie along the piers: the quays around them get the great lamp standards
				boolean harbourLand = true;
				var standard = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(it.trapanimafia.core.TrapaniIds.id("lampione_grande")).orElse(null);
				int lampCells = 0;
				for (int cx = (bx0 >> 4) - 4; cx <= (bx0 >> 4) + 4; cx++) {
					for (int cz = (bz0 >> 4) - 4; cz <= (bz0 >> 4) + 4; cz++) {
						if (standard == null || level.getChunkSource().getChunkNow(cx, cz) == null) {
							continue;
						}
						for (int x = cx << 4; x < (cx << 4) + 16; x++) {
							for (int z = cz << 4; z < (cz << 4) + 16; z++) {
								for (int y = TrapaniGrid.SEA_SURFACE_Y; y <= TrapaniGrid.GROUND_Y + 16; y++) {
									if (level.getBlockState(new BlockPos(x, y, z)).is(standard)) {
										lampCells++;
									}
								}
							}
						}
					}
				}
				ctx.log("great lamp standards on the quays around the berth: " + lampCells / 10 + (harbourLand ? "" : " (no harbour land in the data here)"));
				if (harbourLand) {
					ctx.check(lampCells / 10 >= 1, "great lamp standards of green cast iron on the quays: " + lampCells / 10);
				}
				// frame the nearest real boat from above its stern (a spot inside an area-shaped pier has no boat)
				boats.stream().min(java.util.Comparator.comparingDouble(b -> b.distanceToSqr(berth[0], b.getY(), berth[1]))).ifPresent(b -> {
					double yaw = Math.toRadians(b.getYRot());
					double bx = b.getX() + Math.sin(yaw) * 9, bz = b.getZ() - Math.cos(yaw) * 9;
					server.getPlayerList().getPlayers().getFirst().teleportTo(level, bx, it.trapanimafia.world.CityTerrain.standY(bx, bz) + 5, bz, Set.of(),
							b.getYRot(), 28f, true);
				});
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.screenshot("46-barche-nel-porto");
			return true;
		});
	}

	/** First step of a staircase found near the arrival (for the interior screenshot). */
	private static BlockPos stairSeen;

	private static void verifyBlocks(ClientAutotest.Context ctx, MinecraftServer server) {
		ServerLevel level = TrapaniWorld.level(server);
		ctx.check(level != null, "dimension trapani_mafia:trapani exists");
		if (level == null) {
			return;
		}
		CityRepository.Loaded city = CityRepository.get();
		int[] arrival = city.streetMidpoint(TrapaniWorld.ARRIVAL_STREET);
		BlockState road = level.getBlockState(new BlockPos(arrival[0], it.trapanimafia.world.CityTerrain.groundY((int) Math.floor(arrival[0]), (int) Math.floor(arrival[1])), arrival[1]));
		ctx.check(!road.isAir() && !road.is(Blocks.WATER), "street surface present at arrival: " + road);
		BlockState above = level.getBlockState(new BlockPos(arrival[0], it.trapanimafia.world.CityTerrain.standY(arrival[0], arrival[1]), arrival[1]));
		ctx.check(!above.isSolidRender(), "arrival point is walkable: " + above);

		// open sea 1.5 km north of the historic centre
		BlockState sea = level.getBlockState(new BlockPos(-600, TrapaniGrid.SEA_SURFACE_Y, -1500));
		ctx.check(sea.is(Blocks.WATER), "sea north of the peninsula is water: " + sea);

		checkLigny(ctx, level, city);
		CityLocator.StreetHit hit = CityLocator.nearestStreet(city, arrival[0] + 0.5, arrival[1] + 0.5, 30);
		ctx.check(hit != null && TrapaniWorld.ARRIVAL_STREET.equals(hit.name()), "street lookup at arrival returns " + (hit == null ? null : hit.name()));
		// staircases inside the buildings around the arrival (loaded chunks only)
		int stairs = 0;
		for (int x = arrival[0] - 48; x <= arrival[0] + 48; x++) {
			for (int z = arrival[1] - 48; z <= arrival[1] + 48; z++) {
				if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
					continue;
				}
				int floor = it.trapanimafia.world.CityTerrain.groundY(x, z); // the ground floor of the lot, on the real terrain
				for (int y = floor + 1; y <= floor + 4; y++) {
					BlockState step = level.getBlockState(new BlockPos(x, y, z));
					if (step.is(it.trapanimafia.world.Materiali.MARMO_SCALA) || step.is(it.trapanimafia.world.Materiali.GRANIGLIA_SCALA) || step.is(it.trapanimafia.world.Materiali.COTTO_SCALA)) {
						stairs++;
						if (stairSeen == null && y == floor + 1) {
							stairSeen = new BlockPos(x, y, z);
						}
					}
				}
			}
		}
		ctx.check(stairs >= 8, "staircases inside the buildings near the arrival: " + stairs + " steps on the ground floors");
		// the signs of the generator keep their text where the terrain raises the street (the old town is metres up)
		int written = 0, blank = 0;
		for (int cx = (arrival[0] >> 4) - 3; cx <= (arrival[0] >> 4) + 3; cx++) {
			for (int cz = (arrival[1] >> 4) - 3; cz <= (arrival[1] >> 4) + 3; cz++) {
				if (level.getChunkSource().getChunkNow(cx, cz) == null) {
					continue;
				}
				for (var be : level.getChunk(cx, cz).getBlockEntities().values()) {
					if (be instanceof it.trapanimafia.arredi.ScrittaEntity sign) {
						if (sign.lines().isEmpty()) {
							blank++;
						} else {
							written++;
						}
					}
				}
			}
		}
		ctx.check(written >= 20 && blank == 0, "boards and plaques with their words around the Corso, raised with the terrain: " + written + " written, " + blank + " blank");
		// the light of the pedestrian old town (TF-12): lamp posts on the paving, lanterns on the walls of the vicoli
		var lanternBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(it.trapanimafia.core.TrapaniIds.id("lanterna_a_muro")).orElse(null);
		var postBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(it.trapanimafia.core.TrapaniIds.id("lampione_storico")).orElse(null);
		int lanterns = 0, postCells = 0;
		for (int cx = (arrival[0] >> 4) - 3; cx <= (arrival[0] >> 4) + 3; cx++) {
			for (int cz = (arrival[1] >> 4) - 3; cz <= (arrival[1] >> 4) + 3; cz++) {
				if (level.getChunkSource().getChunkNow(cx, cz) == null) {
					continue;
				}
				for (int bx = cx << 4; bx < (cx << 4) + 16; bx++) {
					for (int bz = cz << 4; bz < (cz << 4) + 16; bz++) {
						for (int by = TrapaniGrid.SEA_SURFACE_Y; by <= TrapaniGrid.GROUND_Y + 24; by++) {
							BlockState st = level.getBlockState(new BlockPos(bx, by, bz));
							if (lanternBlock != null && st.is(lanternBlock)) {
								lanterns++;
							} else if (postBlock != null && st.is(postBlock)) {
								postCells++;
							}
						}
					}
				}
			}
		}
		ctx.check(lanterns >= 3, "iron lanterns on the walls of the vicoli around the Corso: " + lanterns);
		// the terraces and the vicoli: water tanks and aerials on the roofs (E-32, E-33), washing under the windows (E-34)
		var tankBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(it.trapanimafia.core.TrapaniIds.id("serbatoio_tetto")).orElse(null);
		var aerialBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(it.trapanimafia.core.TrapaniIds.id("antenna_tetto")).orElse(null);
		var rackBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(it.trapanimafia.core.TrapaniIds.id("stendibiancheria")).orElse(null);
		var shutterBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(it.trapanimafia.core.TrapaniIds.id("serranda")).orElse(null);
		var palaceDoor = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(it.trapanimafia.core.TrapaniIds.id("portone_palazzo")).orElse(null);
		int tanks = 0, aerialCells = 0, racks = 0, shutterCells = 0, cornices = 0, portoneCells = 0, kerbs = 0, towers = 0;
		// the fronts (TF-5): windows with their shutters, French windows, balconies on their slabs, mouldings
		int windows = 0, frenchWindows = 0, rails = 0, floating = 0, pilasters = 0, halves = 0;
		for (int cx = (arrival[0] >> 4) - 3; cx <= (arrival[0] >> 4) + 3; cx++) {
			for (int cz = (arrival[1] >> 4) - 3; cz <= (arrival[1] >> 4) + 3; cz++) {
				if (level.getChunkSource().getChunkNow(cx, cz) == null) {
					continue;
				}
				for (int bx = cx << 4; bx < (cx << 4) + 16; bx++) {
					for (int bz = cz << 4; bz < (cz << 4) + 16; bz++) {
						for (int by = TrapaniGrid.GROUND_Y; by <= TrapaniGrid.GROUND_Y + 50; by++) {
							BlockState st = level.getBlockState(new BlockPos(bx, by, bz));
							if (tankBlock != null && st.is(tankBlock)) {
								tanks++;
							} else if (aerialBlock != null && st.is(aerialBlock)) {
								aerialCells++;
							} else if (rackBlock != null && st.is(rackBlock)) {
								racks++;
							} else if (shutterBlock != null && st.is(shutterBlock)) {
								shutterCells++;
							} else if (palaceDoor != null && st.is(palaceDoor)) {
								portoneCells++;
							} else if (st.is(it.trapanimafia.world.Materiali.CORDOLO)) {
								kerbs++;
							} else if (st.is(it.trapanimafia.world.Materiali.PORTA_ALLUMINIO) && by >= TrapaniGrid.GROUND_Y + 9
									&& st.getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) {
								// a door two storeys or more above the ground: the door of a stair tower on a terrace
								towers++;
							} else if (st.is(it.trapanimafia.world.Materiali.CORNICIONE)) {
								cornices++;
							} else if (!st.isAir()) {
								String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).toString();
								if (id.startsWith("trapani_mafia:finestra_")) {
									windows++;
									// a window of two blocks keeps its upper half
									halves += id.matches(".*finestra_(verde|marrone|grigia)") && st.toString().contains("part=0") && !level.getBlockState(new BlockPos(bx, by + 1, bz)).is(st.getBlock()) ? 1 : 0;
								} else if (id.startsWith("trapani_mafia:portafinestra_")) {
									frenchWindows++;
								} else if (id.startsWith("trapani_mafia:ringhiera_") && !id.endsWith("_vano") || id.startsWith("trapani_mafia:parapetto_vetro") || id.startsWith("trapani_mafia:parapetto_muratura")) {
									rails++;
									String under = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(bx, by - 1, bz)).getBlock()).getPath();
									if (!under.endsWith("_balcone") && !under.startsWith("terrazza_") && floating++ < 6) { // over the arch of the bishop's palace there is a terrace
										ctx.log("railing " + id + " at " + bx + " " + by + " " + bz + " stands on " + under);
									}
								} else if (id.equals("trapani_mafia:lesena")) {
									pilasters++;
								}
							}
						}
					}
				}
			}
		}
		ctx.check(tanks >= 10 && aerialCells / 2 >= 5, "water tanks and aerials on the terraces around the Corso: " + tanks + " tanks, " + aerialCells / 2 + " aerials");
		ctx.check(racks >= 2, "washing hanging under the windows of the vicoli around the Corso: " + racks);
		ctx.check(shutterCells / 3 >= 3, "rolling shutters in front of the shop windows of the botteghe around the Corso: " + shutterCells / 3);
		ctx.check(cornices >= 20, "stone cornices along the roof line of the palazzi around the Corso: " + cornices + " blocks");
		ctx.check(windows >= 400 && halves == 0, "windows with their shutters on the fronts around the Corso: " + windows + " blocks, " + halves + " without their upper half");
		ctx.check(frenchWindows >= 150, "French windows on the balconies around the Corso: " + frenchWindows + " blocks");
		ctx.check(rails >= 100 && floating == 0, "railings on the slabs of the balconies: " + rails + ", on nothing " + floating);
		ctx.check(pilasters >= 10, "pilasters of the palazzi: " + pilasters + " blocks");
		ctx.check(kerbs >= 10, "kerbs of grey granite along the carriageways around the Corso: " + kerbs);
		ctx.check(towers >= 2, "stair towers with their door on the terraces around the Corso: " + towers);
		ctx.check(portoneCells / 6 >= 1, "palace doors of walnut, open on their entrance halls, in the palazzi around the Corso: " + portoneCells / 6);
		ctx.check(postCells / 5 >= 2, "cast-iron lamp posts in the pedestrian old town around the Corso: " + postCells / 5);
		// every entrance reachable on foot (NC-10): the doors around the Corso
		BlockPos start = new BlockPos(arrival[0], it.trapanimafia.world.CityTerrain.standY(arrival[0], arrival[1]), arrival[1]);
		EntranceAudit.Result doors = EntranceAudit.audit(level, "corso", arrival[0], arrival[1], 48, start, 25);
		ctx.check(doors.checked() >= 20 && doors.ok() >= doors.checked() * 95 / 100, "entrances around the Corso level with the street and open: "
				+ doors.ok() + " of " + doors.checked() + " (" + doors.notLoaded() + " not loaded)" + (doors.firstProblem() == null ? "" : "; first: " + doors.firstProblem()));
		ctx.check(doors.sampled() >= 5 && doors.reached() >= doors.sampled() * 85 / 100,
				"doors reached on foot from the Corso: " + doors.reached() + " of " + doors.sampled());
	}

	private static void run(MinecraftServer server, String command) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
	}
}
