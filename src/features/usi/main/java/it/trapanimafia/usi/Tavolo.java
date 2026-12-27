package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.carte.Gioco;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * The card table as the player sees it.
 *
 * @param open   false to fold the cards and go
 * @param look   how who sits before them looks (Aspetto)
 * @param name   their name, empty when the player does not know it
 * @param game   "briscola", "scopa", or empty while one has still to choose
 * @param hand   the player's cards, with the ways each can be played
 * @param turn   0 the player, 1 the other, -1 over
 * @param moves  how many cards have been played: a new number is a new move to show
 * @param last   the last of them, or null
 * @param winner at the end 0, 1, or -1 for a draw; -2 before
 */
public record Tavolo(boolean open, long look, String name, String game, int[] hand, List<List<int[]>> ways, int rival, int[] table, int deck, int trump, int mine, int theirs, int myCards, int theirCards,
					 int turn, int moves, Gioco.Mossa last, int winner, List<Gioco.Riga> count) implements CustomPacketPayload {
	public static final Type<Tavolo> TYPE = new Type<>(TrapaniIds.id("carte_tavolo"));
	/** The look of whoever is one of us: their face is their own (phase 32 [NC3-113]). */
	public static final long AMICO = Long.MIN_VALUE;
	/** What the client asks of a table: "briscola" or "scopa" to begin, "carta" to play one, "lascia" to get up. */
	public record Giocata(String what, int index, int way) implements CustomPacketPayload {
		public static final Type<Giocata> TYPE = new Type<>(TrapaniIds.id("carte_giocata"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Giocata> CODEC = StreamCodec.of((buf, g) -> {
			buf.writeUtf(g.what, 16);
			buf.writeVarInt(g.index);
			buf.writeVarInt(g.way);
		}, buf -> new Giocata(buf.readUtf(16), buf.readVarInt(), buf.readVarInt()));

		@Override
		public Type<Giocata> type() {
			return TYPE;
		}
	}

	static Tavolo closed() {
		return new Tavolo(false, 0, "", "", new int[0], List.of(), 0, new int[0], 0, -1, 0, 0, 0, 0, -1, 0, null, -2, List.of());
	}

	static Tavolo invitation(long look, String name) {
		return new Tavolo(true, look, name, "", new int[0], List.of(), 0, new int[0], 0, -1, 0, 0, 0, 0, -1, 0, null, -2, List.of());
	}

	private static void write(RegistryFriendlyByteBuf buf, Tavolo t) {
		buf.writeBoolean(t.open);
		buf.writeLong(t.look);
		buf.writeUtf(t.name);
		buf.writeUtf(t.game);
		buf.writeVarIntArray(t.hand);
		for (List<int[]> ways : t.ways) {
			buf.writeVarInt(ways.size());
			ways.forEach(buf::writeVarIntArray);
		}
		buf.writeVarInt(t.rival);
		buf.writeVarIntArray(t.table);
		for (int v : new int[] {t.deck, t.trump + 1, t.mine, t.theirs, t.myCards, t.theirCards, t.turn + 1, t.moves}) {
			buf.writeVarInt(v);
		}
		buf.writeBoolean(t.last != null);
		if (t.last != null) {
			buf.writeVarInt(t.last.who());
			buf.writeVarInt(t.last.card());
			buf.writeVarIntArray(t.last.taken());
			buf.writeVarInt(t.last.to() + 1);
			buf.writeUtf(t.last.event());
		}
		buf.writeVarInt(t.winner + 2);
		buf.writeVarInt(t.count.size());
		for (Gioco.Riga r : t.count) {
			buf.writeUtf(r.key());
			buf.writeVarInt(r.first());
			buf.writeVarInt(r.second());
		}
	}

	private static Tavolo read(RegistryFriendlyByteBuf buf) {
		boolean open = buf.readBoolean();
		long look = buf.readLong();
		String name = buf.readUtf(), game = buf.readUtf();
		int[] hand = buf.readVarIntArray(3);
		List<List<int[]>> ways = new ArrayList<>();
		for (int k = 0; k < hand.length; k++) {
			List<int[]> own = new ArrayList<>();
			for (int n = buf.readVarInt(); n > 0; n--) {
				own.add(buf.readVarIntArray(40));
			}
			ways.add(List.copyOf(own));
		}
		int rival = buf.readVarInt();
		int[] table = buf.readVarIntArray(40), v = new int[8];
		for (int k = 0; k < v.length; k++) {
			v[k] = buf.readVarInt();
		}
		Gioco.Mossa last = null;
		if (buf.readBoolean()) {
			int who = buf.readVarInt(), card = buf.readVarInt();
			int[] taken = buf.readVarIntArray(40);
			int to = buf.readVarInt() - 1;
			last = new Gioco.Mossa(who, card, taken, to, buf.readUtf());
		}
		int winner = buf.readVarInt() - 2;
		List<Gioco.Riga> count = new ArrayList<>();
		for (int n = Math.min(buf.readVarInt(), 16); n > 0; n--) {
			String key = buf.readUtf();
			int first = buf.readVarInt();
			count.add(new Gioco.Riga(key, first, buf.readVarInt()));
		}
		return new Tavolo(open, look, name, game, hand, List.copyOf(ways), rival, table, v[0], v[1] - 1, v[2], v[3], v[4], v[5], v[6] - 1, v[7], last, winner, List.copyOf(count));
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, Tavolo> CODEC = StreamCodec.of(Tavolo::write, Tavolo::read);

	@Override
	public Type<Tavolo> type() {
		return TYPE;
	}
}
