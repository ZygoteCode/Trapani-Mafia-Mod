package it.trapanimafia.personaggi.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.PescivendoloEntity;
import it.trapanimafia.personaggi.PescivendoloKeeper;
import it.trapanimafia.personaggi.capi.Capi;
import it.trapanimafia.personaggi.capi.Capo;
import it.trapanimafia.personaggi.capi.CapoEntity;
import it.trapanimafia.personaggi.fauna.UccelloEntity;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Client entrypoint of the characters: their model layers and renderers, and the autotest steps in which Zu Gerlando
 * Coppolone, in front of the bar the furniture step set up in Piazza Vittorio Emanuele, is spoken to and straightens
 * his cap for the photograph, and the fishmonger, at his place by the Mercato del Pesce, holds up the fish and cries.
 */
public final class PersonaggiClient implements ClientModInitializer {
	private static CapoEntity zu;
	private static PescivendoloEntity man;
	private static ArmorStand stand;

	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(CapoModel.layer(Capo.GERLANDO), ZuGerlandoModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(CapoModel.layer(Capo.SARO), CapiModels::saro);
		ModelLayerRegistry.registerModelLayer(CapoModel.layer(Capo.NINNI), CapiModels::ninni);
		ModelLayerRegistry.registerModelLayer(CapoModel.layer(Capo.CONCETTA), CapiModels::concetta);
		for (Capo who : Capo.values()) {
			// one of its own for each of them: the same one registered twice stops the game at its start
			EntityRendererProvider<CapoEntity> boss = context -> who.province() ? new CapoProvinciaRenderer(context) : CapoRenderer.of(who, context);
			Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(PersonaggiFeature.capo(who)), boss);
		}
		ModelLayerRegistry.registerModelLayer(PescivendoloModel.LAYER, PescivendoloModel::createBodyLayer);
		EntityRendererProvider<PescivendoloEntity> fishmonger = PescivendoloRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(PersonaggiFeature.PESCIVENDOLO), fishmonger);
		ModelLayerRegistry.registerModelLayer(PanaruRenderer.LAYER, PanaruMesh::create);
		EntityRendererProvider<it.trapanimafia.personaggi.vita.PanaruEntity> basket = PanaruRenderer::new;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(PersonaggiFeature.PANARU), basket);
		ModelLayerRegistry.registerModelLayer(UccelloModel.FENICOTTERO, FaunaModels::fenicottero);
		ModelLayerRegistry.registerModelLayer(UccelloModel.GABBIANO, FaunaModels::gabbiano);
		for (AnimaleModel.Specie kind : AnimaleModel.Specie.values()) {
			ModelLayerRegistry.registerModelLayer(kind.layer(), kind.shape::get);
		}
		java.util.Map.ofEntries(java.util.Map.entry(PersonaggiFeature.PECORA, AnimaleModel.Specie.PECORA), java.util.Map.entry(PersonaggiFeature.CANE_MANNARA, AnimaleModel.Specie.CANE), java.util.Map.entry(PersonaggiFeature.GATTO, AnimaleModel.Specie.GATTO), java.util.Map.entry(PersonaggiFeature.CAVALLO, AnimaleModel.Specie.CAVALLO), java.util.Map.entry(PersonaggiFeature.CANE, AnimaleModel.Specie.CANE_STRADA), java.util.Map.entry(PersonaggiFeature.RICCIO, AnimaleModel.Specie.RICCIO), java.util.Map.entry(PersonaggiFeature.BISCIA, AnimaleModel.Specie.BISCIA), java.util.Map.entry(PersonaggiFeature.GABBIANO_FERITO, AnimaleModel.Specie.GABBIANO), java.util.Map.entry(PersonaggiFeature.DRONE, AnimaleModel.Specie.DRONE), java.util.Map.entry(PersonaggiFeature.FENICOTTERO_GONFIABILE, AnimaleModel.Specie.FENICOTTERO_GONFIABILE), java.util.Map.entry(PersonaggiFeature.MATERASSINO, AnimaleModel.Specie.MATERASSINO), java.util.Map.entry(PersonaggiFeature.CANOA, AnimaleModel.Specie.CANOA))
				.forEach((type, kind) -> {
					EntityRendererProvider<it.trapanimafia.personaggi.fauna.AnimaleEntity> drawn = c -> new AnimaleRenderer(c, kind);
					Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), drawn);
				});
		EntityRendererProvider<UccelloEntity> flamingo = UccelloRenderer::fenicottero, gull = UccelloRenderer::gabbiano;
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(PersonaggiFeature.FENICOTTERO), flamingo);
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(PersonaggiFeature.GABBIANO), gull);
		for (it.trapanimafia.personaggi.fauna.Specie kind : it.trapanimafia.personaggi.fauna.Specie.values()) {
			if (kind != it.trapanimafia.personaggi.fauna.Specie.FENICOTTERO) {
				EntityRendererProvider<UccelloEntity> wader = context -> UccelloRenderer.trampoliere(context, kind);
				Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(PersonaggiFeature.uccello(kind)), wader);
			}
		}

		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.personaggi.giornale.Gazzetta.Pagina.TYPE,
				(page, context) -> context.client().gui.setScreen(new GazzettaScreen(page)));

		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				ServerLevel city = TrapaniWorld.level(s);
				CityRepository.Loaded data = CityRepository.get();
				int[] at = data == null ? null : data.streetMidpoint("Piazza Vittorio Emanuele");
				BlockPos bar = at == null ? p.blockPosition() : new BlockPos(at[0], it.trapanimafia.world.CityTerrain.standY(at[0], at[1]), at[1]);
				p.teleportTo(city, bar.getX() + 0.5, bar.getY(), bar.getZ() + 8.5, Set.of(), 180f, 6f, true);
				// in front of the bar, facing south, towards the camera
				zu = Capi.summon(city, Capo.GERLANDO, new Vec3(bar.getX() + 0.5, bar.getY(), bar.getZ() + 5.5), 0f);
				ctx.check(zu != null && zu.isInvulnerable(), "Zu Gerlando Coppolone is in the square, and nobody can hurt him");
				// beside him, the honest coppola of the old men, on a stand: worn on the head, drawn with its model
				ArmorStand stand = net.minecraft.world.entity.EntityTypes.ARMOR_STAND.create(city, EntitySpawnReason.COMMAND);
				if (stand != null) {
					stand.snapTo(bar.getX() + 2.0, bar.getY(), bar.getZ() + 5.5, 0f, 0f);
					stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PersonaggiFeature.item(Accessorio.COPPOLA)));
					city.addFreshEntity(stand);
					PersonaggiClient.stand = stand;
				}
				ctx.check(stand != null && stand.getItemBySlot(EquipmentSlot.HEAD).is(PersonaggiFeature.item(Accessorio.COPPOLA)),
						"a coppola can be worn on the head");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				if (zu != null) {
					zu.setNoAi(true);
					p.interactOn(zu, InteractionHand.MAIN_HAND, zu.position());
					ctx.check(zu.gestureAge() >= 0, "spoken to, he says one of his lines and straightens his cap");
				}
			});
			return true;
		});
		// halfway through the gesture: the hand on the cap, the cap straight
		steps.add(ClientAutotest.waitTicks(14));
		steps.add(ctx -> {
			ctx.check(zu != null && ctx.mc.level != null && ctx.mc.level.getEntity(zu.getId()) instanceof CapoEntity seen
					&& seen.gestureAge() >= 0, "the client sees the gesture of the cap, started by the server");
			ctx.screenshot("69-zu-gerlando-si-raddrizza-la-coppola");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.check(zu != null && ctx.mc.level != null && ctx.mc.level.getEntity(zu.getId()) instanceof CapoEntity seen
					&& seen.gestureAge() < 0, "the gesture ends and the cap goes crooked again on the client");
			ctx.onServer(s -> {
				if (zu != null) {
					zu.discard();
				}
				if (stand != null) {
					stand.discard();
				}
			});
			return true;
		});
		addFishmonger(steps);
		addAccessories(steps);
		ClientAutotest.scenario("city", steps);
	}

	/**
	 * The things and the gestures of the citizens, at the market at noon: those near the player, there for three seconds at
	 * least (the keeper looks after them every two), wear, carry and do what their habits say; how many of each in the log.
	 */
	private static void addAccessories(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				ServerLevel city = TrapaniWorld.level(s);
				int checked = 0, right = 0;
				java.util.Map<String, Integer> seen = new java.util.TreeMap<>();
				String firstWrong = null;
				for (var e : city.getEntitiesOfClass(it.trapanimafia.residents.entity.CittadinoEntity.class, p.getBoundingBox().inflate(40))) {
					var r = e.resident();
					var habits = it.trapanimafia.personaggi.CitizenAccessories.habits(e);
					if (r == null || habits == null || e.tickCount < 60) {
						continue;
					}
					checked++;
					var head = e.getItemBySlot(EquipmentSlot.HEAD);
					var hand = e.getItemBySlot(EquipmentSlot.MAINHAND);
					ItemStack[] things = it.trapanimafia.personaggi.CitizenAccessories.things(e, habits);
					boolean ok = head.getItem() == things[0].getItem() && hand.getItem() == things[1].getItem();
					if (ok) {
						right++;
					} else if (firstWrong == null) {
						firstWrong = r.displayName() + " (" + r.profession() + ", " + r.activity + "): " + head.getItem() + ", " + hand.getItem();
					}
					for (ItemStack thing : new ItemStack[] {head, hand, e.getOffhandItem()}) {
						if (!thing.isEmpty()) {
							seen.merge(BuiltInRegistries.ITEM.getKey(thing.getItem()).getPath(), 1, Integer::sum);
						}
					}
					if (e.hands().habit() != null) {
						seen.merge("~" + e.hands().habit(), 1, Integer::sum);
					}
				}
				ctx.log("things and gestures of the citizens near the market: " + seen + ", on " + checked + " citizens");
				ctx.check(checked >= 3 && right * 5 >= checked * 4, "the citizens carry their accessories, as the rules give them: "
						+ right + " of " + checked + (firstWrong == null ? "" : "; first different: " + firstWrong));
			});
			return true;
		});
	}

	/**
	 * The fishmonger at the Mercato del Pesce, where the furniture step set up the counters: the keeper has put him in
	 * his place, one only; at noon (the market hours) he has cried of his own with the player near; spoken to, he holds
	 * up the fish (photograph 73) and cries with his hands round his mouth, the line above his head (photograph 74);
	 * then the gesture and the line end.
	 */
	private static void addFishmonger(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				// noon of a working day, whatever has been done before: those are the hours of the market
				long day = it.trapanimafia.core.CityCalendar.day(s.overworld().getOverworldClockTime()) + 1;
				while (it.trapanimafia.core.CityCalendar.weekday(day) > 4 || it.trapanimafia.core.CityCalendar.holiday(day) || it.trapanimafia.core.CityCalendar.quiet(day)) {
					day++;
				}
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "time set " + (day * 24000 + 6000));
				BlockPos market = PescivendoloKeeper.place();
				ctx.check(market != null, "the fish market of the map gives the fishmonger his place");
				if (market != null) {
					// from the south-east, so he faces the camera in front of his counter
					p.teleportTo(TrapaniWorld.level(s), market.getX() + 2.5, market.getY(), market.getZ() + 5.5, Set.of(), 143f, 4f, true);
				}
			});
			return true;
		});
		// the keeper looks every two seconds, once the chunk's entities are loaded; then he cries within a second; the others get there on foot
		steps.add(ClientAutotest.waitTicks(300));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				ServerLevel city = TrapaniWorld.level(s);
				BlockPos market = PescivendoloKeeper.place();
				if (market == null) {
					return;
				}
				List<PescivendoloEntity> there = city.getEntitiesOfClass(PescivendoloEntity.class, new net.minecraft.world.phys.AABB(market).inflate(32));
				ctx.check(there.size() == 1, "the fishmonger keeps his place at the Mercato del Pesce, one and only one: " + there.size());
				man = there.isEmpty() ? PersonaggiFeature.summonPescivendolo(city, Vec3.atBottomCenterOf(market), 0f) : there.getFirst();
				if (man == null) {
					return;
				}
				ctx.check(!there.isEmpty() && man.cries() > 0, "at noon, the market hours, he cries of his own with the player near: "
						+ man.cries() + " abbanniate");
				ctx.check(man.isInvulnerable(), "nobody can hurt the fishmonger");
				// for the photographs: in front of his counter, facing the camera, held still
				man.setNoAi(true);
				man.snapTo(market.getX() - 0.5, market.getY(), market.getZ() + 1.5, -37f, 0f);
				man.setYHeadRot(-37f);
				man.setYBodyRot(-37f);
				p.interactOn(man, InteractionHand.MAIN_HAND, man.position());
				ctx.check(man.gestureAge() >= 0 && man.speechLine() >= 0, "spoken to, he holds up the fish and cries his abbanniata");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.check(man != null && ctx.mc.level != null && ctx.mc.level.getEntity(man.getId()) instanceof PescivendoloEntity seen
					&& seen.gestureAge() >= 0, "the client sees him hold up the fish, the gesture started by the server");
			ctx.screenshot("73-pescivendolo-mostra-il-pesce");
			return true;
		});
		// into the cry: the hands round the mouth, the head back
		steps.add(ClientAutotest.waitTicks(24));
		steps.add(ctx -> {
			ctx.check(man != null && ctx.mc.level != null && ctx.mc.level.getEntity(man.getId()) instanceof PescivendoloEntity seen
					&& seen.speechLine() >= 0, "the client shows his line above his head while he cries");
			ctx.screenshot("74-pescivendolo-abbannia");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(70));
		steps.add(ctx -> {
			ctx.check(man != null && ctx.mc.level != null && ctx.mc.level.getEntity(man.getId()) instanceof PescivendoloEntity seen
					&& seen.gestureAge() < 0 && seen.speechLine() < 0, "the cry ends and the line goes away on the client");
			// he stays at the market, alive again
			ctx.onServer(s -> {
				if (man != null) {
					man.setNoAi(false);
				}
			});
			return true;
		});
	}
}
