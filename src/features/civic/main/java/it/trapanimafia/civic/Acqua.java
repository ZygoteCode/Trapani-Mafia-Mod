package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityTerrain;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The water of the town in the game (phase 19 [UL-5, UL-6, UL-8]): the crisis of TurniIdrici told by the Gazzetta and by the Comune on the phone (the
 * alert, the evening before each day of the turns whether tomorrow the quarter of home has water, the return); the tank of the family home of each player
 * (CisternaCasa), its size from the biggest tank by the door, filled and emptied hour by hour; the taps that cough air when neither the mains nor the tank
 * give any (for usi: {@link #tap}); a word about it with whoever one meets. The institutions with their names, nobody with a name to blame.
 */
public final class Acqua implements DialogueOptions.Provider {
	/** The tank of a home: its door, how much it holds and has. */
	record Tank(long door, int capacity, double level) {
		static final Codec<Tank> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("door").forGetter(Tank::door),
				Codec.INT.fieldOf("capacity").forGetter(Tank::capacity),
				Codec.DOUBLE.fieldOf("level").forGetter(Tank::level)
		).apply(i, Tank::new));
	}

	record Data(List<Tank> tanks) {
		static final Data NONE = new Data(List.of());
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Tank.CODEC.listOf().optionalFieldOf("tanks", List.of()).forGetter(Data::tanks)
		).apply(i, Data::new));
	}

	/** How near the door a tank serves a home; what a use of the tap takes from it. */
	static final int TANK_REACH = 8, TANK_UP = 32;
	static final double GLASS = 2, BUCKET = 10;

	private static long hourDone = Long.MIN_VALUE;
	private static final Map<UUID, Long> TOLD = new HashMap<>(), WARNED = new HashMap<>();
	private static final Map<UUID, Integer> STAGE = new HashMap<>();

	private Acqua() {
	}

	static void register() {
		DialogueOptions.register(new Acqua());
		NewsDesk.addSpecial(day -> {
			long s = TurniIdrici.start(day);
			if (s == Long.MIN_VALUE) {
				return null;
			}
			long k = day - s;
			return k == 0 ? "trapani_mafia.news.special.acqua_allerta" : k == TurniIdrici.ALERT ? "trapani_mafia.news.special.acqua_turni"
					: k == TurniIdrici.ALERT + TurniIdrici.TURNS ? "trapani_mafia.news.special.acqua_rientro" : null;
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 100 == 61) {
				tick(level);
			}
		});
	}

	/** The family home of a player: the door of the mother's home, or null. */
	static Resident mother(ServerPlayer p) {
		var family = FactionsFeature.profile(p).family();
		Resident mother = family.isEmpty() ? null : ResidentsFeature.resident(family.getFirst());
		return mother == null || mother.home() == null ? null : mother;
	}

	private static Data data(ServerLevel city) {
		return city.getServer().overworld().getAttachedOrElse(CivicFeature.ACQUA, Data.NONE);
	}

	private static void save(ServerLevel city, Data d) {
		city.getServer().overworld().setAttached(CivicFeature.ACQUA, d);
	}

	private static Tank tank(Data d, long door) {
		for (Tank t : d.tanks()) {
			if (t.door() == door) {
				return t;
			}
		}
		return null;
	}

	private static Data with(Data d, Tank t) {
		List<Tank> out = new ArrayList<>();
		for (Tank o : d.tanks()) {
			if (o.door() != t.door()) {
				out.add(o);
			}
		}
		out.add(t);
		return new Data(List.copyOf(out));
	}

	/** What a home has by the door: the capacity of its biggest tank, whether it has the autoclave. */
	record Impianto(int capacity, boolean pump) {
	}

	/** The biggest tank by a door, up to the roof (or the share of the old blocks of flats), and the autoclave; null while the place is not loaded. */
	static Impianto capacityAt(ServerLevel city, int x, int z) {
		if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return null;
		}
		int best = CisternaCasa.OLD, y0 = CityTerrain.standY(x, z);
		boolean pump = false;
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int dx = -TANK_REACH; dx <= TANK_REACH; dx++) {
			for (int dz = -TANK_REACH; dz <= TANK_REACH; dz++) {
				if (city.getChunkSource().getChunkNow((x + dx) >> 4, (z + dz) >> 4) == null) {
					continue;
				}
				for (int y = y0; y <= y0 + TANK_UP; y++) {
					String n = BuiltInRegistries.BLOCK.getKey(city.getBlockState(at.set(x + dx, y, z + dz)).getBlock()).getPath();
					if (n.startsWith("serbatoio_")) {
						best = Math.max(best, CisternaCasa.capacity(n.replaceAll("_\\d+$", "")));
					}
					pump |= n.startsWith("autoclave");
				}
			}
		}
		return new Impianto(best, pump);
	}

	private static int household(Resident mother) {
		Census c = ResidentsFeature.census();
		if (c == null) {
			return 3;
		}
		int n = 1; // the player
		for (Resident r : c.residents()) {
			n += r.alive && r.home() != null && r.home().doorX() == mother.home().doorX() && r.home().doorZ() == mother.home().doorZ() ? 1 : 0;
		}
		return n;
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		long hourNow = day * 24 + (long) Math.floor(hour);
		TurniIdrici.Fase fase = TurniIdrici.fase(day);
		boolean everyHour = hourNow != hourDone;
		hourDone = hourNow;
		Data d = data(city);
		boolean changed = false;
		for (ServerPlayer p : city.players()) {
			Resident mother = mother(p);
			String q = mother == null ? Rifiuti.quarter(p.getX(), p.getZ()) : Rifiuti.quarter(mother.home().doorX(), mother.home().doorZ());
			tell(p, q, day, hour, fase);
			if (mother == null || !everyHour) {
				continue;
			}
			long door = BlockPos.asLong(mother.home().doorX(), 0, mother.home().doorZ());
			Tank t = tank(d, door);
			Impianto at = capacityAt(city, mother.home().doorX(), mother.home().doorZ());
			int capacity = at == null ? t == null ? CisternaCasa.OLD : t.capacity() : at.capacity();
			CisternaCasa.Cisterna c = new CisternaCasa.Cisterna(capacity, t == null ? capacity : t.level());
			c = CisternaCasa.step(c, household(mother), TurniIdrici.acqua(q, day, hour), fase != TurniIdrici.Fase.NESSUNA, at != null && at.pump(), 1);
			d = with(d, new Tank(door, c.capacity(), c.level()));
			changed = true;
			if (fase != TurniIdrici.Fase.NESSUNA && c.share() < 0.2 && WARNED.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				WARNED.put(p.getUUID(), day);
				PhoneService.message(p, PhoneService.inLanguageOf(p, Component.translatable("trapani_mafia.family.mother", mother.identity().firstName())), "famiglia",
						"U serbatoiu è quasi vacanti. Nenti lavatrici e docce curti, e si passi d'â funtanedda porta l'acqua.",
						"Il serbatoio è quasi vuoto. Niente lavatrice e docce corte, e se passi dalla fontanella porta l'acqua.");
			}
		}
		if (changed) {
			save(city, d);
		}
	}

	/** What the Comune says on the phone: the alert, the evening before each day of the turns, the return. */
	private static void tell(ServerPlayer p, String q, long day, double hour, TurniIdrici.Fase fase) {
		long s = TurniIdrici.start(day);
		if (fase == TurniIdrici.Fase.NESSUNA || hour < 9) {
			return;
		}
		long k = day - s;
		int stage = (int) (k * 2 + (hour >= 20.5 ? 1 : 0));
		Long told = TOLD.get(p.getUUID());
		if (told != null && told == s && STAGE.getOrDefault(p.getUUID(), -1) >= stage) {
			return;
		}
		TOLD.put(p.getUUID(), s);
		STAGE.put(p.getUUID(), stage);
		Component from = Component.translatable("trapani_mafia.acqua.mittente");
		if (k == 0 && hour < 20.5) {
			PhoneService.notify(p, from, "comune", Component.translatable("trapani_mafia.acqua.allerta"));
		} else if (k == TurniIdrici.ALERT + TurniIdrici.TURNS && hour < 20.5) {
			PhoneService.notify(p, from, "comune", Component.translatable("trapani_mafia.acqua.rientro"));
		} else if (hour >= 20.5 && k >= TurniIdrici.ALERT - 1 && k < TurniIdrici.ALERT + TurniIdrici.TURNS - 1) {
			boolean tomorrow = TurniIdrici.dayWithWater(q, day + 1);
			PhoneService.notify(p, from, "comune", Component.translatable(tomorrow ? "trapani_mafia.acqua.domani_si" : "trapani_mafia.acqua.domani_no",
					Component.translatable("trapani_mafia.quartiere." + q.toLowerCase(java.util.Locale.ROOT)), (int) TurniIdrici.FROM, (int) TurniIdrici.TO));
		}
	}

	/** Whether the mains gives water at a place out of the city at a moment, or null where the city's own turns hold (phase 20 [PV-14]). */
	@FunctionalInterface
	public interface Fuori {
		Boolean at(double x, double z, long day, double hour);
	}

	public static volatile Fuori fuori = (x, z, day, hour) -> null;

	/** Whether these are days of turns in the city. */
	public static boolean crisi(long day) {
		return TurniIdrici.fase(day) == TurniIdrici.Fase.TURNI;
	}

	/**
	 * Whether the tap at a place gives water for a player now, taking what it gives from the tank of the family home when it is there: else it coughs air
	 * (the whistle in the pipes) and says when the water comes back. For usi, which opens the taps of the homes.
	 */
	public static boolean tap(ServerPlayer p, ServerLevel city, BlockPos pos, boolean bucket) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		String q = Rifiuti.quarter(pos.getX(), pos.getZ());
		Boolean town = fuori.at(pos.getX(), pos.getZ(), day, hour);
		boolean mains = town != null ? town : TurniIdrici.acqua(q, day, hour);
		Resident mother = mother(p);
		if (mains) {
			return true;
		}
		if (town == null && mother != null && Math.abs(mother.home().doorX() - pos.getX()) <= 12 && Math.abs(mother.home().doorZ() - pos.getZ()) <= 12) {
			// at home the tank gives what the mains does not, while it has some
			Data d = data(city);
			long door = BlockPos.asLong(mother.home().doorX(), 0, mother.home().doorZ());
			Tank t = tank(d, door);
			if (t == null) {
				return true;
			}
			if (t.level() >= 1) {
				save(city, with(d, new Tank(door, t.capacity(), Math.max(0, t.level() - (bucket ? BUCKET : GLASS)))));
				return true;
			}
		}
		city.playSound(null, pos, CivicFeature.FISCHIO_TUBI, SoundSource.BLOCKS, 0.8f, 1.0f);
		p.sendOverlayMessage((town == null ? Component.translatable("trapani_mafia.acqua.secco", (int) TurniIdrici.FROM) : Component.translatable("trapani_mafia.acqua.secco_paese")).withStyle(ChatFormatting.GRAY));
		return false;
	}

	/** Some litres poured into the tank of a family home (the jerrycan of the tanker), never more than it holds. */
	static void pour(ServerLevel city, Resident mother, double litres) {
		Data d = data(city);
		long door = BlockPos.asLong(mother.home().doorX(), 0, mother.home().doorZ());
		Tank t = tank(d, door);
		int capacity = t == null ? CisternaCasa.OLD : t.capacity();
		double level = t == null ? capacity : t.level();
		save(city, with(d, new Tank(door, capacity, Math.min(capacity, level + litres))));
	}

	/** How full the tank of the family home of a player is, from 0 to 1, or -1 when it is not known yet. */
	public static double tankShare(ServerPlayer p) {
		Resident mother = mother(p);
		if (mother == null) {
			return -1;
		}
		Tank t = tank(data((ServerLevel) p.level()), BlockPos.asLong(mother.home().doorX(), 0, mother.home().doorZ()));
		return t == null ? -1 : t.level() / Math.max(1, t.capacity());
	}

	// ------------------------------------------------------------------ a word about it

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.identity().age() >= 16 && TurniIdrici.fase(CityCalendar.day(p.level().getOverworldClockTime())) != TurniIdrici.Fase.NESSUNA) {
			out.add(new DialogueOptions.Option("acqua_come", Component.translatable("trapani_mafia.acqua.domanda"), 62));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"acqua_come".equals(id)) {
			return null;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		TurniIdrici.Fase fase = TurniIdrici.fase(day);
		String q = r.home() == null ? Rifiuti.quarter(p.getX(), p.getZ()) : Rifiuti.quarter(r.home().doorX(), r.home().doorZ());
		int pick = (int) Math.floorMod(r.id().getLeastSignificantBits() ^ day, 3L);
		String key = r.work() != null && r.work().placeName() != null && r.work().placeName().toLowerCase(java.util.Locale.ROOT).contains("bar") && fase != TurniIdrici.Fase.RIENTRO
				? "trapani_mafia.acqua.risposta.bar"
				: switch (fase) {
					case ALLERTA -> "trapani_mafia.acqua.risposta.allerta." + pick;
					case TURNI -> "trapani_mafia.acqua.risposta." + (TurniIdrici.dayWithWater(q, day) ? "oggi_si." : "oggi_no.") + (pick % 2);
					default -> "trapani_mafia.acqua.risposta.rientro";
				};
		String ital = ModLang.text("it_it", key), eng = ModLang.text("en_us", key), sic = ModLang.text("scn_it", key);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new Spoken(main, ital, eng, "comune"));
	}
}
