package it.trapanimafia.vehicles;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The tow truck, the removal and the pound (phase 16 [NC-70]): a vehicle of a player left in the middle of a street for a whole day is towed to the
 * municipal pound; its owner hears it from the Polizia Municipale and gets it back by paying the removal at the pound, where it waits.
 */
public final class Rimozione {
	static final long FEE = 7_500;
	static final double ROAD = 2.5, MORNING = 6;

	/** Where each vehicle stood at the last morning check: x, z. */
	private static final Map<UUID, long[]> SEEN = new HashMap<>();
	/** The towed vehicles and the fee still to pay. */
	static final Map<UUID, Long> TOWED = new ConcurrentHashMap<>();
	private static long checked = Long.MIN_VALUE;

	private Rimozione() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 400 == 291) {
				tick(server);
			}
		});
	}

	/** Whether a parked vehicle is in the way: on the carriageway of a street. */
	static boolean inTheWay(double distanceFromStreet) {
		return distanceFromStreet <= ROAD;
	}

	private static double[] pound;
	private static Object poundOf;

	/** The municipal pound: the biggest car park of the town near the Borgo. */
	static synchronized double[] pound() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		if (poundOf != city.data()) {
			poundOf = city.data();
			Area best = null;
			double score = -1;
			for (Area a : city.data().areas()) {
				if (a.kind() != AreaKind.PARKING) {
					continue;
				}
				double[] c = a.shape().centroid();
				double d = Math.hypot(c[0] / 10 - 1000, c[1] / 10 + 100);
				double s = a.shape().areaSquareMetres() / (1 + d / 200);
				if (d < 2500 && s > score) {
					score = s;
					best = a;
				}
			}
			pound = best == null ? null : new double[] {best.shape().centroid()[0] / 10, best.shape().centroid()[1] / 10};
		}
		return pound;
	}

	/** Tows a vehicle to the pound for a reason of the town, its owner told with the message of that reason (street, fee). */
	public static boolean tow(VehicleEntity v, String street, String messageKey) {
		double[] at = pound();
		if (at == null || v.owner() == null || TOWED.containsKey(v.getUUID()) || v.isVehicle()) {
			return false;
		}
		ServerLevel city = (ServerLevel) v.level();
		v.teleportTo(at[0] + 0.5, CityTerrain.standY(at[0], at[1]), at[1] + 0.5);
		TOWED.put(v.getUUID(), FEE);
		Registro.dove(v, Registro.DEPOSITERIA);
		SEEN.remove(v.getUUID());
		ServerPlayer owner = city.getServer().getPlayerList().getPlayer(v.owner());
		if (owner != null) {
			PhoneService.notify(owner, Component.translatable("trapani_mafia.controparte.polizia_municipale"), "vigili", Component.translatable(messageKey, street, Money.format(FEE)));
		}
		return true;
	}

	/** The owner gets on a towed vehicle: they pay the removal first. @return true if they may go */
	static boolean release(VehicleEntity v, ServerPlayer p) {
		Long fee = TOWED.get(v.getUUID());
		if (fee == null) {
			return true;
		}
		if (!p.getUUID().equals(v.owner())) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.rimozione.sequestro").withStyle(ChatFormatting.GRAY));
			return false;
		}
		if (!EconomyService.pay(p, fee, "trapani_mafia.ledger.rimozione", "trapani_mafia.controparte.polizia_municipale")) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.rimozione.soldi", Money.format(fee)).withStyle(ChatFormatting.RED));
			return false;
		}
		TOWED.remove(v.getUUID());
		Registro.dove(v, Registro.STRADA);
		p.sendSystemMessage(Component.translatable("trapani_mafia.rimozione.ripreso", Money.format(fee)).withStyle(ChatFormatting.GREEN));
		return true;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		CityRepository.Loaded data = CityRepository.get();
		if (city == null || data == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (CityCalendar.hour(clock) < MORNING || checked == day) {
			return;
		}
		checked = day;
		double[] at = pound();
		Set<UUID> present = new java.util.HashSet<>();
		for (net.minecraft.world.entity.Entity e : city.getAllEntities()) {
			if (!(e instanceof VehicleEntity v) || v.owner() == null || v.isTaxi() || v.isVehicle() || TOWED.containsKey(v.getUUID())) {
				continue;
			}
			present.add(v.getUUID());
			long[] before = SEEN.put(v.getUUID(), new long[] {v.getBlockX(), v.getBlockZ()});
			CityLocator.StreetHit street = CityLocator.nearestStreet(data, v.getX(), v.getZ(), 6);
			if (at == null || before == null || before[0] != v.getBlockX() || before[1] != v.getBlockZ() || street == null || !inTheWay(street.distance())) {
				continue;
			}
			// a whole day in the middle of the street: to the pound
			double y = CityTerrain.standY(at[0], at[1]);
			v.teleportTo(at[0] + 0.5, y, at[1] + 0.5);
			TOWED.put(v.getUUID(), FEE);
			Registro.dove(v, Registro.DEPOSITERIA);
			SEEN.remove(v.getUUID());
			ServerPlayer owner = server.getPlayerList().getPlayer(v.owner());
			if (owner != null) {
				PhoneService.notify(owner, Component.translatable("trapani_mafia.controparte.polizia_municipale"), "vigili",
						Component.translatable("trapani_mafia.rimozione.avviso", street.name(), Money.format(FEE)));
			}
		}
		SEEN.keySet().retainAll(present);
	}
}
