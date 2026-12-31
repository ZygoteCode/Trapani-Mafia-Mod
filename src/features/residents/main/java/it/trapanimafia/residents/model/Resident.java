package it.trapanimafia.residents.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A persistent virtual citizen of Trapani. Identity, home and job rarely change and are immutable records;
 * money, faction and relationships with players are mutable. Places are stored as block coordinates plus the
 * OSM reference of the building, so a re-import of the city data never breaks a saved census.
 */
public final class Resident {
	/** Who the resident is. Names are generated: no real private person is represented. */
	public record Identity(UUID id, int index, String firstName, String lastName, String nickname, boolean female, int age,
						   int appearance, float scale, List<String> traits) {
		public static final Codec<Identity> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(Identity::id),
				Codec.INT.fieldOf("index").forGetter(Identity::index),
				Codec.STRING.fieldOf("first").forGetter(Identity::firstName),
				Codec.STRING.fieldOf("last").forGetter(Identity::lastName),
				Codec.STRING.optionalFieldOf("nick", "").forGetter(Identity::nickname),
				Codec.BOOL.fieldOf("female").forGetter(Identity::female),
				Codec.INT.fieldOf("age").forGetter(Identity::age),
				Codec.INT.fieldOf("appearance").forGetter(Identity::appearance),
				Codec.FLOAT.optionalFieldOf("scale", 1f).forGetter(Identity::scale),
				Codec.STRING.listOf().optionalFieldOf("traits", List.of()).forGetter(Identity::traits)
		).apply(i, Identity::new));
	}

	/** Where the resident lives: the front door column of their lot, the storey and the address. */
	public record Home(int doorX, int doorZ, int floor, long buildingRef, String street, String number, int household) {
		public static final Codec<Home> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("x").forGetter(Home::doorX),
				Codec.INT.fieldOf("z").forGetter(Home::doorZ),
				Codec.INT.optionalFieldOf("floor", 0).forGetter(Home::floor),
				Codec.LONG.optionalFieldOf("building", 0L).forGetter(Home::buildingRef),
				Codec.STRING.optionalFieldOf("street", "").forGetter(Home::street),
				Codec.STRING.optionalFieldOf("number", "").forGetter(Home::number),
				Codec.INT.optionalFieldOf("household", -1).forGetter(Home::household)
		).apply(i, Home::letta));

		/** A home as it was written down: its door may have moved to the side of the street since (Porte). */
		private static Home letta(int x, int z, int floor, long building, String street, String number, int household) {
			int[] now = it.trapanimafia.world.city.Porte.adesso(x, z);
			return new Home(now == null ? x : now[0], now == null ? z : now[1], floor, building, street, number, household);
		}
	}

	/** Job and workplace ({@code hasPlace() == false} for jobs without a fixed place). */
	public record Work(String profession, int x, int z, long poiRef, String placeName) {
		public static final int NONE = Integer.MIN_VALUE;
		public static final Codec<Work> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("profession").forGetter(Work::profession),
				Codec.INT.optionalFieldOf("x", NONE).forGetter(Work::x),
				Codec.INT.optionalFieldOf("z", NONE).forGetter(Work::z),
				Codec.LONG.optionalFieldOf("poi", 0L).forGetter(Work::poiRef),
				Codec.STRING.optionalFieldOf("place", "").forGetter(Work::placeName)
		).apply(i, Work::new));

		public Profession job() {
			return Profession.byName(profession);
		}

		public boolean hasPlace() {
			return x != NONE;
		}
	}

	/** Habitual places: favourite bar, evening stroll spot, parish church. */
	public record Habits(int barX, int barZ, int strollX, int strollZ, int churchX, int churchZ, int scheduleOffsetMinutes) {
		public static final Codec<Habits> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("bar_x").forGetter(Habits::barX),
				Codec.INT.fieldOf("bar_z").forGetter(Habits::barZ),
				Codec.INT.fieldOf("stroll_x").forGetter(Habits::strollX),
				Codec.INT.fieldOf("stroll_z").forGetter(Habits::strollZ),
				Codec.INT.fieldOf("church_x").forGetter(Habits::churchX),
				Codec.INT.fieldOf("church_z").forGetter(Habits::churchZ),
				Codec.INT.optionalFieldOf("offset", 0).forGetter(Habits::scheduleOffsetMinutes)
		).apply(i, Habits::new));
	}

	/** Family links and friends (resident ids). */
	public record Family(List<UUID> parents, List<UUID> children, List<UUID> friends, UUID spouse) {
		private static final UUID NOBODY = new UUID(0, 0);
		public static final Codec<Family> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.listOf().optionalFieldOf("parents", List.of()).forGetter(Family::parents),
				UUIDUtil.CODEC.listOf().optionalFieldOf("children", List.of()).forGetter(Family::children),
				UUIDUtil.CODEC.listOf().optionalFieldOf("friends", List.of()).forGetter(Family::friends),
				UUIDUtil.CODEC.optionalFieldOf("spouse", NOBODY).forGetter(f -> f.spouse() == null ? NOBODY : f.spouse())
		).apply(i, (p, c, f, s) -> new Family(p, c, f, NOBODY.equals(s) ? null : s)));

		public boolean isRelative(UUID other) {
			return other.equals(spouse) || parents.contains(other) || children.contains(other);
		}
	}

	/** Relationship between this resident and one player. */
	public static final class Relation {
		public static final Codec<Relation> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.optionalFieldOf("affinity", 0).forGetter(r -> r.affinity),
				Codec.INT.optionalFieldOf("trust", 0).forGetter(r -> r.trust),
				Codec.INT.optionalFieldOf("met", 0).forGetter(r -> r.timesMet),
				Codec.LONG.optionalFieldOf("last_day", -1L).forGetter(r -> r.lastMetDay),
				Codec.BOOL.optionalFieldOf("known", false).forGetter(r -> r.knowsName),
				Codec.STRING.listOf().optionalFieldOf("memories", List.of()).forGetter(r -> r.memories)
		).apply(i, Relation::new));

		public static final int MAX_MEMORIES = 8;
		public int affinity;
		public int trust;
		public int timesMet;
		public long lastMetDay;
		public boolean knowsName;
		public final List<String> memories;

		public Relation() {
			this(0, 0, 0, -1, false, List.of());
		}

		private Relation(int affinity, int trust, int met, long lastDay, boolean known, List<String> memories) {
			this.affinity = affinity;
			this.trust = trust;
			this.timesMet = met;
			this.lastMetDay = lastDay;
			this.knowsName = known;
			this.memories = new ArrayList<>(memories);
		}

		public void remember(String memory) {
			memories.add(memory);
			while (memories.size() > MAX_MEMORIES) {
				memories.removeFirst();
			}
		}

		public void changeAffinity(int delta) {
			affinity = Math.clamp(affinity + delta, -100, 100);
		}

		public void changeTrust(int delta) {
			trust = Math.clamp(trust + delta, -100, 100);
		}
	}

	public static final Codec<Resident> CODEC = RecordCodecBuilder.create(i -> i.group(
			Identity.CODEC.fieldOf("identity").forGetter(Resident::identity),
			Home.CODEC.fieldOf("home").forGetter(Resident::home),
			Work.CODEC.fieldOf("work").forGetter(Resident::work),
			Habits.CODEC.fieldOf("habits").forGetter(Resident::habits),
			Family.CODEC.fieldOf("family").forGetter(Resident::family),
			Codec.LONG.optionalFieldOf("money", 0L).forGetter(r -> r.money),
			Codec.STRING.optionalFieldOf("faction", "").forGetter(r -> r.faction),
			Codec.INT.optionalFieldOf("faction_rank", 0).forGetter(r -> r.factionRank),
			Codec.unboundedMap(Codec.STRING, Relation.CODEC).optionalFieldOf("relations", Map.of()).forGetter(Resident::relationsByString),
			Codec.BOOL.optionalFieldOf("alive", true).forGetter(r -> r.alive)
	).apply(i, Resident::new));

	/** Who somebody is, where they live, what they do, whom they are related to, as they are saved: written once, until one of these is another. */
	private record Scritto(Identity identity, Home home, Work work, Habits habits, Family family, byte[] bytes) {
	}

	private volatile Scritto scritto;

	/** For {@link Compatto}: what does not change from one saving to the next. */
	byte[] scritto() throws java.io.IOException {
		Scritto w = scritto;
		if (w == null || w.identity != identity || w.home != home || w.work != work || w.habits != habits || w.family != family) {
			Scritto now = new Scritto(identity, home, work, habits, family, null);
			net.minecraft.nbt.CompoundTag all = new net.minecraft.nbt.CompoundTag();
			all.put("identity", Identity.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, now.identity).getOrThrow());
			all.put("home", Home.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, now.home).getOrThrow());
			all.put("work", Work.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, now.work).getOrThrow());
			all.put("habits", Habits.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, now.habits).getOrThrow());
			all.put("family", Family.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, now.family).getOrThrow());
			java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(700);
			net.minecraft.nbt.NbtIo.write(all, new java.io.DataOutputStream(out));
			scritto = w = new Scritto(now.identity, now.home, now.work, now.habits, now.family, out.toByteArray());
		}
		return w.bytes;
	}

	private Identity identity;
	private Home home;
	private Work work;
	private Habits habits;
	private Family family;
	public long money;
	public String faction;
	public int factionRank;
	private final Map<UUID, Relation> relations = new HashMap<>();
	public boolean alive;
	private final Set<Trait> traitSet;

	// ---- runtime only (never saved): recomputed by the routine planner
	public Activity activity = Activity.HOME;
	public int targetX, targetZ;
	public long lastPlannedTick = Long.MIN_VALUE;
	/** Which one of those who do the same job in the same place they are, from 0, and how many they are: the census says so ({@link Census}), each time somebody comes or goes; -1 before it has. */
	public int turno = -1, colleghi = 1;
	/** Whether what they do now is not their habit but the day's: a stall at the market, the concert in the square. */
	public boolean onDuty;
	/** The walk they are on while nobody sees them, or null: they are where their activity is. */
	public it.trapanimafia.residents.sim.Journey journey;

	public Resident(Identity identity, Home home, Work work, Habits habits, Family family, long money, String faction,
					int factionRank, Map<String, Relation> relations, boolean alive) {
		this.identity = identity;
		this.home = home;
		this.work = work;
		this.habits = habits;
		this.family = family;
		this.money = money;
		this.faction = faction;
		this.factionRank = factionRank;
		this.alive = alive;
		relations.forEach((k, v) -> {
			try {
				this.relations.put(UUID.fromString(k), v);
			} catch (IllegalArgumentException ignored) {
				// corrupted key: drop it rather than failing the whole census
			}
		});
		EnumSet<Trait> set = EnumSet.noneOf(Trait.class);
		for (String t : identity.traits()) {
			Trait trait = Trait.byName(t);
			if (trait != null) {
				set.add(trait);
			}
		}
		this.traitSet = set;
		this.targetX = home.doorX();
		this.targetZ = home.doorZ();
	}

	/** The same person, with their home, family and acquaintances, under another name and in another place of work. */
	public Resident as(Identity identity, Work work) {
		return new Resident(identity, home, work, habits, family, money, faction, factionRank, relationsByString(), alive);
	}

	/** Gives back what they thought of a player: those of the towns of the province are made again, their friendships are not. */
	public void know(UUID player, Relation relation) {
		relations.put(player, relation);
	}

	/** How many players know them. */
	public int relationCount() {
		return relations.size();
	}

	/** What this person thinks of each player, by the number of the player as text. */
	public Map<String, Relation> relationsByString() {
		Map<String, Relation> out = new HashMap<>();
		relations.forEach((k, v) -> out.put(k.toString(), v));
		return out;
	}

	public Identity identity() {
		return identity;
	}

	public UUID id() {
		return identity.id();
	}

	/** The same person, a year older ({@link Eta}). */
	public void setIdentity(Identity identity) {
		if (!identity.id().equals(this.identity.id())) {
			throw new IllegalArgumentException("somebody else: " + identity.id());
		}
		this.identity = identity;
	}

	public Home home() {
		return home;
	}

	public Work work() {
		return work;
	}

	public Habits habits() {
		return habits;
	}

	public Family family() {
		return family;
	}

	public void setFamily(Family family) {
		this.family = family;
	}

	public void setHome(Home home) {
		this.home = home;
	}

	public void setWork(Work work) {
		this.work = work;
	}

	public Profession profession() {
		return work.job();
	}

	public boolean has(Trait trait) {
		return traitSet.contains(trait);
	}

	public Set<Trait> traits() {
		return traitSet;
	}

	public String fullName() {
		return identity.firstName() + " " + identity.lastName();
	}

	/** How the city calls them: nickname if any ("Peppe 'u Pisciaru"), otherwise first and last name. */
	public String displayName() {
		return identity.nickname().isEmpty() ? fullName() : identity.firstName() + " " + identity.nickname();
	}

	public Relation relation(UUID player) {
		return relations.computeIfAbsent(player, k -> new Relation());
	}

	public Relation relationOrNull(UUID player) {
		return relations.get(player);
	}

	public Map<UUID, Relation> relations() {
		return relations;
	}
}
