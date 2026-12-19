package it.trapanimafia.missions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * An active mission of a player. Texts are translation keys plus arguments, so every client shows them in its
 * own language. {@code targetResident}/{@code giverResident} are census ids ("" when not applicable).
 */
public record Mission(String id, String template, List<String> args, int stage, int targetX, int targetZ,
					  String targetResident, String giverResident, long reward, long deadlineDay, String faction) {
	public static final Codec<Mission> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("id").forGetter(Mission::id),
			Codec.STRING.fieldOf("template").forGetter(Mission::template),
			Codec.STRING.listOf().optionalFieldOf("args", List.of()).forGetter(Mission::args),
			Codec.INT.optionalFieldOf("stage", 0).forGetter(Mission::stage),
			Codec.INT.fieldOf("x").forGetter(Mission::targetX),
			Codec.INT.fieldOf("z").forGetter(Mission::targetZ),
			Codec.STRING.optionalFieldOf("target", "").forGetter(Mission::targetResident),
			Codec.STRING.optionalFieldOf("giver", "").forGetter(Mission::giverResident),
			Codec.LONG.optionalFieldOf("reward", 0L).forGetter(Mission::reward),
			Codec.LONG.optionalFieldOf("deadline", -1L).forGetter(Mission::deadlineDay),
			Codec.STRING.optionalFieldOf("faction", "").forGetter(Mission::faction)
	).apply(i, Mission::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, Mission> STREAM_CODEC = StreamCodec.of(
			(buf, m) -> {
				buf.writeUtf(m.id, 64);
				buf.writeUtf(m.template, 64);
				// the reader takes at most 8 arguments: write no more, or every later field would shift
				List<String> args = m.args.subList(0, Math.min(8, m.args.size()));
				buf.writeVarInt(args.size());
				args.forEach(a -> buf.writeUtf(a.length() <= 128 ? a : a.substring(0, 128), 128));
				buf.writeVarInt(m.stage);
				buf.writeVarInt(m.targetX);
				buf.writeVarInt(m.targetZ);
				buf.writeUtf(m.targetResident, 64);
				buf.writeUtf(m.giverResident, 64);
				buf.writeVarLong(m.reward);
				buf.writeLong(m.deadlineDay);
				buf.writeUtf(m.faction, 64);
			},
			buf -> {
				String id = buf.readUtf(64);
				String template = buf.readUtf(64);
				int n = Math.min(8, buf.readVarInt());
				List<String> args = new ArrayList<>(n);
				for (int k = 0; k < n; k++) {
					args.add(buf.readUtf(128));
				}
				return new Mission(id, template, List.copyOf(args), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
						buf.readUtf(64), buf.readUtf(64), buf.readVarLong(), buf.readLong(), buf.readUtf(64));
			});

	public String titleKey() {
		return "trapani_mafia.mission." + template + ".title";
	}

	public String stageKey() {
		return "trapani_mafia.mission." + template + ".stage" + stage;
	}

	/**
	 * The arguments for the texts: one that is a translation key of the mod ("trapani_mafia.…", such as the name of a
	 * group of the province) is translated by each client; the others (names of people and streets) stay as they are.
	 */
	public Object[] argComponents() {
		Object[] out = new Object[args.size()];
		for (int i = 0; i < out.length; i++) {
			String a = args.get(i);
			out[i] = a.startsWith("trapani_mafia.") ? Component.translatable(a) : a;
		}
		return out;
	}

	public MutableComponent title() {
		return Component.translatable(titleKey(), argComponents());
	}

	public MutableComponent stageText() {
		return Component.translatable(stageKey(), argComponents());
	}

	public Mission at(int newStage, int x, int z, String target) {
		return new Mission(id, template, args, newStage, x, z, target, giverResident, reward, deadlineDay, faction);
	}

	/** Persistent per-player mission log. */
	public record Log(List<Mission> active, List<String> history, long nextId) {
		public static final Log EMPTY = new Log(List.of(), List.of(), 1);
		public static final Codec<Log> CODEC = RecordCodecBuilder.create(i -> i.group(
				Mission.CODEC.listOf().optionalFieldOf("active", List.of()).forGetter(Log::active),
				Codec.STRING.listOf().optionalFieldOf("history", List.of()).forGetter(Log::history),
				Codec.LONG.optionalFieldOf("next_id", 1L).forGetter(Log::nextId)
		).apply(i, Log::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, Log> STREAM_CODEC = StreamCodec.of(
				(buf, l) -> {
					List<Mission> active = l.active.subList(0, Math.min(16, l.active.size()));
					buf.writeVarInt(active.size());
					active.forEach(m -> Mission.STREAM_CODEC.encode(buf, m));
					List<String> recent = l.history.subList(Math.max(0, l.history.size() - 30), l.history.size());
					buf.writeVarInt(recent.size());
					recent.forEach(h -> buf.writeUtf(h, 128));
					buf.writeVarLong(l.nextId);
				},
				buf -> {
					int n = Math.min(16, buf.readVarInt());
					List<Mission> a = new ArrayList<>(n);
					for (int k = 0; k < n; k++) {
						a.add(Mission.STREAM_CODEC.decode(buf));
					}
					int h = Math.min(30, buf.readVarInt());
					List<String> hist = new ArrayList<>(h);
					for (int k = 0; k < h; k++) {
						hist.add(buf.readUtf(128));
					}
					return new Log(List.copyOf(a), List.copyOf(hist), buf.readVarLong());
				});

		/** History entries are "template:outcome" (outcome: ok, fail, denounced...). */
		public long count(String template, String outcome) {
			return history.stream().filter(h -> h.equals(template + ":" + outcome)).count();
		}
	}
}
