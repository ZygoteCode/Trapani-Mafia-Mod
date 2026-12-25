package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.ChurchBells;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Anno;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.guide.Messe;
import it.trapanimafia.world.guide.Messe.Comunita;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The churches day by day (phase 23 [CC-1, CC-2, CC-5]): the bells before each mass, who goes, the greetings in the churchyard afterwards, the board with the hours. A player who stays for the mass has
 * been there: the neighbours who saw them know it, and nothing else is given for it.
 */
public final class Parrocchie {
	/** A church as the scenes need it: its number, whose it is, where it is, the open ground before its great door, and which way one looks coming out: 0 north, 1 east, 2 south, 3 west. */
	public record Chiesa(long ref, Comunita comunita, String nome, int x, int z, int[] sagrato, int verso) {
	}

	private static final Map<Long, Chiesa> CHIESE = new ConcurrentHashMap<>();
	private static final Chiesa NESSUNA = new Chiesa(0, Comunita.NESSUNA, "", 0, 0, new int[] {0, 0}, 0);
	/** The last bell of each church: the day and the hour it was for. */
	private static final Map<Long, Double> SUONATE = new HashMap<>();
	/** Since when each player is in church, in ticks of the server; and the mass they have already been counted for. */
	private static final Map<UUID, Integer> DENTRO = new HashMap<>();
	private static final Map<UUID, Double> CONTATA = new HashMap<>();
	private static final int VICINO = 16, SENTE = 150;

	private Parrocchie() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			CHIESE.clear();
			SUONATE.clear();
			DENTRO.clear();
			CONTATA.clear();
			Clero.dimentica();
			Rione.dimentica();
		});
		Galateo.register();
		Programme.register(Clero::duty);
		Rione.register();
		Programme.register(Parrocchie::duty);
		Paesani.register(Parrocchie::duty);
		SetUps.register(Parrocchie::intorno);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 11) {
				tick(level);
			}
		});
	}

	/** The church at a place; one of nobody where the map has none. */
	public static Chiesa di(int x, int z) {
		long key = (long) x << 32 | z & 0xFFFFFFFFL;
		Chiesa known = CHIESE.get(key);
		if (known != null) {
			return known;
		}
		CityRepository.Loaded data = CityRepository.ready(x, z);
		if (data == null) {
			return NESSUNA;
		}
		List<Poi> there = Luoghi.vicini(data, x, z, 4, k -> k == PoiKind.PLACE_OF_WORSHIP);
		Chiesa c = there.isEmpty() ? NESSUNA : di(data, there.getFirst());
		CHIESE.put(key, c);
		return c;
	}

	public static Chiesa di(CityRepository.Loaded data, Poi p) {
		String name = data.data().string(p.name());
		for (Poi other : p.building() < 0 ? List.<Poi>of() : Luoghi.vicini(data, p.blockX(), p.blockZ(), 60, k -> k == PoiKind.PLACE_OF_WORSHIP)) {
			// a chapel in a church is of the church: one door, one priest, one board
			if (other.osmRef() != p.osmRef() && other.building() == p.building() && (cappella(name) ? !cappella(data.data().string(other.name())) || other.osmRef() < p.osmRef() : !cappella(data.data().string(other.name())) && other.osmRef() < p.osmRef())) {
				return new Chiesa(p.osmRef(), Comunita.NESSUNA, name == null ? "" : name, p.blockX(), p.blockZ(), new int[] {p.blockX(), p.blockZ()}, 0);
			}
		}
		var building = p.building() >= 0 ? data.data().buildings().get(p.building()) : null;
		var lot = building == null ? null : it.trapanimafia.world.gen.Houses.nearestDoor(building, p.blockX(), p.blockZ());
		int[] out = lot == null ? null : CityTerrain.doorSide(data.data(), data.index(), lot.doorX(), lot.doorZ());
		if (out == null) { // a chapel without a door of its own on the map: the nearest open ground
			int[] at = Luoghi.davanti(p, p.blockX(), p.blockZ());
			return new Chiesa(p.osmRef(), Comunita.di(name), name == null ? "" : name, p.blockX(), p.blockZ(), at, verso(at[0] - p.blockX(), at[1] - p.blockZ()));
		}
		int way = verso(out[0] - lot.doorX(), out[1] - lot.doorZ()), dx = way == 1 ? 1 : way == 3 ? -1 : 0, dz = way == 2 ? 1 : way == 0 ? -1 : 0, step = 0;
		while (step < 3 && !CityTerrain.built(data.data(), data.index(), out[0] + dx * (step + 1), out[1] + dz * (step + 1))) { // some steps out from the door
			step++;
		}
		return new Chiesa(p.osmRef(), Comunita.di(name), name == null ? "" : name, p.blockX(), p.blockZ(), new int[] {out[0] + dx * step, out[1] + dz * step}, way);
	}

	private static boolean cappella(String name) {
		return name != null && name.toLowerCase(java.util.Locale.ROOT).contains("cappella");
	}

	/** The churches near a place. */
	static List<Chiesa> vicine(double x, double z, double within) {
		return Luoghi.vicini(x, z, within, k -> k == PoiKind.PLACE_OF_WORSHIP).stream().map(p -> di(p.blockX(), p.blockZ())).filter(c -> c.comunita != Comunita.NESSUNA).toList();
	}

	// ------------------------------------------------------------------ who goes

	/** Who goes to mass: to their own church, to the one of the hours they like; and then a little in the churchyard. Pure but for the map. */
	static Programme.Duty duty(Resident r, long day, double hour) {
		boolean feast = Messe.festivo(day);
		int age = r.identity().age(), share = Messe.fedeli(age, day);
		double night = Anno.notte(day);
		Profession.Schedule job = r.profession().schedule();
		if (hour < 7.2 || hour > (night > 0 ? 24 : 20.4) || share == 0 || !feast && job != Profession.Schedule.RETIRED && job != Profession.Schedule.HOME || job == Profession.Schedule.SHIFT || job == Profession.Schedule.CHURCH) {
			return null;
		}
		long own = r.id().getLeastSignificantBits();
		if (Math.floorMod(CityHash.mix(own ^ Math.floorDiv(day, 7L) * (feast ? 1 : 31L + day)), 100L) >= share) {
			return null;
		}
		Chiesa c = di(r.habits().churchX(), r.habits().churchZ());
		double[] hours = Messe.ore(c.comunita, c.ref, day);
		if (hours.length == 0) {
			return null;
		}
		double mine = hours[(int) Math.floorMod(CityHash.mix(own * 31), (long) hours.length)], end = mine + Messe.dura(day);
		if (hour >= mine - 0.12 && hour < end) {
			return new Programme.Duty(Activity.CHURCH, c.x, c.z);
		}
		if (hour >= end && hour < end + (feast ? 0.35 : 0.12)) { // a word before going home
			double turn = Math.floorMod(own, 628L) / 100.0, far = 2 + Math.floorMod(own / 7, 4L);
			return new Programme.Duty(Activity.CHURCH, (int) Math.round(c.sagrato[0] + Math.cos(turn) * far), (int) Math.round(c.sagrato[1] + Math.sin(turn) * far));
		}
		return null;
	}

	// ------------------------------------------------------------------ the bells, the players

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (ServerPlayer p : city.players()) {
			for (Chiesa c : vicine(p.getX(), p.getZ(), SENTE)) {
				if (c.comunita != Comunita.PARROCCHIA) {
					continue;
				}
				for (double h : Messe.ore(c.comunita, c.ref, day)) { // a quarter of an hour before, and when it begins
					suona(city, c, day * 24 + h - 0.25, day * 24 + hour, 6);
					suona(city, c, day * 24 + h, day * 24 + hour, 3);
				}
				Messe.Cerimonia x = Messe.cerimonia(c.comunita, c.ref, day);
				if (x != null) {
					suona(city, c, day * 24 + x.ora() - 0.2, day * 24 + hour, 8);
					suona(city, c, day * 24 + x.fine(), day * 24 + hour, x.tipo() == Messe.Tipo.MATRIMONIO ? 20 : 8);
				}
			}
			assiste(city, p, day, hour);
			Rione.tick(city, p, day, hour);
		}
	}

	private static void suona(ServerLevel city, Chiesa c, double when, double now, int strokes) {
		if (now >= when && now < when + 0.12 && SUONATE.getOrDefault(c.ref, -1.0) < when) {
			SUONATE.put(c.ref, when);
			ChurchBells.suona(city, new BlockPos(c.x, CityTerrain.groundY(c.x, c.z) + 18, c.z), strokes);
		}
	}

	/** A player in church while mass is said: silence first; and at the end, the neighbours have seen them. */
	private static void assiste(ServerLevel city, ServerPlayer p, long day, double hour) {
		Chiesa c = vicine(p.getX(), p.getZ(), VICINO).stream().findFirst().orElse(null);
		double mass = c == null || city.canSeeSky(p.blockPosition().above(2)) ? -1 : Messe.inCorso(c.comunita, c.ref, day, hour);
		if (mass < 0) {
			DENTRO.remove(p.getUUID());
			return;
		}
		int stayed = DENTRO.merge(p.getUUID(), 1, Integer::sum);
		if (stayed == 1) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.messa.in_corso").withStyle(ChatFormatting.GRAY));
		}
		double which = day * 24 + mass;
		if (stayed == 9 && CONTATA.getOrDefault(p.getUUID(), -1.0) != which) { // most of it
			CONTATA.put(p.getUUID(), which);
			Canonica.presente(p, c);
			int seen = 0;
			for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(18, 4, 18), e -> e.resident() != null)) {
				if (seen++ < 8) {
					e.resident().relation(p.getUUID()).changeAffinity(1);
				}
			}
			if (seen > 0) {
				ResidentsFeature.markDirty();
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.messa.stato", c.nome.isEmpty() ? Component.translatable("trapani_mafia.messa.chiesa") : Component.literal(c.nome)).withStyle(ChatFormatting.YELLOW));
		}
	}

	// ------------------------------------------------------------------ the board

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (data == null) {
			return null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k : data.index().pois(x0, z0, x0 + side - 1, z0 + side - 1)) {
			Poi p = data.data().pois().get(k);
			if (p.kind() == PoiKind.PLACE_OF_WORSHIP) {
				Chiesa c = di(data, p);
				if (c.comunita == Comunita.PARROCCHIA) {
					out.add(bacheca(c));
					Messe.Cerimonia x = Messe.cerimonia(c.comunita, c.ref, day);
					if (x != null && x.tipo() == Messe.Tipo.MATRIMONIO) {
						out.add(arco(c, x.ora()));
					}
				}
			}
		}
		return out;
	}

	private static int verso(int dx, int dz) {
		return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
	}

	/** Something in the churchyard, at the first place where there is room, going round farther and farther. */
	static SetUps.SetUp nelSagrato(Chiesa c, String id, double from, double to, String piece, int least, int most, boolean aside) {
		int way = c.verso;
		List<java.util.function.Supplier<Map<BlockPos, net.minecraft.world.level.block.state.BlockState>>> places = new ArrayList<>();
		int dx = way == 1 ? 1 : way == 3 ? -1 : 0, dz = way == 2 ? 1 : way == 0 ? -1 : 0;
		// what is three blocks wide has its middle one step along from where it begins, to the right of who looks at it
		int mx = aside ? 0 : way == 2 ? 1 : way == 0 ? -1 : 0, mz = aside ? 0 : way == 3 ? 1 : way == 1 ? -1 : 0;
		for (int r = least; r <= most; r++) {
			for (int out = aside ? -2 : 0; out <= (aside ? 2 : 4); out++) {
				for (int side : new int[] {r, -r}) {
					int x = c.sagrato[0] + dx * out + dz * side + mx, z = c.sagrato[1] + dz * out + dx * side + mz;
					places.add(() -> new Pieces().add(piece, x, CityTerrain.streetY(x, z) + 1, z, way).blocks());
				}
			}
		}
		return new SetUps.SetUp(id, c.sagrato[0], c.sagrato[1], from, to, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	public static SetUps.SetUp bacheca(Chiesa c) {
		return nelSagrato(c, SetUps.FAR + "bacheca/" + c.ref, 0, 24, "bacheca_parrocchia", 4, 9, true);
	}

	public static SetUps.SetUp arco(Chiesa c, double hour) {
		return nelSagrato(c, SetUps.FAR + "arco/" + c.ref, hour - 2, Math.min(24, hour + 3), "arco_sposi", 0, 4, false);
	}
}
