package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Opens on the client a screen that needs nothing from the server.
 *
 * @param what "bancomat", "lavagna" for the board of the investigation, "app:" and the name of an app of the phone
 */
public record Apri(String what) implements CustomPacketPayload {
	public static final Type<Apri> TYPE = new Type<>(TrapaniIds.id("usi_apri"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Apri> CODEC = StreamCodec.of((buf, a) -> buf.writeUtf(a.what), buf -> new Apri(buf.readUtf()));

	/** What one does at the cash machine: so many cents into the bank, or out of it. */
	public record Operazione(long cents, boolean toBank) implements CustomPacketPayload {
		public static final Type<Operazione> TYPE = new Type<>(TrapaniIds.id("usi_bancomat"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Operazione> CODEC = StreamCodec.of((buf, o) -> {
			buf.writeVarLong(o.cents);
			buf.writeBoolean(o.toBank);
		}, buf -> new Operazione(buf.readVarLong(), buf.readBoolean()));

		@Override
		public Type<Operazione> type() {
			return TYPE;
		}
	}

	@Override
	public Type<Apri> type() {
		return TYPE;
	}
}
