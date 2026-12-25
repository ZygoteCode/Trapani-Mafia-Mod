package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.investigation.InvestigationCase;
import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.investigation.InvestigationCase.Suspect;
import it.trapanimafia.investigation.InvestigationService;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The testimony (phase 15): who has come to the bottom of a case, for the police or for the newspaper, is called some days later to the witness stand of the Tribunale to say what they have seen. One reads the
 * formula of article 497 of the code of criminal procedure, then answers three questions about the case as it really was; «I do not remember» is an answer too, and costs nothing if it is not the only one.
 * Who does not come is fetched the next time and pays (article 133: from 51 euro). Who comes has their indemnity: thirty-six cents a day (article 45 of the decree 115 of 2002).
 */
public final class Deposizione {
	/** The days from the arrest to the hearing, and from a hearing missed to the next one; the hours of the hearing. */
	static final int DOPO = 5, RITORNO = 3;
	static final double DALLE = 9, ALLE = 13;
	/** The indemnity of a witness who lives in town, in cents; what who does not come pays, the least the code says; what one pays the second time. */
	static final long INDENNITA = 36, ASSENZA = 5_100, ASSENZA_DUE = 10_200;
	private static final String K = "trapani_mafia.deposizione.";

	/** A question, its answers, the right one. */
	record Domanda(Component testo, List<Component> risposte, int giusta) {
		static final Codec<Domanda> CODEC = RecordCodecBuilder.create(i -> i.group(ComponentSerialization.CODEC.fieldOf("testo").forGetter(Domanda::testo),
				ComponentSerialization.CODEC.listOf().fieldOf("risposte").forGetter(Domanda::risposte), Codec.INT.fieldOf("giusta").forGetter(Domanda::giusta)).apply(i, Domanda::new));
	}

	/**
	 * A summons.
	 *
	 * @param passo   0 before the formula, then the question one is at, from 1
	 * @param giuste  how many answers were as things went; {@code errate} those that were not; the rest one did not remember
	 * @param assenze how many times one has not come
	 * @param visto   whether one was in the city while the hearing was on
	 * @param clan    whether the culprit is of one of the organisations
	 */
	record Atto(long giorno, String luogo, List<Domanda> domande, int passo, int giuste, int errate, int assenze, boolean visto, boolean clan) {
		static final Codec<Atto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("giorno").forGetter(Atto::giorno), Codec.STRING.fieldOf("luogo").forGetter(Atto::luogo),
				Domanda.CODEC.listOf().fieldOf("domande").forGetter(Atto::domande), Codec.INT.optionalFieldOf("passo", 0).forGetter(Atto::passo), Codec.INT.optionalFieldOf("giuste", 0).forGetter(Atto::giuste),
				Codec.INT.optionalFieldOf("errate", 0).forGetter(Atto::errate), Codec.INT.optionalFieldOf("assenze", 0).forGetter(Atto::assenze), Codec.BOOL.optionalFieldOf("visto", false).forGetter(Atto::visto),
				Codec.BOOL.optionalFieldOf("clan", false).forGetter(Atto::clan)).apply(i, Atto::new));

		Atto letta() {
			return new Atto(giorno, luogo, domande, 1, 0, 0, assenze, visto, clan);
		}

		/** After an answer; {@code k} beyond the last one is «I do not remember». */
		Atto risponde(int k) {
			Domanda d = domande.get(passo - 1);
			boolean said = k >= 0 && k < d.risposte.size();
			return new Atto(giorno, luogo, domande, passo + 1, giuste + (said && k == d.giusta ? 1 : 0), errate + (said && k != d.giusta ? 1 : 0), assenze, visto, clan);
		}

		boolean finita() {
			return passo > domande.size();
		}

		Atto inCitta() {
			return new Atto(giorno, luogo, domande, passo, giuste, errate, assenze, true, clan);
		}

		Atto al(long day, int missed) {
			return new Atto(day, luogo, domande, 0, 0, 0, missed, false, clan);
		}

		/** How the word of the witness weighs: nothing but the truth is six, every mistake takes one, remembering nothing at all takes two. */
		int peso() {
			return errate > 0 ? -errate : giuste == domande.size() ? 6 : giuste == 0 ? -2 : giuste * 2 - 1;
		}
	}

	private static DelMondo<Map<String, Atto>> atti;

	private Deposizione() {
	}

	static void register() {
		atti = new DelMondo<>("deposizioni", Codec.unboundedMap(Codec.STRING, Atto.CODEC), Map.of());
		InvestigationService.RISOLTI.add(Deposizione::cita);
		Tocco.on((p, city, pos, state) -> {
			long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
			double hour = CityCalendar.hour(clock);
			Atto a = di(p);
			if (a == null || a.giorno != day || hour < DALLE || hour >= ALLE) {
				p.sendOverlayMessage(a == null ? Component.translatable(K + "vuoto") : Component.translatable(K + "quando", Agenda.data(a.giorno), Agenda.ora(DALLE)));
				return true;
			}
			Pagine.mostra(p, "deposizione:" + day);
			return true;
		}, "banco_testimone");
		Pagine.register("deposizione", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Atto a = di(p);
				return a == null ? Pagina.VUOTA : foglio(a);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				tocca(p, action);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 31) {
				long clock = server.overworld().getOverworldClockTime();
				for (ServerPlayer p : server.getPlayerList().getPlayers()) {
					Atto a = di(p);
					if (a != null) {
						udienza(p, a, CityCalendar.day(clock), CityCalendar.hour(clock));
					}
				}
			}
		});
	}

	private static Atto di(ServerPlayer p) {
		return atti.di(p.level().getServer()).get(p.getUUID().toString());
	}

	private static void salva(ServerPlayer p, Atto a) {
		MinecraftServer server = p.level().getServer();
		Map<String, Atto> all = new HashMap<>(atti.di(server));
		if (a == null) {
			all.remove(p.getUUID().toString());
		} else {
			all.put(p.getUUID().toString(), a);
		}
		atti.salva(server, Map.copyOf(all));
	}

	// ------------------------------------------------------------------ the summons

	/** The first day from {@code day} on which the court sits: neither the week-end nor a feast, nor a day of silence. */
	static long siede(long day) {
		while (CityCalendar.weekday(day) >= 5 || CityCalendar.holiday(day) || CityCalendar.quiet(day)) {
			day++;
		}
		return day;
	}

	private static void cita(ServerPlayer p, InvestigationCase c) {
		if (di(p) != null) {
			return; // one is already called for another case
		}
		List<Domanda> asked = domande(c, CityHash.mix(c.id().hashCode() * 31L + c.openedDay()));
		if (asked.size() < 2) {
			return;
		}
		long day = siede(CityCalendar.day(p.level().getOverworldClockTime()) + DOPO);
		Resident culprit = c.culprit().isEmpty() ? null : resident(c.culprit());
		boolean clan = culprit != null && culprit.faction != null && !culprit.faction.isEmpty();
		salva(p, new Atto(day, c.place(), asked, 0, 0, 0, 0, false, clan));
		manda(p, "citazione", c.place(), day);
	}

	private static Resident resident(String id) {
		try {
			return ResidentsFeature.resident(UUID.fromString(id));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static void manda(ServerPlayer p, String what, String place, long day) {
		PhoneService.notify(p, Component.translatable("trapani_mafia.processo.tribunale"), "tribunale", Component.translatable(K + what, place, Agenda.data(day), Agenda.ora(DALLE)));
		Agenda.segna(p, day, DALLE, K + "agenda", place);
	}

	/** Where it was, what it was, what one found out: the answers that are not so come from the suspects who had nothing to do with it. Pure. */
	static List<Domanda> domande(InvestigationCase c, long seed) {
		List<Domanda> out = new ArrayList<>();
		// where
		Set<String> streets = new LinkedHashSet<>();
		for (Suspect s : c.suspects()) {
			for (String street : new String[] {s.homeStreet(), s.barStreet()}) {
				if (!street.isEmpty() && !street.equals(c.place())) {
					streets.add(street);
				}
			}
		}
		List<String> elsewhere = new ArrayList<>(streets);
		if (elsewhere.size() >= 2) {
			int k = (int) Math.floorMod(seed, (long) elsewhere.size());
			out.add(mescola(Component.translatable(K + "dove"), Component.literal(c.place()), Component.literal(elsewhere.get(k)), Component.literal(elsewhere.get((k + 1) % elsewhere.size())), seed));
		}
		// what
		List<String> kinds = new ArrayList<>(List.of("furto", "truffa", "busta", "online"));
		if (kinds.remove(c.kind())) {
			int k = (int) Math.floorMod(seed >>> 7, 3L);
			out.add(mescola(Component.translatable(K + "che"), reato(c.kind()), reato(kinds.get(k)), reato(kinds.get((k + 1) % 3)), seed >>> 3));
		}
		// what one found out: a lead of theirs, and the same thing said of two others
		List<Lead> found = c.leads().stream().filter(Lead::found).toList();
		for (int n = 0; n < found.size(); n++) {
			Lead l = found.get((int) Math.floorMod((seed >>> 11) + n, (long) found.size()));
			List<String> others = c.suspects().stream().map(s -> s.attribute(l.attribute())).filter(v -> !v.isEmpty() && !v.equals(l.value())).distinct().toList();
			if (others.size() >= 2) {
				out.add(mescola(Component.translatable(K + (Lead.WITNESS.equals(l.type()) ? "testimone" : "indizio")), InvestigationService.describe(l, c.kind()), InvestigationService.describe(con(l, others.get(0)), c.kind()),
						InvestigationService.describe(con(l, others.get(1)), c.kind()), seed >>> 5));
				break;
			}
		}
		return out;
	}

	private static Lead con(Lead l, String value) {
		return new Lead(l.id(), l.type(), l.witness(), l.witnessName(), l.x(), l.z(), l.attribute(), value, true);
	}

	private static Component reato(String kind) {
		return Component.translatable(K + "reato." + kind);
	}

	private static Domanda mescola(Component text, Component right, Component one, Component other, long seed) {
		int at = (int) Math.floorMod(CityHash.mix(seed), 3L);
		List<Component> all = new ArrayList<>(List.of(one, other));
		all.add(at, right);
		return new Domanda(text, List.copyOf(all), at);
	}

	// ------------------------------------------------------------------ the hearing

	private static void udienza(ServerPlayer p, Atto a, long day, double hour) {
		if (day == a.giorno && hour >= DALLE && hour < ALLE) {
			if (!a.visto) {
				salva(p, a.inCitta());
				if (a.clan && a.assenze == 0) { // before one goes in: a voice nobody knows
					PhoneService.notify(p, Component.translatable("trapani_mafia.justice.unknown_number"), "anonimo", Component.translatable(K + "voce"));
				}
			}
			return;
		}
		if (day < a.giorno || day == a.giorno && hour < DALLE) {
			return;
		}
		long next = siede(day + RITORNO);
		if (!a.visto) { // one was not in the city: the court puts it off, and nobody pays
			salva(p, a.al(next, a.assenze));
			manda(p, "rinvio", a.luogo, next);
		} else if (a.assenze == 0) {
			EconomyService.pay(p, ASSENZA, "trapani_mafia.ledger.ammenda_testimone", "Cassa delle ammende");
			salva(p, a.al(next, 1));
			manda(p, "assente", a.luogo, next);
		} else {
			EconomyService.pay(p, ASSENZA_DUE, "trapani_mafia.ledger.ammenda_testimone", "Cassa delle ammende");
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.JUSTICE, -4));
			salva(p, null);
			PhoneService.notify(p, Component.translatable("trapani_mafia.processo.tribunale"), "tribunale", Component.translatable(K + "assente_due"));
		}
	}

	private static Pagina foglio(Atto a) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(Component.translatable(K + "titolo"));
		w.piccolo(Component.translatable(K + "ruolo", a.luogo));
		w.riga();
		if (a.passo == 0) {
			w.testo(Component.translatable(K + "presidente"));
			w.avviso(Component.translatable(K + "formula"));
			w.tasto(Component.translatable(K + "leggo"), "deposizione:leggo");
			return w.pagina("deposizione");
		}
		Domanda d = a.domande.get(Math.min(a.passo, a.domande.size()) - 1);
		w.piccolo(Component.translatable(K + "domanda", a.passo, a.domande.size()));
		w.testo(d.testo);
		for (int k = 0; k < d.risposte.size(); k++) {
			w.tasto(d.risposte.get(k), "deposizione:" + a.passo + "/" + k);
		}
		w.tasto(Component.translatable(K + "non_ricordo"), "deposizione:" + a.passo + "/9");
		return w.pagina("deposizione");
	}

	private static void tocca(ServerPlayer p, String action) {
		Atto a = di(p);
		long clock = p.level().getOverworldClockTime();
		if (a == null || a.giorno != CityCalendar.day(clock)) {
			return;
		}
		String what = action.startsWith("deposizione:") ? action.substring(12) : action;
		if (a.passo == 0) {
			if (what.equals("leggo")) {
				salva(p, a.letta());
				p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7f, 0.9f);
				Pagine.mostra(p, "deposizione:" + a.giorno);
			}
			return;
		}
		int bar = what.indexOf('/');
		if (bar < 1 || !what.substring(0, bar).equals(String.valueOf(a.passo))) {
			return; // an answer to a question already answered
		}
		int k = what.charAt(what.length() - 1) - '0';
		Atto after = a.risponde(k);
		p.sendOverlayMessage(Component.translatable(K + (after.giuste > a.giuste ? "annuisce" : after.errate > a.errate ? "sopracciglio" : "verbale")));
		if (!after.finita()) {
			salva(p, after);
			Pagine.mostra(p, "deposizione:" + a.giorno);
			return;
		}
		salva(p, null);
		fine(p, after);
	}

	private static void fine(ServerPlayer p, Atto a) {
		int weight = a.peso();
		Profile profile = FactionsFeature.profile(p).withReputation(Profile.JUSTICE, weight);
		if (weight > 0 && a.clan) {
			profile = profile.withReputation(Profile.CITY, 3); // to say it before everybody
		}
		FactionsFeature.setProfile(p, profile);
		EconomyService.earn(p, INDENNITA, false, "trapani_mafia.ledger.indennita_testimone", "Tribunale");
		String how = weight >= 6 ? "bene" : a.errate > 0 ? "contraddetto" : a.giuste == 0 ? "smemorato" : "cosi";
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(Component.translatable(K + "titolo"));
		w.testo(Component.translatable(K + "fine." + how));
		w.riga();
		w.piccolo(Component.translatable(K + "indennita", Money.format(INDENNITA)));
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Pagine.Foglio(w.pagina("deposizione")));
	}
}
