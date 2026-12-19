package it.trapanimafia.usi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Who has won how many games at the clubs: written on their notice boards, and worth nothing else. */
public record Classifica(Map<String, Voce> players) {
	/** The games of somebody: "briscola", "scopa", "biliardo" to the number of those won. */
	public record Voce(String name, int played, Map<String, Integer> won) {
		static final Codec<Voce> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("name").forGetter(Voce::name), Codec.INT.optionalFieldOf("played", 0).forGetter(Voce::played),
				Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("won", Map.of()).forGetter(Voce::won)).apply(i, Voce::new));

		public int total() {
			return won.values().stream().mapToInt(Integer::intValue).sum();
		}
	}

	static final Codec<Classifica> CODEC = Codec.unboundedMap(Codec.STRING, Voce.CODEC).xmap(Classifica::new, Classifica::players);
	static final AttachmentType<Classifica> DATA = AttachmentRegistry.create(TrapaniIds.id("circolo"), b -> b.persistent(CODEC));

	static Classifica of(MinecraftServer server) {
		Classifica c = server.overworld().getAttached(DATA);
		return c == null ? new Classifica(Map.of()) : c;
	}

	static void played(ServerPlayer p, String game, boolean won) {
		MinecraftServer server = p.level().getServer();
		Map<String, Voce> all = new HashMap<>(of(server).players);
		Voce old = all.getOrDefault(p.getUUID().toString(), new Voce("", 0, Map.of()));
		Map<String, Integer> wins = new HashMap<>(old.won);
		if (won) {
			wins.merge(game, 1, Integer::sum);
		}
		all.put(p.getUUID().toString(), new Voce(p.getGameProfile().name(), old.played + 1, Map.copyOf(wins)));
		server.overworld().setAttached(DATA, new Classifica(Map.copyOf(all)));
	}

	/** The best ones, the first with the most games won. */
	static List<Voce> best(MinecraftServer server, int many) {
		List<Voce> out = new ArrayList<>(of(server).players.values());
		out.removeIf(v -> v.total() == 0);
		out.sort(Comparator.comparingInt(Voce::total).reversed().thenComparingInt(Voce::played).thenComparing(Voce::name));
		return out.subList(0, Math.min(many, out.size()));
	}
}
