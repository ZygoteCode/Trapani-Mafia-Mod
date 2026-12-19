package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.cucina.Incocciata;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The bowl of the couscous put before the player. The work is done on the client, a tick at a time; what comes back is the hand itself, tick by tick, and the server works the same semolina again.
 *
 * @param open   false to take it away
 * @param lesson whether somebody is teaching
 * @param look   how who teaches looks (Aspetto)
 * @param name   their name, empty when the player does not know it
 */
public record Madia(boolean open, boolean lesson, long look, String name) implements CustomPacketPayload {
	public static final Type<Madia> TYPE = new Type<>(TrapaniIds.id("cucina_madia"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Madia> CODEC = StreamCodec.of((buf, m) -> {
		buf.writeBoolean(m.open);
		buf.writeBoolean(m.lesson);
		buf.writeLong(m.look);
		buf.writeUtf(m.name);
	}, buf -> new Madia(buf.readBoolean(), buf.readBoolean(), buf.readLong(), buf.readUtf()));

	/** The hand of the player ({@link Incocciata#tick}); nothing when they got up before beginning. */
	public record Mani(byte[] hands) implements CustomPacketPayload {
		public static final Type<Mani> TYPE = new Type<>(TrapaniIds.id("cucina_mani"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Mani> CODEC = StreamCodec.of((buf, m) -> buf.writeByteArray(m.hands), buf -> new Mani(buf.readByteArray(Incocciata.TICKS)));

		@Override
		public Type<Mani> type() {
			return TYPE;
		}
	}

	static Madia closed() {
		return new Madia(false, false, 0, "");
	}

	@Override
	public Type<Madia> type() {
		return TYPE;
	}
}
