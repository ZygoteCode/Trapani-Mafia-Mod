package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stickers at dawn (docs/studi/MAFIA_E_ANTIMAFIA.md, idea 7). Once in a world the town wakes up with black-bordered
 * stickers on its walls and an original slogan on the dignity of those who do not pay, as Palermo did in June 2004.
 * For five days they stay up: the citizens talk about them, the players can put up more with a roll from a shop of
 * the committee (never on churches or monuments), and two more shops join the committee. Then they come down.
 * The slogans are the game's own.
 */
final class Stickers {
	/** The day of the cycle of the stickers, from the second cycle of a world on, at dawn. */
	static final int DAY = 21;
	static final int DAWN = 5;
	/** Days the stickers stay up. */
	static final int STAY = 5;
	/** Stickers in the whole town, and per player at each round of the association. */
	static final int CAP = 400, PER_ROUND = 8;
	/** Stickers in a roll, and how far apart they stay. */
	static final int ROLL = 16;
	static final double SPACING = 4;
	static final String BORDER = "■■■■■■■■■■";
	static final String[][] SLOGANS = {{"LA DIGNITÀ", "NON HA PREZZO"}, {"CHI PAGA", "COMPRA PAURA"}, {"NOI NON", "PAGHIAMO"}};
	private static final String ROLL_TAG = "trapani_mafia_adesivi";

	/** The day of the stickers (MIN_VALUE before), the stickers up (packed positions), the day each player got a roll. */
	record Data(long eventDay, List<Long> placed, Map<String, Long> rolls) {
		static final Data EMPTY = new Data(Long.MIN_VALUE, List.of(), Map.of());
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.optionalFieldOf("day", Long.MIN_VALUE).forGetter(Data::eventDay),
				Codec.LONG.listOf().optionalFieldOf("placed", List.of()).forGetter(Data::placed),
				Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("rolls", Map.of()).forGetter(Data::rolls)
		).apply(i, Data::new));
	}

	private static final Map<java.util.UUID, Integer> PUT_UP = new HashMap<>();
	/** The day of the stickers as last saved, for the news and the talk of the town (which have no server at hand). */
	private static volatile long knownDay = Long.MIN_VALUE;

	private Stickers() {
	}

	static Data data(MinecraftServer server) {
		Data d = server.overworld().getAttached(CivicFeature.STICKERS);
		return d == null ? Data.EMPTY : d;
	}

	private static void save(MinecraftServer server, Data d) {
		server.overworld().setAttached(CivicFeature.STICKERS, d);
		knownDay = d.eventDay();
	}

	/** True in the days the stickers are up, as last known. */
	static boolean up(long day) {
		return knownDay != Long.MIN_VALUE && day >= knownDay && day < knownDay + STAY;
	}

	private static long day(MinecraftServer server) {
		return RoutinePlanner.day(server.overworld().getOverworldClockTime());
	}

	/** True in the days the stickers are up. */
	static boolean up(Data d, long day) {
		return d.eventDay() != Long.MIN_VALUE && day >= d.eventDay() && day < d.eventDay() + STAY;
	}

	static void reset() {
		PUT_UP.clear();
		knownDay = Long.MIN_VALUE;
	}

	/**
	 * The town wakes up with the stickers ({@code force}: now, even if it already happened, for the admin command and
	 * the autotest). Two shops join the committee; everyone gets the committee's message. @return true if it started
	 */
	static boolean start(MinecraftServer server, boolean force) {
		Data d = data(server);
		long day = day(server);
		if (!force && d.eventDay() != Long.MIN_VALUE) {
			return false;
		}
		save(server, new Data(day, d.placed(), Map.of()));
		Committee.recruitMore(server, 2);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PhoneService.notify(p, Component.translatable("trapani_mafia.sms.sender.comitato"), "comitato",
					Component.translatable("trapani_mafia.civic.stickers.morning"));
		}
		return true;
	}

	static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long day = day(server);
		double hour = RoutinePlanner.hour(server.overworld().getOverworldClockTime());
		Data d = data(server);
		knownDay = d.eventDay();
		if (d.eventDay() == Long.MIN_VALUE && day >= CityCalendar.CYCLE && CityCalendar.cycleDay(day) == DAY && hour >= DAWN) {
			start(server, false);
			d = data(server);
		}
		if (up(d, day)) {
			for (ServerPlayer p : city.players()) {
				putUpAround(city, p.getBlockX(), p.getBlockZ(), PER_ROUND, city.getRandom());
			}
		} else if (!d.placed().isEmpty() && day >= d.eventDay() + STAY) {
			takeDownNearPlayers(city);
		}
	}

	/** Up to {@code max} stickers on the walls within 40 blocks of (x, z), away from the others. @return how many */
	static int putUpAround(ServerLevel city, int x, int z, int max, RandomSource random) {
		MinecraftServer server = city.getServer();
		Data d = data(server);
		List<Long> placed = new ArrayList<>(d.placed());
		int done = 0;
		for (int attempt = 0; attempt < 80 && done < max && placed.size() < CAP; attempt++) {
			int px = x + random.nextInt(81) - 40, pz = z + random.nextInt(81) - 40;
			if (!it.trapanimafia.world.Arrivo.ce(city, px - 1, pz - 1, px + 1, pz + 1)) {
				continue; // the wall may be in the piece of world beside: nobody waits for it
			}
			BlockPos pos = new BlockPos(px, it.trapanimafia.world.CityTerrain.streetY(px, pz) + 2, pz);
			for (Direction toWall : Direction.Plane.HORIZONTAL) {
				if (spotFor(city, pos, toWall) && farFromOthers(placed, pos)) {
					placeSticker(city, pos, toWall.getOpposite(), placed.size());
					placed.add(pos.asLong());
					done++;
					break;
				}
			}
		}
		if (done > 0) {
			save(server, new Data(d.eventDay(), List.copyOf(placed), d.rolls()));
		}
		return done;
	}

	private static boolean farFromOthers(List<Long> placed, BlockPos pos) {
		for (long l : placed) {
			BlockPos o = BlockPos.of(l);
			if (o.distSqr(pos) < SPACING * SPACING) {
				return false;
			}
		}
		return true;
	}

	/**
	 * A sticker can go at {@code pos} on the wall in direction {@code toWall}: free air on an open street, a plain
	 * wall of a building that is not a church, a monument or a ruin.
	 */
	static boolean spotFor(ServerLevel city, BlockPos pos, Direction toWall) {
		BlockPos wall = pos.relative(toWall);
		BlockState w = city.getBlockState(wall);
		if (!city.getBlockState(pos).isAir() || !city.getBlockState(pos.relative(toWall.getOpposite())).isAir()
				|| !w.isCollisionShapeFullBlock(city, wall) || w.is(Blocks.GLASS) || w.getBlock() instanceof net.minecraft.world.level.block.DoorBlock
				|| w.getBlock() instanceof net.minecraft.world.level.block.StainedGlassBlock) {
			return false;
		}
		return plainBuilding(wall.getX(), wall.getZ());
	}

	/** True on a building where a sticker is acceptable: not a church, a monument, a ruin or a castle. */
	static boolean plainBuilding(int x, int z) {
		CityRepository.Loaded loaded = CityRepository.get();
		if (loaded == null) {
			return false;
		}
		int bi = CityLocator.buildingAt(loaded, x, z);
		if (bi < 0) {
			return false;
		}
		Building b = loaded.data().buildings().get(bi);
		return b.landmark() == Landmark.NONE && !b.kind().isReligious()
				&& switch (b.kind()) {
					case RUINS, CASTLE, FORTIFICATION, TOWER -> false;
					default -> true;
				};
	}

	private static void placeSticker(ServerLevel city, BlockPos pos, Direction facing, int n) {
		BlockState sign = Blocks.PALE_OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing);
		city.setBlock(pos, sign, Block.UPDATE_ALL);
		if (city.getBlockEntity(pos) instanceof SignBlockEntity be) {
			String[] slogan = SLOGANS[Math.floorMod(n, SLOGANS.length)];
			List<Component> lines = List.of(Component.literal(BORDER), Component.literal(slogan[0]), Component.literal(slogan[1]),
					Component.literal(BORDER));
			SignText text = new SignText(lines, lines, DyeColor.BLACK, false);
			be.setText(text, SignTextSlot.FRONT);
			be.setWaxed(true);
			be.setChanged();
			city.sendBlockUpdated(pos, sign, sign, Block.UPDATE_CLIENTS);
		}
	}

	/** True on one of the stickers. */
	static boolean isSticker(ServerLevel city, BlockPos pos) {
		return city.getBlockEntity(pos) instanceof SignBlockEntity be
				&& be.getText(SignTextSlot.FRONT).getMessages(false).getFirst().getString().equals(BORDER);
	}

	/** After five days the stickers come down, street by street as the players pass by. */
	static int takeDownNearPlayers(ServerLevel city) {
		MinecraftServer server = city.getServer();
		Data d = data(server);
		List<Long> left = new ArrayList<>();
		int removed = 0;
		for (long l : d.placed()) {
			BlockPos pos = BlockPos.of(l);
			boolean near = false;
			for (ServerPlayer p : city.players()) {
				near |= p.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) < 64 * 64;
			}
			if (!near || city.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
				left.add(l);
				continue;
			}
			if (isSticker(city, pos)) {
				city.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
			removed++;
		}
		if (removed > 0) {
			save(server, new Data(d.eventDay(), List.copyOf(left), d.rolls()));
		}
		return removed;
	}

	/** A roll of stickers, to put up with the use key on a wall. */
	static ItemStack roll(int count) {
		ItemStack stack = new ItemStack(Items.PAPER, count);
		CompoundTag tag = new CompoundTag();
		tag.putBoolean(ROLL_TAG, true);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		stack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.trapani_mafia.stickers").withStyle(ChatFormatting.WHITE));
		stack.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia.stickers.lore").withStyle(ChatFormatting.GRAY))));
		return stack;
	}

	static boolean isRoll(ItemStack stack) {
		return !stack.isEmpty() && stack.is(Items.PAPER)
				&& stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr(ROLL_TAG, false);
	}

	/**
	 * The player puts up a sticker from the roll on the face of the block clicked. @return true if it went up
	 */
	static boolean putUp(ServerPlayer p, ItemStack stack, BlockPos clicked, Direction face) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		MinecraftServer server = p.level().getServer();
		Data d = data(server);
		if (city == null || p.level() != city) {
			return false;
		}
		if (!up(d, day(server))) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.civic.stickers.not_now"));
			return false;
		}
		BlockPos pos = clicked.relative(face);
		int y = pos.getY() - it.trapanimafia.world.CityTerrain.streetY(pos.getX(), pos.getZ());
		if (face.getAxis().isVertical() || y < 1 || y > 3 || !spotFor(city, pos, face.getOpposite())) {
			p.sendOverlayMessage(Component.translatable(plainBuilding(clicked.getX(), clicked.getZ())
					? "trapani_mafia.civic.stickers.no_spot" : "trapani_mafia.civic.stickers.respect"));
			return false;
		}
		List<Long> placed = new ArrayList<>(d.placed());
		if (placed.size() >= CAP || !farFromOthers(placed, pos)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.civic.stickers.no_spot"));
			return false;
		}
		placeSticker(city, pos, face, placed.size());
		placed.add(pos.asLong());
		save(server, new Data(d.eventDay(), List.copyOf(placed), d.rolls()));
		if (!p.getAbilities().instabuild) {
			stack.shrink(1);
		}
		int n = PUT_UP.merge(p.getUUID(), 1, Integer::sum);
		if (n % 4 == 0) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		}
		return true;
	}

	/** During the days of the stickers, the shopkeepers of the committee hand out a roll (once a day per player). */
	static final class Options implements DialogueOptions.Provider {
		@Override
		public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
			MinecraftServer server = p.level().getServer();
			Data d = data(server);
			long day = day(server);
			if (up(d, day) && r.work().poiRef() != 0 && Committee.member(r.work().poiRef())
					&& d.rolls().getOrDefault(p.getUUID().toString(), Long.MIN_VALUE) != day) {
				out.add(new DialogueOptions.Option("adesivi_rotolo", Component.translatable("trapani_mafia.civic.option.stickers"), 7));
			}
		}

		@Override
		public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
			if (!"adesivi_rotolo".equals(id)) {
				return null;
			}
			giveRoll(p);
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "adesivi", null).orElse(null));
		}
	}

	/** A roll for the player, once a day. @return true if given */
	static boolean giveRoll(ServerPlayer p) {
		MinecraftServer server = p.level().getServer();
		Data d = data(server);
		long day = day(server);
		if (!up(d, day) || d.rolls().getOrDefault(p.getUUID().toString(), Long.MIN_VALUE) == day) {
			return false;
		}
		Map<String, Long> rolls = new HashMap<>(d.rolls());
		rolls.put(p.getUUID().toString(), day);
		save(server, new Data(d.eventDay(), d.placed(), Map.copyOf(rolls)));
		// a full inventory keeps what fits: the rest stays at the shop for another day
		p.getInventory().add(roll(ROLL));
		p.sendSystemMessage(Component.translatable("trapani_mafia.civic.stickers.roll").withStyle(ChatFormatting.GREEN));
		return true;
	}

	static String newsKey(long day) {
		long d = knownDay;
		if (d == Long.MIN_VALUE) {
			return null;
		}
		return day == d ? "trapani_mafia.news.special.adesivi" : day == d + 1 ? "trapani_mafia.news.special.adesivi_dopo" : null;
	}
}
