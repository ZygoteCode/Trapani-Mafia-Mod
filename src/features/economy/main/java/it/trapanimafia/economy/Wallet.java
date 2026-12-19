package it.trapanimafia.economy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * A player's money: cash in the pocket, bank account, ledger of every movement with its reason, and the
 * one-time reward keys already claimed (anti double-claim). Immutable: every change produces a new wallet,
 * which is stored with {@code setAttached} (saved, copied on death, synced to its owner only).
 */
public record Wallet(long cash, long bank, List<Transaction> ledger, List<String> claims, long nextId, boolean initialized) {
	public static final int MAX_LEDGER = 200;
	public static final int MAX_CLAIMS = 4000;
	public static final Wallet EMPTY = new Wallet(0, 0, List.of(), List.of(), 1, false);

	/**
	 * One movement. {@code amount} is signed (negative = money out); {@code account} is "cash" or "bank".
	 */
	public record Transaction(long id, long gameTime, long epochMillis, long amount, String account, String reason,
							  String counterparty) {
		public static final Codec<Transaction> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("id").forGetter(Transaction::id),
				Codec.LONG.fieldOf("game_time").forGetter(Transaction::gameTime),
				Codec.LONG.fieldOf("time").forGetter(Transaction::epochMillis),
				Codec.LONG.fieldOf("amount").forGetter(Transaction::amount),
				Codec.STRING.fieldOf("account").forGetter(Transaction::account),
				Codec.STRING.fieldOf("reason").forGetter(Transaction::reason),
				Codec.STRING.optionalFieldOf("counterparty", "").forGetter(Transaction::counterparty)
		).apply(i, Transaction::new));
	}

	public static final Codec<Wallet> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("cash").forGetter(Wallet::cash),
			Codec.LONG.fieldOf("bank").forGetter(Wallet::bank),
			Transaction.CODEC.listOf().optionalFieldOf("ledger", List.of()).forGetter(Wallet::ledger),
			Codec.STRING.listOf().optionalFieldOf("claims", List.of()).forGetter(Wallet::claims),
			Codec.LONG.optionalFieldOf("next_id", 1L).forGetter(Wallet::nextId),
			Codec.BOOL.optionalFieldOf("initialized", false).forGetter(Wallet::initialized)
	).apply(i, Wallet::new));

	/** Sync view for the owner's client: balances and the last 40 movements (claims stay on the server). */
	public static final StreamCodec<RegistryFriendlyByteBuf, Wallet> STREAM_CODEC = StreamCodec.of(
			(buf, w) -> {
				buf.writeVarLong(w.cash);
				buf.writeVarLong(w.bank);
				List<Transaction> recent = w.ledger.subList(Math.max(0, w.ledger.size() - 40), w.ledger.size());
				buf.writeVarInt(recent.size());
				for (Transaction t : recent) {
					buf.writeVarLong(t.id());
					buf.writeVarLong(t.gameTime());
					buf.writeLong(t.epochMillis());
					buf.writeLong(t.amount());
					buf.writeUtf(t.account(), 16);
					buf.writeUtf(t.reason(), 256);
					buf.writeUtf(t.counterparty(), 128);
				}
				buf.writeVarLong(w.nextId);
				buf.writeBoolean(w.initialized);
			},
			buf -> {
				long cash = buf.readVarLong();
				long bank = buf.readVarLong();
				int n = Math.min(40, buf.readVarInt());
				List<Transaction> list = new ArrayList<>(n);
				for (int k = 0; k < n; k++) {
					list.add(new Transaction(buf.readVarLong(), buf.readVarLong(), buf.readLong(), buf.readLong(),
							buf.readUtf(16), buf.readUtf(256), buf.readUtf(128)));
				}
				return new Wallet(cash, bank, List.copyOf(list), List.of(), buf.readVarLong(), buf.readBoolean());
			});

	public long total() {
		return cash + bank;
	}

	Wallet with(long newCash, long newBank, Transaction tx) {
		List<Transaction> l = new ArrayList<>(ledger);
		if (tx != null) {
			l.add(tx);
			while (l.size() > MAX_LEDGER) {
				l.removeFirst();
			}
		}
		return new Wallet(newCash, newBank, List.copyOf(l), claims, tx == null ? nextId : nextId + 1, true);
	}

	Wallet claim(String key) {
		List<String> c = new ArrayList<>(claims);
		c.add(key);
		while (c.size() > MAX_CLAIMS) {
			c.removeFirst();
		}
		return new Wallet(cash, bank, ledger, List.copyOf(c), nextId, true);
	}
}
