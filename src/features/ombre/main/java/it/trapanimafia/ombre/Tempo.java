package it.trapanimafia.ombre;

import it.trapanimafia.ombre.Messaggi.Guarda;
import it.trapanimafia.ombre.Messaggi.Posa;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The app «Tempo» (phase 30 [DD-43]): how long one has looked at the telephone, how much of it was for fun; a word after three hours, the telephone put away by itself after five. There at every level. Server thread. */
final class Tempo {
	static final String T = "trapani_mafia.ombre.tempo.";
	/** The most one message may say, in ticks; what it takes to have walked, in blocks. */
	private static final int AL_MASSIMO = 120;
	private static final double PASSI = 8;
	/** When each has last said something, where they were; whether the telephone is in their hand. */
	private static final Map<UUID, Long> DETTO = new HashMap<>();
	private static final Map<UUID, double[]> ERA = new HashMap<>();

	private Tempo() {
	}

	static void clear() {
		DETTO.clear();
		ERA.clear();
	}

	static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Guarda.TYPE, (q, context) -> guarda(context.player(), q.app(), q.ticks()));
		Pagine.app("tempo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaTempo.di(Taccuino.sguardo(p).giorno(Ombre.giorno(p)), p.level().getGameTime(), (int) Math.floorMod(Ombre.giorno(p) + p.getUUID().hashCode(), 6L));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("posa")) {
					Taccuino.salva(p, Taccuino.sguardo(p).giorno(Ombre.giorno(p)).posa(p.level().getGameTime()));
					p.sendOverlayMessage(Component.translatable(T + "posato").withStyle(ChatFormatting.GOLD));
					if (ServerPlayNetworking.canSend(p, Posa.TYPE)) {
						ServerPlayNetworking.send(p, new Posa());
					}
				}
			}
		});
	}

	/** The screen says what it has been showing. It cannot say more than the time there has been. */
	private static void guarda(ServerPlayer p, String app, int ticks) {
		long now = p.level().getGameTime(), since = now - DETTO.getOrDefault(p.getUUID(), now - AL_MASSIMO);
		int much = (int) Math.clamp(Math.min(ticks, since + 10), 0L, (long) AL_MASSIMO);
		DETTO.put(p.getUUID(), now);
		if (app.length() > 32 || much == 0) {
			return;
		}
		Sguardo before = Taccuino.sguardo(p), after = before.guarda(app, much, now, Ombre.giorno(p));
		Taccuino.salva(p, after);
		if (before.posato() > now && after.posato() == 0) {
			p.sendOverlayMessage(Component.translatable(T + "rotto", Sguardo.minuti((int) (Sguardo.UN_ORA - (before.posato() - now)))).withStyle(ChatFormatting.GRAY));
		}
		if (after.basta(before)) {
			p.causeFoodExhaustion(4);
			p.sendSystemMessage(Component.translatable(T + "basta").withStyle(ChatFormatting.YELLOW));
			if (ServerPlayNetworking.canSend(p, Posa.TYPE)) {
				ServerPlayNetworking.send(p, new Posa());
			}
		} else if (after.avvisa(before)) {
			p.sendOverlayMessage(Component.translatable(T + "avviso." + Math.floorMod(Ombre.giorno(p), 3L)).withStyle(ChatFormatting.YELLOW));
		}
	}

	/** Every five seconds: whoever has it in their pocket gets better, sooner on foot. */
	static void tick(ServerPlayer p, long day) {
		long now = p.level().getGameTime();
		double[] was = ERA.put(p.getUUID(), new double[] {p.getX(), p.getZ()});
		if (now - DETTO.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) <= AL_MASSIMO) {
			return; // it is in their hand
		}
		Sguardo s = Taccuino.sguardo(p);
		if (s.giorno() < 0 && s.posato() == 0) {
			return; // one who has never looked
		}
		Sguardo next = s.passa(100, was != null && p.getVehicle() == null && Math.hypot(p.getX() - was[0], p.getZ() - was[1]) > PASSI, now, day);
		if (!next.equals(s)) {
			Taccuino.salva(p, next);
		}
		if (next.riuscite() > s.riuscite()) {
			p.sendSystemMessage(Component.translatable(T + "riuscita." + Math.floorMod(next.riuscite() - 1, 3)).withStyle(ChatFormatting.GREEN));
			Ombre.salva(p, Ombre.di(p).aiuta(3, 0));
		}
	}
}
