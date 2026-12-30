package it.trapanimafia.economy;

import it.trapanimafia.core.TrapaniConfig;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server-authoritative money operations. Every method runs on the server thread, checks balances before
 * changing anything and records a ledger entry with a reason: amounts sent by clients are never trusted.
 */
public final class EconomyService {
	private EconomyService() {
	}

	/** Who wants to know of every payment, with its reason: the books of the farms (phase 25 [IT-43]). Cents below zero have gone out. */
	@FunctionalInterface
	public interface Contabile {
		void segna(ServerPlayer player, long cents, String reason);
	}

	public static final java.util.List<Contabile> CONTABILI = new java.util.concurrent.CopyOnWriteArrayList<>();

	public static Wallet wallet(ServerPlayer player) {
		Wallet w = player.getAttached(EconomyFeature.WALLET);
		if (w == null || !w.initialized()) {
			TrapaniConfig.Economy cfg = TrapaniConfig.get().economy;
			w = new Wallet(cfg.startingCashCents, cfg.startingBankCents, java.util.List.of(), java.util.List.of(), 1, true);
			w = w.with(w.cash(), w.bank(), tx(player, w, w.cash() + w.bank(), "bank", "trapani_mafia.ledger.opening", ""));
			player.setAttached(EconomyFeature.WALLET, w);
		}
		return w;
	}

	private static Wallet.Transaction tx(ServerPlayer p, Wallet w, long amount, String account, String reason, String counterparty) {
		return new Wallet.Transaction(w.nextId(), p.level().getGameTime(), System.currentTimeMillis(), amount, account, reason, counterparty);
	}

	/** Pays with cash first, then card (bank) for the remainder. @return false (nothing changed) when funds are short */
	public static boolean pay(ServerPlayer player, long cents, String reason, String counterparty) {
		if (cents <= 0) {
			return cents == 0;
		}
		Wallet w = wallet(player);
		if (w.total() < cents) {
			return false;
		}
		long fromCash = Math.min(w.cash(), cents);
		long fromBank = cents - fromCash;
		Wallet next = w;
		if (fromCash > 0) {
			next = next.with(next.cash() - fromCash, next.bank(), tx(player, next, -fromCash, "cash", reason, counterparty));
		}
		if (fromBank > 0) {
			next = next.with(next.cash(), next.bank() - fromBank, tx(player, next, -fromBank, "bank", reason, counterparty));
		}
		player.setAttached(EconomyFeature.WALLET, next);
		CONTABILI.forEach(c -> c.segna(player, -cents, reason));
		return true;
	}

	/** Something that has to be given back, like a deposit: what there is at once, the rest as soon as there is some. @return what is still owed */
	public static long owe(ServerPlayer player, long cents, String reason, String counterparty) {
		return cents <= 0 ? 0 : Debiti.deve(player, cents, reason, counterparty);
	}

	public static void earn(ServerPlayer player, long cents, boolean toBank, String reason, String counterparty) {
		if (cents <= 0) {
			return;
		}
		Wallet w = wallet(player);
		Wallet next = toBank ? w.with(w.cash(), w.bank() + cents, tx(player, w, cents, "bank", reason, counterparty))
				: w.with(w.cash() + cents, w.bank(), tx(player, w, cents, "cash", reason, counterparty));
		player.setAttached(EconomyFeature.WALLET, next);
	}

	/** Moves money between cash and bank (ATM / counter). */
	public static boolean move(ServerPlayer player, long cents, boolean toBank) {
		Wallet w = wallet(player);
		if (cents <= 0 || (toBank ? w.cash() : w.bank()) < cents) {
			return false;
		}
		Wallet next = toBank
				? w.with(w.cash() - cents, w.bank() + cents, tx(player, w, cents, "bank", "trapani_mafia.ledger.deposit", ""))
				: w.with(w.cash() + cents, w.bank() - cents, tx(player, w, cents, "cash", "trapani_mafia.ledger.withdrawal", ""));
		player.setAttached(EconomyFeature.WALLET, next);
		return true;
	}

	/**
	 * Idempotency guard for rewards: returns true only the first time a key is claimed by this player.
	 * Call it right before paying a reward.
	 */
	public static boolean claimOnce(ServerPlayer player, String key) {
		Wallet w = wallet(player);
		if (w.claims().contains(key)) {
			return false;
		}
		player.setAttached(EconomyFeature.WALLET, w.claim(key));
		return true;
	}

	/** Player-to-player cash transfer, both sides recorded. */
	public static boolean transfer(ServerPlayer from, ServerPlayer to, long cents, String reason) {
		if (from == to || cents <= 0 || wallet(from).cash() < cents) {
			return false;
		}
		Wallet a = wallet(from);
		from.setAttached(EconomyFeature.WALLET, a.with(a.cash() - cents, a.bank(), tx(from, a, -cents, "cash", reason, to.getGameProfile().name())));
		Wallet b = wallet(to);
		to.setAttached(EconomyFeature.WALLET, b.with(b.cash() + cents, b.bank(), tx(to, b, cents, "cash", reason, from.getGameProfile().name())));
		return true;
	}
}
