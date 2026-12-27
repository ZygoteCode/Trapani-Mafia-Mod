package it.trapanimafia.quotidiano.sport;

import io.netty.buffer.ByteBuf;
import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** What goes along the wire while one plays (phase 32 [NC3-344]): not where the ball is, but how it left. The rest every screen reckons by itself, on the same clock. */
public final class Filo {
	/** How a ball is: flying, bounced by somebody who goes, held up to be thrown, lying still, gone, at somebody's feet. */
	public enum Modo {
		VOLO, PALLEGGIO, IN_ALTO, FERMA, VIA, PIEDE
	}

	private static final StreamCodec<ByteBuf, List<String>> PAROLE = ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(4));

	private Filo() {
	}

	/** Server -> client: one of the balls of a pitch from now on: which thing it is, how it is, in whose hands (the number of the body), how it left (on the map). */
	public record Palla(String campo, int numero, String cosa, Modo modo, int chi, Volo volo) implements CustomPacketPayload {
		public static final Type<Palla> TYPE = new Type<>(TrapaniIds.id("quotidiano_palla"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Palla> CODEC = StreamCodec.of((b, p) -> {
			b.writeUtf(p.campo, 48);
			b.writeVarInt(p.numero);
			b.writeUtf(p.cosa, 40);
			b.writeEnum(p.modo);
			b.writeVarInt(p.chi + 1);
			Volo v = p.volo;
			b.writeDouble(v.x());
			b.writeDouble(v.y());
			b.writeDouble(v.z());
			b.writeFloat((float) v.vx());
			b.writeFloat((float) v.vy());
			b.writeFloat((float) v.vz());
			b.writeFloat((float) v.g());
			b.writeLong(v.da());
		}, b -> new Palla(b.readUtf(48), b.readVarInt(), b.readUtf(40), b.readEnum(Modo.class), b.readVarInt() - 1,
				new Volo(b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readLong())));

		@Override
		public Type<Palla> type() {
			return TYPE;
		}
	}

	/** What a key does at this moment for who plays. */
	public enum Fare {
		/** Nothing: one is only looking, or one waits. */
		NIENTE,
		/** Hold and let go: a shot at the basket, a push at the bowls. {@code quando} is how many ticks it is best held. */
		TIENI,
		/** Press at the moment: the ring says when. */
		COLPISCI,
		/** Throw the ball up. */
		LANCIA,
		/** Get between, jump. */
		DIFENDI,
		/** One has the ball at one's feet: a pass, a shot. */
		CALCIA,
		/** A companion has it: one asks for it. */
		CHIAMA,
		/** Pull when the mark is in the middle. */
		TIRA,
		/** On the beat, with the others. */
		BATTI
	}

	/**
	 * Server -> client: the match before one's eyes.
	 *
	 * @param posto  one's place, -1 for who looks on
	 * @param nomi   who they are, side by side; {@code punti} the count of each, as one calls it
	 * @param parola what there is to know now, or nothing
	 * @param quando the tick of the game at which the hand should be moved (or for how long), {@code largo} how many ticks before and after still do; the ring lies at x, y, z
	 */
	public record Quadro(String campo, Sport sport, int posto, Fare fare, List<String> nomi, List<String> punti, Component parola, double x, double y, double z, long quando, float largo) implements CustomPacketPayload {
		public static final Type<Quadro> TYPE = new Type<>(TrapaniIds.id("quotidiano_quadro"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Quadro> CODEC = StreamCodec.of((b, q) -> {
			b.writeUtf(q.campo, 48);
			b.writeEnum(q.sport);
			b.writeVarInt(q.posto + 1);
			b.writeEnum(q.fare);
			PAROLE.encode(b, q.nomi);
			PAROLE.encode(b, q.punti);
			ComponentSerialization.TRUSTED_STREAM_CODEC.encode(b, q.parola);
			b.writeDouble(q.x);
			b.writeDouble(q.y);
			b.writeDouble(q.z);
			b.writeLong(q.quando);
			b.writeFloat(q.largo);
		}, b -> new Quadro(b.readUtf(48), b.readEnum(Sport.class), b.readVarInt() - 1, b.readEnum(Fare.class), PAROLE.decode(b), PAROLE.decode(b), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(b),
				b.readDouble(), b.readDouble(), b.readDouble(), b.readLong(), b.readFloat()));

		@Override
		public Type<Quadro> type() {
			return TYPE;
		}
	}

	/** Server -> client: there is nothing more to see of the matches: one has gone. */
	public record Basta(String campo) implements CustomPacketPayload {
		public static final Type<Basta> TYPE = new Type<>(TrapaniIds.id("quotidiano_basta"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Basta> CODEC = StreamCodec.of((b, q) -> b.writeUtf(q.campo, 48), b -> new Basta(b.readUtf(48)));

		@Override
		public Type<Basta> type() {
			return TYPE;
		}
	}

	/** What one does with the keys. */
	public enum Mossa {
		PREME, LASCIA, SECONDO, TERZO
	}

	/** Client -> server: a key, where one is looking on the ground (on the map), for how long one has held it. */
	public record Tasto(Mossa mossa, double x, double z, int tenuto) implements CustomPacketPayload {
		public static final Type<Tasto> TYPE = new Type<>(TrapaniIds.id("quotidiano_tasto"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Tasto> CODEC = StreamCodec.of((b, t) -> {
			b.writeEnum(t.mossa);
			b.writeDouble(t.x);
			b.writeDouble(t.z);
			b.writeVarInt(t.tenuto);
		}, b -> new Tasto(b.readEnum(Mossa.class), b.readDouble(), b.readDouble(), b.readVarInt()));

		@Override
		public Type<Tasto> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Palla.TYPE, Palla.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Quadro.TYPE, Quadro.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Basta.TYPE, Basta.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Tasto.TYPE, Tasto.CODEC);
	}
}
