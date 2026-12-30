package it.trapanimafia.economy;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.phone.PhoneService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What somebody has to give back and has not got: it is taken as soon as there is some, and never more than there is. The deposit of a tenant is not a present. Server thread. */
final class Debiti {
	/** By player, reason and to whom, one below the other with a bar between them: how much is left, in cents. */
	private static final DelMondo<Map<String, Long>> LIBRO = new DelMondo<>("debiti", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());

	private Debiti() {
	}

	/** Pays what there is, writes down the rest. @return what is still owed */
	static long deve(ServerPlayer p, long cents, String reason, String to) {
		long left = cents - paga(p, cents, reason, to);
		if (left > 0) {
			MinecraftServer server = p.level().getServer();
			Map<String, Long> all = new HashMap<>(LIBRO.di(server));
			all.merge(p.getUUID() + "|" + reason + "|" + to, left, Long::sum);
			LIBRO.salva(server, Map.copyOf(all));
			PhoneService.notify(p, Component.translatable("trapani_mafia.phone.app.wallet"), "debito", Component.translatable("trapani_mafia.debito.sms", Money.format(left), nome(to)));
		}
		return left;
	}

	/** Takes what there is, up to so much. */
	private static long paga(ServerPlayer p, long cents, String reason, String to) {
		long now = parte(cents, EconomyService.wallet(p).total());
		return now > 0 && EconomyService.pay(p, now, reason, to) ? now : 0;
	}

	/** How much of a debt can be paid by who has so much. Pure. */
	static long parte(long owed, long has) {
		return Math.clamp(has, 0, Math.max(0, owed));
	}

	private static Component nome(String to) {
		return to.startsWith("trapani_mafia.") ? Component.translatable(to) : Component.literal(to);
	}

	/** One of the debts of a player, when there is something in the pocket. */
	static void riscuote(ServerPlayer p) {
		MinecraftServer server = p.level().getServer();
		for (Map.Entry<String, Long> e : List.copyOf(LIBRO.di(server).entrySet())) {
			String[] w = e.getKey().split("\\|", 3);
			if (w.length < 3 || !w[0].equals(p.getUUID().toString()) || EconomyService.wallet(p).total() <= 0) {
				continue;
			}
			long left = e.getValue() - paga(p, e.getValue(), w[1], w[2]);
			Map<String, Long> all = new HashMap<>(LIBRO.di(server));
			if (left <= 0) {
				all.remove(e.getKey());
			} else {
				all.put(e.getKey(), left);
			}
			LIBRO.salva(server, Map.copyOf(all));
			if (left <= 0) {
				PhoneService.notify(p, Component.translatable("trapani_mafia.phone.app.wallet"), "debito", Component.translatable("trapani_mafia.debito.saldato", nome(w[2])));
			}
		}
	}
}
