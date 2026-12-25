package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The cemetery as a service of the town in the game (phase 19 [UL-32]): its entrance, where the custodian keeps the double ladder for the upper niches
 * and the watering cans by the gate, and stands there in the hours of ServizioCimitero; whoever asks him hears the hours; a quarter of an hour before five
 * he walks the avenues and says that it is closing; on the two days of the Dead the phone gives the longer hours, the volunteers with the wheelchairs and
 * the buses; on those days an old visitor may be glad of a hand with the ladder, and the help is worth trust. Absolute respect: no joke, no real name.
 */
final class Cimitero implements DialogueOptions.Provider {
	private static Polygon2 shape;
	private static int[] gate, inside;
	private static Object of;
	private static final Map<UUID, Long> TOLD = new HashMap<>(), CLOSING = new HashMap<>();
	private static final Map<UUID, Long> HELPED = new HashMap<>();
	private static UUID custodian;
	/** Where one walks in it: a column in every seven of its avenues. */
	private static List<int[]> viali = List.of();
	private static Object custodianOf;

	private Cimitero() {
	}

	static void register() {
		DialogueOptions.register(new Cimitero());
		Programme.register(Cimitero::duty);
		Programme.register(Cimitero::visita);
		CuraTombe.register();
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 100 == 37) {
				tick(level);
			}
		});
	}

	/** The cemetery of the town (the largest on the map), its gate on the street and a point just inside it. */
	static synchronized boolean find() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return false;
		}
		if (of == city.data()) {
			return shape != null;
		}
		of = city.data();
		shape = null;
		double best = 0;
		for (Area a : city.data().areas()) {
			if (a.kind() == AreaKind.CEMETERY && a.shape().areaSquareMetres() > best) {
				best = a.shape().areaSquareMetres();
				shape = a.shape();
			}
		}
		if (shape == null) {
			return false;
		}
		// its gate, as the generator has built it (Camposanto); inside: beside the avenue
		it.trapanimafia.world.gen.Camposanto plan = null;
		for (it.trapanimafia.world.gen.Camposanto c : it.trapanimafia.world.gen.Camposanto.of(city.data(), city.index())) {
			if (Math.abs(c.minX() + 1 - Math.floorDiv(shape.minX, 10)) < 2 && Math.abs(c.minZ() + 1 - Math.floorDiv(shape.minZ, 10)) < 2) {
				plan = c;
			}
		}
		List<int[]> paths = new java.util.ArrayList<>();
		for (int z = plan == null ? 0 : plan.minZ(); plan != null && z <= plan.maxZ(); z++) {
			for (int x = plan.minX(); x <= plan.maxX(); x++) {
				var what = plan.cosa(x, z);
				if ((what == it.trapanimafia.world.gen.Camposanto.Cosa.VIALE || what == it.trapanimafia.world.gen.Camposanto.Cosa.GHIAIA) && Math.floorMod(x * 3 + z * 5, 7) == 0) {
					paths.add(new int[] {x, z});
				}
			}
		}
		viali = List.copyOf(paths);
		if (plan == null || plan.cancello() == null) {
			shape = null;
			return false;
		}
		gate = plan.cancello();
		inside = plan.custode();
		return true;
	}

	static boolean in(double x, double z) {
		return find() && shape.contains(x * 10, z * 10);
	}

	/** The custodian: a man of the town between forty-five and sixty-five, the same always. */
	static synchronized UUID custodian() {
		Census c = ResidentsFeature.census();
		if (c == null) {
			return null;
		}
		if (custodianOf != c) {
			custodianOf = c;
			custodian = c.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && !r.identity().female() && r.identity().age() >= 45 && r.identity().age() <= 65
							&& (r.profession() == Profession.OPERAIO || r.profession() == Profession.IMPIEGATO))
					.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xC1A1L))).map(Resident::id).orElse(null);
		}
		return custodian;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!r.id().equals(custodian()) || !find() || !ServizioCimitero.open(day, hour + 0.25)) {
			return null;
		}
		return new Programme.Duty(Activity.WORK, inside[0], inside[1]);
	}

	/** On Sunday afternoons some go to their dead with the flowers, each a while of their own, along the avenues (phase 23 [CC-32]). */
	private static Programme.Duty visita(Resident r, long day, double hour) {
		if (CityCalendar.weekday(day) != 6 || hour < 15 || hour >= 16.8 || r.identity().age() < 35 || Math.floorMod(r.id().getLeastSignificantBits() >>> 5 ^ day, 34L) != 0 || !find()) {
			return null;
		}
		long own = CityHash.mix(r.id().getLeastSignificantBits() ^ day);
		double from = 15 + Math.floorMod(own, 10L) / 10.0;
		if (hour < from || hour >= from + 0.8) {
			return null;
		}
		List<int[]> paths = viali;
		int[] at = paths.isEmpty() ? inside : paths.get((int) Math.floorMod(own >>> 9, (long) paths.size()));
		return new Programme.Duty(Activity.VISIT, at[0], at[1]);
	}

	private static void tick(ServerLevel city) {
		if (!find()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		furnish(city);
		for (ServerPlayer p : city.players()) {
			if (ServizioCimitero.special(day) && hour >= 8 && hour < 12 && TOLD.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				TOLD.put(p.getUUID(), day);
				PhoneService.notify(p, Component.translatable("trapani_mafia.cimitero.mittente"), "comune", Component.translatable("trapani_mafia.cimitero.giorni_morti",
						(int) ServizioCimitero.OPEN_SPECIAL, (int) ServizioCimitero.CLOSE));
			}
			if (ServizioCimitero.closing(hour) && in(p.getX(), p.getZ()) && CLOSING.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				CLOSING.put(p.getUUID(), day);
				p.sendSystemMessage(Component.translatable("trapani_mafia.cimitero.si_chiude").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
			}
		}
	}

	/** The ladder and the watering cans just inside the gate, put there once, the first time somebody comes near. */
	private static void furnish(ServerLevel city) {
		Long done = city.getServer().overworld().getAttached(CivicFeature.CIMITERO);
		if (done != null || city.getChunkSource().getChunkNow(inside[0] >> 4, inside[1] >> 4) == null
				|| city.getNearestPlayer(inside[0], CityTerrain.standY(inside[0], inside[1]), inside[1], 64, false) == null) {
			return;
		}
		int y = CityTerrain.standY(inside[0], inside[1]) + 1;
		Direction toGate = Direction.getApproximateNearest(gate[0] - inside[0], 0, gate[1] - inside[1]);
		Direction facing = toGate.getAxis().isHorizontal() ? toGate : Direction.NORTH;
		Direction side = facing.getClockWise();
		if (ArrediInterni.all().get("scala_loculi") instanceof MultiArredoBlock ladder) {
			BlockPos at = new BlockPos(inside[0], y, inside[1]).relative(side, 2);
			if (city.getBlockState(at).isAir() && city.getBlockState(at.above()).isAir()) {
				ladder.placeWhole(city, at, facing, Block.UPDATE_ALL);
			}
		}
		Block can = ArrediInterni.all().get("innaffiatoio");
		for (int k = 2; k <= 3 && can != null; k++) {
			BlockPos at = new BlockPos(inside[0], y, inside[1]).relative(side.getOpposite(), k);
			if (city.getBlockState(at).isAir()) {
				city.setBlock(at, can.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, facing), Block.UPDATE_ALL);
			}
		}
		city.getServer().overworld().setAttached(CivicFeature.CIMITERO, CityCalendar.day(city.getOverworldClockTime()));
	}

	// ------------------------------------------------------------------ the custodian and the visitors

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (r.id().equals(custodian())) {
			out.add(new DialogueOptions.Option("cimitero_orari", Component.translatable("trapani_mafia.cimitero.domanda_orari"), 50));
		} else if (ServizioCimitero.special(day) && r.identity().age() >= 70 && in(npc.getX(), npc.getZ()) && HELPED.getOrDefault(r.id(), Long.MIN_VALUE) != day) {
			out.add(new DialogueOptions.Option("cimitero_scala", Component.translatable("trapani_mafia.cimitero.aiuto_scala"), 30));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		String key;
		Object[] args = {};
		switch (id) {
			case "cimitero_orari" -> {
				key = ServizioCimitero.special(day) ? "trapani_mafia.cimitero.risposta_orari_morti" : "trapani_mafia.cimitero.risposta_orari";
				args = new Object[] {ServizioCimitero.special(day) ? "7" : "7.30", "17"};
			}
			case "cimitero_scala" -> {
				HELPED.put(r.id(), day);
				Resident.Relation rel = r.relation(p.getUUID());
				rel.trust += 2;
				rel.remember("scala_cimitero");
				ResidentsFeature.markDirty();
				key = "trapani_mafia.cimitero.risposta_scala";
			}
			default -> {
				return null;
			}
		}
		String ital = ModLang.text("it_it", key, args), eng = ModLang.text("en_us", key, args), sic = ModLang.text("scn_it", key, args);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new Spoken(main, ital, eng, "comune"));
	}

	/** The day the furniture of the gate was put there: once. */
	static final Codec<Long> DONE = Codec.LONG;
}
