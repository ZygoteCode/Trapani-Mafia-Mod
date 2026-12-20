package it.trapanimafia.investigation;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Ruolo;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The teams, each with its procedure and its limits (phase 13 [11]): who serves in the forces of order may ask for the support of a team through one of its
 * people, and the team does what it does, and only when the law and its work allow it. The catturandi of the Squadra mobile hunt the fugitive, and need at
 * least a name of who helps him; the Servizio centrale operativo coordinates only the cases that cross the province; the Nucleo investigativo listens only
 * with the decree of the GIP, and not before the case has its elements; the ROS works for the DDA, so only on offences of the mafia method, and with the
 * decree; the GICO of the Finanza follows the money only of who belongs to an organisation; the Cacciatori comb the countryside only by day, and only once
 * two helpers are known. Each team takes a request every so many days. Procedure, never technique.
 */
final class Squadre implements DialogueOptions.Provider {
	/** A team: its role among the people of the institutions, how many days between two requests. */
	enum Squadra {
		CATTURANDI(2), SCO(2), NUCLEO_INVESTIGATIVO(1), ROS(1), CACCIATORI(1), GICO(2);

		final int every;

		Squadra(int every) {
			this.every = every;
		}

		String code() {
			return name().toLowerCase(Locale.ROOT);
		}

		String role() {
			return "trapani_mafia.ruolo." + code();
		}

		static Squadra of(String role) {
			for (Squadra s : values()) {
				if (s.role().equals(role)) {
					return s;
				}
			}
			return null;
		}
	}

	/** What the team knows of the request: the case (or none), the decree, whether the culprit belongs to an organisation, the fugitive and his helpers. */
	record Situazione(InvestigationCase c, boolean decree, boolean affiliated, boolean fugitive, int helpersKnown, double hour, boolean waiting) {
	}

	/** What the team answers: whether it acts, and the words (trapani_mafia.squadre.<key>). */
	record Esito(boolean acts, String key) {
	}

	/** The procedure and the limits of a team, before a request. Pure. */
	static Esito judge(Squadra s, Situazione x) {
		if (x.waiting()) {
			return new Esito(false, "attesa");
		}
		boolean noCase = x.c() == null || !InvestigationCase.OPEN.equals(x.c().status());
		return switch (s) {
			case CATTURANDI -> !x.fugitive() ? new Esito(false, "catturandi.nessuno") : x.helpersKnown() == 0 ? new Esito(false, "catturandi.nomi") : new Esito(true, "catturandi.pista");
			case CACCIATORI -> !x.fugitive() ? new Esito(false, "cacciatori.nessuno") : x.hour() < 6 || x.hour() >= 19 ? new Esito(false, "cacciatori.notte")
					: x.helpersKnown() < 2 ? new Esito(false, "cacciatori.presto") : new Esito(true, "cacciatori.campagne");
			case SCO -> noCase ? new Esito(false, "nessun_caso") : !NetworkCaseGenerator.KIND.equals(x.c().kind()) ? new Esito(false, "sco.limite") : new Esito(true, "sco.coordina");
			case NUCLEO_INVESTIGATIVO -> noCase ? new Esito(false, "nessun_caso") : x.c().phase() < 2 ? new Esito(false, "nucleo.presto")
					: !x.decree() ? new Esito(false, "nucleo.decreto") : new Esito(true, "nucleo.ascolto");
			case ROS -> noCase ? new Esito(false, "nessun_caso") : !x.affiliated() ? new Esito(false, "ros.limite") : !x.decree() ? new Esito(false, "ros.decreto")
					: new Esito(true, "ros.dda");
			case GICO -> noCase ? new Esito(false, "nessun_caso") : !x.affiliated() ? new Esito(false, "gico.limite") : new Esito(true, "gico.denaro");
		};
	}

	private static final Map<UUID, Map<Squadra, Long>> ASKED = new HashMap<>();

	private Squadre() {
	}

	static void register() {
		DialogueOptions.register(new Squadre());
	}

	private static boolean officer(ServerPlayer p) {
		return "forze_ordine".equals(FactionsFeature.profile(p).role());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Squadra s = officer(p) ? Squadra.of(Ruolo.of.apply(r.id())) : null;
		if (s != null) {
			out.add(new DialogueOptions.Option("squadra_" + s.code(), Component.translatable("trapani_mafia.squadre.chiedi", Component.translatable(s.role())), 70));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("squadra_")) {
			return null;
		}
		Squadra s = Squadra.of(Ruolo.of.apply(r.id()));
		if (s == null || !id.equals("squadra_" + s.code()) || !officer(p)) {
			return null;
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		Optional<InvestigationCase> open = InvestigationService.data(p).active();
		InvestigationCase c = open.orElse(null);
		Resident culprit = null;
		if (c != null && !c.culprit().isEmpty()) {
			try {
				culprit = ResidentsFeature.resident(UUID.fromString(c.culprit()));
			} catch (IllegalArgumentException ignored) {
				culprit = null;
			}
		}
		Latitanza.Data run = Latitanza.now();
		Map<Squadra, Long> mine = ASKED.computeIfAbsent(p.getUUID(), k -> new EnumMap<>(Squadra.class));
		boolean waiting = day - mine.getOrDefault(s, Long.MIN_VALUE / 2) < s.every;
		Situazione x = new Situazione(c, c != null && Decreto.holds(p, c.id(), day), culprit != null && !culprit.faction.isEmpty(), run.onTheRun(), run.known().size(),
				CityCalendar.hour(clock), waiting);
		Esito e = judge(s, x);
		if (!e.acts()) {
			return say("trapani_mafia.squadre." + e.key(), s.every);
		}
		mine.put(s, day);
		switch (s) {
			case CATTURANDI -> {
				// from the cells and the shadowing: the street of a helper not yet known
				String street = Latitanza.streetOfUnknownHelper();
				return say("trapani_mafia.squadre." + e.key(), street == null ? "Trapani" : street);
			}
			case CACCIATORI -> {
				Vec3 at = Latitanza.farmhouse();
				String side = at == null ? "campagna" : compass(at.x - p.getX(), at.z - p.getZ());
				return say("trapani_mafia.squadre." + e.key(), Component.translatable("trapani_mafia.squadre.verso." + side));
			}
			default -> {
				// a lead found by the team's work: the board moves on
				c.leads().stream().filter(l -> !l.found()).findFirst().ifPresent(l -> InvestigationService.discover(p, c, l));
				p.sendSystemMessage(Component.translatable("trapani_mafia.squadre.fatto", Component.translatable(s.role())).withStyle(ChatFormatting.AQUA));
				return say("trapani_mafia.squadre." + e.key());
			}
		}
	}

	/** Which way a place lies: one of the eight points of the compass, in Minecraft's directions (north is -z). */
	static String compass(double dx, double dz) {
		double angle = Math.toDegrees(Math.atan2(dx, -dz));
		String[] points = {"nord", "nordest", "est", "sudest", "sud", "sudovest", "ovest", "nordovest"};
		return points[(int) Math.floorMod(Math.round(angle / 45.0), 8L)];
	}

	private static DialogueOptions.Reply say(String key, Object... args) {
		String[] codes = {"it_it", "en_us", "scn_it"};
		String[] text = new String[3];
		for (int k = 0; k < 3; k++) {
			Object[] a = args.clone();
			for (int j = 0; j < a.length; j++) {
				if (a[j] instanceof Component comp) {
					a[j] = ModLang.text(codes[k], comp);
				}
			}
			text[k] = ModLang.text(codes[k], key, a);
		}
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> text[0];
			case "en" -> text[1];
			default -> text[2];
		};
		return DialogueOptions.Reply.of(new Spoken(main, text[0], text[1], "comune"));
	}
}
