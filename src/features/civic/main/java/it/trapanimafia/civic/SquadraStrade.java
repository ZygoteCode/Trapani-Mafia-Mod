package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.StradaBlock;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The road crew of the Comune (phase 19 [UL-43], TurnoCantiere): on working days, where a pothole is open (Buche) or a street lamp is out (Luci) near a
 * player, two workmen of the town stand by it; the foreman takes on whoever offers a hand and gives the tools: the barriers to close the place, then the
 * shovel, the bucket of hot asphalt and the roller for the road, or the ladder and the bulb for the lamp, each used on the spot in its turn. The work done is
 * the repair itself, days before its time: the patch is there, the lamp is lit; paid by the hour, a point of esteem, and a word from the neighbours. The
 * barriers and whatever they stood on are put back as they were, also after a stop of the world.
 */
final class SquadraStrade implements DialogueOptions.Provider {
	static final double FROM = 7.5, TO = 16.5;
	/** How near a player a job is looked for; how near the place one works; how far one may go before the shift is lost. */
	static final double SEEK = 56, REACH = 3.2, LEFT = 48;
	static final int PIN = 2400, A_DAY = 3;

	/** A place to mend: the job, the block of the asphalt or the foot of the lamp post, its street. */
	record Posto(TurnoCantiere.Lavoro job, long pos, String street) {
		BlockPos at() {
			return BlockPos.of(pos);
		}
	}

	/** A block changed to close the place: where, what stands there now, what was there before. */
	record Posata(long pos, BlockState now, BlockState before) {
		static final Codec<Posata> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("pos").forGetter(Posata::pos),
				BlockState.CODEC.fieldOf("now").forGetter(Posata::now), BlockState.CODEC.fieldOf("before").forGetter(Posata::before)).apply(i, Posata::new));
	}

	/** A player's shift: the place, when it began, the gestures done, when the last one was. */
	private static final class Turno {
		final Posto place;
		final long since;
		int done;
		long last;

		Turno(Posto place, long since) {
			this.place = place;
			this.since = since;
		}
	}

	private static Posto crew;
	private static long pinned;
	private static UUID shiftOf;
	private static Turno shift;
	/** The jobs a player has done on a day. */
	/** The last day somebody has worked, ten times over, and how many jobs that day in the last figure: written with the world. */
	private static final it.trapanimafia.core.Oggi DONE = new it.trapanimafia.core.Oggi("squadra_strade");
	private static List<UUID> men = List.of();
	private static Object menOf;

	private SquadraStrade() {
	}

	static void register() {
		DialogueOptions.register(new SquadraStrade());
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city
				&& city.dimension() == TrapaniWorld.LEVEL ? gesture(city, p, hit.getBlockPos()) : InteractionResult.PASS);
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 31) {
				tick(level);
			}
		});
	}

	/** Whether the crew is about at an hour of a day: working days, half past seven to half past four. Pure. */
	static boolean working(long day, double hour) {
		return CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day) && hour >= FROM && hour < TO;
	}

	/** The street where the crew is at work now, or null: the «Viabilità» app says it. */
	static String street() {
		return crew == null || crew.street().isEmpty() ? null : crew.street();
	}

	/** The two of the crew: the foreman, the oldest hand of the two, and his mate; the same as long as the town is the same. */
	private static synchronized List<UUID> men() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		if (menOf != census) {
			menOf = census;
			men = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.profession() == Profession.OPERAIO && r.identity().age() >= 24)
					.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0x57ADEL))).limit(2)
					.sorted(Comparator.comparingInt(r -> -r.identity().age())).map(Resident::id).toList();
		}
		return men;
	}

	private static boolean stillOpen(ServerLevel city, Posto place) {
		return place.job() == TurnoCantiere.Lavoro.BUCA ? Buche.open(city).stream().anyMatch(b -> b.pos() == place.pos()) : Luci.broken(city).stream().anyMatch(g -> g.pos() == place.pos());
	}

	private static boolean loaded(ServerLevel city, BlockPos at) {
		return city.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) != null;
	}

	/** The nearest thing to mend round the players: the potholes before the lamps. */
	private static Posto look(ServerLevel city) {
		Posto best = null;
		double least = SEEK;
		for (ServerPlayer p : city.players()) {
			for (Buche.Buca b : Buche.open(city)) {
				BlockPos at = BlockPos.of(b.pos());
				double d = Math.hypot(at.getX() - p.getX(), at.getZ() - p.getZ());
				if (d < least && loaded(city, at)) {
					least = d;
					best = new Posto(TurnoCantiere.Lavoro.BUCA, b.pos(), b.street());
				}
			}
			if (best == null) {
				for (Luci.Guasto g : Luci.broken(city)) {
					BlockPos at = BlockPos.of(g.pos());
					double d = Math.hypot(at.getX() - p.getX(), at.getZ() - p.getZ());
					if (d < least && loaded(city, at)) {
						least = d;
						best = new Posto(TurnoCantiere.Lavoro.LAMPIONE, g.pos(), g.street());
					}
				}
			}
		}
		return best;
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		boolean open = working(day, CityCalendar.hour(clock));
		if (shift != null) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(shiftOf);
			BlockPos at = shift.place.at();
			if (p == null || p.level() != city || !open || Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ()) > LEFT || !stillOpen(city, shift.place)) {
				if (p != null) {
					takeBack(p);
					p.sendSystemMessage(Component.translatable("trapani_mafia.squadra.lasciato").withStyle(ChatFormatting.GRAY));
				}
				endShift();
			}
		}
		if (shift == null) {
			clear(city);
		}
		if (crew != null && shift == null && (!open || !stillOpen(city, crew) || city.players().stream().noneMatch(p -> Math.hypot(crew.at().getX() - p.getX(), crew.at().getZ() - p.getZ()) < SEEK + 24))) {
			crew = null;
		}
		if (crew == null && open) {
			crew = look(city);
			pinned = Long.MIN_VALUE;
		}
		// the men by the place, kept there while there is work
		Census census = ResidentsFeature.census();
		if (crew != null && census != null && city.getGameTime() - pinned > PIN / 2) {
			pinned = city.getGameTime();
			int k = 0;
			for (UUID id : men()) {
				Resident r = census.get(id);
				if (r != null) {
					ResidentsFeature.director().materializeAt(city, r, crew.at().offset(k == 0 ? 2 : -1, 1, k == 0 ? 1 : 2), PIN);
				}
				k++;
			}
		}
	}

	private static void endShift() {
		shift = null;
		shiftOf = null;
	}

	// ------------------------------------------------------------------ the foreman

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	private static int doneToday(ServerPlayer p, long day) {
		long d = DONE.getOrDefault(p.getUUID(), -10);
		return Math.floorDiv(d, 10L) != day ? 0 : (int) Math.floorMod(d, 10L);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (crew == null || shift != null || men().isEmpty() || !r.id().equals(men().getFirst()) || npc.distanceToSqr(crew.at().getX(), npc.getY(), crew.at().getZ()) > 20 * 20
				|| doneToday(p, CityCalendar.day(p.level().getOverworldClockTime())) >= A_DAY) {
			return;
		}
		String job = "trapani_mafia.squadra.opzione." + crew.job().name().toLowerCase(java.util.Locale.ROOT);
		out.add(new DialogueOptions.Option("squadra_turno", Component.translatable(job, crew.street().isEmpty() ? "Trapani" : crew.street()), 9));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("squadra_turno") || crew == null || shift != null || men().isEmpty() || !r.id().equals(men().getFirst())) {
			return null;
		}
		shift = new Turno(crew, p.level().getGameTime());
		shiftOf = p.getUUID();
		for (TurnoCantiere.Gesto g : crew.job().gesti) {
			ItemStack tool = tool(g);
			if (!p.getInventory().add(tool)) {
				p.drop(tool, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
		tell(p, 0);
		return DialogueOptions.Reply.of(say("trapani_mafia.squadra.dice." + crew.job().name().toLowerCase(java.util.Locale.ROOT)));
	}

	/** The gesture to do now, with its number, over the hotbar and in the chat. */
	private static void tell(ServerPlayer p, int done) {
		TurnoCantiere.Gesto g = TurnoCantiere.next(shift.place.job(), done);
		if (g != null) {
			Component line = Component.translatable("trapani_mafia.squadra.gesto", done + 1, shift.place.job().gesti.size(),
					Component.translatable("trapani_mafia.squadra.gesto." + g.name().toLowerCase(java.util.Locale.ROOT)));
			p.sendSystemMessage(line.copy().withStyle(ChatFormatting.AQUA));
			p.sendOverlayMessage(line);
		}
	}

	// ------------------------------------------------------------------ the tools

	/** The tool of a gesture, with the name of the crew on it. */
	static ItemStack tool(TurnoCantiere.Gesto g) {
		ItemStack stack = switch (g) {
			case TRANSENNE -> new ItemStack(Pieces.block("transenna"));
			case PALA -> new ItemStack(Items.IRON_SHOVEL);
			case BITUME -> new ItemStack(CivicFeature.SECCHIO_BITUME);
			case RULLO -> new ItemStack(CivicFeature.RULLO_ASFALTO);
			case SCALA -> new ItemStack(Items.LADDER);
			case LAMPADINA -> new ItemStack(CivicFeature.LAMPADINA);
		};
		stack.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.squadra.attrezzo." + g.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.WHITE));
		return stack;
	}

	/** The tools go back on the van of the crew. */
	private static void takeBack(ServerPlayer p) {
		for (TurnoCantiere.Gesto g : TurnoCantiere.Gesto.values()) {
			ItemStack tool = tool(g);
			for (int slot = 0; slot < p.getInventory().getContainerSize(); slot++) {
				if (ItemStack.isSameItemSameComponents(p.getInventory().getItem(slot), tool)) {
					p.getInventory().setItem(slot, ItemStack.EMPTY);
				}
			}
		}
	}

	// ------------------------------------------------------------------ the gestures

	private static InteractionResult gesture(ServerLevel city, ServerPlayer p, BlockPos hit) {
		if (shift == null || !p.getUUID().equals(shiftOf)) {
			return InteractionResult.PASS;
		}
		BlockPos at = shift.place.at();
		if (Math.hypot(hit.getX() - at.getX(), hit.getZ() - at.getZ()) > REACH || Math.abs(hit.getY() - at.getY()) > 7) {
			return InteractionResult.PASS;
		}
		TurnoCantiere.Gesto wanted = TurnoCantiere.next(shift.place.job(), shift.done), held = null;
		for (TurnoCantiere.Gesto g : TurnoCantiere.Gesto.values()) {
			if (ItemStack.isSameItemSameComponents(p.getMainHandItem(), tool(g))) {
				held = g;
			}
		}
		if (held == null) {
			return InteractionResult.PASS;
		}
		if (city.getGameTime() - shift.last < 20) {
			return InteractionResult.SUCCESS;
		}
		if (!TurnoCantiere.accepts(shift.place.job(), shift.done, held)) {
			tell(p, shift.done); // one thing at a time, in its order
			p.inventoryMenu.sendAllDataToRemote();
			return InteractionResult.SUCCESS;
		}
		shift.last = city.getGameTime();
		work(city, at, wanted);
		shift.done++;
		if (wanted == TurnoCantiere.Gesto.TRANSENNE) {
			p.getMainHandItem().shrink(1); // they stand in the street now
		}
		p.inventoryMenu.sendAllDataToRemote();
		if (TurnoCantiere.finished(shift.place.job(), shift.done)) {
			finish(city, p);
		} else {
			tell(p, shift.done);
		}
		return InteractionResult.SUCCESS;
	}

	private static void work(ServerLevel city, BlockPos at, TurnoCantiere.Gesto g) {
		double x = at.getX() + 0.5, y = at.getY() + 1, z = at.getZ() + 0.5;
		switch (g) {
			case TRANSENNE -> {
				close(city, at);
				sound(city, at, SoundEvents.IRON_TRAPDOOR_CLOSE, 0.8f, 0.7f);
			}
			case PALA -> {
				sound(city, at, SoundEvents.SHOVEL_FLATTEN.value(), 1.0f, 0.8f);
				city.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, city.getBlockState(at)), x, y, z, 24, 0.35, 0.1, 0.35, 0.05);
			}
			case BITUME -> {
				sound(city, at, CivicFeature.BITUME_VERSATO, 1.0f, 1.0f);
				city.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.1, z, 10, 0.3, 0.1, 0.3, 0.01);
				// the hot asphalt in the hole, not yet rolled
				BlockState s = city.getBlockState(at);
				if (s.hasProperty(StradaBlock.ALTEZZA)) {
					city.setBlock(at, StradaBlock.at(it.trapanimafia.world.Materiali.ASFALTO_RATTOPPO.defaultBlockState(), s.getValue(StradaBlock.ALTEZZA)), Block.UPDATE_ALL);
				}
			}
			case RULLO -> {
				sound(city, at, CivicFeature.RULLO, 1.0f, 1.0f);
				city.sendParticles(ParticleTypes.SMOKE, x, y + 0.1, z, 8, 0.4, 0.05, 0.4, 0.01);
				Buche.patch(city, at.asLong());
			}
			case SCALA -> sound(city, at, SoundEvents.IRON_TRAPDOOR_OPEN, 0.7f, 1.2f);
			case LAMPADINA -> {
				sound(city, at.above(4), SoundEvents.LEVER_CLICK, 0.8f, 1.6f);
				Luci.mend(city, at.asLong());
			}
		}
	}

	private static void sound(ServerLevel city, BlockPos at, SoundEvent s, float volume, float pitch) {
		city.playSound(null, at, s, SoundSource.BLOCKS, volume, pitch);
	}

	/** Two barriers across the way, three blocks before and after the place, where there is room; what they change is written down. */
	private static void close(ServerLevel city, BlockPos at) {
		CityRepository.Loaded data = CityRepository.get();
		CityLocator.StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, at.getX() + 0.5, at.getZ() + 0.5, 12);
		double[] axis = hit == null ? new double[] {1, 0} : axis(hit.road().line(), at.getX() + 0.5, at.getZ() + 0.5);
		boolean alongX = Math.abs(axis[0]) >= Math.abs(axis[1]);
		List<Posata> put = new ArrayList<>(city.getServer().overworld().getAttachedOrElse(CivicFeature.TRANSENNE, List.of()));
		for (int side = -1; side <= 1; side += 2) {
			int x = (int) Math.floor(at.getX() + 0.5 + axis[0] * 3 * side), z = (int) Math.floor(at.getZ() + 0.5 + axis[1] * 3 * side);
			for (int y = at.getY() + 2; y >= at.getY() - 1; y--) {
				BlockPos ground = new BlockPos(x, y - 1, z);
				if (!city.getBlockState(ground).isSolidRender() && !StradaBlock.low(city.getBlockState(ground))) {
					continue;
				}
				// it looks at who comes along the street
				Map<BlockPos, BlockState> piece = new Pieces().add("transenna", x, y, z, alongX ? (side > 0 ? 1 : 3) : side > 0 ? 2 : 0).blocks();
				if (piece.keySet().stream().allMatch(b -> city.getBlockState(b).isAir())) {
					piece.forEach((b, state) -> {
						BlockState under = city.getBlockState(b.below());
						if (StradaBlock.low(under)) {
							BlockState raised = StradaBlock.at(under, StradaBlock.WHOLE);
							city.setBlock(b.below(), raised, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
							put.add(new Posata(b.below().asLong(), raised, under));
						}
						put.add(new Posata(b.asLong(), state, city.getBlockState(b)));
						city.setBlock(b, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
					});
				}
				break;
			}
		}
		city.getServer().overworld().setAttached(CivicFeature.TRANSENNE, List.copyOf(put));
	}

	/** The barriers off the street, and what they stood on as it was; a block somebody changed meanwhile is left alone. */
	private static void clear(ServerLevel city) {
		List<Posata> put = city.getServer().overworld().getAttachedOrElse(CivicFeature.TRANSENNE, List.of());
		if (put.isEmpty()) {
			return;
		}
		List<Posata> left = new ArrayList<>();
		for (int k = put.size() - 1; k >= 0; k--) {
			Posata b = put.get(k);
			BlockPos at = BlockPos.of(b.pos());
			if (!loaded(city, at)) {
				left.addFirst(b); // later, when somebody is there again
			} else if (city.getBlockState(at).equals(b.now())) {
				city.setBlock(at, b.before(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
		city.getServer().overworld().setAttached(CivicFeature.TRANSENNE, List.copyOf(left));
	}

	/** The direction of a street at the point of it nearest a place, of length one. Pure. */
	static double[] axis(Polyline2 line, double x, double z) {
		double best = Double.MAX_VALUE;
		double[] out = {1, 0};
		for (int k = 1; k < line.size(); k++) {
			double ax = line.x(k - 1) / 10.0, az = line.z(k - 1) / 10.0, dx = line.x(k) / 10.0 - ax, dz = line.z(k) / 10.0 - az, len = Math.hypot(dx, dz);
			if (len < 1e-6) {
				continue;
			}
			double t = Math.clamp(((x - ax) * dx + (z - az) * dz) / (len * len), 0.0, 1.0), d = Math.hypot(ax + dx * t - x, az + dz * t - z);
			if (d < best) {
				best = d;
				out = new double[] {dx / len, dz / len};
			}
		}
		return out;
	}

	/** The place is mended: the pay of the time it took, a point of esteem, the tools back, and what a neighbour says. */
	private static void finish(ServerLevel city, ServerPlayer p) {
		long day = CityCalendar.day(city.getOverworldClockTime()), pay = TurnoCantiere.pay(city.getGameTime() - shift.since);
		TurnoCantiere.Lavoro job = shift.place.job();
		BlockPos at = shift.place.at();
		takeBack(p);
		endShift();
		clear(city);
		crew = null;
		DONE.put(p.getUUID(), day * 10 + Math.min(9, doneToday(p, day) + 1));
		EconomyService.earn(p, pay, false, "trapani_mafia.ledger.turno_squadra", "trapani_mafia.squadra.mestiere");
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		p.sendSystemMessage(Component.translatable("trapani_mafia.squadra.pagato." + job.name().toLowerCase(java.util.Locale.ROOT), Money.format(pay)).withStyle(ChatFormatting.GREEN));
		// the neighbour who was watching
		CittadinoEntity near = null;
		for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, new net.minecraft.world.phys.AABB(at).inflate(16, 6, 16))) {
			if (!men().contains(e.residentId()) && (near == null || e.distanceToSqr(at.getX(), at.getY(), at.getZ()) < near.distanceToSqr(at.getX(), at.getY(), at.getZ()))) {
				near = e;
			}
		}
		if (near != null) {
			String key = "trapani_mafia.squadra.vicino." + job.name().toLowerCase(java.util.Locale.ROOT) + "." + city.getRandom().nextInt(3);
			near.say(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), 120);
		}
	}
}
