package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.carte.Gioco;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** What who stands round a table of the clubs sees on it (phase 32 [NC3-113]): the cards that lie open, the balls that run. Never what is in somebody's hand: that is not in the message. */
public final class Attorno {
	/** From how far one sees what is on a table. */
	static final double LONTANO = 24;

	private Attorno() {
	}

	/** Server -> client: what lies on a card table: the open cards, the one that tells the trump (-1: none), how many are left, who plays and how it stands; {@code giocano} false when they have got up. */
	public record Carte(BlockPos tavolo, boolean giocano, int[] scoperte, int briscola, int mazzo, String uno, String altro, int punti, int altri) implements CustomPacketPayload {
		public static final Type<Carte> TYPE = new Type<>(TrapaniIds.id("carte_attorno"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Carte> CODEC = StreamCodec.of((b, c) -> {
			b.writeBlockPos(c.tavolo);
			b.writeBoolean(c.giocano);
			b.writeVarIntArray(c.scoperte);
			b.writeVarInt(c.briscola + 1);
			b.writeVarInt(c.mazzo);
			b.writeUtf(c.uno, 64);
			b.writeUtf(c.altro, 64);
			b.writeVarInt(c.punti);
			b.writeVarInt(c.altri);
		}, b -> new Carte(b.readBlockPos(), b.readBoolean(), b.readVarIntArray(), b.readVarInt() - 1, b.readVarInt(), b.readUtf(64), b.readUtf(64), b.readVarInt(), b.readVarInt()));

		@Override
		public Type<Carte> type() {
			return TYPE;
		}
	}

	/** Server -> client: a shot of the billiards, played again by whoever looks: the middle of the cloth and the way its long side goes, where the balls lay, the shot; {@code colpi} 0: they lie there; -1: the game is over. */
	public record Bilie(double x, double y, double z, double ax, double az, double[] prima, double[] colpo, int colpi) implements CustomPacketPayload {
		public static final Type<Bilie> TYPE = new Type<>(TrapaniIds.id("biliardo_attorno"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Bilie> CODEC = StreamCodec.of((b, c) -> {
			for (double v : new double[] {c.x, c.y, c.z, c.ax, c.az}) {
				b.writeDouble(v);
			}
			for (int k = 0; k < 6; k++) {
				b.writeDouble(c.prima[k]);
			}
			for (int k = 0; k < 3; k++) {
				b.writeDouble(c.colpo[k]);
			}
			b.writeVarInt(c.colpi + 1);
		}, b -> {
			double[] at = new double[5], before = new double[6], shot = new double[3];
			for (double[] row : new double[][] {at, before, shot}) {
				for (int k = 0; k < row.length; k++) {
					row[k] = b.readDouble();
				}
			}
			return new Bilie(at[0], at[1], at[2], at[3], at[4], before, shot, b.readVarInt() - 1);
		});

		@Override
		public Type<Bilie> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Carte.TYPE, Carte.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Bilie.TYPE, Bilie.CODEC);
	}

	private static void manda(ServerLevel level, double x, double y, double z, CustomPacketPayload what) {
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(x, y, z) < LONTANO * LONTANO) {
				ServerPlayNetworking.send(p, what);
			}
		}
	}

	/** Shows a game of cards to who is around. */
	static void carte(ServerLevel level, BlockPos table, Gioco g, String one, String other, int points, int others) {
		manda(level, table.getX() + 0.5, table.getY(), table.getZ() + 0.5, g == null ? new Carte(table, false, new int[0], -1, 0, "", "", 0, 0)
				: new Carte(table, true, g.table(), g.trump(), g.deck(), one, other, points, others));
	}

	static void bilie(ServerLevel level, Bilie b) {
		manda(level, b.x, b.y, b.z, b);
	}
}
