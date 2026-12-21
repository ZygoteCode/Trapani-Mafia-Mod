package it.trapanimafia.provincia;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.FontanellaBlock;
import it.trapanimafia.civic.Acqua;
import it.trapanimafia.civic.Autobotte;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.provincia.Piazze.Largo;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.StradaBlock;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The water of the towns in the game (phase 20 [PV-14], {@link Acquedotto}): the taps and the fountains that are dry on the days of the turns, the tanker of the Protezione
 * civile in the square with its queue of neighbours, the main that bursts under a street and floods it until the men come, sooner when somebody telephones. And what people
 * say of it.
 */
public final class AcquaInPaese implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.acqua_paese.";
	/** How near a player must be for the queue of a town to be got ready. */
	private static final double NEAR = 170;
	/** By comune: the street where the main has burst, and since when; the empty one where there is none. */
	private record Scoppio(long dal, Largo dove) {
	}

	private static volatile Map<String, Scoppio> scoppi = Map.of();
	private static int asked;
	private static final Map<String, long[]> QUEUES = new HashMap<>(); // comune: the day and the session its queue was made for

	private AcquaInPaese() {
	}

	static void register() {
		DialogueOptions.register(new AcquaInPaese());
		Acqua.fuori = (x, z, day, hour) -> {
			String town = paese(x, z);
			StatoProvincia s = ProvinciaServer.seen;
			return town == null || s == null ? null : (Boolean) Acquedotto.acqua(s, town, day, hour);
		};
		FontanellaBlock.secca = (x, z, clock) -> {
			String town = paese(x, z);
			StatoProvincia s = ProvinciaServer.seen;
			return town != null && s != null && !Acquedotto.acqua(s, town, CityCalendar.day(clock), CityCalendar.hour(clock));
		};
		Soste.register(AcquaInPaese::autobotti);
		SetUps.register(day -> {
			List<SetUps.SetUp> out = new ArrayList<>();
			scoppi.forEach((town, b) -> tubo(out, town, b.dove(), riparano(town, day)));
			return out;
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != TrapaniWorld.LEVEL) {
				return;
			}
			if (level.getGameTime() % 40 == 31) {
				code(level);
			}
			if (level.getGameTime() % 3 == 1) {
				getto(level);
			}
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city
				&& p.getMainHandItem().isEmpty() && city.dimension() == TrapaniWorld.LEVEL && city.getBlockState(hit.getBlockPos()).is(ArrediInterni.all().get("acqua_alta")) ? telefona(city, p) : InteractionResult.PASS);
	}

	/** The comune a place is in, when its water is its own matter: not the city, whose quarters have their turns. */
	static String paese(double x, double z) {
		CityRepository.Loaded city = CityRepository.get();
		Comuni.Profilo c = Comuni.at(x, z);
		if (c == null || c.id().equals("trapani")) {
			return null;
		}
		// Casa Santa is of Erice, but it is the city and has the city's pipes
		return c.id().equals("erice") && city != null && city.data().inRegion((int) x, (int) z) && CityTerrain.streetY((int) x, (int) z) < 62 + 200 ? null : c.id();
	}

	// ------------------------------------------------------------------ the tanker

	/** The tankers that stand in the squares on a day. */
	private static List<Soste.Sosta> autobotti(long day) {
		StatoProvincia s = ProvinciaServer.seen;
		if (s == null || s.acqua.turni.isEmpty()) {
			return List.of();
		}
		List<Soste.Sosta> out = new ArrayList<>();
		for (String town : s.acqua.turni.keySet()) {
			Largo l = Acquedotto.autobotte(s, town, day) ? Piazze.di(town) : null;
			if (l != null) {
				double[] at = l.accosto();
				out.add(new Soste.Sosta(VehicleType.CISTERNA, 0, at[0], at[1], l.yaw(), false, "", Autobotte.HOURS[0][0] - 0.5, Autobotte.HOURS[Autobotte.HOURS.length - 1][1] + 0.3));
			}
		}
		return out;
	}

	/** The queues of the towns where there is somebody to see them. */
	private static void code(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		int session = Autobotte.sessione(CityCalendar.hour(clock));
		StatoProvincia s = ProvinciaServer.seen;
		Set<String> now = new HashSet<>();
		if (s != null && session >= 0) {
			for (String town : s.acqua.turni.keySet()) {
				Largo l = Acquedotto.autobotte(s, town, day) || GiroAutobotte.arrivata(town, day) ? Piazze.di(town) : null;
				if (l == null || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - l.x(), p.getZ() - l.z()) < NEAR)) {
					continue;
				}
				now.add(town);
				long[] made = QUEUES.get(town);
				if (made != null && made[0] == day && made[1] == session && Autobotte.aperta(town)) {
					continue;
				}
				List<Resident> people = Paesani.neighbours(l.x(), l.z(), 420, r -> r.identity().age() >= 16 && r.faction.isEmpty() && town.equals(Paesani.town(r.id())), 400);
				if (people.isEmpty()) {
					now.remove(town); // the people of the town are still being made
					continue;
				}
				people.sort(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day * 31 + session)));
				double[] at = l.accosto();
				Autobotte.apri(town, at[0], at[1], l.ux(), l.uz(), people.subList(0, Math.min(people.size(), Autobotte.quanti(session))));
				QUEUES.put(town, new long[] {day, session});
			}
		}
		Autobotte.soltanto(now);
	}

	// ------------------------------------------------------------------ the burst main

	/** The mains have changed: looks for the street of each new one, aside. */
	static void aggiorna(net.minecraft.server.MinecraftServer server, StatoProvincia s) {
		int mine = ++asked;
		Map<String, Long> now = new LinkedHashMap<>();
		if (s != null) {
			s.acqua.guasti.forEach((town, g) -> now.put(town, g.dal));
		}
		Map<String, Scoppio> known = scoppi;
		if (now.size() == known.size() && now.entrySet().stream().allMatch(e -> known.containsKey(e.getKey()) && known.get(e.getKey()).dal() == e.getValue())) {
			return;
		}
		if (now.isEmpty()) {
			scoppi = Map.of();
			SetUps.again();
			return;
		}
		Util.backgroundExecutor().execute(() -> {
			Map<String, Scoppio> found = new LinkedHashMap<>();
			now.forEach((town, dal) -> {
				Scoppio old = known.get(town);
				Largo where = old != null && old.dal() == dal ? old.dove() : null;
				if (where == null) {
					try {
						where = scoppia(town, dal);
					} catch (RuntimeException e) {
						it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Tubo rotto: niente posto a {}", town, e);
					}
				}
				if (where != null) {
					found.put(town, new Scoppio(dal, where));
				}
			});
			server.execute(() -> {
				if (mine == asked) {
					scoppi = Map.copyOf(found);
					SetUps.again();
				}
			});
		});
	}

	/** The street of a town where a main bursts, by the day it does. */
	public static Largo scoppia(String town, long dal) {
		int[] at = Piazze.centro(town);
		CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
		if (data == null) {
			return null;
		}
		int salt = (int) CityHash.mix(town.hashCode() * 31L + dal) | 1;
		Largo wide = Piazze.cerca(data, at[0], at[1], 34, 210, 8, salt);
		return wide != null ? wide : Piazze.cerca(data, at[0], at[1], 34, 420, 6, salt);
	}

	/** Whether today the men are there with their hole: the last day of it. */
	private static boolean riparano(String town, long day) {
		StatoProvincia s = ProvinciaServer.seen;
		Acquedotto.Guasto g = s == null ? null : s.acqua.guasti.get(town);
		return g != null && day >= g.fino - 1 && day > g.dal;
	}

	/** What there is in the street: the water and the barriers; on the last day the hole, the pipes and the earth. */
	public static void tubo(List<SetUps.SetUp> out, String town, Largo l, boolean works) {
		String id = "tubo/" + town + "/";
		double side = l.half() * 0.3;
		if (works) {
			out.add(SetUps.SetUp.loose(id + "scavo", l.x(), l.z(), 0, 24, () -> {
				Map<BlockPos, BlockState> hole = new LinkedHashMap<>();
				for (double a = -2.5; a <= 2.5; a += 0.5) {
					for (double r = -0.8; r <= 0.8; r += 0.8) {
						int[] c = cell(l, a, side + r);
						hole.put(new BlockPos(c[0], CityTerrain.streetY(c[0], c[1]), c[1]), StradaBlock.at(Materiali.SCAVO.defaultBlockState(), 0));
					}
				}
				return hole;
			}));
			piece(out, id + "terra", "cumulo_terra", l, 4.4, side, 1);
			piece(out, id + "tubi", "tubi_cantiere", l, -5, side, 1);
		}
		out.add(SetUps.SetUp.loose(id + "acqua", l.x(), l.z(), 0, 24, () -> ChiusureInStrada.pozza(l.x(), l.z(), (x, z) -> {
			double dx = x - l.x(), dz = z - l.z(), along = Math.abs(dx * l.ux() + dz * l.uz()), across = Math.abs(-dx * l.uz() + dz * l.ux());
			return across < l.half() + 0.9 && along < (works ? 4 : 7) - across * 0.4 + CityHash.at(x, z, 0x5D3) % 3 - 1;
		}, 11)));
		for (int way = 1; way >= -1; way -= 2) {
			piece(out, id + "transenna" + way, "transenna", l, -way * 9, way * (l.half() - 1), -way);
			piece(out, id + "cartello" + way, works ? "cartello_lavori" : "cartello_pericolo_allagata", l, -way * 12, way * (l.half() + 0.8), -way);
		}
	}

	private static int[] cell(Largo l, double along, double across) {
		return new int[] {(int) Math.floor(l.x() + 0.5 + l.ux() * along - l.uz() * across), (int) Math.floor(l.z() + 0.5 + l.uz() * along + l.ux() * across)};
	}

	private static void piece(List<SetUps.SetUp> out, String id, String name, Largo l, double along, double across, int way) {
		int looks = Math.abs(l.ux()) > Math.abs(l.uz()) ? l.ux() * way > 0 ? 1 : 3 : l.uz() * way > 0 ? 2 : 0;
		List<Supplier<Map<BlockPos, BlockState>>> all = new ArrayList<>();
		for (double step : new double[] {0, 1, -1, 2}) {
			int[] c = cell(l, along + step, across);
			all.add(() -> new Pieces().add(name, c[0], CityTerrain.streetY(c[0], c[1]) + 1, c[1], looks).blocks());
		}
		int[] c = cell(l, along, across);
		out.add(new SetUps.SetUp(id, c[0], c[1], 0, 24, all.getFirst(), List.copyOf(all.subList(1, all.size()))));
	}

	/** The water that spouts from under the asphalt. */
	private static void getto(ServerLevel city) {
		if (scoppi.isEmpty()) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		scoppi.forEach((town, b) -> {
			Largo l = b.dove();
			int[] c = cell(l, 0, l.half() * 0.3);
			if (riparano(town, day) || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - c[0], p.getZ() - c[1]) < 56) || city.getChunkSource().getChunkNow(c[0] >> 4, c[1] >> 4) == null) {
				return;
			}
			double y = CityTerrain.streetY(c[0], c[1]) + 1;
			for (double h = 0; h < 2.4; h += 0.4) {
				double wide = 0.05 + h * 0.13;
				city.sendParticles(ParticleTypes.SPLASH, c[0] + 0.5, y + h, c[1] + 0.5, 7, wide, 0.1, wide, 0.12);
			}
			city.sendParticles(ParticleTypes.CLOUD, c[0] + 0.5, y + 0.3, c[1] + 0.5, 1, 0.1, 0.1, 0.1, 0.05);
			if (city.getGameTime() % 30 == 1) {
				city.playSound(null, new BlockPos(c[0], (int) y, c[1]), SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 1f, 1.3f);
			}
		});
	}

	/** A hand on the water of a burst main: one telephones to who mends it. */
	private static InteractionResult telefona(ServerLevel city, ServerPlayer p) {
		for (Map.Entry<String, Scoppio> e : scoppi.entrySet()) {
			if (Math.hypot(e.getValue().dove().x() - p.getX(), e.getValue().dove().z() - p.getZ()) > 16) {
				continue;
			}
			StatoProvincia s = ProvinciaServer.today(city.getServer());
			boolean first = Acquedotto.segnala(s, e.getKey(), CityCalendar.day(city.getOverworldClockTime()));
			if (first) {
				ProvinciaServer.save(city.getServer());
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			}
			p.sendSystemMessage(Component.translatable(KEY + (first ? "segnalato" : "gia_segnalato"), Comuni.of(e.getKey()).nome()).withStyle(first ? ChatFormatting.AQUA : ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	// ------------------------------------------------------------------ a word about it

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String town = Paesani.town(r.id());
		StatoProvincia s = ProvinciaServer.seen;
		if (town != null && s != null && r.identity().age() >= 14 && (Acquedotto.aTurni(s, town) || s.acqua.guasti.containsKey(town))) {
			out.add(new DialogueOptions.Option("paese_acqua", Component.translatable(KEY + "opzione"), 34));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String town = id.equals("paese_acqua") ? Paesani.town(r.id()) : null;
		StatoProvincia s = ProvinciaServer.seen;
		if (town == null || s == null) {
			return null;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		int k = r.identity().index() % 2;
		String key = KEY + "risposta." + (s.acqua.guasti.containsKey(town) && r.identity().age() % 3 != 0 ? "guasto." : Acquedotto.autobotte(s, town, day) ? "autobotte." : Acquedotto.secco(s, town, day) ? "secco." : "turni.") + k;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
