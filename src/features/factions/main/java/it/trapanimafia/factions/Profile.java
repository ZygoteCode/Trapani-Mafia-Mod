package it.trapanimafia.factions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The player's place in Trapani: chosen role, organisation and rank, reputations (with each organisation,
 * with justice and with the city), heat (how much the police are looking for them) and family.
 */
public record Profile(boolean chosen, String role, String faction, int rank, Map<String, Integer> reputation, int heat,
					  List<UUID> family, String familyName, List<String> flags) {
	public static final String JUSTICE = "giustizia";
	public static final String CITY = "citta";
	public static final Profile NONE = new Profile(false, "", "", 0, Map.of(), 0, List.of(), "", List.of());

	public static final Codec<Profile> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.BOOL.fieldOf("chosen").forGetter(Profile::chosen),
			Codec.STRING.optionalFieldOf("role", "").forGetter(Profile::role),
			Codec.STRING.optionalFieldOf("faction", "").forGetter(Profile::faction),
			Codec.INT.optionalFieldOf("rank", 0).forGetter(Profile::rank),
			Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("reputation", Map.of()).forGetter(Profile::reputation),
			Codec.INT.optionalFieldOf("heat", 0).forGetter(Profile::heat),
			UUIDUtil.CODEC.listOf().optionalFieldOf("family", List.of()).forGetter(Profile::family),
			Codec.STRING.optionalFieldOf("family_name", "").forGetter(Profile::familyName),
			Codec.STRING.listOf().optionalFieldOf("flags", List.of()).forGetter(Profile::flags)
	).apply(i, Profile::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, Profile> STREAM_CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeBoolean(p.chosen);
				buf.writeUtf(p.role, 32);
				buf.writeUtf(p.faction, 64);
				buf.writeVarInt(p.rank);
				// the same caps as the reader (32 reputations, 16 relatives, 64 flags), or every later field would shift
				List<Map.Entry<String, Integer>> rep = p.reputation.entrySet().stream().limit(32).toList();
				buf.writeVarInt(rep.size());
				rep.forEach(e -> {
					buf.writeUtf(e.getKey(), 64);
					buf.writeVarInt(e.getValue() + 1000);
				});
				buf.writeVarInt(p.heat);
				List<UUID> family = p.family.subList(0, Math.min(16, p.family.size()));
				buf.writeVarInt(family.size());
				family.forEach(buf::writeUUID);
				buf.writeUtf(p.familyName, 64);
				List<String> flags = p.flags.subList(Math.max(0, p.flags.size() - 64), p.flags.size());
				buf.writeVarInt(flags.size());
				flags.forEach(f -> buf.writeUtf(f, 64));
			},
			buf -> {
				boolean chosen = buf.readBoolean();
				String role = buf.readUtf(32);
				String faction = buf.readUtf(64);
				int rank = buf.readVarInt();
				int n = Math.min(32, buf.readVarInt());
				Map<String, Integer> rep = new HashMap<>();
				for (int k = 0; k < n; k++) {
					rep.put(buf.readUtf(64), buf.readVarInt() - 1000);
				}
				int heat = buf.readVarInt();
				int nf = Math.min(16, buf.readVarInt());
				List<UUID> fam = new ArrayList<>();
				for (int k = 0; k < nf; k++) {
					fam.add(buf.readUUID());
				}
				String familyName = buf.readUtf(64);
				int nfl = Math.min(64, buf.readVarInt());
				List<String> flags = new ArrayList<>();
				for (int k = 0; k < nfl; k++) {
					flags.add(buf.readUtf(64));
				}
				return new Profile(chosen, role, faction, rank, Map.copyOf(rep), heat, List.copyOf(fam), familyName, List.copyOf(flags));
			});

	public Faction factionEnum() {
		return Faction.byId(faction);
	}

	public int rep(String key) {
		return reputation.getOrDefault(key, 0);
	}

	public boolean has(String flag) {
		return flags.contains(flag);
	}

	public Profile withReputation(String key, int delta) {
		Map<String, Integer> m = new HashMap<>(reputation);
		m.merge(key, delta, (a, b) -> Math.clamp(a + b, -100, 100));
		return new Profile(chosen, role, faction, rank, Map.copyOf(m), heat, family, familyName, flags);
	}

	public Profile withRank(int newRank) {
		return new Profile(chosen, role, faction, Math.clamp(newRank, 0, Faction.RANKS.length - 1), reputation, heat, family, familyName, flags);
	}

	public Profile withHeat(int newHeat) {
		return new Profile(chosen, role, faction, rank, reputation, Math.clamp(newHeat, 0, 5), family, familyName, flags);
	}

	public Profile withFlag(String flag) {
		if (flags.contains(flag)) {
			return this;
		}
		List<String> l = new ArrayList<>(flags);
		l.add(flag);
		return new Profile(chosen, role, faction, rank, reputation, heat, family, familyName, List.copyOf(l));
	}

	public Profile withoutFlag(String flag) {
		if (!flags.contains(flag)) {
			return this;
		}
		List<String> l = new ArrayList<>(flags);
		l.remove(flag);
		return new Profile(chosen, role, faction, rank, reputation, heat, family, familyName, List.copyOf(l));
	}

	public Profile withFaction(String newFaction, int newRank) {
		return new Profile(chosen, role, newFaction, newRank, reputation, heat, family, familyName, flags);
	}
}
