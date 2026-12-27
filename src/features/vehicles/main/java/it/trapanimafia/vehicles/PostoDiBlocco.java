package it.trapanimafia.vehicles;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The checkpoint (phase 16 [NC-76]): two evenings a week two carabinieri stand on a road into the town with the paddle. Whoever drives past is stopped:
 * licence and registration, a look, «buonasera»; whoever is wanted does not go any further.
 */
public final class PostoDiBlocco {
	static final double FROM = 21, TO = 24, STOP = 7;
	static final String[] ROADS = {"Via Giovanbattista Fardella", "Viale Regina Margherita"};

	/** What else they look at when licence and registration are in order: what is in the boot (phase 29 [AR-19]). The first that has something to say has said it. */
	public interface Controllo {
		boolean guarda(ServerPlayer p, VehicleEntity car, String street);
	}

	public static final List<Controllo> ALTRI = new java.util.concurrent.CopyOnWriteArrayList<>();
	private static final Map<UUID, Long> CHECKED = new HashMap<>();
	private static List<UUID> officers = List.of();
	private static Object officersOf;

	private PostoDiBlocco() {
	}

	static void register() {
		Programme.register(PostoDiBlocco::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 13) {
				tick(server);
			}
		});
	}

	/** Whether there is a checkpoint on an evening: Tuesday and Saturday; and on the night on which a year begins, until four (phase 31 [CB-43]). */
	public static boolean on(long day, double hour) {
		int w = CityCalendar.weekday(day);
		if (it.trapanimafia.core.SanSilvestro.vigilia(day) && hour >= FROM || it.trapanimafia.core.SanSilvestro.primeOre(day) && hour < 4) {
			return true;
		}
		return (w == 1 || w == 5) && hour >= FROM && hour < TO;
	}

	/** Where it stands that evening: one road or the other, a few blocks along it. */
	public static int[] where(long day) {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? null : city.streetMidpoint(ROADS[(int) Math.floorMod(day / 7, (long) ROADS.length)]);
	}

	private static synchronized List<UUID> officers() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		if (officersOf != census) {
			officersOf = census;
			officers = census.residents().stream().filter(r -> r.alive && r.profession() == Profession.CARABINIERE)
					.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xB10CC0L))).limit(2).map(Resident::id).toList();
		}
		return officers;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		int i = officers().indexOf(r.id());
		if (i < 0 || !on(day, hour)) {
			return null;
		}
		int[] at = where(day);
		return at == null ? null : new Programme.Duty(Activity.WORK, at[0] + (i == 0 ? -2 : 2), at[1]);
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (!on(day, CityCalendar.hour(clock))) {
			return;
		}
		int[] at = where(day);
		if (at == null) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (!(p.getVehicle() instanceof VehicleEntity) || Math.hypot(p.getX() - at[0], p.getZ() - at[1]) > STOP
					|| CHECKED.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
				continue;
			}
			CHECKED.put(p.getUUID(), day);
			if (it.trapanimafia.justice.JusticeService.heat(p) > 0) {
				p.stopRiding();
				p.sendSystemMessage(Component.translatable("trapani_mafia.posto_blocco.fermato").withStyle(ChatFormatting.RED));
				it.trapanimafia.justice.JusticeService.arrest(p, Component.translatable("trapani_mafia.posto_blocco.carabinieri"), false);
				it.trapanimafia.dialogue.Voci.nasce("trapani_mafia.voce.posto_blocco", at[0], at[1], day, it.trapanimafia.dialogue.Voci.street(at[0], at[1]));
			} else if (p.getVehicle() instanceof VehicleEntity v && v.getControllingPassenger() == p && p.getUUID().equals(v.owner()) && !Autoscuola.licensed(p, v.kind())) {
				// licence and registration: without the licence, the ticket and the vehicle held (phase 19 [UL-22])
				Autoscuola.caught(p, v, ROADS[(int) Math.floorMod(day / 7, (long) ROADS.length)]);
			} else if (ALTRI.stream().noneMatch(o -> o.guarda(p, (VehicleEntity) p.getVehicle(), ROADS[(int) Math.floorMod(day / 7, (long) ROADS.length)]))) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.posto_blocco.controllo").withStyle(ChatFormatting.AQUA));
			}
		}
	}
}
