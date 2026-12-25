package it.trapanimafia.civic.edilizia;

import it.trapanimafia.arredi.LesenaBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The building sites of the fronts in the town (phase 19 [UL-38], CantiereEdile): the scaffold goes up column by column where a player can see it, half of it
 * on the first day, all of it after, with the green net or, for a restoration, the printed cloth; on the days of the works the hoist on top with its rope and
 * bucket, the mixer and the sign; three masons of the town at work in the hours of the site, the hammer and the saw. The foreman takes on whoever wants to
 * give a hand: two hours on the site, paid the day. When a restoration ends, the phone says so.
 */
public final class Ponteggi implements DialogueOptions.Provider {
	public static final SoundEvent MARTELLO = TrapaniSounds.register("martello_cantiere");
	public static final SoundEvent SEGA = TrapaniSounds.register("sega_cantiere");
	static final int MEN = 3, HEARD = 40, STAY = 16, LEAVE = 32;
	/** A shift: two hours of the game on the site, in ticks; the pay of it. */
	static final int SHIFT_TICKS = 2000;
	static final long PAY = 900;

	private static long cachedDay = Long.MIN_VALUE;
	private static Object cachedOf;
	private static List<CantiereEdile.Sito> cached = List.of();
	private static final Map<Long, List<CantiereEdile.Sito>> CYCLES = new LinkedHashMap<>();
	private static Object cyclesOf;
	private static Map<UUID, Integer> men = Map.of();
	private static Object menOf;
	private static long menDay = Long.MIN_VALUE;
	/** The shifts going on: the player, the building of the site, the ticks spent there; the day each player last worked. */
	private static final Map<UUID, int[]> SHIFTS = new HashMap<>();
	private static final it.trapanimafia.core.Oggi WORKED = new it.trapanimafia.core.Oggi("ponteggi");
	private static final Set<String> ANNOUNCED = new HashSet<>();
	/** The cranes standing, by the building of their restoration. */
	private static final Map<Integer, GruEntity> CRANES = new HashMap<>();
	static final int CRANE_SEEN = 200;

	private Ponteggi() {
	}

	public static void register() {
		SetUps.register(Ponteggi::setUps);
		Programme.register(Ponteggi::duty);
		DialogueOptions.register(new Ponteggi());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 29) {
				tick(server);
			}
		});
	}

	/** The sites of a cycle, kept: finding their fronts takes a while. */
	static synchronized List<CantiereEdile.Sito> cycle(long cycle) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return List.of();
		}
		if (cyclesOf != city.data()) {
			cyclesOf = city.data();
			CYCLES.clear();
		}
		List<CantiereEdile.Sito> sites = CYCLES.get(cycle);
		if (sites == null) {
			sites = List.copyOf(CantiereEdile.of(city.data(), city.index(), cycle));
			CYCLES.put(cycle, sites);
			while (CYCLES.size() > 4) {
				CYCLES.remove(CYCLES.keySet().iterator().next());
			}
		}
		return sites;
	}

	/** The sites at work on a day: those of its cycle and of the cycle before that last into it. */
	public static synchronized List<CantiereEdile.Sito> today(long day) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return List.of();
		}
		if (day != cachedDay || cachedOf != city.data()) {
			cachedDay = day;
			cachedOf = city.data();
			long c = Math.floorDiv(day, (long) CityCalendar.CYCLE);
			List<CantiereEdile.Sito> out = new ArrayList<>();
			for (long k = c - 1; k <= c; k++) {
				for (CantiereEdile.Sito s : cycle(k)) {
					if (s.on(day)) {
						out.add(s);
					}
				}
			}
			out.addAll(ImpresaEdile.siti(day));
			cached = List.copyOf(out);
		}
		return cached;
	}

	/** A site has begun or ended that was not there this morning. */
	static synchronized void forget() {
		cachedDay = Long.MIN_VALUE;
		menDay = Long.MIN_VALUE;
	}

	/** The street of a site, for the phone and the words. */
	public static String street(CantiereEdile.Sito s) {
		return s.name();
	}

	// ------------------------------------------------------------------ what goes up

	private static List<SetUps.SetUp> setUps(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (CantiereEdile.Sito s : today(day)) {
			int up = s.standing(day);
			Direction facing = Direction.valueOf(s.front().side.name());
			String scaffold = s.restauro() ? "ponteggio_telo" : "ponteggio";
			for (int c = s.c0(); c <= s.c1(); c++) {
				int[] cell = s.cell(c);
				int x = cell[0], z = cell[1];
				out.add(new SetUps.SetUp("ponteggio/" + s.building() + "/" + c, x, z, 0, 24, () -> {
					Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
					int y0 = CityTerrain.streetY(x, z) + 1;
					BlockState base = Pieces.block(scaffold).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
					for (int k = 0; k < up; k++) {
						LesenaBlock.Tratto t = k == 0 ? LesenaBlock.Tratto.BASE : k == up - 1 ? LesenaBlock.Tratto.CAPITELLO : LesenaBlock.Tratto.FUSTO;
						blocks.put(new BlockPos(x, y0 + k, z), base.setValue(LesenaBlock.TRATTO, t));
					}
					return blocks;
				}));
			}
			if (s.fase(day) != CantiereEdile.Fase.LAVORI) {
				continue;
			}
			// the hoist on top of the middle column, its rope down in the cell beyond, the bucket over the pavement
			int mid = (s.c0() + s.c1()) / 2;
			int[] top = s.cell(mid), rope = s.middle();
			out.add(new SetUps.SetUp("argano/" + s.building(), rope[0], rope[1], CantiereEdile.FROM - 0.4, CantiereEdile.TO + 0.4, () -> {
				Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
				int y0 = CityTerrain.streetY(top[0], top[1]) + 1, r0 = CityTerrain.streetY(rope[0], rope[1]) + 1;
				blocks.put(new BlockPos(top[0], y0 + up, top[1]), Pieces.block("argano_ponteggio").defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing));
				BlockState line = Pieces.block("fune_argano").defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
				// the bucket a block over the pavement, out of the way of the heads; the rope up to the pulley
				for (int y = r0 + 2; y <= y0 + up + 1; y++) {
					LesenaBlock.Tratto t = y == r0 + 2 ? LesenaBlock.Tratto.BASE : y == y0 + up + 1 ? LesenaBlock.Tratto.CAPITELLO : LesenaBlock.Tratto.FUSTO;
					blocks.put(new BlockPos(rope[0], y, rope[1]), line.setValue(LesenaBlock.TRATTO, t));
				}
				blocks.putAll(new Pieces().add("bancale_mattoni", rope[0], r0, rope[1], facing == Direction.NORTH ? 0 : facing == Direction.EAST ? 1 : facing == Direction.SOUTH ? 2 : 3).blocks()); // what it takes up
				return blocks;
			}));
			int way = switch (facing) {
				case NORTH -> 0;
				case EAST -> 1;
				case SOUTH -> 2;
				default -> 3;
			};
			int[] mixer = s.cell(s.c1() + 1 < s.front().length() ? s.c1() + 1 : s.c1());
			if (s.c1() + 1 >= s.front().length()) {
				mixer = new int[] {mixer[0] + s.front().side.dx, mixer[1] + s.front().side.dz};
			}
			int[] m = mixer;
			out.add(new SetUps.SetUp("betoniera/" + s.building(), m[0], m[1], CantiereEdile.FROM - 0.4, CantiereEdile.TO + 0.4,
					() -> new Pieces().add("betoniera", m[0], CityTerrain.streetY(m[0], m[1]) + 1, m[1], way).blocks()));
			int[] sign = s.cell(s.c0() > 0 ? s.c0() - 1 : s.c0());
			if (s.c0() == 0) {
				sign = new int[] {sign[0] + s.front().side.dx, sign[1] + s.front().side.dz};
			}
			int[] g = sign;
			out.add(new SetUps.SetUp("cartello/" + s.building(), g[0], g[1], 0, 24,
					() -> new Pieces().add("cartello_lavori", g[0], CityTerrain.streetY(g[0], g[1]) + 1, g[1], way).blocks()));
		}
		return out;
	}

	// ------------------------------------------------------------------ the men

	/** The masons at work on the sites of a day: three to a site, the first the foreman. */
	public static synchronized Map<UUID, Integer> men(long day) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return Map.of();
		}
		if (menOf != census || menDay != day) {
			menOf = census;
			menDay = day;
			Map<UUID, Integer> out = new HashMap<>();
			List<Resident> masons = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.profession() == Profession.MURATORE).toList();
			for (CantiereEdile.Sito s : today(day)) {
				masons.stream().filter(r -> !out.containsKey(r.id()))
						.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ s.building() * 7919L)))
						.limit(MEN).forEach(r -> out.put(r.id(), s.building()));
			}
			men = Map.copyOf(out);
		}
		return men;
	}

	static boolean foreman(Resident r, long day) {
		Integer building = men(day).get(r.id());
		if (building == null) {
			return false;
		}
		Census census = ResidentsFeature.census();
		return census != null && census.residents().stream().filter(o -> building.equals(men(day).get(o.id())))
				.min(Comparator.comparingLong(o -> CityHash.mix(o.id().getLeastSignificantBits() ^ building * 7919L))).map(o -> o.id().equals(r.id())).orElse(false);
	}

	private static CantiereEdile.Sito site(long day, int building) {
		for (CantiereEdile.Sito s : today(day)) {
			if (s.building() == building) {
				return s;
			}
		}
		return null;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		Integer building = men(day).get(r.id());
		if (building == null || !CantiereEdile.working(day, hour)) {
			return null;
		}
		CantiereEdile.Sito s = site(day, building);
		if (s == null) {
			return null;
		}
		// along the scaffold, each at his own column
		int c = s.c0() + (int) Math.floorMod(CityHash.mix(r.id().getMostSignificantBits()), (long) (s.c1() - s.c0() + 1));
		int[] at = s.cell(c);
		return new Programme.Duty(Activity.WORK, at[0] + s.front().side.dx, at[1] + s.front().side.dz);
	}

	// ------------------------------------------------------------------ the sounds, the shifts, the end of a restoration

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		boolean working = CantiereEdile.working(day, hour);
		for (CantiereEdile.Sito s : today(day)) {
			int[] m = s.middle();
			double y = CityTerrain.streetY(m[0], m[1]) + 1 + Math.min(6, s.standing(day) / 2.0);
			if (working && s.fase(day) != null && city.getNearestPlayer(m[0], y, m[1], HEARD, false) != null && city.getRandom().nextInt(3) == 0) {
				city.playSound(null, m[0] + 0.5, y, m[1] + 0.5, city.getRandom().nextInt(4) == 0 ? SEGA : MARTELLO, SoundSource.BLOCKS, 1.0f, 0.95f + city.getRandom().nextFloat() * 0.1f);
			}
		}
		// the tower crane beside a monument under restoration, while somebody is about
		for (CantiereEdile.Sito s : today(day)) {
			if (!s.restauro() || s.fase(day) != CantiereEdile.Fase.LAVORI || CityRepository.get() == null) {
				continue;
			}
			int[] at = CantiereEdile.crane(CityRepository.get().data(), CityRepository.get().index(), s);
			if (at == null || city.getNearestPlayer(at[0] + 0.5, CityTerrain.streetY(at[0], at[1]) + 1, at[1] + 0.5, CRANE_SEEN, false) == null
					|| city.getChunkSource().getChunkNow(at[0] >> 4, at[1] >> 4) == null) {
				continue;
			}
			GruEntity crane = CRANES.get(s.building());
			if (crane == null || crane.isRemoved()) {
				crane = it.trapanimafia.civic.CivicFeature.GRU.create(city, net.minecraft.world.entity.EntitySpawnReason.EVENT);
				if (crane == null) {
					continue;
				}
				crane.snapTo(at[0] + 0.5, CityTerrain.streetY(at[0], at[1]) + 1, at[1] + 0.5, at[2], 0f);
				if (!city.addFreshEntity(crane)) {
					continue;
				}
				CRANES.put(s.building(), crane);
			}
			crane.keep();
		}
		// the shifts of those who give a hand
		for (var i = SHIFTS.entrySet().iterator(); i.hasNext(); ) {
			var e = i.next();
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			CantiereEdile.Sito s = site(day, e.getValue()[0]);
			if (p == null || s == null || !working) {
				if (p != null) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.cantiere.turno_sospeso"));
				}
				i.remove();
				continue;
			}
			int[] m = s.middle();
			double d = Math.hypot(p.getX() - m[0], p.getZ() - m[1]);
			if (d > LEAVE) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.cantiere.turno_perso"));
				i.remove();
			} else if (d <= STAY && (e.getValue()[1] += 40) >= SHIFT_TICKS) {
				i.remove();
				WORKED.put(p.getUUID(), day);
				if (!it.trapanimafia.factions.FactionsFeature.profile(p).flags().contains("ponteggio")) {
					it.trapanimafia.factions.FactionsFeature.setProfile(p, it.trapanimafia.factions.FactionsFeature.profile(p).withFlag("ponteggio"));
				}
				if (ImpresaEdile.manoPropria(p, s.building())) {
					continue;
				}
				EconomyService.earn(p, PAY, false, "trapani_mafia.ledger.giornata_cantiere", "trapani_mafia.cantiere.impresa");
				PhoneService.notify(p, Component.translatable("trapani_mafia.cantiere.titolo"), "comune", Component.translatable("trapani_mafia.cantiere.pagato", Money.format(PAY)));
			}
		}
		// a restoration that ends today: the phone tells whoever plays
		long c = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		for (long k = c - 1; k <= c && hour >= 9; k++) {
			for (CantiereEdile.Sito s : cycle(k)) {
				if (s.restauro() && s.end() == day && ANNOUNCED.add(s.building() + ":" + s.end())) {
					for (ServerPlayer p : server.getPlayerList().getPlayers()) {
						PhoneService.notify(p, Component.translatable("trapani_mafia.cantiere.restauro_titolo"), "storia",
								Component.translatable("trapani_mafia.cantiere.restauro_finito", s.name()));
					}
				}
			}
		}
	}

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (r.activity == Activity.WORK && foreman(r, day) && !SHIFTS.containsKey(p.getUUID()) && !Long.valueOf(day).equals(WORKED.get(p.getUUID()))) {
			out.add(new DialogueOptions.Option("cantiere_turno", Component.translatable("trapani_mafia.cantiere.opzione", Money.format(PAY)), 10));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("cantiere_turno")) {
			return null;
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		Integer building = men(day).get(r.id());
		if (building == null || !foreman(r, day)) {
			return null;
		}
		if (!CantiereEdile.working(day, CityCalendar.hour(clock) + 2)) {
			return DialogueOptions.Reply.of(say("trapani_mafia.cantiere.dice.tardi"));
		}
		SHIFTS.put(p.getUUID(), new int[] {building, 0});
		p.sendSystemMessage(Component.translatable("trapani_mafia.cantiere.iniziato").withStyle(ChatFormatting.GOLD));
		return DialogueOptions.Reply.of(say("trapani_mafia.cantiere.dice.si"));
	}
}
