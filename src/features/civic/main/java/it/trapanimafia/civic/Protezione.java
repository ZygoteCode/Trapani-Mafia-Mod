package it.trapanimafia.civic;

import it.trapanimafia.core.Assenti;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The protection programme of who testifies (phase 10 [9]; docs/studi/MAFIA_E_ANTIMAFIA.md, 6.9): one shopkeeper in three whose report is confirmed in court
 * leaves the town with the whole family for a cycle, with a contact of the programme who follows them. Their number no longer answers, the house stays dark, the
 * neighbours wonder. A cost, not a prize: the player who walked beside them gets no reward for it, only the news, and in the end the return.
 */
final class Protezione {
	/** How long the family stays away, in days of the town: a whole cycle. */
	static final int AWAY = CityCalendar.CYCLE;
	/** Where they wait while away: the railway station, from where they left. */
	private static final int STATION_X = 466, STATION_Z = 88;
	/** Those away now: resident, the day they come back. Rebuilt from the register of the association. */
	private static final Map<UUID, Long> AWAY_NOW = new HashMap<>();
	private static Object readFrom;
	private static long departedDay = Long.MIN_VALUE, returnedDay = Long.MIN_VALUE;

	private Protezione() {
	}

	static void register() {
		Programme.register(Protezione::duty);
		// a register that changed while nobody was away is read again
		readFrom = null;
		Assenti.away = id -> away(id, today());
		it.trapanimafia.phone.NewsDesk.addSpecial(day -> day == departedDay ? "trapani_mafia.news.special.protezione"
				: day == returnedDay ? "trapani_mafia.news.special.protezione_ritorno" : null);
	}

	private static volatile long today = Long.MIN_VALUE;

	private static long today() {
		return today;
	}

	/** Whether a report is one of those after which the family has to go: one in three, the same every time. */
	static boolean needed(Antiracket.Case c) {
		return Math.floorMod(c.id(), 3) == 1;
	}

	/** The family of the shopkeeper leaves today. */
	static Antiracket.Case start(MinecraftServer server, Antiracket.Case c, long day) {
		Antiracket.Case away = c.protectedUntil(day + AWAY);
		departedDay = day;
		Resident keeper = keeper(c);
		String name = keeper == null ? "" : keeper.fullName();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PhoneService.notify(p, Component.literal(Antiracket.ASSOCIATION), "antiracket", Component.translatable("trapani_mafia.protezione.partiti", name, c.street()));
		}
		return away;
	}

	/** The return, a cycle later: the association tells everybody, the neighbours are glad. */
	static void back(MinecraftServer server, Antiracket.Case c, long day) {
		returnedDay = day;
		Resident keeper = keeper(c);
		String name = keeper == null ? "" : keeper.fullName();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PhoneService.notify(p, Component.literal(Antiracket.ASSOCIATION), "antiracket", Component.translatable("trapani_mafia.protezione.tornati", name, c.street()));
			if (keeper != null && keeper.relationOrNull(p.getUUID()) != null && keeper.relationOrNull(p.getUUID()).timesMet > 0) {
				keeper.relation(p.getUUID()).remember("tornato_dalla_protezione");
			}
		}
		ResidentsFeature.markDirty();
	}

	/** Every few seconds from the association: who is away now, from the register. */
	static void refresh(Antiracket.Data d, long day) {
		today = day;
		if (readFrom == d) {
			return;
		}
		readFrom = d;
		AWAY_NOW.clear();
		for (Antiracket.Case c : d.cases()) {
			if (c.protectedUntil() > day) {
				Resident keeper = keeper(c);
				if (keeper == null) {
					continue;
				}
				Resident.Home h = keeper.home();
				AWAY_NOW.put(keeper.id(), c.protectedUntil());
				var census = ResidentsFeature.census();
				for (Resident r : census == null ? java.util.List.<Resident>of() : census.residents()) {
					Resident.Home o = r.home();
					if (o.doorX() == h.doorX() && o.doorZ() == h.doorZ() && o.floor() == h.floor() && o.household() == h.household()) {
						AWAY_NOW.put(r.id(), c.protectedUntil());
					}
				}
			}
		}
	}

	static boolean away(UUID id, long day) {
		Long until = AWAY_NOW.get(id);
		return until != null && until > day;
	}

	/** Those away sleep where nobody sees them: they are not in the town. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		return away(r.id(), day) ? new Programme.Duty(Activity.SLEEP, STATION_X, STATION_Z) : null;
	}

	private static Resident keeper(Antiracket.Case c) {
		try {
			return ResidentsFeature.resident(UUID.fromString(c.keeper()));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
