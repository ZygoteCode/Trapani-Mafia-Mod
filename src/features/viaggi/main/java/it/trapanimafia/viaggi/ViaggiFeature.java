package it.trapanimafia.viaggi;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.funivia.Funivia;
import it.trapanimafia.world.live.funivia.Linea;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.Map;

/**
 * The journeys one makes on what the town runs to its timetable (phase 9 [1, 2, 16, 18]): the cableway of Erice first. The last of the features: a ticket is paid
 * with the money of the economy and sold by a machine of the furniture.
 */
public final class ViaggiFeature implements ModInitializer {
	public static final EntityType<CabinaEntity> CABINA;
	public static final EntityType<AliscafoEntity> ALISCAFO;
	public static final EntityType<TrenoEntity> TRENO;

	static {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("cabina_funivia"));
		CABINA = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<CabinaEntity>of(CabinaEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune()
				.sized(1.9f, 2.3f).clientTrackingRange(10).noUpdateInterval().build(key));
		ResourceKey<EntityType<?>> deck = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("ponte_aliscafo"));
		ALISCAFO = Registry.register(BuiltInRegistries.ENTITY_TYPE, deck, EntityType.Builder.<AliscafoEntity>of(AliscafoEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune()
				.sized(4f, 1f).clientTrackingRange(12).noUpdateInterval().build(deck));
		ResourceKey<EntityType<?>> train = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("carrozza_treno"));
		TRENO = Registry.register(BuiltInRegistries.ENTITY_TYPE, train, EntityType.Builder.<TrenoEntity>of(TrenoEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune()
				.sized(3f, 2f).clientTrackingRange(12).noUpdateInterval().build(train));
	}

	/** The cabins one can get into now, by their ride; the hydrofoils, by their trip. */
	private static final Map<Long, CabinaEntity> OPEN = new HashMap<>();
	private static final Map<Long, AliscafoEntity> DECKS = new HashMap<>();
	private static final Map<Long, TrenoEntity> CARS = new HashMap<>();

	@Override
	public void onInitialize() {
		// the taxi that takes one to another town, or home from one: the way is told as for the coaches (phase 20 [PV-10])
		it.trapanimafia.vehicles.TaxiService.viaggio = (p, town, minutes, cents) -> {
			int now = (int) Math.round(it.trapanimafia.core.CityCalendar.hour(p.level().getOverworldClockTime()) * 60);
			it.trapanimafia.core.provincia.Comuni.Profilo here = it.trapanimafia.core.provincia.Comuni.at(p.getX(), p.getZ());
			Gite.parte(p, new Rotte.Corsa(here == null ? Rotte.TRAPANI : here.id(), town, it.trapanimafia.core.provincia.Fermate.Mezzo.CORRIERA, "", now, now + minutes, cents), 0);
		};
		for (Biglietteria.Linea line : Biglietteria.Linea.values()) {
			Biglietteria.TICKETS.put(line, TrapaniItems.register(line.item, Item::new, new Item.Properties().stacksTo(16)));
		}
		for (String island : Gite.ISLANDS) {
			TrapaniItems.register("cartolina_" + island, Item::new, new Item.Properties().stacksTo(16));
		}
		TrapaniItems.register("cartolina_" + Gite.MARSALA, Item::new, new Item.Properties().stacksTo(16));
		for (String near : java.util.List.of("erice", "valderice", "paceco", "misiliscemi")) {
			TrapaniItems.register("cartolina_" + near, Item::new, new Item.Properties().stacksTo(16));
		}
		for (String feast : Feste.PLACES) {
			TrapaniItems.register("cartolina_" + feast, Item::new, new Item.Properties().stacksTo(16));
		}
		Feste.register();
		Provincia.register();
		for (String comune : Provincia.TRIPS.keySet()) {
			TrapaniItems.register("cartolina_" + comune, Item::new, new Item.Properties().stacksTo(16));
		}
		Biglietteria.register();
		Gite.register();
		CorriereInPaese.register();
		// the newspaper of the town knows when the cableway does not run, and when it opens again
		it.trapanimafia.phone.NewsDesk.addSpecial(day -> {
			Funivia.Stato shut = Funivia.shut(day);
			return shut == Funivia.Stato.VENTO ? "trapani_mafia.news.special.funivia_vento" : shut == Funivia.Stato.MANUTENZIONE ? "trapani_mafia.news.special.funivia_lavori"
					: Funivia.shut(day - 1) == Funivia.Stato.MANUTENZIONE ? "trapani_mafia.news.special.funivia_riapre" : null;
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 5 == 2) {
				cabins(level);
				hydrofoils(level);
				trains(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			OPEN.clear();
			DECKS.clear();
			CARS.clear();
			Gite.clear();
		});
	}

	/** Puts the front car of a train that stands at a platform, when a player is near it. */
	private static void trains(ServerLevel level) {
		CARS.values().removeIf(TrenoEntity::isRemoved);
		double clock = level.getOverworldClockTime();
		for (it.trapanimafia.world.live.treno.Treni.Treno t : it.trapanimafia.world.live.treno.Treni.at(clock)) {
			if (!it.trapanimafia.world.live.treno.Treni.standing(t) || CARS.containsKey(t.run())) {
				continue;
			}
			double[] c = t.car(0);
			if (level.getNearestPlayer(c[0], c[1], c[2], 48, false) == null) {
				continue;
			}
			TrenoEntity car = new TrenoEntity(TRENO, level);
			car.setRun(t.run());
			car.setPos(c[0], c[1] + 1.125, c[2]);
			car.setYRot((float) c[3]);
			if (level.addFreshEntity(car)) {
				CARS.put(t.run(), car);
			}
		}
	}

	/** Puts the deck of a hydrofoil that lies at its berth, when a player is near the piers. */
	private static void hydrofoils(ServerLevel level) {
		DECKS.values().removeIf(AliscafoEntity::isRemoved);
		double clock = level.getOverworldClockTime();
		long day = it.trapanimafia.core.CityCalendar.day((long) clock);
		java.util.List<it.trapanimafia.world.live.mare.Viaggio> all = it.trapanimafia.world.live.mare.Navigazione.hydrofoils(day);
		for (int k = 0; k < all.size(); k++) {
			it.trapanimafia.world.live.mare.Viaggio v = all.get(k);
			long trip = day * 16 + k;
			if (!AliscafoEntity.boarding(v, clock) || DECKS.containsKey(trip) || level.getNearestPlayer(v.berth.x(), AliscafoEntity.WATER, v.berth.z(), 50, false) == null) {
				continue;
			}
			AliscafoEntity deck = new AliscafoEntity(ALISCAFO, level);
			deck.setTrip(trip);
			it.trapanimafia.world.live.mare.Viaggio.Stato s = v.at(clock);
			deck.setPos(s.x(), AliscafoEntity.deck(s), s.z());
			deck.setYRot(s.yaw());
			if (level.addFreshEntity(deck)) {
				DECKS.put(trip, deck);
			}
		}
	}

	/** Puts a cabin one can get into at every platform where a cabin waits and a player is near it; the others are only drawn. */
	private static void cabins(ServerLevel level) {
		OPEN.values().removeIf(CabinaEntity::isRemoved);
		boolean near = false;
		for (ServerPlayer p : level.players()) {
			near |= Math.hypot(p.getX() - Linea.VALLE_X, p.getZ() - Linea.VALLE_Z) < 60 || Math.hypot(p.getX() - Linea.MONTE_X, p.getZ() - Linea.MONTE_Z) < 60;
		}
		if (!near) {
			return;
		}
		double clock = level.getOverworldClockTime();
		for (Funivia.Cabina c : Funivia.at(clock)) {
			if (!CabinaEntity.open(c) || OPEN.containsKey(c.ride())) {
				continue;
			}
			Linea.Punto at = c.at();
			if (level.getNearestPlayer(at.x(), at.y(), at.z(), 48, false) == null) {
				continue;
			}
			CabinaEntity cabin = new CabinaEntity(CABINA, level);
			cabin.setRide(c.ride());
			cabin.setPos(at.x(), at.y(), at.z());
			cabin.setYRot(at.yaw());
			if (level.addFreshEntity(cabin)) {
				OPEN.put(c.ride(), cabin);
			}
		}
	}
}
