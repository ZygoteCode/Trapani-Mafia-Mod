package it.trapanimafia.armi;

import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** What the screen and the server tell each other about what is in the hand (phase 29 [AR-2, AR-3]). */
public final class Messaggi {
	private Messaggi() {
	}

	/** Client -> server: the button, and which way one was looking at that moment. */
	public record Lascia(float yaw, float pitch) implements CustomPacketPayload {
		public static final Type<Lascia> TYPE = new Type<>(TrapaniIds.id("armi_lascia"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lascia> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Lascia::yaw, ByteBufCodecs.FLOAT, Lascia::pitch, Lascia::new);

		@Override
		public Type<Lascia> type() {
			return TYPE;
		}
	}

	/** Client -> server: load it, or fill it up. */
	public record Carica() implements CustomPacketPayload {
		public static final Carica ORA = new Carica();
		public static final Type<Carica> TYPE = new Type<>(TrapaniIds.id("armi_carica"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Carica> CODEC = StreamCodec.unit(ORA);

		@Override
		public Type<Carica> type() {
			return TYPE;
		}
	}

	/** Server -> client: one has gone: the view jumps by so many degrees. */
	public record Partito(float rinculo) implements CustomPacketPayload {
		public static final Type<Partito> TYPE = new Type<>(TrapaniIds.id("armi_partito"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Partito> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Partito::rinculo, Partito::new);

		@Override
		public Type<Partito> type() {
			return TYPE;
		}
	}

	/** Server -> client: how it is while one aims: 0 all is well, 1 somebody is before it, 2 here one may not. */
	public record Sicura(int stato) implements CustomPacketPayload {
		public static final Type<Sicura> TYPE = new Type<>(TrapaniIds.id("armi_sicura"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Sicura> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Sicura::stato, Sicura::new);

		@Override
		public Type<Sicura> type() {
			return TYPE;
		}
	}

	/** Server -> client: a shot is heard: which (0 at the range, 1 in the country, 2 from afar or through earmuffs), where, how loud. */
	public record Sente(int quale, double x, double y, double z, float forte) implements CustomPacketPayload {
		public static final Type<Sente> TYPE = new Type<>(TrapaniIds.id("armi_sente"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Sente> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Sente::quale, ByteBufCodecs.DOUBLE, Sente::x, ByteBufCodecs.DOUBLE, Sente::y, ByteBufCodecs.DOUBLE, Sente::z, ByteBufCodecs.FLOAT, Sente::forte, Sente::new);

		@Override
		public Type<Sente> type() {
			return TYPE;
		}
	}

	/** Server -> client: how it is going: 0 nothing to show, 1 a sheet of paper, 2 the same in a race, 3 clays, 4 clays in a race; for a sheet where each has gone, two numbers a shot in hundredths of its outer ring, for clays 1 for a hit and 0 for a miss. */
	public record Punti(int cosa, java.util.List<Integer> dati, int totale, int quanti) implements CustomPacketPayload {
		public static final Type<Punti> TYPE = new Type<>(TrapaniIds.id("armi_punti"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Punti> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Punti::cosa, ByteBufCodecs.INT.apply(ByteBufCodecs.list(64)), Punti::dati, ByteBufCodecs.VAR_INT, Punti::totale, ByteBufCodecs.VAR_INT, Punti::quanti, Punti::new);

		@Override
		public Type<Punti> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Punti.TYPE, Punti.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Lascia.TYPE, Lascia.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Carica.TYPE, Carica.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Partito.TYPE, Partito.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Sicura.TYPE, Sicura.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Sente.TYPE, Sente.CODEC);
	}
}
