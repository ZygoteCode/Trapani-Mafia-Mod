package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.Ruolo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.forze.Enti.Ente;
import it.trapanimafia.forze.Operatore.Passo;
import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The civil service in the town (phase 28 [FA-27, FA-28, FA-29]): the eight desks with who runs them and the young people of the year, always the same ones; the half of the app that is of the call; the talk, the lessons, the shifts of
 * whoever plays, the messages, the allowance. Server thread.
 */
final class Civili implements DialogueOptions.Provider, Concorsi.Civile {
	private static final String K = PaginaCivile.K;
	/** How near one must be for somebody to be at the desks; how many young people each has. */
	private static final double VEDE = 60;
	static final int GIOVANI = 2;
	private static AttachmentType<Operatore> stato;
	private static final Oggi SALUTO = new Oggi("civile_saluto"), CHIUDE = new Oggi("civile_chiude");

	private static Object of;
	private static long anno = Long.MIN_VALUE;
	private static List<List<UUID>> giovani = List.of();
	/** Which project each of them serves in, by who they are. */
	private static volatile Map<UUID, Integer> dove = Map.of();

	private Civili() {
	}

	static Operatore di(ServerPlayer p) {
		return stato == null ? Operatore.NIENTE : p.getAttachedOrElse(stato, Operatore.NIENTE);
	}

	private static void salva(ServerPlayer p, Operatore o) {
		p.setAttached(stato, o);
		Pagine.rinfresca(p, "concorsi");
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(PaginaCivile.t(key, args).copy().withStyle(colour));
	}

	private static void sms(ServerPlayer p, String key, Object... args) {
		PhoneService.notify(p, PaginaCivile.t("mittente"), "servizio_civile", PaginaCivile.t("sms." + key, args));
	}

	static void register() {
		stato = AttachmentRegistry.create(TrapaniIds.id("forze_civile"), b -> b.persistent(Operatore.CODEC).copyOnDeath());
		Civili c = new Civili();
		Concorsi.altro = c;
		DialogueOptions.register(c);
		SetUps.register(Civili::cose);
		Programme.register((r, day, hour) -> {
			Ente e = Sistema.SERVIZIO_CIVILE.acceso() && hour < 13.6 && Operatore.aperta(day, hour) && CityCalendar.weekday(day) < 5 ? serve(r.id(), day) : null;
			return e == null ? null : new Programme.Duty(Activity.WORK, e.x(0, 1), e.z(0, 1));
		});
		var before = Ruolo.of;
		Ruolo.of = id -> {
			String role = before.apply(id);
			return role != null || !Sistema.SERVIZIO_CIVILE.acceso() || !dove.containsKey(id) ? role : K + "ruolo";
		};
		Usi.on((p, city, pos, state) -> InCorso.di(p) instanceof Fuori.Raccolta r && r.tocca(city, pos), "rifiuti_sentiero_1", "rifiuti_sentiero_2", "rifiuti_sentiero_3", "paletto_caduto");
		Pagine.register("incarichi", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaCivile.incarichi(di(p), giorno(p), ora(p), InCorso.occupato(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				ordina(p, action);
			}
		});
		Onorificenze.merito(p -> di(p).passo() == Passo.FINITO ? "servizio_civile" : null);
	}

	// ------------------------------------------------------------------ who serves

	/** The young people of a year, two for each project: from eighteen to twenty-eight, studying or looking for work, from as near the desk as can be. Pure. */
	static List<List<UUID>> scegli(Census census, long year) {
		List<Resident> fit = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.home() != null && r.identity().age() >= Enti.bando().eta()[0] && r.identity().age() <= Enti.bando().eta()[1]
				&& (r.profession() == Profession.STUDENTE || r.profession() == Profession.DISOCCUPATO)).toList();
		Set<UUID> taken = new HashSet<>();
		List<List<UUID>> out = new ArrayList<>();
		for (Ente e : Enti.tutti()) {
			List<UUID> two = new ArrayList<>();
			for (int k = 0; k < GIOVANI; k++) {
				long salt = year * 0x9E3779B97F4A7C15L + e.numero() * 31L + k;
				Resident r = fit.stream().filter(q -> !taken.contains(q.id())).min(Comparator.comparingDouble(q -> Math.hypot(q.home().doorX() - e.x(), q.home().doorZ() - e.z()) + Math.floorMod(CityHash.mix(q.id().getLeastSignificantBits() ^ salt), 1_600L))).orElse(null);
				if (r != null) {
					two.add(r.id());
					taken.add(r.id());
				}
			}
			out.add(List.copyOf(two));
		}
		return List.copyOf(out);
	}

	/** Those of the year that begins with the first day of service. */
	private static synchronized void leggi(long day) {
		Census census = ResidentsFeature.census();
		long year = Math.floorDiv(day - Enti.bando().inizio(), (long) CityCalendar.CYCLE);
		if (census == null || of == census && anno == year) {
			return;
		}
		of = census;
		anno = year;
		giovani = scegli(census, year);
		Map<UUID, Integer> where = new HashMap<>();
		for (int k = 0; k < giovani.size(); k++) {
			for (UUID id : giovani.get(k)) {
				where.put(id, k);
			}
		}
		dove = Map.copyOf(where);
	}

	/** Where somebody of the town serves this year, or null. */
	static Ente serve(UUID who, long day) {
		leggi(day);
		Integer k = dove.get(who);
		return k == null ? null : Enti.di(k);
	}

	static void clear() {
		of = null;
		anno = Long.MIN_VALUE;
		giovani = List.of();
		dove = Map.of();
	}

	// ------------------------------------------------------------------ the desks

	/** What stands beside the desk of each: the piece, how far to the right of who sits there, how far ahead, how it is turned. */
	private record Cosa(String pezzo, int destra, int avanti, int giro) {
	}

	private static List<Cosa> intorno(int number) {
		return switch (number) {
			case 0 -> List.of(new Cosa("sedia_bistrot", -1, 2, 2), new Cosa("sedia_bistrot", 1, 2, 2));
			case 1 -> List.of(new Cosa("sedia_dondolo", -3, 0, 0), new Cosa("sedia_bistrot", -3, 2, 2));
			case 2 -> List.of(new Cosa("carrello_libri", -2, 0, 0));
			case 3 -> List.of(new Cosa("sacchi_raccolta", -3, 0, 0));
			case 4 -> List.of(new Cosa("sedia_bistrot", -3, -1, 0));
			case 5 -> List.of(new Cosa("lavagna_scuola", -4, -1, 0), new Cosa("banco_scuola", -3, 1, 2), new Cosa("banco_scuola", -1, 2, 2));
			case 6 -> List.of(new Cosa("cassette_dispensa", -4, 0, 0), new Cosa("cassette_dispensa", -4, -1, 0));
			default -> List.of(new Cosa("pila_brandine", -3, -1, 0), new Cosa("torre_faro_campo", 4, -1, 0), new Cosa("tenda_campo", -9, -5, 0), new Cosa("gruppo_elettrogeno", -5, -4, 0), new Cosa("idrovora", 5, -6, 0));
		};
	}

	/** The desks of a day, from when they open to when they shut. */
	static List<SetUps.SetUp> cose(long day) {
		if (!Sistema.SERVIZIO_CIVILE.acceso() || CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day)) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		double from = Enti.bando().dalle() - 0.4, to = Enti.bando().alle() + 0.4;
		for (Ente e : Enti.tutti()) {
			// the piece runs to the right of who sits behind it: its first cell is on their left
			out.add(new SetUps.SetUp("civile/banco/" + e.id(), e.x(), e.z(), from, to, () -> new Pieces().add("banco_progetto_" + e.numero(), e.x(-1, 0), e.y(), e.z(-1, 0), e.way()).blocks()));
			int n = 0;
			for (Cosa c : intorno(e.numero())) {
				int x = e.x(c.destra, c.avanti), z = e.z(c.destra, c.avanti);
				out.add(new SetUps.SetUp("civile/cosa/" + e.id() + "/" + n++, x, z, from, to, () -> new Pieces().add(c.pezzo, x, CityTerrain.standY(x, z), z, e.way(c.giro)).blocks()));
			}
		}
		return out;
	}

	private static final java.util.function.Predicate<Resident> GUIDA = r -> Custodi.ADULTI.test(r) && r.identity().age() >= 34 && r.identity().age() <= 63, VECCHI = r -> r.faction.isEmpty() && r.identity().age() >= 74, BAMBINI = r -> r.identity().age() >= 7 && r.identity().age() <= 11;

	/** Every second: who runs the desk behind it, the young ones beside, whoever they look after. */
	static void gente(ServerLevel city, long day, double hour) {
		if (!Operatore.aperta(day, hour)) {
			return;
		}
		leggi(day);
		for (Ente e : Enti.tutti()) {
			if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - e.x(), p.getZ() - e.z()) < VEDE)) {
				continue;
			}
			double y = e.y();
			CittadinoEntity boss = Custodi.tiene(city, "civile/" + e.numero() + "/capo", 2_600, GUIDA, e.x(0, -1), y, e.z(0, -1), e.way(), null, null, null, null);
			List<UUID> young = e.numero() < giovani.size() ? giovani.get(e.numero()) : List.of();
			for (int k = 0; k < young.size(); k++) {
				Resident r = ResidentsFeature.resident(young.get(k));
				int[] at = giovane(e, k);
				if (r != null) {
					Custodi.tieni(city, "civile/" + e.numero() + "/giovane" + k, r, at[0], y, at[1], at[2], Abito.SERVIZIO_CIVILE, null, null, null);
				}
			}
			if (e.numero() == 1) {
				Custodi.tiene(city, Fuori.Racconto.DOVE, 700, VECCHI, e.x(-3, 0), y, e.z(-3, 0), e.way(), null, null, null, null);
			} else if (e.numero() == 5 && hour >= 15.5 && !it.trapanimafia.core.DailyEvents.schoolShut.test(day)) {
				Custodi.tiene(city, "civile/5/bimbo0", 900, BAMBINI, e.x(-3, 1), y, e.z(-3, 1), e.way(2), null, null, null, null);
				Custodi.tiene(city, "civile/5/bimbo1", 900, BAMBINI, e.x(-1, 2), y, e.z(-1, 2), e.way(2), null, null, null, null);
			}
			if (boss != null) {
				for (ServerPlayer p : city.players()) {
					Operatore o = di(p);
					if (p.distanceTo(boss) < 9 && o.passo() != Passo.FUORI && o.passo() != Passo.FINITO && o.ente() == e.numero() && SALUTO.getOrDefault(p.getUUID(), -1L) != day) {
						SALUTO.put(p.getUUID(), day);
						boss.face(p, 90);
						comincia(p, o, day);
						Spoken.key(K + "saluto." + o.passo().name().toLowerCase(java.util.Locale.ROOT) + "." + (o.passo() == Passo.SERVIZIO ? Math.floorMod(day, 4L) : 0)).aloud(boss, 90);
					}
				}
			}
		}
	}

	/** Where the k-th of the young ones stands: at the two ends of the desk, one of them out before it. */
	static int[] giovane(Ente e, int k) {
		int right = k == 0 ? 3 : e.numero() == 7 ? -2 : 2, ahead = k == 0 ? -1 : 2;
		return new int[] {e.x(right, ahead), e.z(right, ahead), e.way(k == 0 ? 0 : 3)};
	}

	/** The first morning: the card, the sweatshirt. */
	private static void comincia(ServerPlayer p, Operatore o, long day) {
		Operatore then = o.inizia(day);
		if (then != o) {
			salva(p, then);
			dai(p, "tessera_operatore");
			dai(p, "felpa_servizio_civile");
			dice(p, ChatFormatting.GOLD, "primo_giorno", PaginaCivile.nome(then.suo()));
			Ferme.mamma(p, "civile.inizio");
		}
	}

	static void dai(ServerPlayer p, String item) {
		p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id(item))), Prediction.SERVER_ONLY);
	}

	// ------------------------------------------------------------------ talking

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!Sistema.SERVIZIO_CIVILE.acceso()) {
			return;
		}
		String key = Custodi.chiave(r.id());
		Ente serves = serve(r.id(), giorno(p));
		if (serves != null) {
			out.add(new DialogueOptions.Option("civile_collega", PaginaCivile.t("chiedi.collega"), 3));
		}
		if (key == null || !key.startsWith("civile/")) {
			return;
		}
		int number = key.charAt(7) - '0';
		Operatore o = di(p);
		boolean mine = o.ente() == number, free = !InCorso.occupato(p);
		if (key.endsWith("/capo")) {
			out.add(new DialogueOptions.Option("civile_progetto", PaginaCivile.t("chiedi.progetto"), 2));
			if (mine && free && o.colloquiabile(giorno(p), ora(p))) {
				out.add(new DialogueOptions.Option("civile_colloquio", PaginaCivile.t("chiedi.colloquio"), 0));
			}
			if (mine && o.inServizio()) {
				out.add(new DialogueOptions.Option("civile_incarichi", PaginaCivile.t("chiedi.incarichi"), 0));
			}
		} else if (key.endsWith("/anziano")) {
			out.add(new DialogueOptions.Option("civile_anziano", PaginaCivile.t("chiedi.anziano"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("civile_")) {
			return null;
		}
		long day = giorno(p), who = CityHash.mix(r.id().getLeastSignificantBits());
		String key = Custodi.chiave(r.id());
		Operatore o = di(p);
		switch (id) {
			case "civile_collega" -> {
				return DialogueOptions.Reply.of(Spoken.key(K + "collega." + Math.floorMod(who + day, 10L)));
			}
			case "civile_anziano" -> {
				return DialogueOptions.Reply.of(Spoken.key(K + "anziano." + Math.floorMod(who + day, 5L)));
			}
			case "civile_progetto" -> {
				return key == null ? null : DialogueOptions.Reply.of(Spoken.key(K + "ente." + Enti.di(key.charAt(7) - '0').id() + ".dice"));
			}
			case "civile_incarichi" -> {
				Pagine.mostra(p, "incarichi:");
				return new DialogueOptions.Reply(null, true);
			}
			case "civile_colloquio" -> {
				if (o.colloquiabile(day, ora(p)) && !InCorso.occupato(p)) {
					Ente e = o.suo();
					InCorso.comincia(p, new Lavoro.Fogli(p, e.x(), e.z(), Serie.MOTIVI, p.getUUID().getLeastSignificantBits() ^ o.dal()), (q, city, w, vote, points) -> {
						int got = Operatore.puntiColloquio(points);
						salva(q, di(q).presentato(got));
						dice(q, ChatFormatting.GOLD, "colloquio.punti", got);
						sms(q, "colloquio", got, Agenda.data(di(q).giornoLista()));
					});
					Pagine.mostra(p, "quesito:");
				}
				return new DialogueOptions.Reply(null, true);
			}
			default -> {
				return null;
			}
		}
	}

	// ------------------------------------------------------------------ the work

	private static void ordina(ServerPlayer p, String action) {
		Operatore o = di(p);
		Ente e = o.suo();
		long day = giorno(p), seed = p.getUUID().getLeastSignificantBits() ^ day * 7919L + o.turni() * 31L;
		if (action.equals("basta")) {
			InCorso.basta(p, true);
			return;
		}
		if (InCorso.occupato(p) || o.restano(day) <= 0 || !Operatore.aperta(day, ora(p)) || Math.hypot(p.getX() - e.x(), p.getZ() - e.z()) > 24 || !(p.level() instanceof ServerLevel)) {
			return;
		}
		if (action.equals("lezione") && o.puoStudiare(day)) {
			int k = o.prossimaLezione();
			Serie s = List.of(Serie.COSTITUZIONE, Serie.DOVERI, Serie.ALLERTE, Serie.PROGETTO).get(k);
			InCorso.comincia(p, new Lavoro.Fogli(p, e.x(), e.z(), s, seed), (q, city, w, vote, points) -> studiato(q, city, k, points / 2));
			InCorso.apri(p);
			return;
		}
		for (Incarico i : e.incarichi()) {
			if (action.equals("incarico_" + i.id())) {
				Lavoro w = crea(p, e, i, seed);
				if (w != null) {
					InCorso.comincia(p, w, (q, city, done, vote, points) -> fatto(q, city, i, vote));
					InCorso.apri(p);
				}
				return;
			}
		}
	}

	/** Something to do, as it is today. */
	static Lavoro crea(ServerPlayer p, Ente e, Incarico i, long seed) {
		return switch (i) {
			case MODULI -> new Lavoro.Fogli(p, e.x(), e.z(), Serie.MODULI, seed);
			case SCHEDE -> new Lavoro.Fogli(p, e.x(), e.z(), Serie.SCHEDE, seed);
			case TURISTI -> new Lavoro.Fogli(p, e.x(), e.z(), Serie.TURISTI, seed);
			case COMPITI -> new Lavoro.Fogli(p, e.x(), e.z(), Serie.COMPITI, seed);
			case SCADENZE -> new Lavoro.Fogli(p, e.x(), e.z(), Serie.SCADENZE, seed);
			case RACCONTO -> new Fuori.Racconto(p, e.x(), e.z(), seed);
			case SPESA -> new Fuori.Accompagno(p, e.x(0, 3), e.z(0, 3), seed);
			case PRESTITO -> new Fuori.Consegne(p, e.x(), e.z(), seed, "prestito", r -> r.identity().age() >= 64 || r.identity().age() >= 8 && r.identity().age() <= 14);
			case CONSEGNA -> new Fuori.Consegne(p, e.x(), e.z(), seed, "consegna", r -> r.identity().age() >= 25);
			case PULIZIA -> new Fuori.Raccolta(p, e.x(), e.z(), seed, "sentiero", 9, 58, 6, null, "rifiuti_sentiero_1", "rifiuti_sentiero_2", "rifiuti_sentiero_3");
			case PALETTI -> new Fuori.Raccolta(p, e.x(), e.z(), seed, "paletti", 6, 80, 16, "paletto_sentiero", "paletto_caduto");
			case TENDA -> new Lavoro.Ritmo(p, e.x(), e.z(), new int[] {46, 42, 38, 36, 34, 32, 30, 30}, "tenda");
		};
	}

	private static void studiato(ServerPlayer p, ServerLevel city, int module, int right) {
		long day = giorno(p);
		Operatore o = di(p), then = o.studia(day, right);
		salva(p, then);
		boolean passed = then.lezioni() > o.lezioni();
		dice(p, passed ? ChatFormatting.GREEN : ChatFormatting.YELLOW, passed ? "lezione.passata" : "lezione.rifare", PaginaCivile.t("modulo." + module), right, 4);
		if (passed && then.prossimaLezione() < 0) {
			city.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1f);
			dice(p, ChatFormatting.GOLD, "lezione.finite");
		}
	}

	private static void fatto(ServerPlayer p, ServerLevel city, Incarico what, int vote) {
		long day = giorno(p);
		Operatore o = di(p), then = o.lavora(day);
		if (then == o) {
			return;
		}
		salva(p, then);
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, vote == 2 ? 2 : 1));
		dice(p, ChatFormatting.GREEN, "fatto." + vote, Enti.bando().turno(), then.ore(), Enti.bando().ore());
		city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.6f, 1.2f);
	}

	// ------------------------------------------------------------------ what comes by itself

	/** Every five seconds: the list, who has not been to the talk, the weeks and their allowance; the evening the call shuts. */
	static void giornata(MinecraftServer server) {
		if (!Sistema.SERVIZIO_CIVILE.acceso()) {
			return;
		}
		leggi(CityCalendar.day(server.overworld().getOverworldClockTime()));
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Operatore o = di(p);
			long day = giorno(p);
			double hour = ora(p);
			if (o.mancato(day)) {
				salva(p, o.lascia(day));
				sms(p, "mancato");
			} else if (o.passo() == Passo.LISTA && (day > o.giornoLista() || day == o.giornoLista() && hour >= 10)) {
				Operatore then = o.graduatoria();
				salva(p, then);
				sms(p, then.passo() == Passo.FUORI ? "fuori" : then.subentra() ? "subentro" : "dentro", then.posto(), PaginaCivile.nome(then.suo()), then.passo() == Passo.FUORI ? "" : Agenda.data(then.dal()));
				if (then.passo() == Passo.ATTESA) {
					Agenda.segna(p, then.dal(), 9, K + "agenda.inizio");
					Ferme.mamma(p, "civile.preso");
				}
			} else if (o.passo() == Passo.ATTESA && day > o.dal() + 4) {
				salva(p, o.lascia(day)); // nobody has been seen, and the desk has been open for three days
				sms(p, "mai_visto");
			}
			for (Operatore.Settimana s = o.settimana(day); s != null; s = di(p).settimana(day)) {
				int hours = di(p).ore();
				salva(p, s.poi());
				if (s.paga() > 0) {
					EconomyService.earn(p, s.paga(), true, "trapani_mafia.ledger.servizio_civile", "Servizio civile");
				}
				if (s.fuori()) {
					sms(p, "escluso");
				} else if (s.poi().passo() == Passo.FINITO) {
					finito(p, s.poi());
				} else {
					sms(p, s.poi().fermo() > 0 ? "sospeso" : hours == 0 ? "vuota" : "settimana", hours, Money.format(s.paga()));
				}
			}
			if (CityCalendar.cycleDay(day) == Enti.bando().chiude() && hour >= 18 && o.puoFareDomanda(day) && CHIUDE.getOrDefault(p.getUUID(), -1L) != day) {
				CHIUDE.put(p.getUUID(), day);
				sms(p, "proroga", Agenda.data(day + Enti.bando().proroga() - Enti.bando().chiude()));
			}
		}
	}

	private static void finito(ServerPlayer p, Operatore o) {
		dai(p, "attestato_servizio_civile");
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 6));
		sms(p, "finito", o.turni(), PaginaCivile.nome(o.suo()));
		Ferme.mamma(p, "civile.finito");
	}

	// ------------------------------------------------------------------ the app

	@Override
	public void voce(ServerPlayer p, Pagina.Penna w) {
		PaginaCivile.voce(w, di(p), giorno(p));
	}

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		Operatore o = di(p);
		long day = giorno(p);
		if (about.startsWith("civile/ente")) {
			return PaginaCivile.ente(o, Enti.di(about.charAt(about.length() - 1) - '0'), day);
		}
		return switch (about) {
			case "civile/lista" -> PaginaCivile.lista(o, p.getGameProfile().name());
			case "civile/lascia" -> PaginaCivile.lascia(o);
			default -> o.passo() == Passo.FUORI || o.passo() == Passo.FINITO ? PaginaCivile.progetti(o, day) : PaginaCivile.mio(o, day);
		};
	}

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		Operatore o = di(p);
		long day = giorno(p);
		if (action.equals("indietro") || action.equals("civile")) {
			Pagine.apri(p, "concorsi:civile");
		} else if (action.startsWith("civile_ente")) {
			Pagine.apri(p, "concorsi:civile/ente" + action.charAt(action.length() - 1));
		} else if (action.equals("civile_lista") || action.equals("civile_lascia")) {
			Pagine.apri(p, "concorsi:civile/" + action.substring(7));
		} else if (action.startsWith("civile_dove")) {
			Ente e = Enti.di(action.charAt(action.length() - 1) - '0');
			Pagine.portami(p, PaginaCivile.nome(e), e.x(0, 2), e.z(0, 2));
		} else if (action.startsWith("civile_domanda") && o.puoFareDomanda(day)) {
			Operatore then = o.domanda(action.charAt(action.length() - 1) - '0', day);
			salva(p, then);
			sms(p, "domanda", PaginaCivile.nome(then.suo()), Agenda.data(then.primoColloquio()), Agenda.data(then.ultimoColloquio()));
			Agenda.segna(p, then.primoColloquio(), 9, K + "agenda.colloquio");
			Pagine.apri(p, "concorsi:civile");
		} else if (action.equals("civile_lascia_si") && o.passo() != Passo.FUORI && o.passo() != Passo.FINITO) {
			InCorso.basta(p, false);
			salva(p, o.lascia(day));
			sms(p, "lasciato", PaginaCivile.nome(o.suo()));
			Pagine.apri(p, "concorsi:civile");
		}
	}
}
