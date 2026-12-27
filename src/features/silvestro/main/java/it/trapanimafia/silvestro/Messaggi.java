package it.trapanimafia.silvestro;

import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** What the server tells the screens of the last night of the year (phase 31): what goes off and where; the rest each screen works out by itself. */
public final class Messaggi {
	private Messaggi() {
	}

	/** Something of the catalogue that goes off by itself: which, with which number, where, in how many ticks. */
	public record Lancio(int cosa, int seme, double x, double y, double z, int tra) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Lancio> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Lancio::cosa, ByteBufCodecs.INT, Lancio::seme, ByteBufCodecs.DOUBLE, Lancio::x, ByteBufCodecs.DOUBLE, Lancio::y,
				ByteBufCodecs.DOUBLE, Lancio::z, ByteBufCodecs.VAR_INT, Lancio::tra, Lancio::new);
	}

	/** Server -> client: these go off about you. */
	public record Parte(List<Lancio> lanci) implements CustomPacketPayload {
		public static final int MASSIMO = 48;
		public static final Type<Parte> TYPE = new Type<>(TrapaniIds.id("silvestro_parte"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Parte> CODEC = StreamCodec.composite(Lancio.CODEC.apply(ByteBufCodecs.list(MASSIMO)), Parte::lanci, Parte::new);

		@Override
		public Type<Parte> type() {
			return TYPE;
		}
	}

	/** Server -> client: how this player wants to see and hear it, and whether the whole town has chosen a quiet night. */
	public record Gusti(Preferenze quali, boolean tranquilla) implements CustomPacketPayload {
		public static final Type<Gusti> TYPE = new Type<>(TrapaniIds.id("silvestro_gusti"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Gusti> CODEC = StreamCodec.composite(Preferenze.STREAM, Gusti::quali, ByteBufCodecs.BOOL, Gusti::tranquilla, Gusti::new);

		@Override
		public Type<Gusti> type() {
			return TYPE;
		}
	}

	/** Server -> client: the show from the sea begins: of which year, from where, how many ticks of it are already over. */
	public record Spettacolo(int seme, double x, double y, double z, int gia) implements CustomPacketPayload {
		public static final Type<Spettacolo> TYPE = new Type<>(TrapaniIds.id("silvestro_spettacolo"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Spettacolo> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Spettacolo::seme, ByteBufCodecs.DOUBLE, Spettacolo::x, ByteBufCodecs.DOUBLE, Spettacolo::y,
				ByteBufCodecs.DOUBLE, Spettacolo::z, ByteBufCodecs.VAR_INT, Spettacolo::gia, Spettacolo::new);

		@Override
		public Type<Spettacolo> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Spettacolo.TYPE, Spettacolo.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Parte.TYPE, Parte.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Gusti.TYPE, Gusti.CODEC);
	}
}
