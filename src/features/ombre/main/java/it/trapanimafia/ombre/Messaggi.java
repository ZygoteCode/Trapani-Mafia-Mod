package it.trapanimafia.ombre;

import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** What the server says to a screen (phase 30 [DD-1, DD-4, DD-6]). */
public final class Messaggi {
	private Messaggi() {
	}

	/** Which level there is on this server. */
	public record Quanto(int livello) implements CustomPacketPayload {
		public static final Type<Quanto> TYPE = new Type<>(TrapaniIds.id("ombre_livello"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Quanto> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Quanto::livello, Quanto::new);

		@Override
		public Type<Quanto> type() {
			return TYPE;
		}
	}

	/** How one is: which family it was, one more than its place, or 0; since how many ticks; how long it lasts and how long one falls; how much one misses it, out of a hundred. The screen goes on by itself. */
	public record ComeStai(int famiglia, int da, int dura, int cade, int bisogno) implements CustomPacketPayload {
		public static final ComeStai BENE = new ComeStai(0, 0, 1, 1, 0);
		public static final Type<ComeStai> TYPE = new Type<>(TrapaniIds.id("ombre_come_stai"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ComeStai> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ComeStai::famiglia, ByteBufCodecs.VAR_INT, ComeStai::da, ByteBufCodecs.VAR_INT, ComeStai::dura,
				ByteBufCodecs.VAR_INT, ComeStai::cade, ByteBufCodecs.VAR_INT, ComeStai::bisogno, ComeStai::new);

		@Override
		public Type<ComeStai> type() {
			return TYPE;
		}
	}

	/** The shot: which, and how many ticks of it. */
	public record Gira(int quale, int ticks) implements CustomPacketPayload {
		public static final Type<Gira> TYPE = new Type<>(TrapaniIds.id("ombre_gira"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Gira> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Gira::quale, ByteBufCodecs.VAR_INT, Gira::ticks, Gira::new);

		@Override
		public Type<Gira> type() {
			return TYPE;
		}
	}

	/** The screen says it: which app of the telephone it has been showing, nothing for the first screen, and for how many ticks (phase 30 [DD-43]). */
	public record Guarda(String app, int ticks) implements CustomPacketPayload {
		public static final Type<Guarda> TYPE = new Type<>(TrapaniIds.id("ombre_guarda"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Guarda> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), Guarda::app, ByteBufCodecs.VAR_INT, Guarda::ticks, Guarda::new);

		@Override
		public Type<Guarda> type() {
			return TYPE;
		}
	}

	/** The telephone goes back into the pocket. */
	public record Posa() implements CustomPacketPayload {
		public static final Type<Posa> TYPE = new Type<>(TrapaniIds.id("ombre_posa"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Posa> CODEC = StreamCodec.unit(new Posa());

		@Override
		public Type<Posa> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Guarda.TYPE, Guarda.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Posa.TYPE, Posa.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Quanto.TYPE, Quanto.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ComeStai.TYPE, ComeStai.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Gira.TYPE, Gira.CODEC);
	}
}
