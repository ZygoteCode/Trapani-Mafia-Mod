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

	static {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("cabina_funivia"));
		CABINA = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<CabinaEntity>of(CabinaEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune()
				.sized(1.9f, 2.3f).clientTrackingRange(10).noUpdateInterval().build(key));
	}

	/** The cabins one can get into now, by their ride. */
	private static final Map<Long, CabinaEntity> OPEN = new HashMap<>();

	@Override
	public void onInitialize() {
		Biglietteria.ticket = TrapaniItems.register("biglietto_funivia", Item::new, new Item.Properties().stacksTo(16));
		Biglietteria.register();
		// the newspaper of the town knows when the cableway does not run, and when it opens again
		it.trapanimafia.phone.NewsDesk.addSpecial(day -> {
			Funivia.Stato shut = Funivia.shut(day);
			return shut == Funivia.Stato.VENTO ? "trapani_mafia.news.special.funivia_vento" : shut == Funivia.Stato.MANUTENZIONE ? "trapani_mafia.news.special.funivia_lavori"
					: Funivia.shut(day - 1) == Funivia.Stato.MANUTENZIONE ? "trapani_mafia.news.special.funivia_riapre" : null;
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 5 == 2) {
				cabins(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> OPEN.clear());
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
