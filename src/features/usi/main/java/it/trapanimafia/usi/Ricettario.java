package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The book of recipes, open by a stove.
 *
 * @param station "fornelli" or "cuscusiera"
 */
public record Ricettario(String station) implements CustomPacketPayload {
	public static final Type<Ricettario> TYPE = new Type<>(TrapaniIds.id("cucina_ricettario"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Ricettario> CODEC = StreamCodec.of((buf, r) -> buf.writeUtf(r.station), buf -> new Ricettario(buf.readUtf()));

	/** The dish one wants to cook. */
	public record Cucina(String id) implements CustomPacketPayload {
		public static final Type<Cucina> TYPE = new Type<>(TrapaniIds.id("cucina_cucina"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Cucina> CODEC = StreamCodec.of((buf, c) -> buf.writeUtf(c.id, 32), buf -> new Cucina(buf.readUtf(32)));

		@Override
		public Type<Cucina> type() {
			return TYPE;
		}
	}

	@Override
	public Type<Ricettario> type() {
		return TYPE;
	}
}
