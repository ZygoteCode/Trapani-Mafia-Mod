package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * What a shop still has of the things it sells, for its windows on the street.
 *
 * @param shop    its reference on the map
 * @param percent the prices of this world, in hundredths of those of the list
 * @param left    how many are left of each thing, in the order of the list (ShopCatalog)
 * @param caption what the shopkeeper has written on the card in the window, empty when nothing (phase 16)
 */
public record Merce(long shop, int percent, int[] left, String caption) implements CustomPacketPayload {
	/** How long the card in the window may be, in letters. */
	public static final int CAPTION = 40;

	public static final Type<Merce> TYPE = new Type<>(TrapaniIds.id("usi_merce"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Merce> CODEC = StreamCodec.of((buf, m) -> {
		buf.writeLong(m.shop);
		buf.writeVarInt(m.percent);
		buf.writeVarIntArray(m.left);
		buf.writeUtf(m.caption, CAPTION * 4);
	}, buf -> new Merce(buf.readLong(), buf.readVarInt(), buf.readVarIntArray(64), buf.readUtf(CAPTION * 4)));

	/** The client sees the windows of a shop and asks what is in them. */
	public record Chiede(long shop) implements CustomPacketPayload {
		public static final Type<Chiede> TYPE = new Type<>(TrapaniIds.id("usi_vetrina"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Chiede> CODEC = StreamCodec.of((buf, c) -> buf.writeLong(c.shop), buf -> new Chiede(buf.readLong()));

		@Override
		public Type<Chiede> type() {
			return TYPE;
		}
	}

	@Override
	public Type<Merce> type() {
		return TYPE;
	}
}
