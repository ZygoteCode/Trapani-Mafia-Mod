package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Breakdowns in the town to have repaired (phase 16 [NC-52]): every morning a pipe breaks under a street of the centre and the water runs over the paving.
 * Whoever passes can report it to the Comune with a click: two workmen come within the hour and repair it; who reports earns the town's thanks.
 * Unreported, it is the night shift that mends it.
 */
final class Guasti {
	static final String[] STREETS = {"Via Torrearsa", "Corso Vittorio Emanuele", "Via Giuseppe Garibaldi", "Via Giovanbattista Fardella", "Via Ammiraglio Staiti",
			"Viale Regina Margherita", "Lungomare Dante Alighieri"};
	static final double FROM = 7, REPAIR = 1;
	static final int SEEN = 40, NEAR = 5;

	/** A leak: where, on which street, which day, whether reported and when it is mended. */
	static final class Guasto {
		final int x, z;
		final String street;
		final long day;
		volatile boolean reported;
		volatile double fixAt = 99;
		final Set<UUID> told = new HashSet<>();

		Guasto(int x, int z, String street, long day) {
			this.x = x;
			this.z = z;
			this.street = street;
			this.day = day;
		}
	}

	private static final List<Guasto> OPEN = new CopyOnWriteArrayList<>();
	private static long made = Long.MIN_VALUE;
	private static List<UUID> workmen = List.of();
	private static Object workmenOf;

	private Guasti() {
	}

	static void register() {
		Programme.register(Guasti::duty);
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("segnala").executes(c -> {
			report(c.getSource().getPlayerOrException());
			return 1;
		})));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 9) {
				tick(server);
			}
		});
	}

	/** Which street breaks on a day, and where along it: the same for that day. */
	static String street(long day, int k) {
		return STREETS[(int) Math.floorMod(CityHash.mix(day * 0x6A5B7L + k), (long) STREETS.length)];
	}

	private static synchronized List<UUID> workmen() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		if (workmenOf != census) {
			workmenOf = census;
			workmen = census.residents().stream().filter(r -> r.alive && r.profession() == Profession.OPERAIO && r.identity().age() < 60)
					.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0x0F1C1AL))).limit(4).map(Resident::id).toList();
		}
		return workmen;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		int i = workmen().indexOf(r.id());
		if (i < 0) {
			return null;
		}
		List<Guasto> reported = OPEN.stream().filter(g -> g.reported && g.day == day && hour < g.fixAt).toList();
		if (i / 2 >= reported.size()) {
			return null;
		}
		Guasto g = reported.get(i / 2);
		return new Programme.Duty(Activity.WORK, g.x + (i % 2 == 0 ? -1 : 1), g.z + 1);
	}

	private static void report(ServerPlayer p) {
		for (Guasto g : OPEN) {
			if (!g.reported && Math.hypot(p.getX() - g.x, p.getZ() - g.z) <= NEAR * 2) {
				g.reported = true;
				g.fixAt = CityCalendar.hour(p.level().getOverworldClockTime()) + REPAIR;
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
				p.sendSystemMessage(Component.translatable("trapani_mafia.guasti.segnalato", g.street).withStyle(ChatFormatting.GREEN));
				return;
			}
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.guasti.niente").withStyle(ChatFormatting.GRAY));
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		CityRepository.Loaded data = CityRepository.get();
		if (city == null || data == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		// last night's shift mended what nobody reported; this morning something else breaks
		OPEN.removeIf(g -> g.day != day);
		if (hour >= FROM && made != day) {
			made = day;
			for (int k = 0; k < 2; k++) {
				String name = street(day, k);
				int[] mid = data.streetMidpoint(name);
				if (mid != null) {
					long h = CityHash.mix(day * 31 + k);
					OPEN.add(new Guasto(mid[0] + (int) Math.floorMod(h, 21L) - 10, mid[1] + (int) Math.floorMod(h >>> 8, 7L) - 3, name, day));
				}
			}
		}
		for (Guasto g : OPEN) {
			if (g.reported && hour >= g.fixAt) {
				OPEN.remove(g);
				for (ServerPlayer p : city.players()) {
					if (Math.hypot(p.getX() - g.x, p.getZ() - g.z) <= SEEN) {
						p.sendSystemMessage(Component.translatable("trapani_mafia.guasti.riparato", g.street).withStyle(ChatFormatting.GRAY));
					}
				}
				continue;
			}
			boolean anyone = false;
			for (ServerPlayer p : city.players()) {
				double d = Math.hypot(p.getX() - g.x, p.getZ() - g.z);
				anyone |= d <= SEEN;
				if (!g.reported && d <= NEAR && g.told.add(p.getUUID())) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.guasti.vedi", g.street).withStyle(ChatFormatting.AQUA).append(" ")
							.append(Component.translatable("trapani_mafia.guasti.segnala").withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true)
									.withClickEvent(new ClickEvent.RunCommand("/trapani segnala")))));
				}
			}
			if (anyone) {
				double y = CityTerrain.standY(g.x, g.z) + 0.1;
				city.sendParticles(ParticleTypes.SPLASH, g.x + 0.5, y, g.z + 0.5, 12, 0.6, 0.05, 0.6, 0.2);
				city.sendParticles(ParticleTypes.FALLING_WATER, g.x + 0.5, y + 0.6, g.z + 0.5, 4, 0.3, 0.2, 0.3, 0);
			}
		}
	}
}
