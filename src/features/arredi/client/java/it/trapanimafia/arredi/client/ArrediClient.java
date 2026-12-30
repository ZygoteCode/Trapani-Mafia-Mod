package it.trapanimafia.arredi.client;

import it.trapanimafia.arredi.ArrediFeature;
import it.trapanimafia.arredi.ArredoBlock;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Client entrypoint of the furniture (only the autotest lives here): a small bar set up in Piazza Vittorio Emanuele
 * (counter and machine, display, table between two chairs, geraniums, two wall lanterns on the back wall, the lamp
 * post of the square, knocked down once to prove it falls whole, and a bench of the gardens), then the
 * fish market in front of the Mercato del Pesce (counters, crates, a bollard, the pharmacy cross) in front of a building with
 * a balcony, window shutters and the rolling shutters of a shop, one of each closed and one open; every piece placed,
 * facing the right way, and photographed.
 */
public final class ArrediClient implements ClientModInitializer {
	private static BlockPos origin;

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private record Piece(Block block, int dx, int dy, int dz, Direction facing) {
	}

	/**
	 * Clears a 7 x 6 x 6 corner of the city in front of a wall (north of the origin), builds the wall and places the
	 * pieces on it; returns how many stand there facing the right way.
	 */
	private static int setUp(ServerLevel city, BlockPos origin, Block wall, List<Piece> pieces) {
		return setUp(city, origin, wall, 4, pieces);
	}

	private static int setUp(ServerLevel city, BlockPos origin, Block wall, int wallHeight, List<Piece> pieces) {
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = 0; dz <= 5; dz++) {
				for (int dy = 0; dy <= 5; dy++) {
					city.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
				}
			}
		}
		for (int dx = -3; dx <= 3; dx++) {
			for (int dy = 0; dy < wallHeight; dy++) {
				city.setBlock(origin.offset(dx, dy, -1), wall.defaultBlockState(), 3);
			}
		}
		int placed = 0;
		for (Piece piece : pieces) {
			BlockPos pos = origin.offset(piece.dx(), piece.dy(), piece.dz());
			city.setBlock(pos, piece.block().defaultBlockState().setValue(ArredoBlock.FACING, piece.facing()), 3);
			BlockState state = city.getBlockState(pos);
			if (state.is(piece.block()) && state.getValue(ArredoBlock.FACING) == piece.facing()) {
				placed++;
			}
		}
		return placed;
	}

	/** How many parts of a multi-block piece stand where they should, with part 0 at {@code at}. */
	private static int parts(ServerLevel city, MultiArredoBlock piece, BlockPos at, Direction facing) {
		int standing = 0;
		for (int k = 0; k < piece.parts(); k++) {
			BlockState state = city.getBlockState(piece.partPos(at, facing, k));
			if (state.is(piece) && state.getValue(piece.partProperty()) == k && state.getValue(ArredoBlock.FACING) == facing) {
				standing++;
			}
		}
		return standing;
	}

	private static BlockPos place(ServerPlayer p, String street) {
		CityRepository.Loaded data = CityRepository.get();
		int[] at = data == null ? null : data.streetMidpoint(street);
		return at == null ? p.blockPosition() : new BlockPos(at[0], it.trapanimafia.world.CityTerrain.standY(at[0], at[1]), at[1]);
	}

	/** In front of the fish market of the map (a landmark, not a street), a few steps out into the square. */
	private static BlockPos market(ServerPlayer p) {
		CityRepository.Loaded data = CityRepository.get();
		int[] at = data == null ? null : CityLocator.landmarkArrival(data, CityEnums.Landmark.MERCATO_PESCE);
		return at == null ? p.blockPosition().offset(20, 0, 0) : new BlockPos(at[0], it.trapanimafia.world.CityTerrain.standY(at[0], at[1]), at[1]);
	}

	@Override
	public void onInitializeClient() {
		FacceModel.register();
		net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<it.trapanimafia.arredi.QuadranteEntity, QuadranteRenderer.State> dials = QuadranteRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
				BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ArrediFeature.QUADRANTE), dials);
		net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<it.trapanimafia.arredi.PaleMulinoEntity, PaleMulinoRenderer.State> sails = PaleMulinoRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
				BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ArrediFeature.PALE), sails);
		net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<it.trapanimafia.arredi.ScrittaEntity, ScrittaRenderer.State> words = ScrittaRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
				BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ArrediFeature.SCRITTA), words);
		net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<it.trapanimafia.arredi.StatuaEntity, StatuaRenderer.State> statues = StatuaRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
				BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ArrediFeature.STATUA), statues);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(GozzoModel.LAYER, GozzoModel::create);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(GozzoModel.WATER, GozzoModel::water);
		for (int k = 0; k < ArrediFeature.GOZZI.size(); k++) {
			String colour = it.trapanimafia.arredi.GozzoEntity.COLOURS[k];
			net.minecraft.client.renderer.entity.EntityRendererProvider<net.minecraft.world.entity.vehicle.boat.AbstractBoat> provider = context -> new GozzoRenderer(context, colour);
			net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
					BuiltInRegistries.ENTITY_TYPE.getKey(ArrediFeature.GOZZI.get(k)), provider);
		}
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				// first stand in front of the bar, so its chunks are loaded around the player: the lamp's drop
				// below is an entity, and entities are only seen in loaded chunks
				ServerPlayer p = player(s);
				origin = place(p, "Piazza Vittorio Emanuele");
				p.teleportTo(TrapaniWorld.level(s), origin.getX() + 0.5, origin.getY(), origin.getZ() + 7.5, Set.of(), 180f, 2f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ServerLevel city = TrapaniWorld.level(s);
				ctx.check(ArrediFeature.all().size() >= 11, "the furniture is registered: " + ArrediFeature.all().size() + " pieces");
				// the counter faces the customers (south, towards the camera), the machine shows them its back
				List<Piece> bar = List.of(
						new Piece(ArrediFeature.BANCONE_BAR, 0, 0, 0, Direction.SOUTH),
						new Piece(ArrediFeature.MACCHINA_CAFFE_LEVA, 0, 1, 0, Direction.SOUTH),
						new Piece(ArrediFeature.BANCONE_BAR, -1, 0, 0, Direction.SOUTH),
						new Piece(ArrediFeature.VETRINA_DOLCI, 1, 0, 0, Direction.SOUTH),
						new Piece(ArrediFeature.TAVOLINO_BAR, 0, 0, 3, Direction.SOUTH),
						new Piece(ArrediFeature.SEDIA_IMPAGLIATA, -1, 0, 3, Direction.EAST),
						new Piece(ArrediFeature.SEDIA_IMPAGLIATA, 1, 0, 3, Direction.WEST),
						new Piece(ArrediFeature.VASO_GERANI, 2, 0, 3, Direction.SOUTH),
						// on the back wall of the bar (north of these cells), the iron arms reach out towards the street
						new Piece(ArrediFeature.LANTERNA_A_MURO, -2, 2, 0, Direction.SOUTH),
						new Piece(ArrediFeature.LANTERNA_A_MURO, 2, 2, 0, Direction.SOUTH),
						// the street: a litter bin by the bench, two bollards at the edge of the square
						new Piece(ArrediFeature.CESTINO_RIFIUTI, -3, 0, 5, Direction.SOUTH),
						new Piece(ArrediFeature.PALETTO, 3, 0, 4, Direction.SOUTH),
						new Piece(ArrediFeature.PALETTO, 3, 0, 5, Direction.SOUTH));
				// the back wall of the bar, in the colour of the tufa of the old town
				int placed = setUp(city, origin, Blocks.SMOOTH_SANDSTONE, bar);
				ctx.check(placed == bar.size(), "the bar is set up, every piece facing the right way: " + placed + " of " + bar.size());
				ctx.check(!ArrediFeature.SEDIA_IMPAGLIATA.defaultBlockState().getShape(city, origin).isEmpty()
						&& ArrediFeature.BANCONE_BAR.defaultBlockState().getShape(city, origin).bounds().maxY > 1.0,
						"the shapes follow the real volume (the counter is taller than a block)");
				ctx.check(city.getBlockState(origin.offset(-2, 2, 0)).getLightEmission() == 15
						&& ArrediFeature.VASO_GERANI.defaultBlockState().getLightEmission() == 0,
						"the wall lanterns light the street, the geraniums do not");
				for (Block b : ArrediFeature.all()) {
					String id = BuiltInRegistries.BLOCK.getKey(b).getPath();
					ctx.check(b.asItem() != null && BuiltInRegistries.ITEM.getKey(b.asItem()).getPath().equals(id), "the item of " + id);
				}
				// the square's lamp post: put up, then knocked down from the middle, then put up again
				MultiArredoBlock lamp = (MultiArredoBlock) ArrediFeature.LAMPIONE_STORICO;
				BlockPos lampAt = origin.offset(3, 0, 2);
				lamp.placeWhole(city, lampAt, Direction.SOUTH, Block.UPDATE_ALL);
				ctx.check(parts(city, lamp, lampAt, Direction.SOUTH) == 5, "the lamp post stands, five blocks tall");
				ctx.check(city.getBlockState(lamp.partPos(lampAt, Direction.SOUTH, 4)).getLightEmission() == 15
						&& city.getBlockState(lampAt).getLightEmission() == 0, "the lantern on top gives the light, the base does not");
				city.destroyBlock(lamp.partPos(lampAt, Direction.SOUTH, 2), true);
				int left = parts(city, lamp, lampAt, Direction.SOUTH);
				List<ItemEntity> drops = city.getEntitiesOfClass(ItemEntity.class, new AABB(lampAt).inflate(3, 7, 3),
						e -> e.getItem().is(lamp.asItem()));
				int dropped = drops.stream().mapToInt(e -> e.getItem().getCount()).sum();
				drops.forEach(Entity::discard);
				ctx.check(left == 0 && dropped == 1, "breaking the middle of the post takes it all down and drops one lamp: "
						+ left + " parts left, " + dropped + " dropped");
				lamp.placeWhole(city, lampAt, Direction.SOUTH, Block.UPDATE_ALL);
				// the bench of the gardens on the west side, facing the table: its second half lies to the right
				// (south) of whoever sits on it
				MultiArredoBlock bench = (MultiArredoBlock) ArrediFeature.PANCHINA_VILLA;
				BlockPos benchAt = origin.offset(-3, 0, 3);
				ctx.check(bench.fits(city, benchAt, Direction.EAST) && bench.partPos(benchAt, Direction.EAST, 1).equals(benchAt.south()),
						"the bench fits, two blocks long");
				bench.placeWhole(city, benchAt, Direction.EAST, Block.UPDATE_ALL);
				ctx.check(parts(city, bench, benchAt, Direction.EAST) == 2, "the bench stands on its two halves");
				// the generated city around the square uses the furniture too: lamp posts (cast iron in the old town,
				// steel in the new city), balconies, shutters
				int lamps = 0, balconies = 0, shutters = 0, materials = 0, sandstone = 0;
				java.util.Map<String, Integer> about = new java.util.HashMap<>();
				for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-40, 0, -40), origin.offset(40, 24, 40))) {
					BlockState state = city.getBlockState(pos);
					String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
					about.merge(id, 1, Integer::sum);
					if (id.startsWith("trapani_mafia:ringhiera_") || id.startsWith("trapani_mafia:parapetto_")) {
						balconies++;
					} else if (id.matches("trapani_mafia:(porta)?finestra_.*")) {
						shutters++;
					} else if (id.matches("trapani_mafia:(tufo|pietra_da_taglio|intonaco|graffiato|fasce|conci|bugnato|cortina|travertino|cemento).*")) {
						materials++;
					} else if (state.is(Blocks.CHISELED_SANDSTONE)) {
						sandstone++;
					}
				}
				// the lamps stand along the carriageways (the square itself is pedestrian): their feet within 100 blocks
				for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-100, 0, -100), origin.offset(100, 0, 100))) {
					BlockState state = city.getBlockState(pos);
					if (state.is(ArrediFeature.LAMPIONE_STORICO) || state.is(ArrediFeature.LAMPIONE_MODERNO)) {
						lamps++;
					}
				}
				ctx.check(lamps > 1 && balconies > 0 && shutters > 0, "the generated city has the furniture's lamp posts, balconies and shutters: "
						+ lamps + " lamps within 100 blocks, " + balconies + " balconies and " + shutters + " shutters within 40");
				ctx.log("about " + origin.toShortString() + ": " + about.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(16).map(e -> e.getKey().replace("trapani_mafia:", "") + " " + e.getValue()).toList());
				ctx.check(materials > 500 && sandstone == 0, "the houses around are plastered and built of tufa, no creeper face of chiseled sandstone: "
						+ materials + " blocks of the Trapani materials, " + sandstone + " of sandstone");
				// a few steps back, in front of the bar, looking at it (straight ahead, so the lantern is in the frame)
				p.teleportTo(city, origin.getX() + 0.5, origin.getY(), origin.getZ() + 7.5, Set.of(), 180f, 2f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.screenshot("66-arredi-del-bar");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				p.teleportTo(TrapaniWorld.level(s), market(p).getX() + 5.5, market(p).getY(), market(p).getZ() + 6.5, Set.of(), 140f, 14f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ServerLevel city = TrapaniWorld.level(s);
				BlockPos market = market(p);
				// the fish market by the northern walls: two sloping counters, the crates on the ground, a bollard
				// from the quay, and the green cross of the pharmacy next door, perpendicular to the wall
				List<Piece> pieces = List.of(
						new Piece(ArrediFeature.BANCO_PESCE, -1, 0, 0, Direction.SOUTH),
						new Piece(ArrediFeature.BANCO_PESCE, 0, 0, 0, Direction.SOUTH),
						new Piece(ArrediFeature.CASSETTA_PESCE, 1, 0, 0, Direction.SOUTH),
						new Piece(ArrediFeature.CASSETTA_PESCE, 1, 0, 1, Direction.EAST),
						new Piece(ArrediFeature.BITTA, -3, 0, 4, Direction.SOUTH),
						new Piece(ArrediFeature.CROCE_FARMACIA, 1, 2, 0, Direction.SOUTH),
						// the balcony of the first floor: three slabs on their corbels, the railing on top of them
						new Piece(ArrediFeature.LASTRA_BALCONE, -1, 3, 0, Direction.SOUTH),
						new Piece(ArrediFeature.LASTRA_BALCONE, 0, 3, 0, Direction.SOUTH),
						new Piece(ArrediFeature.LASTRA_BALCONE, 1, 3, 0, Direction.SOUTH),
						new Piece(ArrediFeature.RINGHIERA_PETTO_OCA, -1, 4, 0, Direction.SOUTH),
						new Piece(ArrediFeature.RINGHIERA_PETTO_OCA, 0, 4, 0, Direction.SOUTH),
						new Piece(ArrediFeature.RINGHIERA_PETTO_OCA, 1, 4, 0, Direction.SOUTH));
				int placed = setUp(city, market, Blocks.SMOOTH_SANDSTONE, 7, pieces);
				ctx.check(placed == pieces.size(), "the fish market is set up: " + placed + " of " + pieces.size());
				ctx.check(city.getBlockState(market.offset(1, 2, 0)).getLightEmission() == 12,
						"the pharmacy cross glows green");
				ctx.check(ArrediFeature.BANCO_PESCE.defaultBlockState().getShape(city, market).bounds().maxY < 1.0
						&& ArrediFeature.BITTA.defaultBlockState().getShape(city, market).bounds().maxX < 0.75,
						"the fish counter is lower than a block, the bollard is a narrow post");
				// the shop of the ground floor behind two rolling shutters, one down and one up, and the windows of
				// the first floor with their shutters, one closed and one open; the glass is the window behind them
				for (int[] glass : new int[][] {{-3, 0}, {-3, 1}, {-3, 2}, {-2, 0}, {-2, 1}, {-2, 2}, {2, 4}, {2, 5}, {-2, 4}, {-2, 5}}) {
					city.setBlock(market.offset(glass[0], glass[1], -1), Blocks.GLASS.defaultBlockState(), 3);
				}
				MultiArredoBlock shutter = (MultiArredoBlock) ArrediFeature.SERRANDA;
				MultiArredoBlock persiana = (MultiArredoBlock) ArrediFeature.PERSIANA;
				BlockPos down = market.offset(-3, 0, 0), up = market.offset(-2, 0, 0);
				shutter.placeWhole(city, down, Direction.SOUTH, Block.UPDATE_ALL);
				shutter.placeWhole(city, up, Direction.SOUTH, Block.UPDATE_ALL);
				shutter.setOpen(city, up, Direction.SOUTH, true);
				persiana.placeWhole(city, market.offset(2, 4, 0), Direction.SOUTH, Block.UPDATE_ALL);
				persiana.placeWhole(city, market.offset(-2, 4, 0), Direction.SOUTH, Block.UPDATE_ALL);
				persiana.setOpen(city, market.offset(-2, 4, 0), Direction.SOUTH, true);
				ctx.check(parts(city, shutter, down, Direction.SOUTH) == 3 && parts(city, shutter, up, Direction.SOUTH) == 3
						&& parts(city, persiana, market.offset(2, 4, 0), Direction.SOUTH) == 2
						&& parts(city, persiana, market.offset(-2, 4, 0), Direction.SOUTH) == 2,
						"the rolling shutters and the window shutters stand whole");
				boolean upOpen = true;
				for (int k = 0; k < 3; k++) {
					upOpen &= city.getBlockState(shutter.partPos(up, Direction.SOUTH, k)).getValue(MultiArredoBlock.OPEN);
				}
				// the middle of the sheet, against the shop window (north side of the cell, the piece faces south)
				VoxelShape middle = Shapes.box(0.4, 0.1, 0.02, 0.6, 0.9, 0.12);
				ctx.check(upOpen && Shapes.joinIsNotEmpty(city.getBlockState(down).getCollisionShape(city, down), middle, BooleanOp.AND)
						&& !Shapes.joinIsNotEmpty(city.getBlockState(up).getCollisionShape(city, up), middle, BooleanOp.AND),
						"a rolling shutter opens whole: down it bars the shop, up it lets people in");
				// the palace door in the wall itself, two blocks wide and three tall, with the entrance hall behind it:
				// shut it bars the way, open its leaves turn into the hall
				MultiArredoBlock door = (MultiArredoBlock) ArrediFeature.PORTONE_PALAZZO;
				BlockPos doorAt = market.offset(3, 0, -1);
				for (int dx = 2; dx <= 3; dx++) {
					for (int dy = 0; dy <= 2; dy++) {
						city.setBlock(market.offset(dx, dy, -1), Blocks.AIR.defaultBlockState(), 3);
						city.setBlock(market.offset(dx, dy, -2), Blocks.AIR.defaultBlockState(), 3);
					}
				}
				boolean doorFits = door.fits(city, doorAt, Direction.SOUTH);
				door.placeWhole(city, doorAt, Direction.SOUTH, Block.UPDATE_ALL);
				VoxelShape leaf = Shapes.box(0.4, 0.1, 0.1, 0.6, 0.9, 0.2);
				boolean shut = Shapes.joinIsNotEmpty(city.getBlockState(doorAt).getCollisionShape(city, doorAt), leaf, BooleanOp.AND);
				door.setOpen(city, doorAt, Direction.SOUTH, true);
				boolean through = !Shapes.joinIsNotEmpty(city.getBlockState(doorAt).getCollisionShape(city, doorAt), leaf, BooleanOp.AND);
				ctx.check(doorFits && parts(city, door, doorAt, Direction.SOUTH) == 6 && door.partPos(doorAt, Direction.SOUTH, 1).equals(doorAt.west())
						&& shut && through, "the palace door stands in the wall, six blocks, shut it bars the way and open it lets people in");
				// from the south-east, looking north-west, so the cross shows its face
				p.teleportTo(city, market.getX() + 5.5, market.getY(), market.getZ() + 6.5, Set.of(), 140f, 14f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.screenshot("67-mercato-del-pesce");
			ctx.onServer(s -> {
				// the whole front of the building from the far edge of the cleared ground (the street is narrow there),
				// looking up: balcony, shutters, rolling shutters, the door
				ServerPlayer p = player(s);
				BlockPos market = market(p);
				p.teleportTo(TrapaniWorld.level(s), market.getX() + 0.5, market.getY(), market.getZ() + 5.5, Set.of(), 180f, -22f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.screenshot("68-facciata-con-balcone");
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
