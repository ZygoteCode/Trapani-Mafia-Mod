package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

/** What the windows tell the screen of a player (phase 32). */
public final class Messaggi {
	private Messaggi() {
	}

	/** Server -> client: the ticket one has: its number (0 for none), the one called now, how many before, about how many minutes, at which window one is called (0: not yet), whether one is there. */
	public record InFila(int numero, int chiamato, int davanti, int minuti, int sportello, boolean presente) implements CustomPacketPayload {
		public static final InFila NIENTE = new InFila(0, 0, 0, 0, 0, false);
		public static final Type<InFila> TYPE = new Type<>(TrapaniIds.id("quotidiano_fila"));
		public static final StreamCodec<RegistryFriendlyByteBuf, InFila> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, InFila::numero, ByteBufCodecs.VAR_INT, InFila::chiamato, ByteBufCodecs.VAR_INT, InFila::davanti,
				ByteBufCodecs.VAR_INT, InFila::minuti, ByteBufCodecs.VAR_INT, InFila::sportello, ByteBufCodecs.BOOL, InFila::presente, InFila::new);

		@Override
		public Type<InFila> type() {
			return TYPE;
		}
	}

	/** Server -> client: an identity card, to be looked at: whose it is, and what is written on it. */
	public record Mostra(UUID chi, String nome, String comune, String emessa, String scade, String numero) implements CustomPacketPayload {
		public static final Type<Mostra> TYPE = new Type<>(TrapaniIds.id("quotidiano_carta"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Mostra> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Mostra::chi, ByteBufCodecs.stringUtf8(40), Mostra::nome, ByteBufCodecs.stringUtf8(60), Mostra::comune,
				ByteBufCodecs.stringUtf8(40), Mostra::emessa, ByteBufCodecs.stringUtf8(40), Mostra::scade, ByteBufCodecs.stringUtf8(16), Mostra::numero, Mostra::new);

		@Override
		public Type<Mostra> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(InFila.TYPE, InFila.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Mostra.TYPE, Mostra.CODEC);
	}
}
