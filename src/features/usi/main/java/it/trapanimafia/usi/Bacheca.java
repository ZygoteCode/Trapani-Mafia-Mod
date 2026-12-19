package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/** A notice board, close up: up to six sheets. */
public record Bacheca(List<Foglio> sheets) implements CustomPacketPayload {
	/**
	 * A sheet.
	 *
	 * @param paper 0 white, 1 yellow, 2 squared, 3 pink with the strips to tear off
	 */
	public record Foglio(int paper, Component title, List<Component> lines) {
	}

	public static final Type<Bacheca> TYPE = new Type<>(TrapaniIds.id("bacheca"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Bacheca> CODEC = StreamCodec.of((buf, b) -> {
		buf.writeVarInt(b.sheets.size());
		for (Foglio f : b.sheets) {
			buf.writeVarInt(f.paper);
			ComponentSerialization.STREAM_CODEC.encode(buf, f.title);
			buf.writeVarInt(f.lines.size());
			f.lines.forEach(l -> ComponentSerialization.STREAM_CODEC.encode(buf, l));
		}
	}, buf -> {
		List<Foglio> sheets = new ArrayList<>();
		for (int n = buf.readVarInt(); n > 0; n--) {
			int paper = buf.readVarInt();
			Component title = ComponentSerialization.STREAM_CODEC.decode(buf);
			List<Component> lines = new ArrayList<>();
			for (int k = buf.readVarInt(); k > 0; k--) {
				lines.add(ComponentSerialization.STREAM_CODEC.decode(buf));
			}
			sheets.add(new Foglio(paper, title, lines));
		}
		return new Bacheca(sheets);
	});

	@Override
	public Type<Bacheca> type() {
		return TYPE;
	}
}
