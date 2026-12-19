package it.trapanimafia.dialogue.net;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/** Network messages of the conversation screen. All decisions stay on the server. */
public final class DialoguePayloads {
	private DialoguePayloads() {
	}

	/** Server -> client: open or refresh the conversation with a citizen. */
	public record View(int entityId, String name, String title, long look, int affinity, boolean known, String line,
					   String italian, String english, List<Opt> options) implements CustomPacketPayload {
		public static final Type<View> TYPE = new Type<>(TrapaniIds.id("dialogue_view"));
		public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of(View::write, View::read);
		private static final int MAX_OPTIONS = 12;

		public record Opt(String id, Component label) {
		}

		private static void write(RegistryFriendlyByteBuf buf, View v) {
			buf.writeVarInt(v.entityId);
			buf.writeUtf(v.name, 128);
			buf.writeUtf(v.title, 256);
			buf.writeLong(v.look);
			buf.writeVarInt(v.affinity + 100);
			buf.writeBoolean(v.known);
			buf.writeUtf(v.line, 512);
			buf.writeUtf(v.italian, 512);
			buf.writeUtf(v.english, 512);
			int n = Math.min(MAX_OPTIONS, v.options.size());
			buf.writeVarInt(n);
			for (int i = 0; i < n; i++) {
				buf.writeUtf(v.options.get(i).id(), 64);
				ComponentSerialization.STREAM_CODEC.encode(buf, v.options.get(i).label());
			}
		}

		private static View read(RegistryFriendlyByteBuf buf) {
			int id = buf.readVarInt();
			String name = buf.readUtf(128);
			String title = buf.readUtf(256);
			long look = buf.readLong();
			int affinity = buf.readVarInt() - 100;
			boolean known = buf.readBoolean();
			String line = buf.readUtf(512);
			String it = buf.readUtf(512);
			String en = buf.readUtf(512);
			int n = Math.min(MAX_OPTIONS, buf.readVarInt());
			List<Opt> opts = new ArrayList<>(n);
			for (int i = 0; i < n; i++) {
				opts.add(new Opt(buf.readUtf(64), ComponentSerialization.STREAM_CODEC.decode(buf)));
			}
			return new View(id, name, title, look, affinity, known, line, it, en, List.copyOf(opts));
		}

		@Override
		public Type<View> type() {
			return TYPE;
		}
	}

	/** Client -> server: the player picked an option. */
	/** Client -> server: a question written freely to the citizen (phase 16, «Chiedi in siciliano»). */
	public record Ask(int entityId, String text) implements CustomPacketPayload {
		public static final int MAX = 120;
		public static final Type<Ask> TYPE = new Type<>(TrapaniIds.id("dialogue_ask"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.of(
				(buf, c) -> {
					buf.writeVarInt(c.entityId);
					buf.writeUtf(c.text.length() > MAX ? c.text.substring(0, MAX) : c.text, MAX);
				},
				buf -> new Ask(buf.readVarInt(), buf.readUtf(MAX)));

		@Override
		public Type<Ask> type() {
			return TYPE;
		}
	}

	public record Choice(int entityId, String option) implements CustomPacketPayload {
		public static final Type<Choice> TYPE = new Type<>(TrapaniIds.id("dialogue_choice"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Choice> CODEC = StreamCodec.of(
				(buf, c) -> {
					buf.writeVarInt(c.entityId);
					buf.writeUtf(c.option, 64);
				},
				buf -> new Choice(buf.readVarInt(), buf.readUtf(64)));

		@Override
		public Type<Choice> type() {
			return TYPE;
		}
	}

	/** Server -> client: the conversation is over. */
	public record Close(int entityId) implements CustomPacketPayload {
		public static final Type<Close> TYPE = new Type<>(TrapaniIds.id("dialogue_close"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Close> CODEC = StreamCodec.of(
				(buf, c) -> buf.writeVarInt(c.entityId), buf -> new Close(buf.readVarInt()));

		@Override
		public Type<Close> type() {
			return TYPE;
		}
	}
}
