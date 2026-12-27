package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.CestelloEntity;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The street lights of the town (phase 19 [UL-33]): in the evening the lamp posts near the players that GuastiLuci says go out today go dark, and a
 * neighbour of the street complains to whoever tells a vigile; at nine in the morning of the day of the repair the truck of the electricians stops under
 * the post, the boom goes up, and an hour later it is lit again. The dark lamp buzzes at night. On the summer evening of the blackout the quarter of the
 * players goes dark for three to five hours, the phone says so, and the light comes back.
 */
final class Luci implements DialogueOptions.Provider {
	/** A lamp post gone out: its base, the day, the day it was told to the Comune, its street. */
	record Guasto(long pos, long day, long told, String street) {
		static final Codec<Guasto> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("pos").forGetter(Guasto::pos),
				Codec.LONG.fieldOf("day").forGetter(Guasto::day),
				Codec.LONG.optionalFieldOf("told", Long.MIN_VALUE).forGetter(Guasto::told),
				Codec.STRING.optionalFieldOf("street", "").forGetter(Guasto::street)
		).apply(i, Guasto::new));

		Guasto told(long day) {
			return new Guasto(pos, this.day, day, street);
		}
	}

	/** The lamp posts that are out; {@code dark} those of a blackout, or mended where nobody was, that are still to be lit again. */
	record Data(List<Guasto> out, List<Long> dark) {
		static final Data NONE = new Data(List.of(), List.of());
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Guasto.CODEC.listOf().optionalFieldOf("out", List.of()).forGetter(Data::out),
				Codec.LONG.listOf().optionalFieldOf("dark", List.of()).forGetter(Data::dark)
		).apply(i, Data::new));
	}

	/** How near the players the lamp posts are looked at; how long the electricians stay, in ticks. */
	static final int NEAR = 40, WORK = 1200, REPAIR_FROM = 9, REPAIR_TO = 12, EVENING = 18;

	private static final Map<UUID, Long> SCANNED = new HashMap<>();
	/** The lamp posts to be lit again: one goes off this list only when it has really been lit. */
	private static final Set<Long> DARK = new HashSet<>();
	private static Object read;
	private static String darkQuarter;
	private static long darkDay = Long.MIN_VALUE;
	private static CestelloEntity truck;
	private static long truckAt = Long.MIN_VALUE, truckSince;
	private static volatile Data now = Data.NONE;

	private Luci() {
	}

	static void register() {
		it.trapanimafia.core.Corrente.buio = (x, z, day, hour) -> {
			String q = GuastiLuci.buio(day, hour);
			return q != null && q.equals(Rifiuti.quarter(x, z));
		};
		DialogueOptions.register(new Luci());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 40 == 13) {
				tick(level);
			}
		});
	}

	/** How many lamp posts are out now, as far as the town knows. */
	static int out() {
		return now.out().size();
	}

	private static Data data(ServerLevel city) {
		Data d = city.getServer().overworld().getAttachedOrElse(CivicFeature.LUCI, Data.NONE);
		if (read != city.getServer()) { // those left dark when the game was closed
			read = city.getServer();
			DARK.clear();
			DARK.addAll(d.dark());
		}
		now = d;
		return d;
	}

	private static void save(ServerLevel city, Data d) {
		city.getServer().overworld().setAttached(CivicFeature.LUCI, d);
		now = d;
	}

	/** The lamp posts out now (for the road crew, SquadraStrade). */
	static List<Guasto> broken(ServerLevel city) {
		return data(city).out();
	}

	/** The bulb changed by the crew before the day of the repair: lit again; false where it is no longer out. */
	static boolean mend(ServerLevel city, long pos) {
		Data d = data(city);
		for (Guasto g : d.out()) {
			if (g.pos() == pos) {
				List<Guasto> out = new ArrayList<>(d.out());
				out.remove(g);
				accendi(city, pos);
				save(city, new Data(List.copyOf(out), List.copyOf(DARK)));
				return true;
			}
		}
		return false;
	}

	/** The bases of the street lamp posts around a point. */
	static List<BlockPos> lamps(ServerLevel city, int x, int z, int r) {
		List<BlockPos> out = new ArrayList<>();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				int cx = x + dx, cz = z + dz;
				if (city.getChunkSource().getChunkNow(cx >> 4, cz >> 4) == null) {
					continue;
				}
				int y0 = CityTerrain.standY(cx, cz);
				for (int y = y0; y <= y0 + 3; y++) {
					BlockState s = city.getBlockState(at.set(cx, y, cz));
					if (s.getBlock() instanceof MultiArredoBlock m && m.lamp() && s.getValue(m.partProperty()) == 0) {
						out.add(at.immutable());
						break;
					}
				}
			}
		}
		return out;
	}

	/** Lights one again, now or as soon as somebody is near. */
	private static void accendi(ServerLevel city, long pos) {
		if (!light(city, pos, true)) {
			DARK.add(pos);
		}
	}

	/** @return false when nothing is loaded there, and nothing has been done */
	private static boolean light(ServerLevel city, long pos, boolean lit) {
		BlockPos p = BlockPos.of(pos);
		if (city.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) == null) {
			return false;
		}
		BlockState s = city.getBlockState(p);
		if (s.getBlock() instanceof MultiArredoBlock m && m.lamp()) {
			m.setLit(city, p, s.getValue(HorizontalDirectionalBlock.FACING), lit);
		}
		return true;
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Data d = data(city);
		List<Guasto> out = new ArrayList<>(d.out());
		boolean changed = false;
		// the evening: the lamp posts that go out today, near each player, once a day
		if (hour >= EVENING) {
			for (ServerPlayer p : city.players()) {
				if (SCANNED.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
					continue;
				}
				SCANNED.put(p.getUUID(), day);
				for (BlockPos lamp : lamps(city, p.getBlockX(), p.getBlockZ(), NEAR)) {
					long pos = lamp.asLong();
					if (GuastiLuci.fails(pos, day) && out.stream().noneMatch(g -> g.pos() == pos)) {
						CityLocator.StreetHit hit = CityRepository.get() == null ? null : CityLocator.nearestStreet(CityRepository.get(), lamp.getX(), lamp.getZ(), 12);
						out.add(new Guasto(pos, day, Long.MIN_VALUE, hit == null || hit.name() == null ? "" : hit.name()));
						light(city, pos, false);
						changed = true;
					}
				}
			}
		}
		// the morning of the repair: the electricians under the post, an hour, and the light again
		if (truck != null && (truck.isRemoved() || city.getGameTime() - truckSince > WORK)) {
			if (!truck.isRemoved()) {
				truck.discard();
			}
			truck = null;
			long done = truckAt;
			out.removeIf(g -> g.pos() == done);
			accendi(city, done);
			changed = true;
		}
		if (truck != null) {
			truck.keep(truck.getX(), truck.getY(), truck.getZ(), truck.getYRot());
		}
		for (int k = out.size() - 1; k >= 0; k--) {
			Guasto g = out.get(k);
			if (GuastiLuci.repairDay(g.day(), g.told()) > day || hour < REPAIR_FROM) {
				continue;
			}
			BlockPos p = BlockPos.of(g.pos());
			ServerPlayer near = city.getNearestPlayer(p.getX(), p.getY(), p.getZ(), 64, false) instanceof ServerPlayer sp ? sp : null;
			if (near != null && truck == null && hour < REPAIR_TO && city.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) != null) {
				CityLocator.StreetHit hit = CityLocator.nearestStreet(CityRepository.get(), p.getX(), p.getZ(), 10);
				CestelloEntity t = VehiclesFeature.CESTELLO.create(city, EntitySpawnReason.EVENT);
				if (t != null && hit != null) {
					float yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - hit.x()), p.getZ() - hit.z())) + 90;
					t.keep(hit.x() + 0.5, CityTerrain.streetStandY(hit.x() + 0.5, hit.z() + 0.5), hit.z() + 0.5, yaw);
					city.addFreshEntity(t);
					t.open(true);
					truck = t;
					truckAt = g.pos();
					truckSince = city.getGameTime();
				}
			} else if (near == null && city.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) != null) {
				// nobody to see it: mended all the same
				out.remove(k);
				accendi(city, g.pos());
				changed = true;
			}
		}
		// the dark lamp buzzes at night
		if ((hour >= 19 || hour < 6) && city.getGameTime() % 400 == 13) {
			for (Guasto g : out) {
				BlockPos p = BlockPos.of(g.pos());
				if (city.getNearestPlayer(p.getX(), p.getY(), p.getZ(), 14, false) != null) {
					city.playSound(null, p.above(4), CivicFeature.RONZIO_LAMPIONE, SoundSource.BLOCKS, 0.7f, 1.0f);
				}
			}
		}
		changed |= blackout(city, day, hour);
		if (changed) {
			save(city, new Data(List.copyOf(out), List.copyOf(DARK)));
		}
	}

	/** The summer evening of the blackout: the lamp posts of the quarter around the players go dark, and light again at the end. */
	private static boolean blackout(ServerLevel city, long day, double hour) {
		int before = DARK.size();
		String q = GuastiLuci.buio(day, hour);
		if (q != null) {
			if (darkDay != day || !q.equals(darkQuarter)) {
				darkDay = day;
				darkQuarter = q;
				for (ServerPlayer p : city.players()) {
					PhoneService.notify(p, Component.translatable("trapani_mafia.luci.mittente"), "comune", Component.translatable("trapani_mafia.luci.blackout",
							Component.translatable("trapani_mafia.quartiere." + q.toLowerCase(java.util.Locale.ROOT))));
				}
			}
			for (ServerPlayer p : city.players()) {
				if (!Rifiuti.quarter(p.getX(), p.getZ()).equals(q)) {
					continue;
				}
				for (BlockPos lamp : lamps(city, p.getBlockX(), p.getBlockZ(), NEAR)) {
					if (DARK.add(lamp.asLong())) {
						light(city, lamp.asLong(), false);
					}
				}
			}
		} else if (!DARK.isEmpty()) {
			// those that are broken stay out; one far from everybody is lit when somebody comes
			Set<Long> broken = new HashSet<>();
			now.out().forEach(g -> broken.add(g.pos()));
			DARK.removeIf(lamp -> broken.contains(lamp) || light(city, lamp, true));
			for (ServerPlayer p : darkQuarter == null ? List.<ServerPlayer>of() : city.players()) {
				PhoneService.notify(p, Component.translatable("trapani_mafia.luci.mittente"), "comune", Component.translatable("trapani_mafia.luci.tornata",
						Component.translatable("trapani_mafia.quartiere." + darkQuarter.toLowerCase(java.util.Locale.ROOT))));
			}
			darkQuarter = null;
		}
		return DARK.size() != before;
	}

	// ------------------------------------------------------------------ telling a vigile

	private static Guasto untold(ServerPlayer p) {
		for (Guasto g : now.out()) {
			BlockPos b = BlockPos.of(g.pos());
			if (g.told() == Long.MIN_VALUE && Math.hypot(b.getX() - p.getX(), b.getZ() - p.getZ()) < 400) {
				return g;
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Guasto g = r.profession() == Profession.VIGILE ? untold(p) : null;
		if (g != null) {
			out.add(new DialogueOptions.Option("luce_segnala", Component.translatable("trapani_mafia.luci.segnala", g.street().isEmpty() ? "Trapani" : g.street()), 56));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"luce_segnala".equals(id)) {
			return null;
		}
		Guasto g = untold(p);
		if (g == null) {
			return null;
		}
		ServerLevel city = (ServerLevel) p.level();
		long day = CityCalendar.day(city.getOverworldClockTime());
		List<Guasto> out = new ArrayList<>(data(city).out());
		out.set(out.indexOf(g), g.told(day));
		save(city, new Data(List.copyOf(out), List.copyOf(DARK)));
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		String key = "trapani_mafia.luci.risposta";
		String ital = ModLang.text("it_it", key), eng = ModLang.text("en_us", key), sic = ModLang.text("scn_it", key);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new Spoken(main, ital, eng, "comune"));
	}
}
