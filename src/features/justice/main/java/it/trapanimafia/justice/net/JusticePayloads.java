package it.trapanimafia.justice.net;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/** Network messages of the justice procedure. All decisions stay on the server. */
public final class JusticePayloads {
	private static final int MAX_LINES = 24;
	private static final int MAX_OPTIONS = 8;

	private JusticePayloads() {
	}

	public record Opt(String id, Component label) {
	}

	/** Server -> client: a step of the procedure (police station, hearing, sentence), or {@code closed}. */
	public record View(String stage, Component title, List<Component> lines, List<Opt> options, boolean closed)
			implements CustomPacketPayload {
		public static final Type<View> TYPE = new Type<>(TrapaniIds.id("justice_view"));
		public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of(View::write, View::read);

		public static View closing() {
			return new View("", Component.empty(), List.of(), List.of(), true);
		}

		private static void write(RegistryFriendlyByteBuf buf, View v) {
			buf.writeUtf(v.stage, 32);
			ComponentSerialization.STREAM_CODEC.encode(buf, v.title);
			int n = Math.min(MAX_LINES, v.lines.size());
			buf.writeVarInt(n);
			for (int i = 0; i < n; i++) {
				ComponentSerialization.STREAM_CODEC.encode(buf, v.lines.get(i));
			}
			int o = Math.min(MAX_OPTIONS, v.options.size());
			buf.writeVarInt(o);
			for (int i = 0; i < o; i++) {
				buf.writeUtf(v.options.get(i).id(), 32);
				ComponentSerialization.STREAM_CODEC.encode(buf, v.options.get(i).label());
			}
			buf.writeBoolean(v.closed);
		}

		private static View read(RegistryFriendlyByteBuf buf) {
			String stage = buf.readUtf(32);
			Component title = ComponentSerialization.STREAM_CODEC.decode(buf);
			int n = Math.min(MAX_LINES, buf.readVarInt());
			List<Component> lines = new ArrayList<>(n);
			for (int i = 0; i < n; i++) {
				lines.add(ComponentSerialization.STREAM_CODEC.decode(buf));
			}
			int o = Math.min(MAX_OPTIONS, buf.readVarInt());
			List<Opt> opts = new ArrayList<>(o);
			for (int i = 0; i < o; i++) {
				opts.add(new Opt(buf.readUtf(32), ComponentSerialization.STREAM_CODEC.decode(buf)));
			}
			return new View(stage, title, List.copyOf(lines), List.copyOf(opts), buf.readBoolean());
		}

		@Override
		public Type<View> type() {
			return TYPE;
		}
	}

	/** Client -> server: the option picked at a step. */
	public record Choice(String stage, String option) implements CustomPacketPayload {
		public static final Type<Choice> TYPE = new Type<>(TrapaniIds.id("justice_choice"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Choice> CODEC = StreamCodec.of(
				(buf, c) -> {
					buf.writeUtf(c.stage, 32);
					buf.writeUtf(c.option, 32);
				},
				buf -> new Choice(buf.readUtf(32), buf.readUtf(32)));

		@Override
		public Type<Choice> type() {
			return TYPE;
		}
	}
}
