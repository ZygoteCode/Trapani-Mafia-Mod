package it.trapanimafia.vehicles;

import it.trapanimafia.core.Riparo;
import it.trapanimafia.vehicles.net.TaxiPayloads;
import net.minecraft.commands.arguments.StringArgument;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Drivable vehicles: motorino (scooter), utilitaria (small car) and motocarro (the three-wheeled van of Sicilian
 * streets). Keys are sold by the real car and bicycle dealers of Trapani (see the economy catalogue).
 */
public final class VehiclesFeature implements ModInitializer {
	/** The two taps of the horn of a car that greets the friends outside a bar (phase 11 [10]). */
	public static final net.minecraft.sounds.SoundEvent CLACSON = it.trapanimafia.core.TrapaniSounds.register("clacson_saluto");
	/** The air horn of the lorries and of the coaches (phase 19 [UL-42]). */
	public static final net.minecraft.sounds.SoundEvent CLACSON_PESANTE = it.trapanimafia.core.TrapaniSounds.register("clacson_pesante");
	/** The reversing beeper of the collection truck at its stops (phase 19 [UL-3]). */
	public static final net.minecraft.sounds.SoundEvent RETROMARCIA = it.trapanimafia.core.TrapaniSounds.register("retromarcia");
	/** The engines, loops made by tools/gen_suoni.py (phase 16): the client plays them on the vehicles that run near the player. */
	public static final net.minecraft.sounds.SoundEvent MOTORE_MOTORINO = it.trapanimafia.core.TrapaniSounds.register("motore_motorino"),
			MOTORE_UTILITARIA = it.trapanimafia.core.TrapaniSounds.register("motore_utilitaria"), MOTORE_MOTOCARRO = it.trapanimafia.core.TrapaniSounds.register("motore_motocarro"),
			MOTORE_AUTOBUS = it.trapanimafia.core.TrapaniSounds.register("motore_autobus"), SIRENA_POMPIERI = it.trapanimafia.core.TrapaniSounds.register("sirena_pompieri"), SIRENA_AMBULANZA = it.trapanimafia.core.TrapaniSounds.register("sirena_ambulanza"),
			GONG_CASERMA = it.trapanimafia.core.TrapaniSounds.register("gong_caserma"), BRACCIO_IDRAULICO = it.trapanimafia.core.TrapaniSounds.register("braccio_idraulico"), MOTORE_TRATTORE = it.trapanimafia.core.TrapaniSounds.register("motore_trattore"),
			MOTORE_BLINDATO = it.trapanimafia.core.TrapaniSounds.register("motore_blindato"), MOTORE_CINGOLATO = it.trapanimafia.core.TrapaniSounds.register("motore_cingolato");
	private static final Map<VehicleType, EntityType<VehicleEntity>> TYPES = new EnumMap<>(VehicleType.class);
	private static final Map<VehicleType, Item> KEYS = new EnumMap<>(VehicleType.class);

	static {
		for (VehicleType kind : VehicleType.values()) {
			ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id(kind.id()));
			EntityType.Builder<VehicleEntity> builder = EntityType.Builder.<VehicleEntity>of((type, level) -> new VehicleEntity(type, level, kind),
					MobCategory.MISC).noLootTable().sized(kind.width(), kind.height()).clientTrackingRange(10);
			TYPES.put(kind, Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key)));
		}
	}

	/** The tow truck of the road assistance (see Soccorso). */
	public static final EntityType<CarroAttrezziEntity> CARRO_ATTREZZI = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("carro_attrezzi"),
			EntityType.Builder.<CarroAttrezziEntity>of(CarroAttrezziEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(2.2f, 2.4f)
					.clientTrackingRange(10).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("carro_attrezzi"))));

	/** The garbage truck of the collection (see the Rifiuti of civic). */
	public static final EntityType<CompattatoreEntity> COMPATTATORE = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("compattatore"),
			EntityType.Builder.<CompattatoreEntity>of(CompattatoreEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(2.2f, 2.8f)
					.clientTrackingRange(10).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("compattatore"))));
	/** Cars taken back by whoever lent them (the car hire of the terminal, phase 19 [UL-31]): they go when they are next about. */
	public static final java.util.Set<java.util.UUID> RECALLED = java.util.concurrent.ConcurrentHashMap.newKeySet();
	/** What firms and comuni have lent for a shift that is under way: a vehicle of theirs that is not here any more goes back by itself. */
	static final java.util.Set<java.util.UUID> IN_SERVIZIO = java.util.concurrent.ConcurrentHashMap.newKeySet();

	/** Lends a vehicle to a player for a shift: it is theirs to drive and nobody else's, and never theirs to keep. To be called before it is put in the world, and again after a restart by who saves the shift. */
	public static void affida(VehicleEntity v, java.util.UUID chi) {
		v.setOwner(chi);
		v.setDitta(true);
		IN_SERVIZIO.add(v.getUUID());
	}

	/** The shift goes on after a restart: its vehicle is still lent. */
	public static void ancora(java.util.UUID vehicle) {
		IN_SERVIZIO.add(vehicle);
	}

	/** The shift is over: the vehicle goes back as soon as it is about, wherever it was left. */
	public static void ritira(java.util.UUID vehicle) {
		IN_SERVIZIO.remove(vehicle);
		RECALLED.add(vehicle);
	}
	/** The can of five litres of petrol from the pump (phase 19 [UL-21]). */
	public static final Item TANICA_BENZINA = TrapaniItems.register("tanica_benzina", Item::new, new Item.Properties().stacksTo(4));
	/** The filling stations whose pumps are already in place (see Distributori). */
	static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<java.util.List<Long>> DISTRIBUTORI = it.trapanimafia.core.Era.luogo(net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(
			TrapaniIds.id("distributori_a_terra"), b -> b.persistent(Distributori.PLACED)));
	/** The water tanker of the Protezione civile (phase 19 [UL-7]). */
	public static final EntityType<AutobotteEntity> AUTOBOTTE = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("autobotte"),
			EntityType.Builder.<AutobotteEntity>of(AutobotteEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(2.2f, 2.8f)
					.clientTrackingRange(10).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("autobotte"))));
	/** The street sweeper of the cleaning at dawn (phase 19 [UL-34]). */
	public static final EntityType<SpazzatriceEntity> SPAZZATRICE = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("spazzatrice"),
			EntityType.Builder.<SpazzatriceEntity>of(SpazzatriceEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(1.4f, 1.8f)
					.clientTrackingRange(10).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("spazzatrice"))));
	/** The truck of the electricians of the public lighting (phase 19 [UL-33]). */
	public static final EntityType<CestelloEntity> CESTELLO = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("cestello"),
			EntityType.Builder.<CestelloEntity>of(CestelloEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(2.2f, 2.8f)
					.clientTrackingRange(10).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("cestello"))));

	/**
	 * Tows a vehicle of a player to the municipal pound for a reason of the town (the cleaning of the street, phase 19 [UL-34]): its owner hears it from
	 * the Polizia Municipale with the message of that reason and pays the removal at the pound. False when the pound is not known.
	 */
	public static boolean tow(VehicleEntity v, String street, String messageKey) {
		return Rimozione.tow(v, street, messageKey);
	}

	public static EntityType<VehicleEntity> type(VehicleType kind) {
		return TYPES.get(kind);
	}

	public static Item key(VehicleType kind) {
		return KEYS.get(kind);
	}

	@Override
	public void onInitialize() {
		Distributori.register();
		Autoscuola.register();
		Incidenti.register();
		Bici.register();
		// the checkpoint and the helmet (phase 16): they look at who drives, so they live with the vehicles
		PostoDiBlocco.register();
		Casco.register();
		Monopattini.register();
		Rimozione.register();
		Registro.register();
		it.trapanimafia.residents.entity.CittadinoEntity.semaforo = Pedoni::fermo;
		Clacson.register();
		Radio.register();
		Scansati.register();
		Danni.register();
		for (VehicleType kind : VehicleType.values()) {
			FabricDefaultAttributeRegistry.register(TYPES.get(kind), VehicleEntity.attributes());
			if (kind.ownable()) {
				KEYS.put(kind, TrapaniItems.register("chiavi_" + kind.id(), p -> new VehicleKeyItem(p, kind), new Item.Properties().stacksTo(1)));
			}
		}
		it.trapanimafia.world.Preparativi.aggiungi("parcheggi", city -> it.trapanimafia.world.signals.Parcheggi.of(city.data(), city.index()));
		Riparo.mondo(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL) {
				TrafficDirector.get().tick(level);
				TaxiService.tick(level);
				LineBuses.get().tick(level);
				Soccorso.tick(level);
				Danni.tick(level);
				Precedenza.tick(level);
				if (level.getGameTime() % 20 == 13) {
					TrafficLights.tick(level);
				}
				if (level.getGameTime() % 40 == 31) {
					ParkedCars.get().tick(level);
				}
				if (level.getGameTime() % 40 == 5) {
					Soste.tick(level);
				}
				if (level.getGameTime() % 20 == 9) {
					for (net.minecraft.server.level.ServerPlayer p : level.players()) {
						if (TaxiService.phase(p.getUUID()) != null) {
							sendTaxiView(p);
						}
					}
				}
			}
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
			TrafficDirector.get().clear();
			ParkedCars.get().clear();
			Soste.clear();
			Precedenza.clear();
			TaxiService.clear();
			TrafficLights.clear();
			LineBuses.get().clear();
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			IN_SERVIZIO.clear();
			RECALLED.clear();
		});
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> TaxiService.forget(handler.player.getUUID()));
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay().register(TaxiPayloads.Request.TYPE, TaxiPayloads.Request.CODEC);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(TaxiPayloads.View.TYPE, TaxiPayloads.View.CODEC);
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(TaxiPayloads.Request.TYPE, (payload, context) -> {
			net.minecraft.server.level.ServerPlayer p = context.player();
			switch (payload.action()) {
				case "chiama" -> TaxiService.call(p, payload.id());
				case "annulla" -> TaxiService.cancel(p);
				default -> {
				}
			}
			sendTaxiView(p);
		});
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("veicolo").requires(TrapaniCommands.ADMIN)
				.then(Commands.argument("tipo", StringArgument.word()).executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					String id = StringArgument.getString(c, "tipo").toUpperCase(Locale.ROOT);
					VehicleType kind;
					try {
						kind = VehicleType.valueOf(id);
					} catch (IllegalArgumentException e) {
						c.getSource().sendFailure(Component.translatable("trapani_mafia.vehicle.unknown"));
						return 0;
					}
					if (!kind.ownable()) {
						c.getSource().sendFailure(Component.translatable("trapani_mafia.vehicle.unknown"));
						return 0;
					}
					p.getInventory().add(new ItemStack(KEYS.get(kind)));
					c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.vehicle.given", Component.translatable(kind.nameKey())), true);
					return 1;
				}))));
	}

	/** What the "Taxi" app shows to a player. */
	public static void sendTaxiView(net.minecraft.server.level.ServerPlayer p) {
		java.util.UUID id = p.getUUID();
		TaxiService.Phase phase = TaxiService.phase(id);
		TaxiService.Destination d = TaxiService.destinationOf(id);
		VehicleEntity taxi = TaxiService.taxiOf(id);
		java.util.List<TaxiPayloads.Option> options = new java.util.ArrayList<>();
		for (TaxiService.Destination dest : TaxiService.destinations(p)) {
			options.add(new TaxiPayloads.Option(dest.id(), dest.label(), TaxiService.estimate(p.getX(), p.getZ(), dest)));
		}
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new TaxiPayloads.View(
				phase == null ? "none" : phase.name().toLowerCase(java.util.Locale.ROOT), d == null ? "" : d.label(),
				TaxiService.meter(id), phase == TaxiService.Phase.CODA ? TaxiService.inCoda(id, p.level().getGameTime()) + 1 : taxi == null ? 0 : (int) Math.round(taxi.distanceTo(p)), options));
	}
}
