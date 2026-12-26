package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.forze.Ferma.Compito;
import it.trapanimafia.forze.Ferma.Passo;
import it.trapanimafia.forze.Ferma.Prova;
import it.trapanimafia.forze.Ferma.Turno;
import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.justice.JusticeFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Whoever plays and serves as a volunteer, or would like to (phase 28 [FA-18…FA-22, FA-24, FA-26]): the app with the calls, who gives the orders in the yard and what they have one do, the messages of the barracks and those of one's mother.
 * The steps are those of {@link Ferma}, the things one does those of {@link Lavoro}. Server thread.
 */
final class Ferme implements DialogueOptions.Provider {
	private static final String K = PaginaConcorsi.K;
	/** Where who gives the orders stands, in the columns of the yard. */
	private static final int IST_U = -11, IST_V = 15;
	/** From when to when one is let in who has something to do there. */
	private static final double APRE = 7, CHIUDE = 18;

	private static AttachmentType<Ferma> ferma;
	private static final Oggi SABATO = new Oggi("forze_sabato"), ESAME = new Oggi("forze_esame"), MATTINA = new Oggi("forze_mattina");

	/** What something one does is for. */
	private enum Perche {
		PROVA, COMPITO, TURNO, ESAME
	}

	private record Scopo(Perche perche, int quale) {
	}

	private static final Map<UUID, Lavoro> LAVORI = new HashMap<>();
	private static final Map<UUID, Scopo> SCOPI = new HashMap<>();

	private Ferme() {
	}

	static void clear() {
		LAVORI.clear();
		SCOPI.clear();
	}

	static Ferma di(ServerPlayer p) {
		return ferma == null ? Ferma.NIENTE : p.getAttachedOrElse(ferma, Ferma.NIENTE);
	}

	static void salva(ServerPlayer p, Ferma f) {
		p.setAttached(ferma, f);
		Pagine.rinfresca(p, "concorsi");
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	/** The yard where somebody has something to do: that of the regiment until the oath, then where they serve. */
	static Zona zona(Ferma f) {
		Zona z = ZoneMilitari.di(f.inServizio() ? f.servizio().sede() : CasermeAperte.ZONA);
		return z == null ? ZoneMilitari.di(CasermeAperte.ZONA) : z;
	}

	/** Whether somebody serves: for what is only for who does. */
	static boolean serve(ServerPlayer p) {
		return Sistema.CARRIERA.acceso() && di(p).inServizio();
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	private static void sms(ServerPlayer p, String key, Object... args) {
		PhoneService.notify(p, Component.translatable(K + "mittente"), "caserma", Component.translatable(K + "sms." + key, args));
	}

	/** One's mother, if one has a family in town. */
	static Resident madre(ServerPlayer p) {
		var family = FactionsFeature.profile(p).family();
		Resident r = family.isEmpty() ? null : ResidentsFeature.resident(family.getFirst());
		return r != null && r.alive ? r : null;
	}

	static void mamma(ServerPlayer p, String key, Object... args) {
		Resident m = madre(p);
		if (m != null) {
			PhoneService.notify(p, Component.translatable("trapani_mafia.family.mother", m.identity().firstName()), "mamma", Component.translatable(K + "mamma." + key, args));
		}
	}

	static void register() {
		ferma = AttachmentRegistry.create(TrapaniIds.id("forze_ferma"), b -> b.persistent(Ferma.CODEC).copyOnDeath());
		DialogueOptions.register(new Ferme());
		Ingresso.passa((p, zone, day, hour) -> {
			if (zone == null || !Sistema.CARRIERA.acceso()) {
				return false;
			}
			Ferma f = di(p);
			if (!zone.id().equals(zona(f).id())) {
				return false;
			}
			return switch (f.passo()) {
				case PROVE -> day >= f.dal() && Orario.feriale(day) && hour >= APRE && hour < CHIUDE;
				case CORSO -> hour >= 5.5 && hour < 22.5;
				case SERVIZIO -> true;
				default -> false;
			};
		});
		Usi.on((p, city, pos, state) -> LAVORI.get(p.getUUID()) instanceof Lavoro.Foglie heaps && heaps.tocca(city, pos), "foglie_caserma");
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> basta(handler.player, false));
		Pagine.app("concorsi", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Ferma f = di(p);
				long day = giorno(p);
				if (about.startsWith("civile")) {
					Pagina page = Concorsi.civile(p, about);
					return page == null ? PaginaConcorsi.prima(f, day, Sistema.CARRIERA.acceso(), Concorsi.voce(p)) : page;
				}
				return switch (Sistema.CARRIERA.acceso() ? about : "") {
					case "bando" -> PaginaConcorsi.bando(f, day, ora(p), JusticeFeature.data(p).convictions() == 0);
					case "graduatoria" -> PaginaConcorsi.graduatoria(f, p.getGameProfile().name());
					case "gradi" -> PaginaConcorsi.gradi(f);
					case "sedi" -> PaginaConcorsi.sedi(f, ZoneMilitari.aperte().stream().filter(z -> z.tipo() != ZoneMilitari.Tipo.ADDESTRAMENTO).map(Zona::id).toList());
					case "congedo" -> PaginaConcorsi.congedo(f);
					default -> PaginaConcorsi.prima(f, day, Sistema.CARRIERA.acceso(), Concorsi.voce(p));
				};
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (about.startsWith("civile") || action.startsWith("civile")) {
					if (action.equals("indietro") && !about.contains("/")) {
						Pagine.apri(p, "concorsi:");
					} else {
						Concorsi.tasto(p, about, action);
					}
				} else if (Sistema.CARRIERA.acceso()) {
					app(p, about, action);
				}
			}
		});
		Pagine.register("caserma", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaConcorsi.istruttore(di(p), giorno(p), ora(p), LAVORI.containsKey(p.getUUID()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				ordina(p, action);
			}
		});
		Pagine.register("quesito", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return LAVORI.get(p.getUUID()) instanceof Lavoro.Fogli sheets ? sheets.pagina() : Pagina.VUOTA;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (LAVORI.get(p.getUUID()) instanceof Lavoro.Fogli sheets && action.length() == 1) {
					sheets.preme(action.charAt(0) - '0');
				}
			}
		});
		Pagine.register("lettera", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return LAVORI.get(p.getUUID()) instanceof Lavoro.Lettera letter && letter.meta < 2 ? PaginaConcorsi.lettera(letter.meta) : Pagina.VUOTA;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (LAVORI.get(p.getUUID()) instanceof Lavoro.Lettera letter && action.length() == 1) {
					letter.preme(action.charAt(0) - '0');
				}
			}
		});
	}

	// ------------------------------------------------------------------ the app

	private static void app(ServerPlayer p, String about, String action) {
		Ferma f = di(p);
		long day = giorno(p);
		switch (action) {
			case "indietro" -> Pagine.apri(p, about.equals("bando") || about.isEmpty() ? "concorsi:" : "concorsi:bando");
			case "bando", "graduatoria", "gradi", "sedi", "congedo" -> Pagine.apri(p, "concorsi:" + action);
			case "domanda" -> {
				if (f.puoFareDomanda(day) && JusticeFeature.data(p).convictions() == 0) {
					salva(p, f.domanda(day));
					sms(p, "domanda");
					mamma(p, "sicuro");
				}
			}
			case "ritira" -> {
				if (f.passo() == Passo.PROVE || f.passo() == Passo.CORSO) {
					basta(p, false);
					salva(p, f.congedo(day));
					sms(p, "ritirato");
				}
			}
			case "dove_corsa" -> {
				var way = ProvaCorsa.via(CityRepository.get());
				if (way != null) {
					double[] at = ProvaCorsa.partenza(way);
					Pagine.portami(p, Component.translatable(K + "luogo.corsa"), (int) at[0], (int) at[1]);
				}
			}
			case "dove_caserma" -> {
				Zona z = zona(f);
				Pagine.portami(p, Component.translatable(K + "sede." + z.id()), z.varco()[0], z.varco()[1]);
			}
			case "domani_mattina", "domani_pomeriggio" -> {
				if (f.inServizio() && Disciplina.di(f) != Disciplina.CONSEGNA) {
					double at = action.endsWith("mattina") ? 8.5 : 14;
					salva(p, f.prenota(day + 1, at));
					it.trapanimafia.phone.Agenda.segna(p, day + 1, at, K + "agenda.turno");
				}
			}
			case "disdici" -> {
				if (f.inServizio() && f.servizio().prenotato() > day) {
					salva(p, f.prenota(-1, 0));
				}
			}
			case "licenza" -> {
				if (f.licenza(day) > 0) {
					salva(p, f.inLicenza(day));
					sms(p, "licenza", f.inLicenza(day).licenza(day));
					mamma(p, "licenza." + Math.floorMod(day, 3L));
				}
			}
			case "congedo_si" -> {
				if (f.inServizio()) {
					basta(p, false);
					salva(p, f.congedo(day));
					sms(p, "congedo", f.servizio().turni());
					Pagine.apri(p, "concorsi:");
				}
			}
			default -> {
				if (action.startsWith("sede_") && f.inServizio() && ZoneMilitari.aperte().stream().anyMatch(z -> z.id().equals(action.substring(5)))) {
					basta(p, false);
					salva(p, f.trasferito(action.substring(5)));
					sms(p, "trasferito", Component.translatable(K + "sede." + action.substring(5)));
					Pagine.apri(p, "concorsi:bando");
				}
			}
		}
	}

	// ------------------------------------------------------------------ who gives the orders

	/** Every second: somebody at their place where a player has something to do; at the start of the run too. */
	static void gente(ServerLevel city, long day, double hour) {
		for (ServerPlayer p : city.players()) {
			Ferma f = di(p);
			if (f.passo() == Passo.FUORI || f.passo() == Passo.GRADUATORIA) {
				continue;
			}
			Zona z = zona(f);
			int x = z.x(IST_U, IST_V), zz = z.z(IST_U, IST_V);
			if (hour >= APRE && hour < CHIUDE && Math.hypot(p.getX() - x, p.getZ() - zz) < 60 && !CasermeAperte.aperto(day, hour)) {
				boolean air = z.tipo() == ZoneMilitari.Tipo.AEROPORTO;
				CittadinoEntity e = Custodi.tiene(city, "istruttore/" + z.id(), 9_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 32 && r.identity().age() <= 54, x, CityTerrain.standY(z.varco()[0], z.varco()[1]), zz, z.way(1), air ? Abito.AVIERE : Abito.MIMETICA,
						air ? Accessorio.BUSTINA_AVIERE : Accessorio.FEZ_BERSAGLIERE, null, Gesto.MANI_DIETRO);
				if (e != null && MATTINA.getOrDefault(p.getUUID(), -1L) != day && p.distanceTo(e) < 26 && (f.passo() != Passo.PROVE || Orario.feriale(day))) {
					MATTINA.put(p.getUUID(), day);
					e.face(p, 100);
					Spoken.key(K + "istruttore.saluto." + f.passo().name().toLowerCase(Locale.ROOT) + "." + Math.floorMod(day, 3L)).aloud(e, 90);
				}
			}
			if (f.provabile(Prova.CORSA, day, hour)) {
				var way = ProvaCorsa.via(CityRepository.get());
				if (way != null) {
					double[] at = way.point(1, ProvaCorsa.LATO - 1.4);
					int sx = (int) Math.floor(at[0]), sz = (int) Math.floor(at[1]);
					Custodi.tiene(city, "istruttore/corsa", 3_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 28 && r.identity().age() <= 50, sx, it.trapanimafia.residents.entity.Portata.suolo(city, sx + 0.5, CityTerrain.standY(sx, sz) + 0.9, sz + 0.5), sz, 0, Abito.MIMETICA, Accessorio.FEZ_BERSAGLIERE, Accessorio.TACCUINO, Gesto.MANI_DIETRO);
				}
			}
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!Sistema.CARRIERA.acceso()) {
			return;
		}
		String key = Custodi.chiave(r.id());
		Ferma f = di(p);
		if (key != null && key.equals("istruttore/corsa")) {
			if (f.provabile(Prova.CORSA, giorno(p), ora(p)) && !LAVORI.containsKey(p.getUUID())) {
				out.add(new DialogueOptions.Option("ferma_corsa", Component.translatable(K + "chiedi.corsa"), 1));
			}
		} else if (key != null && key.startsWith("istruttore/")) {
			out.add(new DialogueOptions.Option("ferma_ordini", Component.translatable(K + "chiedi.ordini"), 1));
			out.add(new DialogueOptions.Option("ferma_consiglio", Component.translatable(K + "chiedi.consiglio"), 2));
		}
		Organico.Dove at = Organico.dove(r.id());
		if (at != null && at.numero() == 0 && at.zona().id().equals(CasermeAperte.ZONA) && f.provabile(Prova.COLLOQUIO, giorno(p), ora(p)) && !LAVORI.containsKey(p.getUUID())) {
			out.add(new DialogueOptions.Option("ferma_colloquio", Component.translatable(K + "chiedi.colloquio"), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("ferma_")) {
			return null;
		}
		Ferma f = di(p);
		switch (id) {
			case "ferma_ordini" -> {
				Pagine.mostra(p, "caserma:");
				return new DialogueOptions.Reply(null, true);
			}
			case "ferma_consiglio" -> {
				return DialogueOptions.Reply.of(Spoken.key(K + "consiglio." + Math.floorMod(giorno(p) + r.id().getLeastSignificantBits(), 5L)));
			}
			case "ferma_colloquio" -> {
				if (f.provabile(Prova.COLLOQUIO, giorno(p), ora(p))) {
					comincia(p, new Lavoro.Fogli(p, zona(f), Serie.COLLOQUIO, p.getUUID().getLeastSignificantBits() ^ f.dal()), new Scopo(Perche.PROVA, Prova.COLLOQUIO.ordinal()));
					Pagine.mostra(p, "quesito:");
				}
				return new DialogueOptions.Reply(null, true);
			}
			case "ferma_corsa" -> {
				var way = ProvaCorsa.via(CityRepository.get());
				if (way != null && f.provabile(Prova.CORSA, giorno(p), ora(p))) {
					comincia(p, new ProvaCorsa(p, way), new Scopo(Perche.PROVA, Prova.CORSA.ordinal()));
				}
				return new DialogueOptions.Reply(Spoken.key(K + "corsa.pronti"), true);
			}
			default -> {
				return null;
			}
		}
	}

	// ------------------------------------------------------------------ what one does

	private static void comincia(ServerPlayer p, Lavoro what, Scopo why) {
		basta(p, false);
		LAVORI.put(p.getUUID(), what);
		SCOPI.put(p.getUUID(), why);
	}

	/** Puts down what somebody was doing. */
	static void basta(ServerPlayer p, boolean said) {
		Lavoro was = LAVORI.remove(p.getUUID());
		SCOPI.remove(p.getUUID());
		if (was != null) {
			if (p.level() instanceof ServerLevel city) {
				was.finisce(city);
			}
			if (said) {
				p.sendSystemMessage(Component.translatable(Lavoro.K + "lasciato").withStyle(ChatFormatting.GRAY));
			}
		}
	}

	/** A button of the sheet of who gives the orders. */
	private static void ordina(ServerPlayer p, String action) {
		Ferma f = di(p);
		Zona z = zona(f);
		long day = giorno(p), seed = p.getUUID().getLeastSignificantBits() ^ day * 7919L;
		double hour = ora(p);
		if (action.equals("basta")) {
			basta(p, true);
			return;
		}
		if (LAVORI.containsKey(p.getUUID()) || !(p.level() instanceof ServerLevel) || Math.hypot(p.getX() - z.x(0, 22), p.getZ() - z.z(0, 22)) > 60) {
			return;
		}
		boolean sheet = false;
		if (action.equals("prova_forza") && f.provabile(Prova.FORZA, day, hour)) {
			comincia(p, new Lavoro.Ritmo(p, z, new int[] {44, 42, 40, 38, 36, 34, 32, 30, 28, 26}, "piegamenti"), new Scopo(Perche.PROVA, Prova.FORZA.ordinal()));
		} else if (action.startsWith("compito_") && f.passo() == Passo.CORSO) {
			for (Compito c : f.compiti(day)) {
				if (action.equals("compito_" + c.id()) && !f.fatto(c, day)) {
					comincia(p, switch (c) {
						case CUBO -> new Lavoro.Cubo(p, z);
						case LEZIONE -> new Lavoro.Fogli(p, z, Serie.LEZIONE, seed);
						case LETTERA -> new Lavoro.Lettera(p, z);
						case GINNASTICA -> new Lavoro.Ritmo(p, z, new int[] {40, 38, 36, 34, 32, 30, 28, 28}, "ginnastica");
						case PULIZIA -> new Lavoro.Foglie(p, z, seed);
						case BANDIERA -> new Lavoro.Bandiera(p, z);
						case MARCIA -> new Lavoro.Riga(p, z);
						case PERCORSO -> new Lavoro.Pista(p, z);
					}, new Scopo(Perche.COMPITO, c.ordinal()));
					sheet = c == Compito.LEZIONE || c == Compito.LETTERA;
				}
			}
		} else if (action.startsWith("turno_") && f.inServizio()) {
			boolean keptIn = Disciplina.di(f) == Disciplina.CONSEGNA;
			for (Turno s : Turno.values()) {
				if (action.equals("turno_" + s.id()) && (f.restano(day) > 0 || keptIn) && (!keptIn || s == Turno.PULIZIA)) {
					comincia(p, switch (s) {
						case ACCOGLIENZA -> new Lavoro.Fogli(p, z, Serie.ACCOGLIENZA, seed + f.servizio().turni());
						case PULIZIA -> new Lavoro.Foglie(p, z, seed + f.servizio().turni());
						case MANUTENZIONE -> new Lavoro.Fogli(p, z, Serie.MANUTENZIONE, seed + f.servizio().turni());
						case MAGAZZINO -> new Lavoro.Fogli(p, z, Serie.MAGAZZINO, seed + f.servizio().turni());
						case CUCINA -> new Lavoro.Ritmo(p, z, new int[] {52, 34, 46, 28, 38}, "cucina");
					}, new Scopo(Perche.TURNO, s.ordinal()));
					sheet = s == Turno.ACCOGLIENZA || s == Turno.MANUTENZIONE || s == Turno.MAGAZZINO;
				}
			}
		} else if (action.equals("esame") && f.promuovibile() && f.dopo().esame()) {
			if (ESAME.getOrDefault(p.getUUID(), -1L) == day) {
				dice(p, ChatFormatting.YELLOW, "esame.domani");
				return;
			}
			ESAME.put(p.getUUID(), day);
			comincia(p, new Lavoro.Fogli(p, z, Serie.ESAME, seed), new Scopo(Perche.ESAME, 0));
			sheet = true;
		}
		if (sheet) {
			String book = LAVORI.get(p.getUUID()) instanceof Lavoro.Lettera ? "lettera:" : "quesito:";
			Pagine.apri(p, book);
		} else if (LAVORI.containsKey(p.getUUID())) {
			Pagine.chiudi(p);
			p.closeContainer();
		}
	}

	/** Every tick. */
	static void tick(ServerLevel city, long now) {
		for (UUID u : List.copyOf(LAVORI.keySet())) {
			Lavoro w = LAVORI.get(u);
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(u);
			if (p == null || p != w.chi || p.level() != city) {
				LAVORI.remove(u);
				SCOPI.remove(u);
				w.finisce(city);
				continue;
			}
			int how = w.tick(city, now);
			if (how == -2) {
				basta(p, true);
			} else if (how >= 0) {
				Scopo why = SCOPI.get(u);
				int points = w.punti();
				basta(p, false);
				finito(p, city, w, why, how, points);
			}
		}
	}

	/** The cube somebody was making is made: 0 to 2. */
	static void cubo(ServerPlayer p, int how) {
		if (LAVORI.get(p.getUUID()) instanceof Lavoro.Cubo bunk) {
			bunk.esito = how;
		}
	}

	private static void finito(ServerPlayer p, ServerLevel city, Lavoro w, Scopo why, int vote, int points) {
		Ferma f = di(p);
		long day = giorno(p);
		if (why == null) {
			return;
		}
		switch (why.perche) {
			case PROVA -> {
				Prova what = Prova.values()[why.quale];
				int got = what == Prova.CORSA ? points : what == Prova.FORZA ? Ferma.puntiForza(points) : Ferma.puntiColloquio(points);
				Ferma then = f.provata(what, got, day);
				salva(p, then);
				dice(p, ChatFormatting.GOLD, "prova.punti", Component.translatable(K + "prova." + what.id()), got);
				if (then.passo() == Passo.GRADUATORIA) {
					sms(p, "prove_finite", then.prove().punti(), Ferma.regole().attesa());
				}
			}
			case COMPITO -> {
				Compito what = Compito.values()[why.quale];
				if (vote == 0) {
					dice(p, ChatFormatting.YELLOW, "compito.rifare");
					return;
				}
				Ferma then = (what == Compito.LETTERA ? f.scrive(points + 1) : f).fa(what, day);
				salva(p, then);
				dice(p, ChatFormatting.GREEN, "compito.fatto." + (vote == 2 ? "bene" : "cosi"));
				if (then.corso().giorni() > f.corso().giorni()) {
					city.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1f);
					dice(p, ChatFormatting.GOLD, then.giuramento() ? "corso.finito" : "corso.uscita");
					if (then.giuramento()) {
						sms(p, "giuramento", it.trapanimafia.phone.Agenda.data(then.dal()));
						it.trapanimafia.phone.Agenda.segna(p, then.dal(), Giuramento.ORA, K + "agenda.giuramento");
						mamma(p, "giuramento");
					}
				}
			}
			case TURNO -> {
				if (Disciplina.di(f) == Disciplina.CONSEGNA) {
					dice(p, ChatFormatting.GRAY, "turno.consegna");
					return;
				}
				long pay = f.paga(vote);
				Ferma then = f.smonta(vote, day);
				if (Disciplina.di(f) == Disciplina.SCRITTO) {
					then = then.perdonato(); // the shift without pay settles it
				}
				salva(p, then);
				if (pay > 0) {
					EconomyService.earn(p, pay, true, "trapani_mafia.ledger.forze_turno", "Caserma");
				}
				dice(p, ChatFormatting.GREEN, "turno.fatto." + vote, Money.format(pay), then.servizio().punti());
				if (then.promuovibile() && !then.dopo().esame()) {
					promosso(p, city);
				} else if (then.promuovibile()) {
					dice(p, ChatFormatting.GOLD, "servizio.esame", PaginaConcorsi.gradoNome(then.dopo().id()));
				}
			}
			case ESAME -> {
				if (vote == 2) {
					promosso(p, city);
				} else {
					dice(p, ChatFormatting.YELLOW, "esame.male");
				}
			}
		}
	}

	private static void promosso(ServerPlayer p, ServerLevel city) {
		Ferma then = di(p).promosso();
		salva(p, then);
		Component rank = PaginaConcorsi.gradoNome(then.grado().id());
		dice(p, ChatFormatting.GOLD, "promosso", rank);
		sms(p, "promosso", rank);
		mamma(p, "promosso." + Math.floorMod(then.servizio().grado(), 3));
		city.playSound(null, p.blockPosition(), ForzeSuoni.di(Orario.Squillo.ADUNATA), SoundSource.RECORDS, 1.6f, 1f);
	}

	// ------------------------------------------------------------------ what comes by itself

	/** Every five seconds: the list, the mornings of the course, who has not turned up, the Saturday. */
	static void giornata(net.minecraft.server.MinecraftServer server) {
		if (!Sistema.CARRIERA.acceso()) {
			return;
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Ferma f = di(p);
			long day = giorno(p);
			double hour = ora(p);
			switch (f.passo()) {
				case GRADUATORIA -> {
					if (day > f.dal() || day == f.dal() && hour >= 10) {
						Ferma then = f.graduatoria();
						salva(p, then);
						boolean in = then.passo() == Passo.CORSO;
						if (in) {
							sms(p, "dentro", then.prove().posto(), it.trapanimafia.phone.Agenda.data(then.dal()));
							it.trapanimafia.phone.Agenda.segna(p, then.dal(), 8, K + "agenda.corso");
						} else {
							sms(p, "fuori", then.prove().posto(), Ferma.posti(then.prove().lista()));
						}
						mamma(p, in ? "dentro" : "fuori");
					}
				}
				case CORSO -> {
					Ferma then = hour >= 7 ? f.mattina(day) : f;
					if (then != f && !then.equals(f)) {
						basta(p, false);
						salva(p, then);
						sms(p, then.passo() == Passo.CORSO ? "assente" : "cacciato", then.corso().assenze(), Ferma.regole().assenze());
					} else if (CityCalendar.weekday(day) == 5 && hour >= 18 && SABATO.getOrDefault(p.getUUID(), -1L) != day) {
						SABATO.put(p.getUUID(), day);
						int letter = f.corso().lettera();
						mamma(p, letter == 0 ? "sabato.niente" : "sabato." + (letter - 1) / 3);
					}
				}
				case SERVIZIO -> {
					if (Disciplina.passata(f, day)) {
						salva(p, f.perdonato());
						sms(p, "perdonato");
					} else if (f.inRitardo(day, hour) && !LAVORI.containsKey(p.getUUID())) {
						Ferma then = f.richiamato(day);
						salva(p, then);
						sms(p, "disciplina." + Disciplina.di(then).id());
					}
				}
				default -> {
				}
			}
		}
	}
}
