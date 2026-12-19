package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.Prefettura;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The price of the contract (phase 10 [16, 17]; docs/studi/MAFIA_E_ANTIMAFIA.md, 6.16 and 6.17). Every contract won with an envelope (the «appalto» mission of the
 * organisations) costs the town later: three days after it Via Fardella is dug up again, the asphalt already crumbling; six days after it the school roof leaks and
 * the pupils stay home. The Prefecture keeps the reports (the third instalment of an inquiry, a seizure); with evidence in hand and two rigged contracts, it sends
 * the inspectors for a week, and the Comune is dissolved for mafia infiltration: an extraordinary commission for two cycles, no concerts and no exhibitions, the
 * files of the Comune slow for everybody. The firm named in an inquiry gets the anti-mafia interdiction: for two cycles no official signs anything for its
 * organisation, and who belongs to it earns less from their businesses.
 */
final class Comune {
	static final int ROAD_AFTER = 3, ROOF_AFTER = 6, INSPECTION = 7, COMMISSION = 2 * CityCalendar.CYCLE, INTERDICTION = 2 * CityCalendar.CYCLE;
	/** Rigged contracts that, with evidence, bring the dissolution. */
	static final int RIGGED_FOR_DISSOLUTION = 2;

	/**
	 * The register: contracts rigged since the last commission, the days of the bad road and of the leaking roof, reports received, the end of the inspection
	 * and of the commission, the interdictions by organisation.
	 */
	record Data(int rigged, List<Long> roads, List<Long> roofs, int evidence, long inspectionUntil, long dissolvedUntil, Map<String, Long> interdicted) {
		static final Data EMPTY = new Data(0, List.of(), List.of(), 0, Long.MIN_VALUE, Long.MIN_VALUE, Map.of());
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.optionalFieldOf("rigged", 0).forGetter(Data::rigged),
				Codec.LONG.listOf().optionalFieldOf("roads", List.of()).forGetter(Data::roads),
				Codec.LONG.listOf().optionalFieldOf("roofs", List.of()).forGetter(Data::roofs),
				Codec.INT.optionalFieldOf("evidence", 0).forGetter(Data::evidence),
				Codec.LONG.optionalFieldOf("inspection_until", Long.MIN_VALUE).forGetter(Data::inspectionUntil),
				Codec.LONG.optionalFieldOf("dissolved_until", Long.MIN_VALUE).forGetter(Data::dissolvedUntil),
				Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("interdicted", Map.of()).forGetter(Data::interdicted)
		).apply(i, Data::new));

		/** A contract won with an envelope: the road and the roof, later. */
		Data rig(long day) {
			List<Long> r = keep(roads, day), f = keep(roofs, day);
			r.add(day + ROAD_AFTER);
			f.add(day + ROOF_AFTER);
			// with evidence already in hand, the contract that makes two brings the inspectors
			long inspection = evidence >= 1 && rigged + 1 >= RIGGED_FOR_DISSOLUTION && !dissolved(day) && !inspecting(day) ? day + INSPECTION : inspectionUntil;
			return new Data(rigged + 1, List.copyOf(r), List.copyOf(f), evidence, inspection, dissolvedUntil, interdicted);
		}

		/** A report on an organisation: evidence, the interdiction of its firm, and the inspectors when there is enough. */
		Data report(String faction, long day) {
			Map<String, Long> m = new HashMap<>(interdicted);
			m.put(faction, day + INTERDICTION);
			long inspection = inspectionUntil;
			if (rigged >= RIGGED_FOR_DISSOLUTION && !dissolved(day) && !inspecting(day)) {
				inspection = day + INSPECTION;
			}
			return new Data(rigged, roads, roofs, evidence + 1, inspection, dissolvedUntil, Map.copyOf(m));
		}

		boolean inspecting(long day) {
			return inspectionUntil != Long.MIN_VALUE && day < inspectionUntil;
		}

		boolean dissolved(long day) {
			return dissolvedUntil != Long.MIN_VALUE && day < dissolvedUntil;
		}

		boolean interdicted(String faction, long day) {
			Long until = interdicted.get(faction);
			return until != null && day < until;
		}

		/** The inspection over: with two rigged contracts the Comune is dissolved, and the count starts again. */
		Data decide(long day) {
			boolean dissolve = rigged >= RIGGED_FOR_DISSOLUTION;
			return new Data(dissolve ? 0 : rigged, roads, roofs, dissolve ? 0 : evidence, Long.MIN_VALUE, dissolve ? day + COMMISSION : dissolvedUntil, interdicted);
		}

		private static List<Long> keep(List<Long> days, long today) {
			List<Long> out = new ArrayList<>();
			for (long d : days) {
				if (d >= today - 1) {
					out.add(d);
				}
			}
			return out;
		}
	}

	private static volatile Data now = Data.EMPTY;
	private static long inspectorsDay = Long.MIN_VALUE, dissolvedDay = Long.MIN_VALUE, keptDay = Long.MIN_VALUE, electionsDay = Long.MIN_VALUE;

	static void register() {
		Prefettura.onReport = (faction, day) -> {
			MinecraftServer server = CivicFeature.server();
			if (server != null) {
				Data d = data(server);
				boolean was = d.inspecting(day);
				save(server, d = d.report(faction, day));
				if (!was && d.inspecting(day)) {
					inspectorsDay = day + 1;
				}
			}
		};
		Prefettura.dissolved = () -> {
			MinecraftServer server = CivicFeature.server();
			return server != null && now.dissolved(CityCalendar.day(server.overworld().getOverworldClockTime()));
		};
		Prefettura.interdicted = faction -> {
			MinecraftServer server = CivicFeature.server();
			return server != null && now.interdicted(faction, CityCalendar.day(server.overworld().getOverworldClockTime()));
		};
		java.util.function.LongPredicate roads = DailyEvents.badRoad, roofs = DailyEvents.schoolShut;
		DailyEvents.badRoad = day -> now.roads().contains(day) || roads.test(day);
		DailyEvents.schoolShut = day -> now.roofs().contains(day) || roofs.test(day);
		// a contract won with an envelope
		TrapaniEvents.MISSION_COMPLETED.register((player, id, template, success) -> {
			if (success && "appalto".equals(template)) {
				MinecraftServer server = player.level().getServer();
				long day = CityCalendar.day(player.level().getOverworldClockTime());
				Data d = data(server);
				boolean was = d.inspecting(day);
				save(server, d = d.rig(day));
				if (!was && d.inspecting(day)) {
					inspectorsDay = day + 1;
				}
			}
		});
		NewsDesk.addSpecial(day -> now.roads().contains(day) ? "trapani_mafia.news.special.strada_rifatta"
				: now.roofs().contains(day) ? "trapani_mafia.news.special.tetto_scuola"
				: day == inspectorsDay ? "trapani_mafia.news.special.ispettori"
				: day == dissolvedDay ? "trapani_mafia.news.special.scioglimento"
				: day == keptDay ? "trapani_mafia.news.special.non_sciolto"
				: day == electionsDay ? "trapani_mafia.news.special.elezioni" : null);
	}

	static Data data(MinecraftServer server) {
		Data d = server.overworld().getAttached(CivicFeature.COMUNE);
		return now = d == null ? Data.EMPTY : d;
	}

	private static void save(MinecraftServer server, Data d) {
		server.overworld().setAttached(CivicFeature.COMUNE, d);
		now = d;
	}

	/** Every five seconds: the end of the inspection, the end of the commission. */
	static void tick(MinecraftServer server, long day) {
		Data d = data(server);
		if (d.inspectionUntil() != Long.MIN_VALUE && day >= d.inspectionUntil()) {
			boolean dissolve = d.rigged() >= RIGGED_FOR_DISSOLUTION;
			save(server, d.decide(day));
			if (dissolve) {
				dissolvedDay = day;
				for (ServerPlayer p : server.getPlayerList().getPlayers()) {
					PhoneService.notify(p, Component.literal("Comune di Trapani"), "comune", Component.translatable("trapani_mafia.comune.sciolto", COMMISSION));
				}
			} else {
				keptDay = day;
			}
		} else if (d.dissolvedUntil() != Long.MIN_VALUE && day >= d.dissolvedUntil()) {
			save(server, new Data(d.rigged(), d.roads(), d.roofs(), d.evidence(), d.inspectionUntil(), Long.MIN_VALUE, d.interdicted()));
			electionsDay = day;
		}
	}

	/** Whether the files of the Comune go slowly today: under the commission, only every other day. */
	static boolean slow(long day) {
		return now.dissolved(day) && Math.floorMod(day, 2L) == 1;
	}
}
