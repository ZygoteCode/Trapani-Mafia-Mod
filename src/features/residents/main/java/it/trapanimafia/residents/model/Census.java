package it.trapanimafia.residents.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The persistent population of Trapani (saved as a Fabric attachment of the overworld).
 * {@link #VERSION} drives migrations of saved censuses ({@link it.trapanimafia.residents.gen.Ruoli}): since the second one each police force is at its own station, and
 * somebody may have a part in the story ({@link #role}).
 */
public final class Census {
	public static final int VERSION = 2;

	public static final Codec<Census> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("version").forGetter(c -> c.version),
			Codec.LONG.fieldOf("seed").forGetter(c -> c.seed),
			Codec.STRING.optionalFieldOf("city_data", "").forGetter(c -> c.cityDataStamp),
			Resident.CODEC.listOf().fieldOf("residents").forGetter(c -> c.residents),
			Codec.unboundedMap(Codec.STRING, UUIDUtil.CODEC).optionalFieldOf("roles", Map.of()).forGetter(c -> c.roles)
	).apply(i, Census::new));

	private final int version;
	public final long seed;
	public final String cityDataStamp;
	private final List<Resident> residents;
	private final Map<UUID, Resident> byId = new HashMap<>();
	private final Map<String, UUID> roles;
	/** Goes up when somebody comes, goes or changes trade: what has been worked out from the census is worked out again. */
	private int changes;

	public Census(int version, long seed, String cityDataStamp, List<Resident> residents) {
		this(version, seed, cityDataStamp, residents, Map.of());
	}

	public Census(int version, long seed, String cityDataStamp, List<Resident> residents, Map<String, UUID> roles) {
		this.roles = Map.copyOf(roles);
		this.version = version;
		this.seed = seed;
		this.cityDataStamp = cityDataStamp;
		this.residents = new ArrayList<>(residents);
		for (Resident r : this.residents) {
			byId.put(r.id(), r);
		}
	}

	/** Somebody new in the town: a child born here (phase 16). */
	public synchronized void add(Resident r) {
		if (!byId.containsKey(r.id())) {
			residents.add(r);
			byId.put(r.id(), r);
			changes++;
		}
	}

	/** Somebody has gone, or does something else for a living. */
	public synchronized void changed() {
		changes++;
	}

	public int changes() {
		return changes;
	}

	public int version() {
		return version;
	}

	public List<Resident> residents() {
		return Collections.unmodifiableList(residents);
	}

	public Resident get(UUID id) {
		return byId.get(id);
	}

	/** Who has a part in the story ("maresciallo"), or null. */
	public Resident role(String name) {
		UUID id = roles.get(name);
		return id == null ? null : byId.get(id);
	}

	public Map<String, UUID> roles() {
		return roles;
	}

	public int size() {
		return residents.size();
	}

	public List<Resident> household(int household) {
		List<Resident> out = new ArrayList<>();
		for (Resident r : residents) {
			if (r.home().household() == household) {
				out.add(r);
			}
		}
		return out;
	}
}
