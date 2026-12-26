package it.trapanimafia.events;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * The births (phase 16 [NC-28]): the census lives, and children are born. Twice a cycle, about as many as are born in Trapani in a year for a town this
 * size, a couple of the town has a child: it is written in the census with its parents and its home, the pink or the light blue bow goes beside the front
 * door for a week, the Gazzetta tells it, and whoever speaks to the parents in those days can wish them well. The deaths of old age are those of {@link Lutto}.
 */
public final class Nascite implements DialogueOptions.Provider {
	/** The days of the cycle a child is born, and how long the bow stays on the door. */
	static final int[] DAYS = {6, 20};
	static final int BOW_DAYS = 7;

	/** The last birth: the child, the day, where its bow is. */
	record Data(String child, long day, long bow) {
		static final Data NONE = new Data("", Long.MIN_VALUE, Long.MIN_VALUE);
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.optionalFieldOf("child", "").forGetter(Data::child),
				Codec.LONG.optionalFieldOf("day", Long.MIN_VALUE).forGetter(Data::day),
				Codec.LONG.optionalFieldOf("bow", Long.MIN_VALUE).forGetter(Data::bow)
		).apply(i, Data::new));
	}

	private static volatile Data now = Data.NONE;

	private Nascite() {
	}

	static void register() {
		DialogueOptions.register(new Nascite());
		NewsDesk.addSpecial(day -> now.day() == day && !now.child().isEmpty() ? "trapani_mafia.news.special.nascita" : null);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 100 == 61) {
				tick(level);
			}
		});
	}

	/** What the sheet of a parish says of a child born near it in the last days (phase 23 [CC-48]), or null. */
	public static Component annuncio(int x, int z, long day) {
		Data d = now;
		Resident child = d.child().isEmpty() || day < d.day() || day - d.day() >= BOW_DAYS ? null : ResidentsFeature.resident(UUID.fromString(d.child()));
		if (child == null || Math.hypot(child.home().doorX() - x, child.home().doorZ() - z) > 420) {
			return null;
		}
		return Component.translatable("trapani_mafia.parrocchia.foglio.nascita", child.identity().firstName(), child.home().street());
	}

	static boolean birthDay(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return cycle == DAYS[0] || cycle == DAYS[1];
	}

	/** The mother of the day's child: a woman between 24 and 42 with a husband, of no organisation, chosen by the day among those of the town. Pure. */
	static Resident mother(Census census, long day) {
		Resident best = null;
		long bestHash = Long.MAX_VALUE;
		for (Resident r : census.residents()) {
			Resident.Family f = r.family();
			if (!r.alive || !r.identity().female() || r.identity().age() < 24 || r.identity().age() > 42 || f.spouse() == null || !r.faction.isEmpty()) {
				continue;
			}
			Resident husband = census.get(f.spouse());
			if (husband == null || !husband.alive || f.children().size() >= 3) {
				continue;
			}
			long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0xB1D7L);
			if (h < bestHash) {
				bestHash = h;
				best = r;
			}
		}
		return best;
	}

	/** The child: a new citizen of the town with its name, its parents' home, its family. Pure but for the census, where it is written. */
	static Resident born(Census census, Resident mother, long day) {
		Resident father = census.get(mother.family().spouse());
		SplittableRandom rng = new SplittableRandom(CityHash.mix(day * 0x9E3779B97F4A7C15L ^ mother.id().getMostSignificantBits()));
		boolean girl = rng.nextBoolean();
		String first = NameBank.firstName(girl, 0, rng), last = father.identity().lastName();
		UUID id = new UUID(CityHash.mix(day ^ 0x5EEDL) ^ mother.id().getMostSignificantBits(), CityHash.mix(day * 31 + 7) ^ mother.id().getLeastSignificantBits());
		Resident.Identity identity = new Resident.Identity(id, census.size(), first, last, "", girl, 0, rng.nextInt(1 << 20), 0.45f, List.of());
		Resident.Work work = new Resident.Work("BAMBINO", Resident.Work.NONE, Resident.Work.NONE, 0, "");
		Resident child = new Resident(identity, mother.home(), work, mother.habits(), new Resident.Family(List.of(mother.id(), father.id()), List.of(), List.of(), null),
				0, "", 0, Map.of(), true);
		for (Resident parent : List.of(mother, father)) {
			Resident.Family f = parent.family();
			List<UUID> kids = new ArrayList<>(f.children());
			kids.add(id);
			parent.setFamily(new Resident.Family(f.parents(), kids, f.friends(), f.spouse()));
		}
		census.add(child);
		return child;
	}

	/** Who is told of a birth: the mother and the child (phase 27 [OS-21]). */
	@FunctionalInterface
	public interface Nato {
		void fatto(net.minecraft.server.MinecraftServer server, Resident mother, Resident child);
	}

	public static volatile Nato nato = (server, mother, child) -> {
	};

	/** A child who would not wait for its day: written in the census like the others when the mother is of the city, married, and no other bow is on a door. @return the child, or null */
	public static Resident nasce(net.minecraft.server.MinecraftServer server, Resident mother) {
		Census census = ResidentsFeature.census();
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		Data d = server.overworld().getAttachedOrElse(EventsFeature.NASCITE, Data.NONE);
		Resident father = census == null || census.get(mother.id()) == null || mother.family().spouse() == null ? null : census.get(mother.family().spouse());
		if (father == null || d.bow() != Long.MIN_VALUE || d.day() == day) {
			return null;
		}
		Resident child = born(census, mother, day);
		ResidentsFeature.markDirty();
		now = new Data(child.id().toString(), day, Long.MIN_VALUE);
		server.overworld().setAttached(EventsFeature.NASCITE, now);
		return child;
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Data d = city.getServer().overworld().getAttachedOrElse(EventsFeature.NASCITE, Data.NONE);
		now = d;
		Census census = ResidentsFeature.census();
		if (census != null && birthDay(day) && hour >= 7 && d.day() != day && census.size() > 400) {
			Resident mother = mother(census, day);
			if (mother != null) {
				Resident child = born(census, mother, day);
				ResidentsFeature.markDirty();
				d = new Data(child.id().toString(), day, Long.MIN_VALUE);
				save(city, d);
				nato.fatto(city.getServer(), mother, child);
			}
		}
		// the bow: put beside the door when the street is loaded, taken away after a week
		if (!d.child().isEmpty() && d.bow() == Long.MIN_VALUE && day - d.day() < BOW_DAYS) {
			Resident child = ResidentsFeature.resident(UUID.fromString(d.child()));
			if (child != null) {
				long at = hang(city, child);
				if (at != Long.MIN_VALUE) {
					save(city, new Data(d.child(), d.day(), at));
				}
			}
		} else if (d.bow() != Long.MIN_VALUE && day - d.day() >= BOW_DAYS) {
			BlockPos pos = BlockPos.of(d.bow());
			if (city.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null) {
				String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(city.getBlockState(pos).getBlock()).getPath();
				if (path.startsWith("fiocco_")) {
					city.removeBlock(pos, false);
				}
				save(city, new Data(d.child(), d.day(), Long.MIN_VALUE - 1));
			}
		}
	}

	private static void save(ServerLevel city, Data d) {
		city.getServer().overworld().setAttached(EventsFeature.NASCITE, d);
		now = d;
	}

	/** The bow on the wall beside the front door, at the height of a man; where it went, or MIN_VALUE when the street is not there yet. */
	private static long hang(ServerLevel city, Resident child) {
		int x = child.home().doorX(), z = child.home().doorZ();
		if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return Long.MIN_VALUE;
		}
		Block bow = it.trapanimafia.arredi.ArrediInterni.all().get(child.identity().female() ? "fiocco_rosa" : "fiocco_azzurro");
		if (bow == null) {
			return Long.MIN_VALUE + 1;
		}
		int y = CityTerrain.standY(x, z) + 1;
		for (int r = 1; r <= 3; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					BlockPos cell = new BlockPos(x + dx, y, z + dz);
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r || !city.getBlockState(cell).isAir()) {
						continue;
					}
					for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
						BlockPos wall = cell.relative(side.getOpposite());
						if (city.getBlockState(wall).isCollisionShapeFullBlock(city, wall) && city.getBlockState(cell.relative(side)).isAir()) {
							city.setBlock(cell, bow.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, side), Block.UPDATE_ALL);
							return cell.asLong();
						}
					}
				}
			}
		}
		return Long.MIN_VALUE + 1;
	}

	/** Whether a citizen is a parent of the week's child. */
	private static boolean parent(Resident r, long day) {
		if (now.child().isEmpty() || day - now.day() >= BOW_DAYS || day < now.day()) {
			return false;
		}
		Resident child = ResidentsFeature.resident(UUID.fromString(now.child()));
		return child != null && child.family().parents().contains(r.id());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (parent(r, day) && !r.relation(p.getUUID()).memories.contains("auguri:" + now.child())) {
			out.add(new DialogueOptions.Option("auguri", Component.translatable("trapani_mafia.nascite.auguri"), 36));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"auguri".equals(id)) {
			return null;
		}
		Resident child = ResidentsFeature.resident(UUID.fromString(now.child()));
		r.relation(p.getUUID()).remember("auguri:" + now.child());
		r.relation(p.getUUID()).changeAffinity(6);
		ResidentsFeature.markDirty();
		String name = child == null ? "" : child.identity().firstName();
		String key = child != null && child.identity().female() ? "trapani_mafia.nascite.grazie_lei" : "trapani_mafia.nascite.grazie_lui";
		String ital = it.trapanimafia.core.ModLang.text("it_it", key, name), eng = it.trapanimafia.core.ModLang.text("en_us", key, name), sic = it.trapanimafia.core.ModLang.text("scn_it", key, name);
		String main = switch (it.trapanimafia.core.TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new it.trapanimafia.dialogue.Spoken(main, ital, eng, "comune"));
	}

	/** For the tests. */
	static Map<String, Integer> born(Census census, long from, long days) {
		Map<String, Integer> out = new HashMap<>();
		for (long d = from; d < from + days; d++) {
			if (birthDay(d)) {
				Resident m = mother(census, d);
				if (m != null) {
					Resident c = born(census, m, d);
					out.merge(c.identity().female() ? "bambine" : "bambini", 1, Integer::sum);
				}
			}
		}
		return out;
	}
}
