package it.trapanimafia.events.vita;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Eta;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The children's birthday parties (leftover of the second phase [NC-28]): in the afternoon, in the street before the house, a table with the paper cloth, the cake, the balloons; the friends of the
 * neighbourhood with a hat of paper and a balloon, the parents, the grandparents. At half past five the candles, the song and the clapping; then there is a slice for whoever passes, once each.
 * A few parties a day in the whole town, never on the days of memory.
 */
public final class Festicciola {
	/** From when to when, and when the candles are blown out. */
	static final double DALLE = 16.4, ALLE = 19, TORTA = 17.5;
	/** How many parties a day, how far one from the other, how far the friends come from and how many. */
	static final int FESTE = 8, LONTANE = 110, AMICI = 6;
	static final double VICINI = 260;
	private static final String ID = SetUps.FAR + "compleanno/";
	/** The song everybody knows, note by note: how high (against F sharp), and how many ticks until the next one. */
	private static final int[][] NOTE = {{1, 4}, {1, 3}, {3, 6}, {1, 6}, {6, 6}, {5, 11}, {1, 4}, {1, 3}, {3, 6}, {1, 6}, {8, 6}, {6, 11}, {1, 4}, {1, 3}, {13, 6}, {10, 6}, {6, 6}, {5, 6}, {3, 10}, {11, 4}, {11, 3}, {10, 6},
			{6, 6}, {8, 6}, {6, 12}};

	/** One of them: whose, who comes (the family first), where the door is. */
	public record Festa(UUID chi, List<UUID> famiglia, List<UUID> amici, int x, int z) {
		String id() {
			return ID + chi;
		}
	}

	private static long giorno = Long.MIN_VALUE;
	private static List<Festa> feste = List.of();
	private static final Map<UUID, Festa> DI = new HashMap<>();
	/** The song under way at a party: the note, when the next one is. */
	private static final Map<UUID, long[]> CANTO = new HashMap<>();
	/** Which way the table of a party looks. */
	private static final Map<UUID, Direction> VERSO = new HashMap<>();
	private static final Set<String> MANGIATA = new HashSet<>();
	/** The parties of the players today: before their home, or their mother's. */
	private static final List<Festa> PROPRIE = new ArrayList<>();

	private Festicciola() {
	}

	static void register() {
		SetUps.register(Festicciola::tavoli);
		Programme.register(Festicciola::duty);
		it.trapanimafia.arredi.Tocco.on((p, city, pos, state) -> fetta(p, city, pos), "torta_compleanno");
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			giorno = Long.MIN_VALUE;
			feste = List.of();
			DI.clear();
			CANTO.clear();
			VERSO.clear();
			MANGIATA.clear();
			PROPRIE.clear();
		});
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				tick(level);
			}
		});
	}

	// ------------------------------------------------------------------ whose, and who comes

	/** The parties of a day: the children between three and eleven whose birthday it is, some of them, far from one another. Pure. */
	static List<Festa> di(Census c, long day) {
		if (CityCalendar.quiet(day)) {
			return List.of();
		}
		List<Resident> kids = new ArrayList<>();
		for (Resident r : c.residents()) {
			if (r.alive && r.identity().age() >= 3 && r.identity().age() < 12 && Eta.compie(r.id(), day) && r.family().parents().stream().map(c::get).anyMatch(o -> o != null && o.alive)) {
				kids.add(r);
			}
		}
		kids.sort(Comparator.comparingLong(r -> CityHash.mix(r.id().getMostSignificantBits() ^ day)));
		List<Festa> out = new ArrayList<>();
		Set<UUID> busy = new HashSet<>();
		for (Resident kid : kids) {
			int x = kid.home().doorX(), z = kid.home().doorZ();
			if (out.size() >= FESTE || busy.contains(kid.id()) || out.stream().anyMatch(f -> Math.hypot(f.x() - x, f.z() - z) < LONTANE)) {
				continue;
			}
			Set<UUID> family = new LinkedHashSet<>();
			for (UUID id : kid.family().parents()) {
				Resident parent = c.get(id);
				if (parent != null && parent.alive) {
					family.add(id);
					parent.family().children().stream().map(c::get).filter(o -> o != null && o.alive && o != kid && o.identity().age() < 18).forEach(o -> family.add(o.id()));
					parent.family().parents().stream().map(c::get).filter(o -> o != null && o.alive && Math.hypot(o.home().doorX() - x, o.home().doorZ() - z) < 1_200).forEach(o -> family.add(o.id()));
				}
			}
			family.removeAll(busy);
			List<UUID> friends = c.residents().stream()
					.filter(o -> o.alive && o != kid && Math.abs(o.identity().age() - kid.identity().age()) <= 3 && o.identity().age() >= 3 && o.identity().age() < 14 && !family.contains(o.id()) && !busy.contains(o.id())
							&& Math.hypot(o.home().doorX() - x, o.home().doorZ() - z) < VICINI)
					.sorted(Comparator.comparingDouble(o -> Math.hypot(o.home().doorX() - x, o.home().doorZ() - z))).limit(AMICI).map(Resident::id).toList();
			if (friends.size() + family.size() < 3) {
				continue;
			}
			busy.add(kid.id());
			busy.addAll(family);
			busy.addAll(friends);
			out.add(new Festa(kid.id(), List.copyOf(family), friends, x, z));
		}
		return List.copyOf(out);
	}

	private static synchronized List<Festa> oggi(long day) {
		if (day != giorno) {
			Census c = ResidentsFeature.census();
			if (c == null) {
				return List.of();
			}
			giorno = day;
			feste = di(c, day);
			DI.clear();
			CANTO.clear();
			VERSO.clear();
			MANGIATA.clear();
			PROPRIE.clear();
			for (Festa f : feste) {
				DI.put(f.chi(), f);
				f.famiglia().forEach(id -> DI.putIfAbsent(id, f));
				f.amici().forEach(id -> DI.putIfAbsent(id, f));
			}
		}
		return feste;
	}

	/** Whether a party is for them today. */
	static boolean festeggiato(UUID who, long day) {
		return oggi(day).stream().anyMatch(f -> f.chi().equals(who));
	}

	private static List<Festa> tutte(long day) {
		List<Festa> all = new ArrayList<>(oggi(day));
		all.addAll(PROPRIE);
		return all;
	}

	// ------------------------------------------------------------------ the player's own

	/** The birthday of a player (the diary of the phone has it): in the morning the messages, in the afternoon the table before their home, or their mother's, with the family and the friends. */
	private static void giocatori(ServerLevel city, long day, double hour) {
		if (hour < 8.2 || hour >= ALLE - 0.4 || CityCalendar.quiet(day)) {
			return;
		}
		oggi(day);
		for (ServerPlayer p : city.getServer().getPlayerList().getPlayers()) {
			if (Agenda.di(p).compleanno() != Math.floorMod(day, CityCalendar.CYCLE)) {
				continue;
			}
			List<UUID> family = FactionsFeature.profile(p).family().stream().filter(id -> vivo(id) != null).toList();
			List<Resident> friends = PhoneService.data(p).contacts().stream().map(c -> vivo(numero(c.residentId()))).filter(r -> r != null && !family.contains(r.id()) && r.relation(p.getUUID()).affinity >= 20)
					.sorted(Comparator.comparingInt(r -> -r.relation(p.getUUID()).affinity)).limit(9).toList();
			if (MANGIATA.add("auguri|" + p.getUUID())) {
				Resident mother = family.isEmpty() ? null : vivo(family.getFirst());
				if (mother != null) {
					PhoneService.notify(p, Component.translatable("trapani_mafia.family.mother", mother.identity().firstName()), "mamma", Component.translatable("trapani_mafia.compleanno.tuo.mamma"));
				}
				for (int k = 0; k < Math.min(3, friends.size()); k++) {
					PhoneService.notify(p, Component.literal(friends.get(k).displayName()), "amico", Component.translatable("trapani_mafia.compleanno.tuo.amico." + k));
				}
			}
			if (hour < 14 || PROPRIE.stream().anyMatch(f -> f.chi().equals(p.getUUID())) || family.isEmpty() && friends.isEmpty()) {
				continue;
			}
			int[] door = RealEstateService.portaInCitta(city.getServer(), p.getUUID());
			Resident host = family.isEmpty() ? friends.getFirst() : vivo(family.getFirst());
			int x = door != null ? door[0] : host.home().doorX(), z = door != null ? door[1] : host.home().doorZ();
			Festa f = new Festa(p.getUUID(), family, friends.stream().map(Resident::id).toList(), x, z);
			PROPRIE.add(f);
			f.famiglia().forEach(id -> DI.put(id, f));
			f.amici().forEach(id -> DI.put(id, f));
			SetUps.add(tavolo(f.id(), x, z));
			PhoneService.notify(p, Component.literal(host.displayName()), "famiglia", Component.translatable("trapani_mafia.compleanno.tuo.festa", it.trapanimafia.dialogue.Voci.street(x, z)));
		}
	}

	private static Resident vivo(UUID id) {
		Resident r = id == null ? null : ResidentsFeature.resident(id);
		return r != null && r.alive ? r : null;
	}

	private static UUID numero(String id) {
		try {
			return UUID.fromString(id);
		} catch (IllegalArgumentException e) {
			return null; // one of the useful numbers
		}
	}

	/** When a player last had their presents: the day of one's birthday can be put right on the phone, the year still has only one. */
	private static final it.trapanimafia.core.Oggi REGALI = new it.trapanimafia.core.Oggi("compleanno_mio");

	/** The candles of a player are out: a present, and the envelope of the grandmother. */
	private static void regalo(ServerPlayer p) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (REGALI.getOrDefault(p.getUUID(), -999) + CityCalendar.CYCLE > day) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.compleanno.tuo.gia").withStyle(ChatFormatting.GRAY));
			return;
		}
		REGALI.put(p.getUUID(), day);
		String gift = List.of("trapani_mafia:pupo", "trapani_mafia:torrone", "trapani_mafia:ciondolo_corallo", "minecraft:book").get(p.getRandom().nextInt(4));
		ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(gift)));
		if (!p.getInventory().add(stack)) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		EconomyService.earn(p, 2_000, false, "trapani_mafia.ledger.busta_nonna", "");
		p.sendSystemMessage(Component.translatable("trapani_mafia.compleanno.tuo.regalo", stack.getHoverName()).withStyle(ChatFormatting.GOLD));
	}

	// ------------------------------------------------------------------ the table

	/** Along the table: to the right of who looks from behind it. */
	static int[] lungo(int way) {
		Direction right = Pieces.way(way).getClockWise();
		return new int[] {right.getStepX(), right.getStepZ()};
	}

	/** The whole of it, from the corner of the table: the cake on its stand, the balloons beside it, the presents, the string of flags behind. */
	static Pieces grande(int x, int y, int z, int way) {
		int ex = lungo(way)[0], ez = lungo(way)[1], bx = -Pieces.way(way).getStepX(), bz = -Pieces.way(way).getStepZ(); // along the table, and behind it
		return new Pieces().add("tavolo_festa", x, y, z, way).add("torta_compleanno", x, y + 1, z, way).add("palloncini_festa", x - ex, y, z - ez, way).add("regali_festa", x + 2 * ex, y, z + 2 * ez, way)
				.add("festone_compleanno", x + bx, y, z + bz, way);
	}

	/** Where there is little room: the table, the cake and the balloons. */
	static Pieces piccola(int x, int y, int z, int way) {
		int ex = lungo(way)[0], ez = lungo(way)[1];
		return new Pieces().add("tavolo_festa", x, y, z, way).add("torta_compleanno", x, y + 1, z, way).add("palloncini_festa", x - ex, y, z - ez, way);
	}

	private static List<SetUps.SetUp> tavoli(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Festa f : oggi(day)) {
			out.add(tavolo(f.id(), f.x(), f.z()));
		}
		return out;
	}

	/** The table of a party near a door: the whole of it where there is room, else the small one; always where who is before it does not stand on the carriageway. */
	public static SetUps.SetUp tavolo(String id, int x, int z) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (boolean large : new boolean[] {true, false}) {
			for (int r = 2; r < 30; r += 3) {
				for (int k = 0; k < 12; k++) {
					double a = (k + CityHash.at(x, id.hashCode(), r) % 100 / 100.0) / 12 * Math.PI * 2;
					int px = (int) Math.round(x + Math.cos(a) * r), pz = (int) Math.round(z + Math.sin(a) * r);
					places.add(() -> posa(px, pz, large));
				}
			}
		}
		return new SetUps.SetUp(id, x, z, DALLE - 0.4, ALLE, places.getFirst(), places.subList(1, places.size()));
	}

	/** The table at a place, looking the way that has the most room for people before it; nothing where there is none. */
	private static Map<BlockPos, BlockState> posa(int x, int z, boolean large) {
		CityRepository.Loaded data = CityRepository.at(x, z);
		if (data == null || !libero(data, x, z)) {
			return Map.of();
		}
		int best = -1, most = 0;
		for (int way = 0; way < 4; way++) {
			Direction front = Pieces.way(way);
			int[] along = lungo(way);
			int room = 0;
			for (int far = 1; far <= 3; far++) {
				for (int side = -2; side <= 3; side++) {
					room += libero(data, x + front.getStepX() * far + along[0] * side, z + front.getStepZ() * far + along[1] * side) ? 1 : 0;
				}
			}
			if (room > most) {
				most = room;
				best = way;
			}
		}
		if (most < 14) { // of eighteen
			return Map.of();
		}
		Map<BlockPos, BlockState> blocks = (large ? grande(x, CityTerrain.streetY(x, z) + 1, z, best) : piccola(x, CityTerrain.streetY(x, z) + 1, z, best)).blocks();
		return blocks.keySet().stream().allMatch(p -> libero(data, p.getX(), p.getZ())) ? blocks : Map.of();
	}

	private static boolean libero(CityRepository.Loaded data, int x, int z) {
		return OpenGround.free(data.data(), data.index(), x, z, OpenGround.Where.PEOPLE);
	}

	// ------------------------------------------------------------------ what each does

	/** The place of each before the table: whose party it is in front of the cake, the others round in a half circle. Pure. */
	static int[] posto(int x, int z, Direction looks, int k, int all) {
		if (k == 0) {
			return new int[] {x + looks.getStepX(), z + looks.getStepZ()};
		}
		double turn = (k - 0.5) / Math.max(1, all) * 2.9 - 1.45, far = 2.6 + 1.1 * (k % 2), a = Math.atan2(looks.getStepZ(), looks.getStepX()) + turn;
		return new int[] {(int) Math.round(x + Math.cos(a) * far), (int) Math.round(z + Math.sin(a) * far)};
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < DALLE || hour >= ALLE - 0.1) {
			return null;
		}
		oggi(day);
		Festa f = DI.get(r.id());
		if (f == null) {
			return null;
		}
		BlockPos table = SetUps.posto(f.id());
		if (table == null) {
			return new Programme.Duty(Activity.VISIT, f.x(), f.z());
		}
		int k = f.chi().equals(r.id()) ? 0 : f.famiglia().contains(r.id()) ? 1 + f.famiglia().indexOf(r.id()) : 1 + f.famiglia().size() + f.amici().indexOf(r.id());
		int[] at = posto(table.getX(), table.getZ(), VERSO.getOrDefault(f.chi(), Direction.SOUTH), k, f.famiglia().size() + f.amici().size());
		return new Programme.Duty(Activity.VISIT, at[0], at[1]);
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		if (now % 100 == 77) {
			giocatori(city, day, hour);
		}
		if (hour < DALLE - 0.2 || hour >= ALLE + 0.1) {
			return;
		}
		for (Festa f : tutte(day)) {
			BlockPos table = SetUps.posto(f.id());
			if (table == null) {
				continue;
			}
			if (!VERSO.containsKey(f.chi())) {
				BlockState state = city.getBlockState(table);
				VERSO.put(f.chi(), state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING) : Direction.SOUTH);
			}
			long[] song = CANTO.get(f.chi());
			ServerPlayer own = PROPRIE.contains(f) ? city.getServer().getPlayerList().getPlayer(f.chi()) : null;
			// a player's candles wait for the player
			if (song == null && hour >= TORTA && (own != null ? own.level() == city && own.blockPosition().closerThan(table, 7) : hour < TORTA + 0.25)) {
				CANTO.put(f.chi(), song = new long[] {0, now + 40});
			}
			if (song != null && song[0] < NOTE.length && now >= song[1]) {
				canta(city, f, table, song, now);
			}
			if (now % 20 == 5) {
				vesti(f, hour, now, song != null && song[0] < NOTE.length);
			}
		}
	}

	/** A note of the song; with the last one the candles are blown out and everybody claps. */
	private static void canta(ServerLevel city, Festa f, BlockPos table, long[] song, long now) {
		int[] n = NOTE[(int) song[0]];
		float pitch = (float) Math.pow(2, (n[0] - 12) / 12.0);
		city.playSound(null, table, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.7f, pitch);
		city.playSound(null, table, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.NEUTRAL, 0.35f, pitch);
		city.sendParticles(ParticleTypes.NOTE, table.getX() + 0.5, table.getY() + 2.6, table.getZ() + 0.5, 1, 1.2, 0.3, 1.2, 1);
		song[0]++;
		song[1] = now + n[1];
		if (song[0] == NOTE.length) {
			CittadinoEntity kid = entity(f.chi());
			if (kid != null) {
				kid.gesture(Gesto.SOFFIA);
			}
			city.sendParticles(ParticleTypes.CLOUD, table.getX() + 0.5, table.getY() + 1.8, table.getZ() + 0.5, 6, 0.15, 0.1, 0.15, 0.01);
			city.sendParticles(ParticleTypes.HAPPY_VILLAGER, table.getX() + 0.5, table.getY() + 2.4, table.getZ() + 0.5, 24, 1.6, 0.6, 1.6, 0.1);
			city.playSound(null, table, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.4f, 1.5f);
			Resident r = ResidentsFeature.resident(f.chi());
			CittadinoEntity mother = f.famiglia().isEmpty() ? null : entity(f.famiglia().getFirst());
			ServerPlayer own = PROPRIE.contains(f) ? city.getServer().getPlayerList().getPlayer(f.chi()) : null;
			if (own != null) {
				regalo(own);
				if (mother != null) {
					Spoken.key("trapani_mafia.compleanno.tuo.torta", own.getName().getString()).aloud(mother, 100);
				}
			} else if (mother != null && r != null) {
				Spoken.key("trapani_mafia.compleanno.torta", r.identity().firstName(), r.identity().age()).aloud(mother, 90);
			}
		}
	}

	private static CittadinoEntity entity(UUID id) {
		return ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(id);
	}

	/** The paper hats and the balloons of the children; the clapping while they sing, and a slice in the hand afterwards. */
	private static void vesti(Festa f, double hour, long now, boolean singing) {
		boolean after = hour >= TORTA + 0.15 && !singing;
		int k = 0;
		List<UUID> all = new ArrayList<>(List.of(f.chi()));
		all.addAll(f.famiglia());
		all.addAll(f.amici());
		for (UUID id : all) {
			CittadinoEntity e = entity(id);
			int n = k++;
			if (e == null || e.resident() == null || !e.arrived()) {
				continue;
			}
			boolean child = e.resident().identity().age() < 14;
			if (after && Math.floorMod(now / 600 + n, 4L) < 2) {
				CitizenAccessories.part(e, null, child ? Accessorio.CAPPELLINO_FESTA : null, Accessorio.FETTA_TORTA, null, Gesto.MANGIA);
			} else if (singing) {
				CitizenAccessories.part(e, null, child ? Accessorio.CAPPELLINO_FESTA : null, null, null, Gesto.APPLAUDE);
			} else {
				Accessorio balloon = child ? List.of(Accessorio.PALLONCINO_ROSSO, Accessorio.PALLONCINO_GIALLO, Accessorio.PALLONCINO_AZZURRO).get(n % 3) : null;
				CitizenAccessories.part(e, null, child ? Accessorio.CAPPELLINO_FESTA : null, balloon, null, !child && n % 2 == 0 ? Gesto.CHIACCHIERA : null);
			}
		}
	}

	/** A slice for whoever passes: after the candles, once each. */
	private static boolean fetta(ServerPlayer p, ServerLevel city, BlockPos pos) {
		long clock = city.getOverworldClockTime();
		Festa f = null;
		for (Festa o : tutte(CityCalendar.day(clock))) {
			BlockPos table = SetUps.posto(o.id());
			f = table != null && table.closerThan(pos, 8) ? o : f;
		}
		if (f == null) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.compleanno.torta.finta"));
			return true;
		}
		if (CityCalendar.hour(clock) < TORTA || CANTO.containsKey(f.chi()) && CANTO.get(f.chi())[0] < NOTE.length) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.compleanno.torta.prima").withStyle(ChatFormatting.YELLOW));
			return true;
		}
		if (!MANGIATA.add(f.chi() + "|" + p.getUUID())) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.compleanno.torta.bis").withStyle(ChatFormatting.YELLOW));
			return true;
		}
		p.getFoodData().eat(6, 0.5f);
		city.playSound(null, pos, SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.6f, 1.1f);
		Resident kid = ResidentsFeature.resident(f.chi());
		p.sendOverlayMessage(Component.translatable("trapani_mafia.compleanno.torta.fetta", kid == null ? p.getName().getString() : kid.identity().firstName()).withStyle(ChatFormatting.GREEN));
		if (MANGIATA.stream().filter(s -> s.startsWith(kid == null ? "?" : kid.id().toString())).count() >= 6 && ArrediInterni.all().get("torta_compleanno") != null) {
			SetUps.cambia(city, pos, Blocks.AIR.defaultBlockState());
		}
		return true;
	}
}
