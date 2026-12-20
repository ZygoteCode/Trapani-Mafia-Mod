package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The bag put out on the wrong day and the bulky things left at a corner (phase 19 [UL-4]): twice a cycle, at a corner of the outskirts far from churches
 * and doors, the bags begin to pile up, one more each day; on the second day the sign of the Polizia Municipale goes up, the gulls come. Whoever tells a
 * vigile has the team sent: the bags are gone the day after, the bulky things in three days, the time to book the truck; whoever has the patience can take
 * the bags away one by one, and the quarter is grateful. Left alone, after a week the Comune takes everything anyway. Never in a holy place, never before a
 * memorial.
 */
final class Cumuli implements DialogueOptions.Provider {
	/** The days of the cycle a pile begins: the bags, then the bulky things. */
	static final int BAGS_DAY = 5, BULKY_DAY = 19;
	/** After how many days the sign, after how many the Comune takes all; at most how many bags; the days the team takes once told. */
	static final int SIGN_AFTER = 2, GONE_AFTER = 7, BAGS = 5, TEAM_BAGS = 1, TEAM_BULKY = 3, CLEAN_A_DAY = 5;
	static final List<Quartiere> OUTSKIRTS = List.of(Quartiere.FONTANELLE_MILO, Quartiere.VILLA_ROSINA, Quartiere.CONTRADE, Quartiere.SANT_ALBERTO, Quartiere.FONTANELLE_SUD,
			Quartiere.CAPPUCCINELLI);

	/** A pile: bags or bulky things, where, since when, when it was told to the vigili, the blocks it has in the street. */
	record Cumulo(String kind, int x, int z, long since, long told, List<Long> blocks) {
		static final Codec<Cumulo> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("kind").forGetter(Cumulo::kind),
				Codec.INT.fieldOf("x").forGetter(Cumulo::x),
				Codec.INT.fieldOf("z").forGetter(Cumulo::z),
				Codec.LONG.fieldOf("since").forGetter(Cumulo::since),
				Codec.LONG.optionalFieldOf("told", Long.MIN_VALUE).forGetter(Cumulo::told),
				Codec.LONG.listOf().optionalFieldOf("blocks", List.of()).forGetter(Cumulo::blocks)
		).apply(i, Cumulo::new));

		boolean bulky() {
			return "ingombranti".equals(kind);
		}

		Cumulo withBlocks(List<Long> b) {
			return new Cumulo(kind, x, z, since, told, List.copyOf(b));
		}

		Cumulo told(long day) {
			return new Cumulo(kind, x, z, since, day, blocks);
		}
	}

	record Data(List<Cumulo> piles, long lastDay) {
		static final Data NONE = new Data(List.of(), Long.MIN_VALUE);
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Cumulo.CODEC.listOf().optionalFieldOf("piles", List.of()).forGetter(Data::piles),
				Codec.LONG.optionalFieldOf("last", Long.MIN_VALUE).forGetter(Data::lastDay)
		).apply(i, Data::new));
	}

	private static volatile Data now = Data.NONE;
	private static final Map<UUID, Long> CLEANED_DAY = new HashMap<>();
	private static final Map<UUID, Integer> CLEANED = new HashMap<>();

	private Cumuli() {
	}

	static void register() {
		DialogueOptions.register(new Cumuli());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 100 == 47) {
				tick(level);
			}
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> level instanceof ServerLevel city && player instanceof ServerPlayer p ? clean(city, p, hit.getBlockPos())
				: InteractionResult.PASS);
	}

	/**
	 * Where a pile begins on a day: a street point in a quarter of the outskirts, by a door of the quarter but not before it, away from churches; always the
	 * same on a day. Pure but for the census and the city, which it only reads.
	 */
	static int[] spot(CityRepository.Loaded city, Census census, List<PlaceBook.Place> churches, long day) {
		List<Resident> homes = new ArrayList<>();
		for (Resident r : census.residents()) {
			if (r.alive && r.home() != null && OUTSKIRTS.contains(Quartiere.at(r.home().doorX(), r.home().doorZ()))) {
				homes.add(r);
			}
		}
		if (homes.isEmpty()) {
			return null;
		}
		long h = CityHash.mix(day * 0xC0A11L + 17);
		for (int tries = 0; tries < 24; tries++, h = CityHash.mix(h)) {
			Resident r = homes.get((int) Math.floorMod(h, (long) homes.size()));
			double a = (h >>> 20) % 628 / 100.0;
			CityLocator.StreetHit hit = CityLocator.nearestStreet(city, r.home().doorX() + Math.cos(a) * 14, r.home().doorZ() + Math.sin(a) * 14, 20);
			if (hit == null) {
				continue;
			}
			PlaceBook.Place church = PlaceBook.nearest(churches, hit.x(), hit.z());
			if (church != null && Math.hypot(church.x() - hit.x(), church.z() - hit.z()) < 40) {
				continue;
			}
			boolean door = false;
			for (Resident o : homes) {
				if (Math.abs(o.home().doorX() - hit.x()) < 6 && Math.abs(o.home().doorZ() - hit.z()) < 6) {
					door = true;
					break;
				}
			}
			if (!door) {
				return new int[] {hit.x(), hit.z()};
			}
		}
		return null;
	}

	/** How many bags a pile has on a day: one more every day, up to five; the bulky things have two beside them. Pure. */
	static int bags(Cumulo c, long day) {
		return c.bulky() ? 2 : (int) Math.min(BAGS, 1 + Math.max(0, day - c.since()));
	}

	/** Whether a pile is gone on a day: the team after it was told, or the Comune after a week. Pure. */
	static boolean gone(Cumulo c, long day) {
		return day - c.since() >= GONE_AFTER || c.told() != Long.MIN_VALUE && day >= c.told() + (c.bulky() ? TEAM_BULKY : TEAM_BAGS);
	}

	private static void save(ServerLevel city, Data d) {
		city.getServer().overworld().setAttached(CivicFeature.CUMULI, d);
		now = d;
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		Data d = city.getServer().overworld().getAttachedOrElse(CivicFeature.CUMULI, Data.NONE);
		now = d;
		List<Cumulo> piles = new ArrayList<>(d.piles());
		boolean changed = false;
		int cycleDay = CityCalendar.cycleDay(day);
		Census census = ResidentsFeature.census();
		if (d.lastDay() != day && (cycleDay == BAGS_DAY || cycleDay == BULKY_DAY) && census != null && CityRepository.get() != null) {
			int[] at = spot(CityRepository.get(), census, PlaceBook.get().churches, day);
			if (at != null) {
				piles.add(new Cumulo(cycleDay == BULKY_DAY ? "ingombranti" : "sacchi", at[0], at[1], day, Long.MIN_VALUE, List.of()));
			}
			d = new Data(d.piles(), day);
			changed = true;
		}
		for (int k = piles.size() - 1; k >= 0; k--) {
			Cumulo c = piles.get(k);
			if (gone(c, day)) {
				if (clear(city, c)) {
					piles.remove(k);
					changed = true;
				}
				continue;
			}
			Cumulo grown = grow(city, c, day);
			if (grown != c) {
				piles.set(k, grown);
				changed = true;
			}
			// the gulls, now and then, when somebody is near
			if (city.getGameTime() % 600 == 247 && city.getNearestPlayer(c.x(), CityTerrain.standY(c.x(), c.z()), c.z(), 24, false) != null) {
				city.playSound(null, c.x() + 0.5, CityTerrain.standY(c.x(), c.z()) + 3, c.z() + 0.5, it.trapanimafia.personaggi.PersonaggiFeature.VERSO_GABBIANO, SoundSource.AMBIENT, 1f, 1f);
			}
		}
		if (changed) {
			save(city, new Data(List.copyOf(piles), d.lastDay()));
		}
	}

	/** The pile as it should be today: the bags it has, the sign from the second day, the bulky things. */
	private static Cumulo grow(ServerLevel city, Cumulo c, long day) {
		if (city.getChunkSource().getChunkNow(c.x() >> 4, c.z() >> 4) == null) {
			return c;
		}
		List<Long> blocks = new ArrayList<>(c.blocks());
		blocks.removeIf(at -> !mine(city, BlockPos.of(at)));
		int bags = (int) blocks.stream().filter(at -> name(city, BlockPos.of(at)).startsWith("sacc")).count();
		boolean sign = blocks.stream().anyMatch(at -> name(city, BlockPos.of(at)).equals("cartello_rifiuti"));
		boolean bulky = blocks.stream().anyMatch(at -> name(city, BlockPos.of(at)).equals("ingombranti"));
		int before = blocks.size();
		if (c.bulky() && !bulky) {
			put(city, c, blocks, "ingombranti", 0);
		}
		while (bags < bags(c, day) && put(city, c, blocks, bags % 2 == 0 ? "sacchi_neri" : "sacco_nero", 1)) {
			bags++;
		}
		if (!sign && day - c.since() >= SIGN_AFTER) {
			put(city, c, blocks, "cartello_rifiuti", 2);
		}
		return blocks.size() == before && blocks.size() == c.blocks().size() ? c : c.withBlocks(blocks);
	}

	private static String name(ServerLevel city, BlockPos pos) {
		return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(city.getBlockState(pos).getBlock()).getPath();
	}

	private static boolean mine(ServerLevel city, BlockPos pos) {
		String n = name(city, pos);
		return n.startsWith("sacc") || n.equals("ingombranti") || n.equals("cartello_rifiuti");
	}

	/** A piece of the pile in a free cell around its middle, at least {@code from} away. */
	private static boolean put(ServerLevel city, Cumulo c, List<Long> blocks, String piece, int from) {
		Block block = it.trapanimafia.arredi.ArrediInterni.all().get(piece);
		if (block == null) {
			return false;
		}
		int y = CityTerrain.standY(c.x(), c.z()) + 1;
		for (int r = from; r <= 2; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					BlockPos cell = new BlockPos(c.x() + dx, y, c.z() + dz);
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r || !city.getBlockState(cell).isAir() || !city.getBlockState(cell.above()).isAir() || !city.canSeeSky(cell)
							|| !city.getBlockState(cell.below()).isFaceSturdy(city, cell.below(), Direction.UP)) {
						continue;
					}
					if (block instanceof it.trapanimafia.arredi.MultiArredoBlock tall) {
						tall.placeWhole(city, cell, Direction.NORTH, Block.UPDATE_ALL);  // the sign on its pole, two blocks high
					} else {
						city.setBlock(cell, block.defaultBlockState(), Block.UPDATE_ALL);
					}
					blocks.add(cell.asLong());
					return true;
				}
			}
		}
		return false;
	}

	/** Takes a pile away; false while its street is not there to be cleaned. */
	private static boolean clear(ServerLevel city, Cumulo c) {
		if (city.getChunkSource().getChunkNow(c.x() >> 4, c.z() >> 4) == null && !c.blocks().isEmpty()) {
			return false;
		}
		for (long at : c.blocks()) {
			BlockPos pos = BlockPos.of(at);
			if (mine(city, pos)) {
				city.removeBlock(pos, false);
				if (name(city, pos.above()).equals("cartello_rifiuti")) {
					city.removeBlock(pos.above(), false);
				}
			}
		}
		return true;
	}

	/** A bag taken away by hand: gone from the pile, and the quarter is grateful, five times a day. */
	private static InteractionResult clean(ServerLevel city, ServerPlayer p, BlockPos pos) {
		if (!name(city, pos).startsWith("sacc")) {
			return InteractionResult.PASS;
		}
		Data d = now;
		for (int k = 0; k < d.piles().size(); k++) {
			Cumulo c = d.piles().get(k);
			if (!c.blocks().contains(pos.asLong())) {
				continue;
			}
			long day = CityCalendar.day(city.getOverworldClockTime());
			if (CLEANED_DAY.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				CLEANED_DAY.put(p.getUUID(), day);
				CLEANED.put(p.getUUID(), 0);
			}
			city.removeBlock(pos, false);
			List<Long> left = new ArrayList<>(c.blocks());
			left.remove(pos.asLong());
			List<Cumulo> piles = new ArrayList<>(d.piles());
			piles.set(k, c.withBlocks(left));
			save(city, new Data(List.copyOf(piles), d.lastDay()));
			int n = CLEANED.merge(p.getUUID(), 1, Integer::sum);
			if (n <= CLEAN_A_DAY) {
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			}
			p.sendOverlayMessage(Component.translatable("trapani_mafia.cumuli.raccolto").withStyle(ChatFormatting.GREEN));
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	// ------------------------------------------------------------------ telling a vigile

	private static Cumulo untold() {
		for (Cumulo c : now.piles()) {
			if (c.told() == Long.MIN_VALUE) {
				return c;
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Cumulo c = r.profession() == Profession.VIGILE ? untold() : null;
		if (c != null && Math.hypot(c.x() - p.getX(), c.z() - p.getZ()) < 600) {
			String street = CityPlaces.describe(CityRepository.get(), c.x(), c.z()).street();
			out.add(new DialogueOptions.Option("cumulo_segnala", Component.translatable(c.bulky() ? "trapani_mafia.cumuli.segnala_ingombranti" : "trapani_mafia.cumuli.segnala_sacchi",
					street == null ? "Trapani" : street), 55));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"cumulo_segnala".equals(id)) {
			return null;
		}
		Cumulo c = untold();
		if (c == null) {
			return null;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		List<Cumulo> piles = new ArrayList<>(now.piles());
		piles.set(piles.indexOf(c), c.told(day));
		save((ServerLevel) p.level(), new Data(List.copyOf(piles), now.lastDay()));
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
		String key = c.bulky() ? "trapani_mafia.cumuli.risposta_ingombranti" : "trapani_mafia.cumuli.risposta_sacchi";
		String ital = ModLang.text("it_it", key), eng = ModLang.text("en_us", key), sic = ModLang.text("scn_it", key);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new Spoken(main, ital, eng, "comune"));
	}
}
