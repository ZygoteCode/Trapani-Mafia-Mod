package it.trapanimafia.civic;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * "Commercio libero": the neighbourhood committee of the shops that do not pay the envelope, as the critical
 * consumption campaigns do (docs/studi/MAFIA_E_ANTIMAFIA.md, ideas 6-8). Three shops of the old town start it; a
 * shopkeeper who refuses the envelope joins it; every purchase in a committee shop supports it and, past growing
 * thresholds, another shop nearby joins too. The shops show a sticker by the door; the organisations know they never
 * pay. No reward beyond a little civic reputation: the point is where you spend your money.
 */
final class Committee {
	/** The register: the shops (OSM references), the support so far, the next threshold and who supported what today. */
	record Data(List<Long> shops, int support, int nextThreshold, Map<String, Long> supported, List<Long> stickers,
				List<Long> sheets, long sheetsDay) {
		static final Data EMPTY = new Data(List.of(), 0, THRESHOLDS[0], Map.of(), List.of(), List.of(), Long.MIN_VALUE);

		Data(List<Long> shops, int support, int nextThreshold, Map<String, Long> supported, List<Long> stickers) {
			this(shops, support, nextThreshold, supported, stickers, List.of(), Long.MIN_VALUE);
		}

		Data withShops(List<Long> s) {
			return new Data(s, support, nextThreshold, supported, stickers, sheets, sheetsDay);
		}

		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.listOf().optionalFieldOf("shops", List.of()).forGetter(Data::shops),
				Codec.INT.optionalFieldOf("support", 0).forGetter(Data::support),
				Codec.INT.optionalFieldOf("next", THRESHOLDS[0]).forGetter(Data::nextThreshold),
				Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("supported", Map.of()).forGetter(Data::supported),
				Codec.LONG.listOf().optionalFieldOf("stickers", List.of()).forGetter(Data::stickers),
				Codec.LONG.listOf().optionalFieldOf("sheets", List.of()).forGetter(Data::sheets),
				Codec.LONG.optionalFieldOf("sheets_day", Long.MIN_VALUE).forGetter(Data::sheetsDay)
		).apply(i, Data::new));
	}

	/** Purchases (one per player, shop and day) after which another shop joins. */
	static final int[] THRESHOLDS = {4, 10, 18, 28, 40, 55, 75};
	static final int SEED_SHOPS = 3;
	private static volatile Set<Long> members = Set.of();
	static volatile long lastJoinDay = Long.MIN_VALUE;

	private Committee() {
	}

	static Data data(MinecraftServer server) {
		Data d = server.overworld().getAttached(CivicFeature.COMMITTEE);
		return d == null ? Data.EMPTY : d;
	}

	private static void save(MinecraftServer server, Data d) {
		server.overworld().setAttached(CivicFeature.COMMITTEE, d);
		members = Set.copyOf(d.shops());
	}

	static boolean member(long ref) {
		return members.contains(ref);
	}

	static int nextThreshold(int current) {
		for (int t : THRESHOLDS) {
			if (t > current) {
				return t;
			}
		}
		return current + 25;
	}

	/** Shops of the city with somebody behind the counter: OSM reference -> shopkeeper. */
	static Map<Long, Resident> staffedShops() {
		Map<Long, Resident> out = new HashMap<>();
		if (ResidentsFeature.census() == null) {
			return out;
		}
		for (Resident r : ResidentsFeature.census().residents()) {
			if (r.alive && r.work().poiRef() != 0 && r.faction.isEmpty()) {
				out.putIfAbsent(r.work().poiRef(), r);
			}
		}
		return out;
	}

	private static Map<Long, Poi> pois() {
		Map<Long, Poi> out = new HashMap<>();
		CityRepository.Loaded city = CityRepository.get();
		if (city != null) {
			for (Poi p : city.data().pois()) {
				if (ShopCatalog.sells(p.kind())) {
					out.put(p.osmRef(), p);
				}
			}
		}
		return out;
	}

	/** On a new world: three shops of the old town near the Corso start the committee. */
	static void seed(MinecraftServer server) {
		Data d = data(server);
		members = Set.copyOf(d.shops());
		CityRepository.Loaded city = CityRepository.get();
		if (!d.shops().isEmpty() || city == null || ResidentsFeature.census() == null) {
			return;
		}
		int[] corso = city.streetMidpoint("Corso Vittorio Emanuele");
		Map<Long, Resident> staffed = staffedShops();
		List<Poi> candidates = new ArrayList<>();
		for (Poi p : pois().values()) {
			if (staffed.containsKey(p.osmRef()) && corso != null && Math.hypot(p.blockX() - corso[0], p.blockZ() - corso[1]) < 450) {
				candidates.add(p);
			}
		}
		candidates.sort((a, b) -> Long.compare(it.trapanimafia.world.gen.CityHash.mix(a.osmRef()), it.trapanimafia.world.gen.CityHash.mix(b.osmRef())));
		List<Long> seed = new ArrayList<>();
		for (Poi p : candidates) {
			if (seed.size() >= SEED_SHOPS) {
				break;
			}
			seed.add(p.osmRef());
		}
		save(server, new Data(List.copyOf(seed), 0, THRESHOLDS[0], Map.of(), List.of()));
		TrapaniMafiaMod.LOGGER.info("Comitato di quartiere: {} negozi", seed.size());
	}

	/** A shop joins (refused the envelope, or the support of the customers reached a threshold). */
	static boolean join(MinecraftServer server, long ref) {
		Data d = data(server);
		if (d.shops().contains(ref)) {
			return false;
		}
		List<Long> shops = new ArrayList<>(d.shops());
		shops.add(ref);
		save(server, d.withShops(List.copyOf(shops)));
		lastJoinDay = RoutinePlanner.day(server.overworld().getOverworldClockTime());
		return true;
	}

	/**
	 * A shop leaves the committee (a shopkeeper who withdrew the report, see {@link Antiracket}): its sticker comes off
	 * the door if the street is loaded, or is never put up. @return true if it was a member
	 */
	static boolean leave(MinecraftServer server, long ref) {
		Data d = data(server);
		if (!d.shops().contains(ref)) {
			return false;
		}
		List<Long> shops = new ArrayList<>(d.shops());
		shops.remove(ref);
		List<Long> stickers = new ArrayList<>(d.stickers());
		if (stickers.remove(ref)) {
			ServerLevel city = it.trapanimafia.world.TrapaniWorld.level(server);
			Poi poi = pois().get(ref);
			CityRepository.Loaded loaded = CityRepository.get();
			int[] door = poi == null || loaded == null ? null
					: ConfiscationPlanner.nearestDoor(loaded.data(), loaded.index(), poi.blockX(), poi.blockZ(), 16);
			if (city != null && door != null) {
				removeSticker(city, door[0], door[1]);
			}
		}
		save(server, new Data(List.copyOf(shops), d.support(), d.nextThreshold(), d.supported(), List.copyOf(stickers), d.sheets(), d.sheetsDay()));
		return true;
	}

	/** Takes the committee's sticker off the shop front around the door at (doorX, doorZ). */
	static boolean removeSticker(ServerLevel city, int doorX, int doorZ) {
		int y = it.trapanimafia.world.CityTerrain.standY(doorX, doorZ) + 1;
		for (BlockPos pos : BlockPos.betweenClosed(doorX - 2, y - 3, doorZ - 2, doorX + 2, y + 3, doorZ + 2)) {
			if (city.getBlockEntity(pos) instanceof SignBlockEntity be
					&& be.getText(SignTextSlot.FRONT).getMessages(false).getFirst().getString().equals("NEGOZIO LIBERO")) {
				city.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				return true;
			}
		}
		return false;
	}

	/**
	 * A shopkeeper who refused the envelope (victim of an attempted extortion) brings the shop into the committee, and
	 * the street answers: white sheets hang from the balconies for three days and, in solidarity, another shop nearby
	 * joins as well.
	 */
	static void onExtortion(MinecraftServer server, java.util.UUID victim, BlockPos where) {
		Resident r = victim == null ? null : ResidentsFeature.resident(victim);
		if (r != null && r.work().poiRef() != 0 && pois().containsKey(r.work().poiRef())) {
			join(server, r.work().poiRef());
			long more = recruit(r.work().poiRef(), new ArrayList<>(data(server).shops()));
			if (more != 0) {
				join(server, more);
			}
		}
		ServerLevel city = it.trapanimafia.world.TrapaniWorld.level(server);
		if (city != null && where != null) {
			hangSheets(city, where.getX(), where.getZ());
		}
	}

	/**
	 * A balcony is a railing on a balcony slab (tags of the world feature): the iron bars on a stone slab of the first
	 * cities, the wrought-iron railings on the slabs with corbels of the furniture.
	 */
	static final TagKey<Block> RAILINGS = TagKey.create(Registries.BLOCK, TrapaniIds.id("ringhiere_balcone"));
	static final TagKey<Block> SLABS = TagKey.create(Registries.BLOCK, TrapaniIds.id("lastre_balcone"));

	/** Packs a block position into a long (x, z: 26 bits each, y: 12 bits). */
	static long pack(BlockPos p) {
		return BlockPos.asLong(p.getX(), p.getY(), p.getZ());
	}

	/**
	 * White sheets on the balconies around (x, z): one (E-35) hanging from the railing of up to eight balconies,
	 * the nearest first, like the sheets on the balconies of Palermo in 1992. @return how many were hung
	 */
	static int hangSheets(ServerLevel city, int x, int z) {
		List<BlockPos> rails = new ArrayList<>();
		int around = it.trapanimafia.world.CityTerrain.streetY(x, z);
		for (BlockPos pos : BlockPos.betweenClosed(x - 28, around - 14, z - 28, x + 28, around + 40, z + 28)) {
			if (city.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
				continue;
			}
			if (city.getBlockState(pos).is(RAILINGS) && city.getBlockState(pos.below()).is(SLABS)) {
				rails.add(pos.immutable());
			}
		}
		rails.sort((a, b) -> Double.compare(a.distToCenterSqr(x, a.getY(), z), b.distToCenterSqr(x, b.getY(), z)));
		List<Long> hung = new ArrayList<>();
		for (BlockPos rail : rails) {
			if (hung.size() >= 8) {
				break;
			}
			for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
				BlockPos out = rail.relative(d);
				// the street is in front of the railing and the window behind it
				if (!city.getBlockState(out).isAir() || !city.getBlockState(out.below()).isAir() || city.getBlockState(rail.relative(d.getOpposite())).isAir()) {
					continue;
				}
				city.setBlock(out, sheet().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, d), Block.UPDATE_CLIENTS);
				hung.add(pack(out));
				break;
			}
		}
		if (!hung.isEmpty()) {
			MinecraftServer server = city.getServer();
			Data d = data(server);
			List<Long> all = new ArrayList<>(d.sheets());
			all.addAll(hung);
			long day = RoutinePlanner.day(city.getOverworldClockTime());
			save(server, new Data(d.shops(), d.support(), d.nextThreshold(), d.supported(), d.stickers(), List.copyOf(all), day));
			for (ServerPlayer p : city.players()) {
				if (p.distanceToSqr(x, p.getY(), z) < 96 * 96) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.civic.sheets").withStyle(ChatFormatting.WHITE));
				}
			}
		}
		return hung.size();
	}

	static Block sheet() {
		return it.trapanimafia.arredi.ArrediInterni.all().get("lenzuolo");
	}

	/** Three days later the sheets come down. */
	static void takeSheetsDown(ServerLevel city) {
		MinecraftServer server = city.getServer();
		Data d = data(server);
		if (d.sheets().isEmpty() || RoutinePlanner.day(city.getOverworldClockTime()) < d.sheetsDay() + 3) {
			return;
		}
		List<Long> left = new ArrayList<>();
		for (long packed : d.sheets()) {
			BlockPos p = BlockPos.of(packed);
			if (city.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) == null) {
				left.add(packed);
				continue;
			}
			if (city.getBlockState(p).is(sheet())) {
				city.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		save(server, new Data(d.shops(), d.support(), d.nextThreshold(), d.supported(), d.stickers(), List.copyOf(left), left.isEmpty() ? Long.MIN_VALUE : d.sheetsDay()));
	}

	/**
	 * A purchase: in a committee shop it supports the committee (once per player, shop and day), with a point of civic
	 * reputation; past the threshold the nearest shop not yet in the committee joins. @return the shop that joined, or 0
	 */
	static long onPurchase(ServerPlayer p, long ref) {
		MinecraftServer server = p.level().getServer();
		if (!member(ref)) {
			return 0;
		}
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		Data d = data(server);
		String key = p.getUUID() + ":" + ref;
		if (d.supported().getOrDefault(key, Long.MIN_VALUE) == day) {
			return 0;
		}
		Map<String, Long> supported = new HashMap<>(d.supported());
		supported.entrySet().removeIf(e -> e.getValue() < day - 1);
		supported.put(key, day);
		int support = d.support() + 1;
		int next = d.nextThreshold();
		long joined = 0;
		List<Long> shops = new ArrayList<>(d.shops());
		if (support >= next) {
			joined = recruit(ref, shops);
			if (joined != 0) {
				shops.add(joined);
				lastJoinDay = day;
			}
			next = nextThreshold(support);
		}
		save(server, new Data(List.copyOf(shops), support, next, Map.copyOf(supported), d.stickers(), d.sheets(), d.sheetsDay()));
		it.trapanimafia.factions.FactionsFeature.setProfile(p, it.trapanimafia.factions.FactionsFeature.profile(p)
				.withReputation(it.trapanimafia.factions.Profile.CITY, 1));
		if (joined != 0) {
			Poi poi = pois().get(joined);
			Resident keeper = staffedShops().get(joined);
			Component name = keeper != null && !keeper.work().placeName().isEmpty() ? Component.literal(keeper.work().placeName())
					: poi == null ? Component.empty() : Component.translatable("trapani_mafia.civic.shop");
			PhoneService.notify(p, Component.translatable("trapani_mafia.sms.sender.comitato"), "comitato",
					Component.translatable("trapani_mafia.civic.committee_grows", name, support));
		}
		return joined;
	}

	/** {@code n} more shops join, the nearest ones to the first shop of the committee. @return how many joined */
	static int recruitMore(MinecraftServer server, int n) {
		int joined = 0;
		for (int i = 0; i < n; i++) {
			List<Long> shops = new ArrayList<>(data(server).shops());
			if (shops.isEmpty()) {
				break;
			}
			long ref = recruit(shops.getFirst(), shops);
			if (ref == 0 || !join(server, ref)) {
				break;
			}
			joined++;
		}
		return joined;
	}

	/** The staffed shop nearest to {@code near} that is not yet in the committee, or 0. */
	private static long recruit(long near, List<Long> shops) {
		Map<Long, Poi> all = pois();
		Poi from = all.get(near);
		if (from == null) {
			return 0;
		}
		Map<Long, Resident> staffed = staffedShops();
		long best = 0;
		double bestD = Double.MAX_VALUE;
		for (Poi p : all.values()) {
			if (shops.contains(p.osmRef()) || !staffed.containsKey(p.osmRef())) {
				continue;
			}
			double d = Math.hypot(p.blockX() - from.blockX(), p.blockZ() - from.blockZ());
			if (d < bestD) {
				bestD = d;
				best = p.osmRef();
			}
		}
		return best;
	}

	/** The sticker on the shops near players (once per shop, when its chunk is loaded). */
	static void stickers(ServerLevel city) {
		MinecraftServer server = city.getServer();
		Data d = data(server);
		if (d.shops().isEmpty()) {
			return;
		}
		CityRepository.Loaded loaded = CityRepository.get();
		Map<Long, Poi> all = pois();
		Set<Long> done = new HashSet<>(d.stickers());
		boolean changed = false;
		for (long ref : d.shops()) {
			Poi poi = all.get(ref);
			if (poi == null || done.contains(ref) || loaded == null) {
				continue;
			}
			boolean near = false;
			for (ServerPlayer p : city.players()) {
				if (p.distanceToSqr(poi.blockX() + 0.5, p.getY(), poi.blockZ() + 0.5) < 48 * 48) {
					near = true;
					break;
				}
			}
			if (!near || city.getChunkSource().getChunkNow(poi.blockX() >> 4, poi.blockZ() >> 4) == null) {
				continue;
			}
			int[] door = ConfiscationPlanner.nearestDoor(loaded.data(), loaded.index(), poi.blockX(), poi.blockZ(), 16);
			if (door != null && placeSticker(city, door[0], door[1])) {
				done.add(ref);
				changed = true;
			}
		}
		if (changed) {
			save(server, new Data(d.shops(), d.support(), d.nextThreshold(), d.supported(), List.copyOf(done), d.sheets(), d.sheetsDay()));
		}
	}

	/** The sticker: a small sign at eye height on the shop front beside the door. */
	static boolean placeSticker(ServerLevel city, int doorX, int doorZ) {
		for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
			// at eye height above the ground of that side of the door (CityTerrain)
			int fx = doorX + d.getStepX(), fz = doorZ + d.getStepZ();
			BlockPos front = new BlockPos(fx, it.trapanimafia.world.CityTerrain.standY(fx, fz) + 1, fz);
			if (!city.getBlockState(front).isAir() || !city.getBlockState(front.below()).isAir()) {
				continue; // not the street side of the door
			}
			for (Direction side : new Direction[]{d.getClockWise(), d.getCounterClockWise()}) {
				BlockPos pos = front.relative(side);
				BlockPos wall = pos.relative(d.getOpposite());
				if (!city.getBlockState(pos).isAir() || city.getBlockState(wall).isAir()) {
					continue;
				}
				BlockState sign = Blocks.PALE_OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, d);
				city.setBlock(pos, sign, Block.UPDATE_ALL);
				if (city.getBlockEntity(pos) instanceof SignBlockEntity be) {
					List<Component> lines = List.of(Component.literal("NEGOZIO LIBERO"), Component.literal("qui non si paga"),
							Component.literal("il pizzo"), Component.literal("Comitato"));
					SignText text = new SignText(lines, lines, DyeColor.GREEN, false);
					be.setText(text, SignTextSlot.FRONT);
					be.setWaxed(true);
					be.setChanged();
					city.sendBlockUpdated(pos, sign, sign, Block.UPDATE_CLIENTS);
				}
				return true;
			}
		}
		return false;
	}

	/** Shops in the committee and the support so far (for the Comune app and the autotest). */
	static List<Long> shops(MinecraftServer server) {
		return data(server).shops();
	}

	static void announce(MinecraftServer server, Component message) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			p.sendSystemMessage(message.copy().withStyle(ChatFormatting.GREEN));
		}
	}
}
