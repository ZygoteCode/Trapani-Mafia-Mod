package it.trapanimafia.justice;

import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;

/**
 * The operations room with its team leader (phase 16 [NC-74]): every offence that witnesses report reaches the players who serve in the police, with the
 * street and the distance; the one of them with the best name with justice is the team leader on duty, and the room tells the others to wait for their
 * word before going in. Nobody is sent alone where the danger is greater.
 */
final class Centrale {
	static final int SERIOUS = 5;

	private Centrale() {
	}

	static void register() {
		TrapaniEvents.CRIME_COMMITTED.register(Centrale::onCrime);
	}

	/** Who serves in the police, online, sorted: the team leader first (the best reputation with justice). */
	static List<ServerPlayer> officers(List<ServerPlayer> players) {
		return players.stream().filter(p -> "forze_ordine".equals(FactionsFeature.profile(p).role()))
				.sorted(Comparator.comparingInt((ServerPlayer p) -> -FactionsFeature.profile(p).rep(Profile.JUSTICE)).thenComparing(p -> p.getUUID()))
				.toList();
	}

	private static void onCrime(ServerPlayer offender, String kind, int severity, BlockPos where, java.util.UUID victim) {
		if (where == null) {
			return;
		}
		List<ServerPlayer> team = officers(offender.level().getServer().getPlayerList().getPlayers()).stream().filter(p -> p != offender).toList();
		if (team.isEmpty()) {
			return;
		}
		String street = it.trapanimafia.dialogue.Voci.street(where.getX(), where.getZ());
		ServerPlayer leader = team.getFirst();
		for (ServerPlayer p : team) {
			int metres = (int) Math.round(Math.sqrt(p.distanceToSqr(where.getX() + 0.5, p.getY(), where.getZ() + 0.5)));
			Component text = p == leader
					? Component.translatable("trapani_mafia.centrale.caposquadra", Component.translatable("trapani_mafia.crime." + kind), street, metres, team.size() - 1)
					: Component.translatable(severity >= SERIOUS ? "trapani_mafia.centrale.aspetta" : "trapani_mafia.centrale.vai",
					Component.translatable("trapani_mafia.crime." + kind), street, metres, leader.getName());
			PhoneService.notify(p, Component.translatable("trapani_mafia.centrale.mittente"), "centrale", text);
		}
	}
}
