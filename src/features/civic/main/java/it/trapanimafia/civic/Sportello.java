package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Numeri;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The anti-racket desk on the phone (phase 16 [NC-63]): who calls is not answered by a recorded voice. A volunteer of «Spalla a Spalla», a retired
 * shopkeeper of the association, walks to where the call came from; if the caller is by a shop that is not yet in the committee, they talk with the
 * shopkeeper together and the shop joins. A visit lasts an hour and a half of the game: who is no longer there is called back.
 */
final class Sportello {
	static final double WAIT = 1.5;
	static final int REACH = 600, SHOP = 20;

	/** A visit under way: who goes, to whom, where and until when. */
	record Visit(UUID volunteer, UUID caller, int x, int z, long day, double from, double until) {
	}

	private static final List<Visit> VISITS = new CopyOnWriteArrayList<>();

	private Sportello() {
	}

	static void register() {
		Numeri.CALLS.put(Numeri.ANTIRACKET, Sportello::call);
		Programme.register(Sportello::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 13 && !VISITS.isEmpty()) {
				tick(server);
			}
		});
	}

	/** Who may go: a retired person of the town, not too old to walk across it, not in any organisation. */
	static boolean volunteer(Resident r) {
		int age = r.identity().age();
		return r.alive && r.profession() == Profession.PENSIONATO && age >= 60 && age < 80 && r.faction.isEmpty();
	}

	private static String call(ServerPlayer p) {
		Census census = ResidentsFeature.census();
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		if (census == null || city == null || p.level() != city) {
			return "trapani_mafia.numeri.antiracket.lontano";
		}
		for (Visit v : VISITS) {
			if (v.caller().equals(p.getUUID())) {
				return "trapani_mafia.numeri.antiracket.gia";
			}
		}
		Resident best = null;
		double near = REACH;
		for (Resident r : census.residents()) {
			if (!volunteer(r) || busy(r.id())) {
				continue;
			}
			double d = Math.hypot(r.home().doorX() - p.getX(), r.home().doorZ() - p.getZ());
			if (d < near) {
				near = d;
				best = r;
			}
		}
		if (best == null) {
			return "trapani_mafia.numeri.antiracket.lontano";
		}
		long clock = city.getOverworldClockTime();
		double hour = CityCalendar.hour(clock);
		VISITS.add(new Visit(best.id(), p.getUUID(), p.getBlockX(), p.getBlockZ(), CityCalendar.day(clock), hour, Math.min(23.9, hour + WAIT)));
		return "trapani_mafia.numeri.antiracket.risposta";
	}

	private static boolean busy(UUID resident) {
		for (Visit v : VISITS) {
			if (v.volunteer().equals(resident)) {
				return true;
			}
		}
		return false;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		for (Visit v : VISITS) {
			if (v.volunteer().equals(r.id()) && v.day() == day && hour >= v.from() && hour < v.until()) {
				return new Programme.Duty(Activity.VISIT, v.x() + 1, v.z() + 1);
			}
		}
		return null;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Visit v : VISITS) {
			ServerPlayer caller = server.getPlayerList().getPlayer(v.caller());
			if (v.day() != day || hour >= v.until()) {
				VISITS.remove(v);
				if (caller != null) {
					caller.sendSystemMessage(Component.translatable("trapani_mafia.numeri.antiracket.mancato").withStyle(ChatFormatting.GRAY));
				}
				continue;
			}
			if (caller == null || caller.level() != city) {
				continue;
			}
			List<CittadinoEntity> there = city.getEntitiesOfClass(CittadinoEntity.class, new AABB(v.x() - 8, caller.getY() - 6, v.z() - 8, v.x() + 8, caller.getY() + 6, v.z() + 8),
					e -> v.volunteer().equals(e.residentId()));
			if (there.isEmpty() || there.getFirst().distanceTo(caller) > 8) {
				continue;
			}
			VISITS.remove(v);
			Resident who = ResidentsFeature.resident(v.volunteer());
			String name = who == null ? "" : who.fullName();
			caller.sendSystemMessage(Component.translatable("trapani_mafia.numeri.antiracket.arrivato", name).withStyle(ChatFormatting.GREEN));
			Long shop = nearShop(v.x(), v.z());
			if (shop != null && !Committee.member(shop) && Committee.join(server, shop)) {
				Resident keeper = Committee.staffedShops().get(shop);
				caller.sendSystemMessage(Component.translatable("trapani_mafia.numeri.antiracket.comitato", keeper == null ? "" : keeper.fullName()).withStyle(ChatFormatting.GOLD));
			}
		}
	}

	/** The staffed shop nearest to where the call came from, if one is close. */
	private static Long nearShop(int x, int z) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		Map<Long, Resident> staffed = Committee.staffedShops();
		Long best = null;
		double near = SHOP;
		for (Poi p : city.data().pois()) {
			if (!staffed.containsKey(p.osmRef())) {
				continue;
			}
			double d = Math.hypot(p.blockX() - x, p.blockZ() - z);
			if (d < near) {
				near = d;
				best = p.osmRef();
			}
		}
		return best;
	}
}
