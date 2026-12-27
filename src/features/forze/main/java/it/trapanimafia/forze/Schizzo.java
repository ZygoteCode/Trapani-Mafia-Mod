package it.trapanimafia.forze;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Paint on the goggles of who has been caught at the exercise (phase 29 [AR-39]): of which colour. */
public record Schizzo(int rgb) implements CustomPacketPayload {
	public static final Type<Schizzo> TYPE = new Type<>(TrapaniIds.id("forze_schizzo"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Schizzo> CODEC = StreamCodec.composite(ByteBufCodecs.INT, Schizzo::rgb, Schizzo::new);

	@Override
	public Type<Schizzo> type() {
		return TYPE;
	}
}
