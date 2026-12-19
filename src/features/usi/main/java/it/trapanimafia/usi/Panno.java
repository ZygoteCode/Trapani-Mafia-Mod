package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The billiard table as the player sees it, with the last shot: the client runs it again from the same numbers, so the balls roll the same way everywhere.
 *
 * @param open   false to put the cues back
 * @param look   how the other one looks (Aspetto)
 * @param name   their name, empty when the player does not know it
 * @param before where the balls lay before the last shot (x, z of the white, the yellow, the red)
 * @param shot   {who played it, its angle, its power}; who is -1 when nobody has played yet
 * @param after  where they lie now
 * @param points {the player's, the other's}
 * @param gained the points of the last shot, the same way
 * @param turn   0 the player, 1 the other, -1 over
 * @param shots  how many shots have been played
 * @param event  what one says of the last one
 * @param winner at the end 0 or 1; -2 before
 */
public record Panno(boolean open, long look, String name, double[] before, double[] shot, double[] after, int[] points, int[] gained, int turn, int shots, String event, int winner) implements CustomPacketPayload {
	public static final Type<Panno> TYPE = new Type<>(TrapaniIds.id("biliardo_panno"));

	/** A shot of the player's, or, with no power at all, their leaving; with the power at minus two, another game. */
	public record Colpo(double angle, double power) implements CustomPacketPayload {
		public static final Type<Colpo> TYPE = new Type<>(TrapaniIds.id("biliardo_colpo"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Colpo> CODEC = StreamCodec.of((buf, c) -> {
			buf.writeDouble(c.angle);
			buf.writeDouble(c.power);
		}, buf -> new Colpo(buf.readDouble(), buf.readDouble()));

		@Override
		public Type<Colpo> type() {
			return TYPE;
		}
	}

	static Panno closed() {
		return new Panno(false, 0, "", new double[6], new double[3], new double[6], new int[2], new int[2], -1, 0, "", -2);
	}

	private static void doubles(RegistryFriendlyByteBuf buf, double[] values) {
		for (double v : values) {
			buf.writeDouble(v);
		}
	}

	private static double[] doubles(RegistryFriendlyByteBuf buf, int many) {
		double[] out = new double[many];
		for (int k = 0; k < many; k++) {
			out[k] = buf.readDouble();
		}
		return out;
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, Panno> CODEC = StreamCodec.of((buf, p) -> {
		buf.writeBoolean(p.open);
		buf.writeLong(p.look);
		buf.writeUtf(p.name);
		doubles(buf, p.before);
		doubles(buf, p.shot);
		doubles(buf, p.after);
		for (int v : new int[] {p.points[0], p.points[1], p.gained[0], p.gained[1], p.turn + 1, p.shots, p.winner + 2}) {
			buf.writeVarInt(v);
		}
		buf.writeUtf(p.event);
	}, buf -> {
		boolean open = buf.readBoolean();
		long look = buf.readLong();
		String name = buf.readUtf();
		double[] before = doubles(buf, 6), shot = doubles(buf, 3), after = doubles(buf, 6);
		int[] v = new int[7];
		for (int k = 0; k < v.length; k++) {
			v[k] = buf.readVarInt();
		}
		return new Panno(open, look, name, before, shot, after, new int[] {v[0], v[1]}, new int[] {v[2], v[3]}, v[4] - 1, v[5], buf.readUtf(), v[6] - 2);
	});

	@Override
	public Type<Panno> type() {
		return TYPE;
	}
}
