package it.trapanimafia.forze;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** A go at the simulator (phase 28 [FA-49]): the machine is on one's own screen, the same rings as those of the first flight; it tells here how many one has gone through. Server thread. */
final class AlSimulatore extends Lavoro {
	/** Its first block at the training ground, right of the gate and inward: a cabin two by two. */
	static final int U = 15, V = 44;
	/** No round is shorter than this, in ticks: who says so has not flown it. */
	static final int MINIMO = 600;
	private static final int MASSIMO = 5_000;

	private int porte = -1;
	private boolean aperto;

	AlSimulatore(ServerPlayer who) {
		super(who, Terrequiete.x(U, V), Terrequiete.z(U, V), 40);
		dice(who, ChatFormatting.GRAY, "simulatore");
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Mira.Simula.TYPE, Mira.Simula.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Mira.Simulato.TYPE, Mira.Simulato.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Mira.Simulato.TYPE, (r, context) -> {
			if (InCorso.di(context.player()) instanceof AlSimulatore s && s.aperto && r.ticks() >= MINIMO && r.porte() >= 0) {
				s.porte = Math.min(r.porte(), Porte.di("primo").porte().size());
			}
		});
	}

	/** Somebody gets in: for their step, or, having passed it, only to play. */
	static void entra(ServerPlayer p, boolean passed) {
		if (InCorso.di(p) instanceof AlSimulatore s) {
			s.aperto = true;
		} else if (!passed) {
			p.sendOverlayMessage(Component.translatable(PaginaCorso.K + "simulatore_chiedi"));
			return;
		}
		if (ServerPlayNetworking.canSend(p, Mira.Simula.TYPE)) {
			ServerPlayNetworking.send(p, Mira.Simula.ORA);
		}
	}

	@Override
	int punti() {
		return Math.max(0, porte);
	}

	@Override
	int tick(ServerLevel city, long now) {
		if (lontano() || now - da > MASSIMO) {
			return -2;
		}
		if (porte >= 0) {
			int all = Porte.di("primo").porte().size();
			dice(chi, ChatFormatting.WHITE, "simulatore.fine", porte, all);
			return porte >= all - 1 ? 2 : porte >= all / 2 ? 1 : 0;
		}
		if (now % 20 == 0 && !aperto) {
			chi.sendOverlayMessage(Component.translatable(K + "simulatore.vai"));
		}
		return -1;
	}
}
