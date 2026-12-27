package it.trapanimafia.ombre;

import it.trapanimafia.investigation.CaseGenerator;
import it.trapanimafia.investigation.InvestigationCase;
import it.trapanimafia.investigation.InvestigationService;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * A case for who investigates (phase 30 [DD-39]): a container that is shorter inside than outside. One follows the papers, the money, a telephone call about fish on a day on which nobody had been fishing; at the end of it there is one of the
 * organisations of the game, as always, and no word on how it is done. It is work for the police and the newspaper; nobody who plays ever carries anything. Server thread.
 */
final class Traffico {
	/** Where the container is, on the quay. */
	private static final int X = 552, Z = 602;
	private static volatile boolean aperto;

	private Traffico() {
	}

	static void clear() {
		aperto = false;
	}

	static void register() {
		CaseGenerator.aggiungi(new CaseGenerator.Altro("traffico", () -> Regole.permesso(Cosa.CONTROLLI), seed -> new CaseGenerator.Scena("Banchina Isolella", X, Z)));
		SetUps.register((day, x0, z0, side) -> aperto && X >= x0 && X < x0 + side && Z >= z0 && Z < z0 + side
				? List.of(new SetUps.SetUp("traffico/container", X, Z, 0, 24, () -> new Pieces().add("container_aperto", X, CityTerrain.standY(X, Z), Z, 0).blocks()).vicino(4)) : List.of());
	}

	/** Every five seconds: whether somebody is on it. */
	static void tick(MinecraftServer server) {
		boolean now = false;
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			InvestigationCase c = InvestigationService.data(p).active().orElse(null);
			now |= c != null && c.kind().equals("traffico");
		}
		aperto = now;
	}
}
