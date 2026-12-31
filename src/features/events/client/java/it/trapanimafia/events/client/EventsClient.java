package it.trapanimafia.events.client;

import it.trapanimafia.arredi.ScrittaEntity;
import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.events.processioni.Corteo;
import it.trapanimafia.events.processioni.Folla;
import it.trapanimafia.events.processioni.Processioni;
import it.trapanimafia.events.processioni.Rito;
import it.trapanimafia.events.processioni.VaraEntity;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.SaltWorks;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.api.ClientModInitializer;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.city.CityFeatures.Road;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Client entrypoint of the events feature (only the autotest): the procession leaves and moves; fireworks start. */
public final class EventsClient implements ClientModInitializer {
	/** Where one's shift at the wheel goes next. */
	private static volatile it.trapanimafia.events.autisti.Autisti.Meta meta;
	/** The doors still to do of one's courier round. */
	private static volatile java.util.List<Integer> giro = java.util.List.of();
	private static double progressBefore;
	private static int launchedBefore;

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	@Override
	public void onInitializeClient() {
		// the page of the diary with the day of somebody one knows (phase 19 [UL-45])
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.events.mobilita.DiarioGiornate.Pagina.TYPE,
				(payload, context) -> DiarioApp.page = payload);
		// where a shift at the wheel goes next, the stop of the bus or the client of the taxi (phase 19 [UL-41])
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.events.autisti.Autisti.Meta.TYPE,
				(payload, context) -> meta = payload);
		it.trapanimafia.phone.client.PhoneApps.registerMarkers(() -> {
			it.trapanimafia.events.autisti.Autisti.Meta m = meta;
			return m == null || m.label().isEmpty() ? java.util.List.of()
					: java.util.List.of(new it.trapanimafia.phone.client.PhoneApps.Marker(m.x(), m.z(), m.colour(),
							m.label().startsWith("trapani_mafia.") ? net.minecraft.network.chat.Component.translatable(m.label()).getString() : m.label()));
		});
		// the doors of the round of a player courier, as orange pins on the map of the phone (phase 19 [UL-40])
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.events.corrieri.MestiereCorriere.Segni.TYPE,
				(payload, context) -> giro = payload.coords());
		it.trapanimafia.phone.client.PhoneApps.registerMarkers(() -> {
			java.util.List<it.trapanimafia.phone.client.PhoneApps.Marker> out = new java.util.ArrayList<>();
			java.util.List<Integer> c = giro;
			for (int k = 0; k + 1 < c.size(); k += 2) {
				out.add(new it.trapanimafia.phone.client.PhoneApps.Marker(c.get(k), c.get(k + 1), 0xFFF08A1C,
						net.minecraft.network.chat.Component.translatable("trapani_mafia.giro.segno", k / 2 + 1).getString()));
			}
			return out;
		});
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.events.quartiere.Tensione.Presto.TYPE, (payload, context) -> it.trapanimafia.world.guide.Bottega.presto(new java.util.HashSet<>(payload.botteghe())));
		it.trapanimafia.phone.client.PhoneApps.register(new it.trapanimafia.realestate.client.PaginaApp("gruppi", net.minecraft.network.chat.Component.translatable("trapani_mafia.phone.app.gruppi"), 0xFF1F8A70, "Gru", 11, net.minecraft.network.chat.Component.translatable("trapani_mafia.gruppi.cerca"), 240));
		it.trapanimafia.phone.client.PhoneApps.register(new it.trapanimafia.realestate.client.PaginaApp("agenda", net.minecraft.network.chat.Component.translatable("trapani_mafia.phone.app.agenda"), 0xFF7A4FB0, "Ag", 12, net.minecraft.network.chat.Component.translatable("trapani_mafia.agenda.cerca"), 90));
		it.trapanimafia.phone.client.PhoneApps.register(new it.trapanimafia.realestate.client.PaginaApp("mezzi", net.minecraft.network.chat.Component.translatable("trapani_mafia.phone.app.mezzi"), 0xFF455A7A, "Mez", 51, null, 48));
		it.trapanimafia.phone.client.PhoneApps.register(new it.trapanimafia.realestate.client.PaginaApp("pizzini", net.minecraft.network.chat.Component.translatable("trapani_mafia.phone.app.pizzini"), 0xFF6B5B45, "Piz", 47, null, 48));
		it.trapanimafia.phone.client.PhoneApps.register(new PrimiPassiApp());
		it.trapanimafia.phone.client.PhoneApps.register(new DiarioApp());
		it.trapanimafia.phone.client.PhoneApps.register(new TeleDrepanoApp());
		Canali.register();
		// no radio in the street while a procession goes by
		it.trapanimafia.vehicles.client.Autoradio.SILENZIO.add(v -> !v.level().getEntitiesOfClass(it.trapanimafia.events.processioni.VaraEntity.class, v.getBoundingBox().inflate(60, 12, 60)).isEmpty());
		PacchiApp.register();
		Coriandoli.register();
		Musica.register();
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(VaraRenderer.LAYER, VaraMesh::vara);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(GozzoRegataRenderer.LAYER, RegataModels::gozzoRegata);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(FurgoneRenderer.LAYER, TraslochiModels::furgone);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(CorriereRenderer.LAYER, CorriereModels::corriere);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(CamionRenderer.LAYER, PortoModels::camion);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(CestistaRenderer.PLAYER, BasketModels::cestista);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(CestistaRenderer.REFEREE, BasketModels::arbitro);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(PalloneRenderer.LAYER, BasketModels::pallone);
		net.minecraft.client.renderer.entity.EntityRendererProvider<it.trapanimafia.events.basket.CestistaEntity> cestista = CestistaRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EventsFeature.CESTISTA), cestista);
		net.minecraft.client.renderer.entity.EntityRendererProvider<it.trapanimafia.events.basket.PalloneEntity> pallone = PalloneRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EventsFeature.PALLONE), pallone);
		net.minecraft.client.renderer.entity.EntityRendererProvider<it.trapanimafia.events.regata.GozzoRegataEntity> gozzo = GozzoRegataRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EventsFeature.GOZZO_REGATA), gozzo);
		net.minecraft.client.renderer.entity.EntityRendererProvider<it.trapanimafia.events.traslochi.FurgoneEntity> furgone = FurgoneRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EventsFeature.FURGONE), furgone);
		net.minecraft.client.renderer.entity.EntityRendererProvider<it.trapanimafia.events.porto.CamionEntity> camion = CamionRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EventsFeature.CAMION), camion);
		net.minecraft.client.renderer.entity.EntityRendererProvider<it.trapanimafia.events.corrieri.CorriereEntity> corriere = CorriereRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EventsFeature.CORRIERE), corriere);
		net.minecraft.client.renderer.entity.EntityRendererProvider<it.trapanimafia.events.processioni.VaraEntity> vara = VaraRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(EventsFeature.VARA), vara);
		List<Step> steps = new ArrayList<>();
		// routine patrol: two officers on the sidewalk of the main street, nobody wanted
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set 4000");
				int[] at = CityRepository.get().streetMidpoint("Via Giovanbattista Fardella");
				if (at != null) {
					p.teleportTo(TrapaniWorld.level(s), at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0] + 0.5, at[1] + 0.5), at[1] + 0.5, Set.of(),
							streetYaw(CityRepository.get(), "Via Giovanbattista Fardella"), 6f, true);
				}
			});
			return true;
		});
		// residents re-plan their day after the clock jump; then a fresh patrol is asked for around the player
		steps.add(ClientAutotest.waitTicks(100));
		steps.add(ctx -> {
			ctx.onServer(s -> it.trapanimafia.justice.JusticeFeature.requestPatrol(player(s)));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		steps.add(ctx -> {
			ctx.screenshot("35-via-fardella-pattuglia-e-auto-parcheggiate");
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ServerLevel level = TrapaniWorld.level(s);
				List<VehicleEntity> parked = level.getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(72), VehicleEntity::isParked);
				ctx.check(parked.size() >= 4, "cars parked along the kerbs around the player: " + parked.size());
				int stuck = 0;
				for (VehicleEntity v : parked) {
					AABB box = v.getBoundingBox().deflate(0.15);
					for (BlockPos b : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
						if (!level.getBlockState(b).getCollisionShape(level, b).isEmpty()) {
							stuck++;
							break;
						}
					}
				}
				ctx.check(stuck == 0, "no parked car inside a wall, a lamp post or a tree: " + stuck + " of " + parked.size());
				List<java.util.UUID> officers = it.trapanimafia.justice.JusticeFeature.patrolOfficers(p.getUUID());
				ctx.check(officers.size() == 2, "a routine patrol walks near the player: " + officers.size() + " officers"
						+ (officers.isEmpty() ? " (" + it.trapanimafia.justice.JusticeFeature.patrolFailure(p.getUUID()) + ")" : ""));
				for (java.util.UUID id : officers) {
					var e = it.trapanimafia.residents.ResidentsFeature.director().entityOf(id);
					ctx.check(e != null && e.isOfficer(), "patrol officer in uniform, " + (e == null ? "absent" : String.format("%.0f blocks away", e.distanceTo(p))));
				}
			});
			return true;
		});
		// what hangs on the facades: boards with the real names of the shops, lit in the evening, plaques with the names of streets and monuments
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ServerLevel level = TrapaniWorld.level(s);
				ctx.check(it.trapanimafia.world.gen.GenerationStats.signsPlaced() > 20,
						"signs placed on the facades by the generator: " + it.trapanimafia.world.gen.GenerationStats.signsPlaced());
				ScrittaEntity best = null;
				double bestD = Double.MAX_VALUE;
				int signs = 0;
				for (int cx = (p.getBlockX() >> 4) - 4; cx <= (p.getBlockX() >> 4) + 4; cx++) {
					for (int cz = (p.getBlockZ() >> 4) - 4; cz <= (p.getBlockZ() >> 4) + 4; cz++) {
						if (level.getChunkSource().getChunkNow(cx, cz) == null) {
							continue;
						}
						for (var be : level.getChunk(cx, cz).getBlockEntities().values()) {
							if (be instanceof ScrittaEntity sign && !sign.lines().isEmpty()) {
								signs++;
								double d = sign.getBlockPos().distSqr(p.blockPosition());
								if (sign.getBlockState().getBlock() instanceof it.trapanimafia.arredi.InsegnaBlock && d < bestD) {
									bestD = d;
									best = sign;
								}
							}
						}
					}
				}
				ctx.check(signs >= 20, "boards and plaques with their words around Via Fardella: " + signs);
				ctx.check(best != null, "the board of a shop nearby");
				if (best != null) {
					Direction facing = best.getBlockState().getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
					BlockPos at = best.getBlockPos().relative(facing, 3);
					ctx.log("shop sign: " + String.join(" / ", best.lines()));
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set 13300");
					p.teleportTo(level, at.getX() + 0.5, it.trapanimafia.world.CityTerrain.standY(at.getX() + 0.5, at.getZ() + 0.5), at.getZ() + 0.5, Set.of(), facing.getOpposite().toYRot(), -14f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.screenshot("36-insegna-di-notte");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				CityRepository.Loaded city = CityRepository.get();
				int[] at = CityLocator.landmarkArrival(city, Landmark.CHIESA_PURGATORIO);
				if (at != null) {
					p.teleportTo(TrapaniWorld.level(s), at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0] + 0.5, at[1] + 0.5), at[1] + 0.5, Set.of(), 135f, 10f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				// the bells of the churches of the old town (12 at noon, 7 at 19:00), here three strokes
				ctx.check(it.trapanimafia.events.ChurchBells.ring(TrapaniWorld.level(s), 3) >= 1, "the bells of the churches nearby ring");
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani evento misteri");
				Corteo misteri = Processioni.corteo(Rito.MISTERI);
				ctx.check(misteri != null, "the Procession of the Mysteries leaves the Purgatorio");
				if (misteri == null) {
					return;
				}
				ctx.check(misteri.vare().size() == 20, "twenty groups: " + misteri.vare().size());
				ctx.check(misteri.percorso().length() > 4500 && misteri.percorso().length() < 7500, "the official itinerary, street by street: " + Math.round(misteri.percorso().length()) + " blocks");
				progressBefore = misteri.vare().getFirst().way();
				double[] ahead = misteri.percorso().point(36, 0.4);
				p.teleportTo(TrapaniWorld.level(s), ahead[0], it.trapanimafia.world.CityTerrain.standY(ahead[0], ahead[1]), ahead[1], Set.of(), misteri.percorso().yaw(36) + 180, 4f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(260));
		steps.add(ctx -> {
			ctx.screenshot("33-processione-dei-misteri");
			ctx.onServer(s -> {
				Corteo misteri = Processioni.corteo(Rito.MISTERI);
				double moved = misteri == null ? 0 : misteri.vare().getFirst().way() - progressBefore;
				ctx.check(moved > 5, "the procession moves along the streets: " + String.format("%.1f", moved) + " blocks");
				VaraEntity first = Processioni.vara(Rito.MISTERI, 0);
				ctx.check(first != null && first.getPassengers().size() >= 8, "people of its guild carry the first group: " + (first == null ? "no vara" : first.getPassengers().size() + " on foot under it"));
				ctx.check(Processioni.people(Rito.MISTERI) >= 14, "with the banner, the drums and the candles: " + Processioni.people(Rito.MISTERI) + " people");
				ctx.log("waiting along the streets: " + Folla.waiting());
			});
			return true;
		});
		// at night, the groups one after the other, the candles lit
		steps.add(ctx -> {
			ctx.onServer(s -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "trapani evento fine"));
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ServerLevel level = TrapaniWorld.level(s);
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set 13800");
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani evento misteri");
				Corteo misteri = Processioni.corteo(Rito.MISTERI);
				if (misteri != null) {
					// three hours after they have left, in Corso Italia
					misteri.place(Rito.MISTERI.orario.leaves() + 3);
					Corteo.Vara v = misteri.vare().get(4);
					double[] at = misteri.percorso().point(v.way() + 13, 0.6);
					p.teleportTo(level, at[0], it.trapanimafia.world.CityTerrain.standY(at[0], at[1]), at[1], Set.of(), misteri.percorso().yaw(v.way() + 13) + 168, 2f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		steps.add(ctx -> {
			ctx.screenshot("33b-misteri-di-notte");
			ctx.onServer(s -> {
				int seen = 0;
				for (int k = 0; k < 20; k++) {
					seen += Processioni.vara(Rito.MISTERI, k) != null ? 1 : 0;
				}
				ctx.check(seen >= 2, "the groups follow one another along the street: " + seen + " in sight");
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "trapani evento fine");
				ctx.check(!Processioni.running(Rito.MISTERI), "the procession ends and the vare are put away");
				ServerPlayer p = player(s);
				CityRepository.Loaded city = CityRepository.get();
				int[] harbour = CityLocator.landmarkCentroid(city, Landmark.COLOMBAIA);
				if (harbour != null) {
					// from the waterfront, looking at the sky above the tower where the rockets burst
					double vx = harbour[0] - 70.5, vz = harbour[1] + 30.5;
					float yaw = (float) Math.toDegrees(Math.atan2(-(harbour[0] - vx), harbour[1] - vz));
					p.teleportTo(TrapaniWorld.level(s), vx, it.trapanimafia.world.CityTerrain.standY(vx, vz) + 1, vz, Set.of(), yaw, -30f, true);
				}
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set 18000");
			});
			return true;
		});
		// the harbour chunks load around the player first, then the feast starts
		steps.add(ClientAutotest.waitTicks(100));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				launchedBefore = EventsFeature.launched();
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani evento festa");
				ctx.check(EventsFeature.fireworksUntil() > p.level().getGameTime(), "fireworks scheduled over the harbour");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		steps.add(ctx -> {
			ctx.screenshot("34-fuochi-sul-porto");
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				int rockets = p.level().getEntitiesOfClass(FireworkRocketEntity.class, p.getBoundingBox().inflate(160), r -> true).size();
				ctx.log("fireworks in the sky: " + rockets + ", launched: " + EventsFeature.launched());
				int launched = EventsFeature.launched() - launchedBefore;
				ctx.check(launched >= 4, "rockets launched from the water by the Colombaia: " + launched);
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani evento fine");
				// the server tick at the end of the whole scenario: city, population, traffic, all features loaded
				double mspt = s.getAverageTickTimeNanos() / 1e6;
				long worst = 0;
				for (long t : s.getTickTimesNanos()) {
					worst = Math.max(worst, t);
				}
				ctx.log(String.format(java.util.Locale.ROOT, "server tick at the end of the scenario: average %.2f ms, worst of the last %d ticks %.2f ms, traffic %d vehicles",
						mspt, s.getTickTimesNanos().length, worst / 1e6, it.trapanimafia.vehicles.TrafficDirector.get().count()));
				ctx.check(mspt < 50, "20 TPS at the end of the scenario (average tick < 50 ms)");
			});
			return true;
		});
		addSaltPans(steps);
		addMemoriaMarch(steps);
		addMadonna(steps);
		addScirocco(steps);
		addFleet(steps);
		TownAutotest.add(steps);
		List<Step> outdoors = new ArrayList<>(); // a part of its own: boards, beach, flamingos, gulls
		OutdoorsAutotest.add(outdoors);
		ClientAutotest.parte("city", "Aperto", outdoors);
		FigureAutotest.add(steps);
		ClientAutotest.scenario("city", steps);
		TappetoAutotest.register();
		ViciniAutotest.register();
	}

	private static int[] millAt;
	private static double turned;

	private static SaltWorks works() {
		CityRepository.Loaded city = CityRepository.get();
		return it.trapanimafia.world.gen.SaltPans.of(city.data()).works(city.data());
	}

	/** Puts the player at (x, z) {@code up} blocks over the ground, flying, looking at the block (tx, ty, tz). */
	private static void lookAt(ServerPlayer p, double x, double up, double z, double tx, double ty, double tz) {
		double y = it.trapanimafia.world.CityTerrain.standY(x, z) + up, dx = tx - x, dy = ty - y - 1.62, dz = tz - z;
		p.getAbilities().flying = up > 0;
		p.onUpdateAbilities();
		p.teleportTo(TrapaniWorld.level(p.level().getServer()), x, y, z, Set.of(), (float) Math.toDegrees(Math.atan2(-dx, dz)),
				(float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), true);
	}

	/**
	 * The salt pans (TF-22): the mill of Maria Stella with its wheel that turns, the basins from above, a sluice with its gate,
	 * a heap of salt under the tiles, the museum of Nubia with its mill over the roofs.
	 */
	private static void addSaltPans(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				CityRepository.Loaded city = CityRepository.get();
				var mill = city.data().pois().stream().filter(poi -> poi.osmRef() == 7878670879L).findFirst().orElse(null);
				ctx.check(mill != null, "the Mulino Maria Stella in the data");
				millAt = mill == null ? null : new int[]{mill.blockX(), mill.blockZ()};
				if (millAt != null) {
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "time set 7000");
					// from the south-west, looking at the sails and at the door
					lookAt(player(s), millAt[0] - 16.5, 1, millAt[1] + 17.5, millAt[0] - 1, it.trapanimafia.world.CityTerrain.streetY(millAt[0], millAt[1] + 8) + 8, millAt[1] + 0.5);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		steps.add(ctx -> {
			if (millAt == null) {
				return true;
			}
			ctx.screenshot("44-mulino-maria-stella");
			turned = wheel(ctx);
			ctx.onServer(s -> {
				ServerLevel level = TrapaniWorld.level(s);
				int base = it.trapanimafia.world.CityTerrain.streetY(millAt[0], millAt[1] + 7);
				BlockPos hub = new BlockPos(millAt[0] - 3, base + 12, millAt[1]);
				ctx.check(level.getBlockState(hub).is(it.trapanimafia.arredi.ArrediFeature.PALE_MULINO), "the wheel of the mill on its shaft: " + level.getBlockState(hub));
				ctx.check(level.getBlockState(new BlockPos(millAt[0] + 2, base + 12, millAt[1] + 1)).getBlock() instanceof net.minecraft.world.level.block.StairBlock
						&& !level.getBlockState(new BlockPos(millAt[0], base + 14, millAt[1])).isAir(), "the cap of the mill");
				ctx.check(level.getBlockState(new BlockPos(millAt[0], base + 2, millAt[1] + 3)).getBlock() instanceof net.minecraft.world.level.block.DoorBlock, "its door to the south");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			if (millAt == null) {
				return true;
			}
			double now = wheel(ctx);
			ctx.check(!Double.isNaN(now) && Math.abs(now - turned) > 5, "the sails turn with the wind: from " + turned + " to " + now + " degrees in two seconds");
			ctx.onServer(s -> {
				// up above the pans, looking down at the grid of the basins towards Erice
				lookAt(player(s), millAt[0] - 200.5, 38, millAt[1] + 120.5, millAt[0] - 110, 60, millAt[1] + 40);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		steps.add(ctx -> {
			ctx.screenshot("75-le-vasche-delle-saline");
			ctx.onServer(s -> {
				saltPans(ctx, TrapaniWorld.level(s));
				SaltWorks.Sluice sluice = works().sluices().stream().min(java.util.Comparator.comparingDouble(q -> Math.hypot(q.x() - millAt[0], q.z() - millAt[1]))).orElseThrow();
				int gx = sluice.x() + sluice.gate() * sluice.dx(), gz = sluice.z() + sluice.gate() * sluice.dz();
				lookAt(player(s), gx + 0.5 + sluice.dz() * 5 + sluice.dx() * 2, 1, gz + 0.5 + sluice.dx() * 5 + sluice.dz() * 2, gx + 0.5, 64, gz + 0.5);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.screenshot("75b-paratoia-tra-due-vasche");
			ctx.onServer(s -> {
				ServerLevel level = TrapaniWorld.level(s);
				int standing = 0, near = 0;
				for (SaltWorks.Sluice q : works().sluices()) {
					int gx = q.x() + q.gate() * q.dx(), gz = q.z() + q.gate() * q.dz();
					if (Math.hypot(gx - player(s).getX(), gz - player(s).getZ()) > 60) {
						continue;
					}
					near++;
					for (int y = 60; y <= 68; y++) {
						standing += level.getBlockState(new BlockPos(gx, y, gz)).is(it.trapanimafia.arredi.ArrediFeature.PARATOIA) ? 1 : 0;
					}
				}
				ctx.check(near > 0 && standing == near, "the gates of the sluices stand in their channels: " + standing + " of " + near);
				SaltWorks.Heap heap = works().heaps().stream().filter(h -> h.covered() && h.half() >= 3)
						.min(java.util.Comparator.comparingDouble(h -> Math.hypot(h.x() - millAt[0], h.z() - millAt[1]))).orElseThrow();
				millAt = new int[] {heap.x(), heap.z(), heap.alongX() ? 1 : 0, heap.forward() ? 1 : -1};
				int out = (heap.half() + 7) * millAt[3];
				lookAt(player(s), heap.x() + 0.5 + (heap.alongX() ? out : 6), 1.5, heap.z() + 0.5 + (heap.alongX() ? 6 : out), heap.x() + 0.5, 65, heap.z() + 0.5);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.screenshot("75c-cumulo-di-sale-con-le-tegole");
			ctx.onServer(s -> {
				ServerLevel level = TrapaniWorld.level(s);
				int ground = it.trapanimafia.world.CityTerrain.streetY(millAt[0], millAt[1]);
				var salt = level.getBlockState(new BlockPos(millAt[0], ground + 1, millAt[1]));
				var tiles = level.getBlockState(new BlockPos(millAt[0], ground + 3, millAt[1]));
				ctx.check(salt.is(it.trapanimafia.world.Materiali.SALE) && tiles.is(it.trapanimafia.world.Materiali.COPPI_VECCHI_LASTRA),
						"a heap of salt covered with tiles: " + salt.getBlock().getName().getString() + ", " + tiles.getBlock().getName().getString());
				lookAt(player(s), -1490.5, 10, 3850.5, -1458, 68, 3818);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(100));
		steps.add(ctx -> {
			ctx.screenshot("75d-museo-del-sale-di-nubia");
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				p.getAbilities().flying = false;
				p.onUpdateAbilities();
			});
			return true;
		});
	}

	/** Degrees the wheel of the mill has turned on this client, or not a number when it is not there. */
	private static double wheel(ClientAutotest.Context ctx) {
		int base = it.trapanimafia.world.CityTerrain.streetY(millAt[0], millAt[1] + 7);
		return ctx.mc.level != null && ctx.mc.level.getBlockEntity(new BlockPos(millAt[0] - 3, base + 12, millAt[1])) instanceof it.trapanimafia.arredi.PaleMulinoEntity wheel
				? wheel.angle(1) : Double.NaN;
	}

	/**
	 * The salt pans south-west of the mill (TF-22): embankments of packed earth edged with tufa between basins of more than
	 * one kind, not one sheet of water.
	 */
	private static void saltPans(ClientAutotest.Context ctx, ServerLevel level) {
		int banks = 0, water = 0;
		java.util.Set<String> kinds = new java.util.TreeSet<>();
		for (int dz = 0; dz <= 120; dz += 2) {
			for (int dx = -160; dx <= -20; dx += 2) {
				int x = millAt[0] + dx, z = millAt[1] + dz;
				BlockPos top = null;
				for (int y = 70; y >= 58; y--) {
					BlockPos at = new BlockPos(x, y, z);
					if (!level.getBlockState(at).isAir()) {
						top = at;
						break;
					}
				}
				if (top == null) {
					continue;
				}
				var st = level.getBlockState(top);
				if (st.is(net.minecraft.world.level.block.Blocks.DIRT_PATH) || st.is(it.trapanimafia.world.Materiali.TUFO)) {
					banks++;
				} else if (st.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) {
					water++;
					if (st.is(it.trapanimafia.world.Materiali.FANGO_SALINA_LASTRA)) {
						kinds.add("evaporazione");
					} else if (st.is(it.trapanimafia.world.Materiali.FANGO_ROSA_LASTRA)) {
						kinds.add("concentrazione");
					} else if (st.is(it.trapanimafia.world.Materiali.SALE_LASTRA)) {
						kinds.add("salamoia");
					}
				} else if (st.is(it.trapanimafia.world.Materiali.SALE) || st.is(net.minecraft.world.level.block.Blocks.CALCITE)
						|| st.is(it.trapanimafia.arredi.ArrediFeature.MUCCHIO_SALE)) {
					kinds.add("crosta di sale");
				}
			}
		}
		ctx.check(banks >= 40 && water >= 40 && kinds.size() >= 2, "the salt pans are basins between embankments, not open water: " + banks
				+ " columns of embankment, " + water + " of water, basins " + kinds);
	}
	private static double headStart;
	private static double madonnaBefore;
	private static long puffsBefore;
	private static double[] harbourBerth;

	/** Dawn in the harbour: the fishing boats leave their moorings with a fisherman rowing, and come back. */
	private static void addFleet(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				var data = CityRepository.get().data();
				int best = 0;
				for (int cx = Math.floorDiv(data.regionMinX(), 16); cx <= Math.floorDiv(data.regionMaxX(), 16); cx++) {
					for (int cz = Math.floorDiv(data.regionMinZ(), 16); cz <= Math.floorDiv(data.regionMaxZ(), 16); cz++) {
						var spots = it.trapanimafia.world.gen.HarbourBoats.spots(data, CityRepository.get().index(), cx * 16, cz * 16);
						if (spots.size() > best) {
							best = spots.size();
							harbourBerth = spots.getFirst();
						}
					}
				}
				if (harbourBerth != null) {
					ServerPlayer p = player(s);
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani meteo calmo");
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set 23000");
					p.teleportTo(TrapaniWorld.level(s), harbourBerth[0], it.trapanimafia.world.CityTerrain.standY(harbourBerth[0], harbourBerth[1]) + 7, harbourBerth[1], Set.of(), 0f, 30f, true);
					p.getAbilities().flying = true;
					p.onUpdateAbilities();
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(120));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "trapani evento pesca");
				var fleet = it.trapanimafia.events.FishingFleet.get();
				ctx.check(fleet.sailing() >= 2, "fishing boats leave their moorings at dawn: " + fleet.sailing());
				ctx.check(fleet.boats().stream().anyMatch(b -> fleet.manned(TrapaniWorld.level(s), b)), "a fisherman of the census rows the boat");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				var fleet = it.trapanimafia.events.FishingFleet.get();
				ServerLevel level = TrapaniWorld.level(s);
				double farthest = 0;
				net.minecraft.world.entity.Entity shown = null;
				for (var id : fleet.boats()) {
					var boat = level.getEntity(id);
					var berth = fleet.berthOf(id);
					if (boat != null && berth != null && boat.position().distanceTo(berth) > farthest) {
						farthest = boat.position().distanceTo(berth);
						shown = boat;
					}
				}
				ctx.check(farthest > 6, String.format(java.util.Locale.ROOT, "the boats row out towards the open sea: %.1f blocks from the berth", farthest));
				if (shown != null) {
					var berth = fleet.berthOf(shown.getUUID());
					double dx = shown.getX() - berth.x, dz = shown.getZ() - berth.z;
					float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
					player(s).teleportTo(level, berth.x - dx * 0.2, it.trapanimafia.world.CityTerrain.standY(berth.x - dx * 0.2, berth.z - dz * 0.2) + 5, berth.z - dz * 0.2, Set.of(), yaw, 12f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.screenshot("57-pescherecci-all-alba");
			ctx.onServer(s -> {
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "trapani evento rientro");
				ctx.check(it.trapanimafia.events.FishingFleet.get().sailing() == 0, "the boats are back at their moorings");
			});
			return true;
		});
	}

	/** A scirocco day: sand hangs in the air in the hot hours, the news says so, the town stays home until six. */
	private static void addScirocco(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani meteo scirocco");
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set 8500");
				long day = it.trapanimafia.residents.sim.RoutinePlanner.day(TrapaniWorld.level(s).getOverworldClockTime());
				ctx.check(it.trapanimafia.core.CityWeather.of(day) == it.trapanimafia.core.CityWeather.Wind.SCIROCCO, "a scirocco day");
				ctx.check(it.trapanimafia.core.CityWeather.sciroccoAfternoon(day, 15.0), "the controra lasts until six on a scirocco day");
				int[] at = CityRepository.get().streetMidpoint("Corso Vittorio Emanuele");
				p.teleportTo(TrapaniWorld.level(s), at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0] + 0.5, at[1] + 0.5), at[1] + 0.5, Set.of(), 90f, -5f, true);
				p.getAbilities().flying = false;
				p.onUpdateAbilities();
				puffsBefore = it.trapanimafia.events.WindWeather.puffs;
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		steps.add(ctx -> {
			ctx.screenshot("54-scirocco");
			ctx.onServer(s -> {
				ctx.check(it.trapanimafia.events.WindWeather.puffs - puffsBefore >= 5, "sand from the Sahara in the air near the player: "
						+ (it.trapanimafia.events.WindWeather.puffs - puffsBefore) + " gusts");
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "trapani meteo calmo");
			});
			return true;
		});
	}

	/** The evening of the feast: the procession of the Madonna leaves the Santuario dell'Annunziata with the band. */
	private static void addMadonna(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				int[] at = CityLocator.landmarkArrival(CityRepository.get(), Landmark.CATTEDRALE_SAN_LORENZO);
				ctx.check(at != null, "the Cathedral is in the data");
				if (at != null) {
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set 13000");
					p.teleportTo(TrapaniWorld.level(s), at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0] + 0.5, at[1] + 0.5), at[1] + 0.5, Set.of(), 0f, 10f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani evento madonna");
				Corteo madonna = Processioni.corteo(Rito.MADONNA);
				ctx.check(madonna != null, "the procession of the Madonna leaves the Cathedral" + (madonna == null ? "" : ": " + Math.round(madonna.percorso().length()) + " blocks through the old town"));
				if (madonna == null) {
					return;
				}
				madonnaBefore = madonna.vare().getFirst().way();
				double[] ahead = madonna.percorso().point(32, 0.4);
				p.teleportTo(TrapaniWorld.level(s), ahead[0], it.trapanimafia.world.CityTerrain.standY(ahead[0], ahead[1]), ahead[1], Set.of(), madonna.percorso().yaw(32) + 180, 4f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(240));
		steps.add(ctx -> {
			ctx.screenshot("52-processione-della-madonna");
			ctx.onServer(s -> {
				Corteo madonna = Processioni.corteo(Rito.MADONNA);
				double moved = madonna == null ? 0 : madonna.vare().getFirst().way() - madonnaBefore;
				ctx.check(moved > 4, String.format(java.util.Locale.ROOT, "the Madonna moves through the streets with the band: %.1f blocks", moved));
				ctx.check(Processioni.people(Rito.MADONNA) >= 14, "who carries it, the candles and the band: " + Processioni.people(Rito.MADONNA));
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(player(s)), "trapani evento fine");
				ctx.check(!Processioni.running(Rito.MADONNA), "the Madonna goes back to the Cathedral");
			});
			return true;
		});
	}

	/** 21 March: the silent march leaves Piazza Garibaldi in a column behind the banner and walks towards Piazza Vittorio Emanuele. */
	private static void addMemoriaMarch(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				var city = it.trapanimafia.world.CityRepository.get();
				int[] from = it.trapanimafia.events.MemoriaMarch.square(city.data(), it.trapanimafia.events.MemoriaMarch.FROM);
				int[] to = it.trapanimafia.events.MemoriaMarch.square(city.data(), it.trapanimafia.events.MemoriaMarch.TO);
				ctx.check(from != null && to != null, "the squares of the march are in the data: Piazza Giuseppe Garibaldi and Piazza Vittorio Emanuele");
				if (from == null) {
					return;
				}
				var p = s.getPlayerList().getPlayers().getFirst();
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set 4000");
				p.teleportTo(TrapaniWorld.level(s), from[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(from[0] + 0.5, from[1] + 0.5), from[1] + 0.5, java.util.Set.of(), 0f, 10f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				var p = s.getPlayerList().getPlayers().getFirst();
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani evento memoria");
				var march = it.trapanimafia.events.MemoriaMarch.get();
				ctx.check(march.running() && march.routePoints() >= 2, "the march starts along the streets: " + march.routePoints() + " points of route");
				ctx.check(march.marchers().size() >= 12, "students and citizens in the march: " + march.marchers().size());
				ctx.check(march.banner() != null && march.banner().getVehicle() != null, "the white banner at the head of the march");
				var head = it.trapanimafia.residents.ResidentsFeature.director().entityOf(march.marchers().getFirst());
				int[] to = it.trapanimafia.events.MemoriaMarch.square(it.trapanimafia.world.CityRepository.get().data(), it.trapanimafia.events.MemoriaMarch.TO);
				headStart = head == null ? 0 : Math.hypot(head.getX() - to[0], head.getZ() - to[1]);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(400));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				var march = it.trapanimafia.events.MemoriaMarch.get();
				var head = it.trapanimafia.residents.ResidentsFeature.director().entityOf(march.marchers().isEmpty() ? null : march.marchers().getFirst());
				int[] to = it.trapanimafia.events.MemoriaMarch.square(it.trapanimafia.world.CityRepository.get().data(), it.trapanimafia.events.MemoriaMarch.TO);
				double now = head == null ? headStart : Math.hypot(head.getX() - to[0], head.getZ() - to[1]);
				ctx.check(headStart - now > 8, String.format(java.util.Locale.ROOT, "the head of the march walks towards Piazza Vittorio Emanuele: %.0f -> %.0f blocks (point %d of %d)",
						headStart, now, march.progress(), march.routePoints()));
				int following = 0;
				for (var id : march.marchers()) {
					var e = it.trapanimafia.residents.ResidentsFeature.director().entityOf(id);
					if (e != null && e.following() != null) {
						following++;
					}
				}
				ctx.check(following >= march.marchers().size() / 2, "the others walk in a column, each behind the one in front: " + following);
				if (head != null) {
					// ahead of the march and to one side, above the street, looking back at the banner and the column
					var p = s.getPlayerList().getPlayers().getFirst();
					double yaw = Math.toRadians(head.getYRot());
					double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -Math.cos(yaw), rz = -Math.sin(yaw);
					double cx = head.getX() + fx * 11 + rx * 1.2, cz = head.getZ() + fz * 11 + rz * 1.2, cy = it.trapanimafia.world.CityTerrain.streetStandY(cx, cz) + 5;
					double dx = head.getX() - cx, dz = head.getZ() - cz;
					float look = (float) Math.toDegrees(Math.atan2(-dx, dz));
					float pitch = (float) Math.toDegrees(Math.atan2(cy - (head.getY() + 1.5), Math.hypot(dx, dz)));
					p.teleportTo(TrapaniWorld.level(s), cx, cy, cz, java.util.Set.of(), look, pitch, true);
					p.getAbilities().flying = true;
					p.onUpdateAbilities();
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.screenshot("48-corteo-21-marzo");
			ctx.onServer(s -> {
				var p = s.getPlayerList().getPlayers().getFirst();
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani evento fine");
				var march = it.trapanimafia.events.MemoriaMarch.get();
				ctx.check(!march.running() && march.banner() == null && march.marchers().isEmpty(), "the march breaks up and the banner is taken down");
			});
			return true;
		});
	}

	/** Heading along the longest way of a street, at its middle. */
	private static float streetYaw(CityRepository.Loaded city, String name) {
		Road best = null;
		for (Road r : city.data().roads()) {
			if (name.equals(city.data().string(r.name())) && (best == null || r.line().lengthMetres() > best.line().lengthMetres())) {
				best = r;
			}
		}
		if (best == null) {
			return 0f;
		}
		int next = Math.max(1, Math.min(best.line().size() - 1, best.line().size() / 2 + 1));
		double dx = best.line().x(next) - best.line().x(next - 1), dz = best.line().z(next) - best.line().z(next - 1);
		return (float) Math.toDegrees(Math.atan2(-dx, dz));
	}
}
