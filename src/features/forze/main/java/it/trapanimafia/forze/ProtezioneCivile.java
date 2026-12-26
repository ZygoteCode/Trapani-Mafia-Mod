package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TalkOfTheTown;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.forze.CampoMobile.Ruolo;
import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.forze.Volontariato.Corso;
import it.trapanimafia.forze.Volontariato.Stazione;
import it.trapanimafia.forze.Volontariato.Turno;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Allagamenti;
import it.trapanimafia.provincia.fuoco.Fuochi;
import it.trapanimafia.provincia.pompieri.InScuola;
import it.trapanimafia.provincia.pompieri.ProvaScuola;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The volunteers of the Protezione civile (phase 28 [FA-30, FA-31, NC3-234]): the yard of the town, where one gives one's name, takes the three courses and gets the jacket; the turn of the day; the exercise at the end of May on a meadow at
 * Valderice, with its five stations; the camp of Calatafimi-Segesta, where the columns of the other regions stay in summer and where people are taken in when the rain is too much. Server thread.
 */
final class ProtezioneCivile implements DialogueOptions.Provider {
	private static final String K = PaginaVolontari.K;
	/** Which of the desks of the civil service stands in the yard of the volunteers. */
	static final int BASE = 7;
	private static final double VEDE = 80;
	private static AttachmentType<Volontariato> stato;
	private static final Oggi INVITO = new Oggi("pc_invito");
	private static CampoMobile prova, accoglienza;
	/** The pick-ups that are out, by who drives them; those to be put away. */
	private static final Map<UUID, UUID> FUORI = new HashMap<>();
	private static final Map<UUID, Long> RIENTRO = new HashMap<>();

	private ProtezioneCivile() {
	}

	static void clear() {
		FUORI.clear();
		RIENTRO.clear();
		prova = null;
		accoglienza = null;
		montato = Long.MIN_VALUE;
		cose = List.of();
	}

	static Volontariato di(ServerPlayer p) {
		return stato == null ? Volontariato.NIENTE : p.getAttachedOrElse(stato, Volontariato.NIENTE);
	}

	private static void salva(ServerPlayer p, Volontariato v) {
		p.setAttached(stato, v);
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(PaginaVolontari.t(key, args).copy().withStyle(colour));
	}

	private static void sms(ServerPlayer p, String key, Object... args) {
		PhoneService.notify(p, PaginaVolontari.t("mittente"), "protezione_civile", PaginaVolontari.t("sms." + key, args));
	}

	/** The camp of the exercise. */
	static synchronized CampoMobile prova() {
		return prova == null ? prova = new CampoMobile(Volontariato.regole().provaCampo()) : prova;
	}

	/** The camp of who comes from afar. */
	static synchronized CampoMobile accoglienza() {
		return accoglienza == null ? accoglienza = new CampoMobile(Volontariato.regole().ospitaCampo()) : accoglienza;
	}

	private static long montato = Long.MIN_VALUE;
	private static List<SetUps.SetUp> cose = List.of();

	/** What is pitched on a day: of the exercise from dawn to the evening, of the other camp for as long as there is somebody. */
	static synchronized List<SetUps.SetUp> cose(long day) {
		if (montato != day) {
			cose = List.copyOf(monta(day));
			montato = day;
		}
		return cose;
	}

	private static List<SetUps.SetUp> monta(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		if (Sistema.SERVIZIO_CIVILE.acceso() && Volontariato.esercitazione(day)) {
			out.addAll(prova().cose("prova", true, 6, 21));
		}
		if (Sistema.SERVIZIO_CIVILE.acceso() && !Volontariato.accoglienza(day).isEmpty()) {
			out.addAll(accoglienza().cose("accoglienza", false, 0, 24));
		}
		return out;
	}

	private static List<Soste.Sosta> mezzi(long day) {
		List<Soste.Sosta> out = new ArrayList<>();
		if (!Sistema.SERVIZIO_CIVILE.acceso()) {
			return out;
		}
		Enti.Ente e = Enti.di(BASE);
		float yaw = (e.way() * 90 + 180) % 360;
		out.add(new Soste.Sosta(VehicleType.CAMION_TELONATO, 2, e.x(8, -4) + 0.5, e.z(8, -4) + 0.5, yaw, false, "", 0, 24));
		out.add(new Soste.Sosta(VehicleType.FUORISTRADA_TELONATO, 3, e.x(12, -3) + 0.5, e.z(12, -3) + 0.5, yaw, false, "", 0, 24));
		if (Volontariato.esercitazione(day)) {
			mezzi(out, prova(), 6.5, 20.5);
		}
		if (!Volontariato.accoglienza(day).isEmpty()) {
			mezzi(out, accoglienza(), 0, 24);
		}
		return out;
	}

	private static void mezzi(List<Soste.Sosta> out, CampoMobile c, double from, double to) {
		VehicleType[] kinds = {VehicleType.CAMION_TELONATO, VehicleType.CAMION_TELONATO, VehicleType.CISTERNA, VehicleType.FUORISTRADA_TELONATO, VehicleType.FUORISTRADA};
		int[] liveries = {2, 2, 0, 3, 0};
		for (int k = 0; k < kinds.length; k++) {
			int[] at = CampoMobile.MEZZI[k];
			out.add(new Soste.Sosta(kinds[k], liveries[k], c.x(at[0], at[1]) + 0.5, c.z(at[0], at[1]) + 0.5, c.yaw(0), false, "", from, to));
		}
	}

	static void register() {
		stato = AttachmentRegistry.create(TrapaniIds.id("forze_volontariato"), b -> b.persistent(Volontariato.CODEC).copyOnDeath());
		DialogueOptions.register(new ProtezioneCivile());
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> cose(day).stream().filter(s -> s.x() >= x0 && s.x() < x0 + side && s.z() >= z0 && s.z() < z0 + side).toList());
		Soste.register(ProtezioneCivile::mezzi);
		NewsDesk.addSpecial(day -> !Sistema.SERVIZIO_CIVILE.acceso() ? null : Volontariato.esercitazione(day) ? "trapani_mafia.news.special.esercitazione_pc" : CityCalendar.cycleDay(day) == Volontariato.regole().ospitaDal() ? "trapani_mafia.news.special.colonna_mobile"
				: Volontariato.emergenza(day - 1) ? "trapani_mafia.news.special.accoglienza" : null);
		TalkOfTheTown.register(day -> Sistema.SERVIZIO_CIVILE.acceso() && Volontariato.esercitazione(day) ? "forze_esercitazione_pc" : null);
		Fuochi.militare = () -> Sistema.EMERGENZE.acceso();
		InScuola.finita = p -> aiutato(p, 2); // who has helped a class to come out has done a turn
		Onorificenze.merito(p -> di(p).turni() >= 3 || di(p).prove() > 0 ? "protezione_civile" : null);
		Pagine.register("protezione", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Volontariato v = di(p);
				long day = giorno(p);
				return switch (about) {
					case "campo" -> PaginaVolontari.campo(v, day, InCorso.occupato(p));
					case "prova" -> PaginaVolontari.prova(v, day);
					default -> PaginaVolontari.base(v, day, turno(p), Autoscuola.licensed(p, VehicleType.UTILITARIA), InCorso.occupato(p));
				};
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				ordina(p, action);
			}
		});
	}

	/** Whether there is water in the streets now. */
	private static boolean acqua(long day, double hour) {
		return Allagamenti.lavorano(day, hour);
	}

	private static Turno turno(ServerPlayer p) {
		return Volontariato.turno(giorno(p), ora(p), acqua(giorno(p), ora(p)));
	}

	// ------------------------------------------------------------------ who is there

	private static final java.util.function.Predicate<Resident> VOLONTARI = r -> Custodi.ADULTI.test(r) && r.identity().age() >= 19;

	/** Every second. */
	static void gente(ServerLevel city, long day, double hour) {
		if (Volontariato.esercitazione(day, hour)) {
			campo(city, prova(), "prova", true, day);
		}
		if (!Volontariato.accoglienza(day).isEmpty() && hour >= 6.5 && hour < 23) {
			campo(city, accoglienza(), "accoglienza", false, day);
		}
		for (ProvaScuola.Luogo l : InScuola.oggi()) { // behind the sign of the drill of a school, two of the volunteers
			int fx = l.verso() == 1 ? 1 : l.verso() == 3 ? -1 : 0, fz = l.verso() == 2 ? 1 : l.verso() == 0 ? -1 : 0;
			for (int k = 0; k < 2 && hour >= ProvaScuola.DALLE && hour < ProvaScuola.ALLE; k++) {
				int side = k == 0 ? 3 : -3, x = l.mx() - fx - fz * side, z = l.mz() - fz + fx * side;
				Custodi.tiene(city, "campo/scuola/" + l.comune() + "/" + k, 4_000, VOLONTARI, x, CityTerrain.standY(x, z), z, l.verso(), Abito.PROTEZIONE_CIVILE, k == 0 ? Accessorio.CAPPELLINO_BLU : null, k == 0 ? null : Accessorio.TACCUINO, k == 0 ? Gesto.MANI_DIETRO : null);
			}
		}
		for (Map.Entry<UUID, Long> e : Map.copyOf(RIENTRO).entrySet()) { // a pick-up nobody is in any more goes home by itself
			VehicleEntity v = city.getEntity(e.getKey()) instanceof VehicleEntity near ? near : null;
			if (v == null || v.getPassengers().isEmpty() && (city.getGameTime() > e.getValue() || city.players().stream().noneMatch(p -> p.distanceTo(v) < 34))) {
				RIENTRO.remove(e.getKey());
				VehiclesFeature.ritira(e.getKey());
			}
		}
	}

	private static void campo(ServerLevel city, CampoMobile c, String key, boolean drill, long day) {
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - c.x, p.getZ() - c.z) < VEDE)) {
			return;
		}
		for (Ruolo r : CampoMobile.GENTE) {
			boolean tent = r.id().startsWith("tenda"), sits = r.id().startsWith("tavola");
			Accessorio hand = tent ? Accessorio.MARTELLETTO : r.id().equals("segreteria") ? Accessorio.TACCUINO : null;
			Gesto habit = r.id().equals("capo") ? Gesto.MANI_DIETRO : tent ? Gesto.BATTE_FILTRO : sits ? Gesto.CHIACCHIERA : null;
			tiene(city, c, "campo/" + key + "/" + r.id(), r, hand, habit);
		}
		for (Ruolo r : drill ? CampoMobile.STAZIONI : List.<Ruolo>of()) {
			tiene(city, c, "campo/prova/stazione_" + r.id(), r, r.id().equals("radio") ? Accessorio.RADIOCOMANDO : r.id().equals("appello") ? Accessorio.TACCUINO : null, null);
		}
		for (ServerPlayer p : city.players()) {
			if (drill && Math.hypot(p.getX() - c.x, p.getZ() - c.z) < 40 && INVITO.getOrDefault(p.getUUID(), -1L) != day) {
				INVITO.put(p.getUUID(), day);
				dice(p, ChatFormatting.GRAY, "prova.invito");
			}
		}
	}

	private static void tiene(ServerLevel city, CampoMobile c, String key, Ruolo r, Accessorio hand, Gesto habit) {
		int x = c.x(r.destra(), r.avanti()), z = c.z(r.destra(), r.avanti());
		Custodi.tiene(city, key, 9_000, VOLONTARI, x, CityTerrain.standY(x, z), z, c.way(r.verso()), Abito.PROTEZIONE_CIVILE, null, hand, habit);
	}

	// ------------------------------------------------------------------ talking

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String key = Sistema.SERVIZIO_CIVILE.acceso() ? Custodi.chiave(r.id()) : null;
		if (key == null) {
			return;
		}
		if (key.equals("civile/" + BASE + "/capo")) {
			out.add(new DialogueOptions.Option("pc_base", PaginaVolontari.t(di(p).iscritto() ? "chiedi.turno" : "chiedi.volontario"), 1));
		} else if (key.startsWith("campo/prova/stazione_")) {
			Stazione s = Stazione.valueOf(key.substring(21).toUpperCase(java.util.Locale.ROOT));
			if (!InCorso.occupato(p) && !di(p).fatta(s, giorno(p))) {
				out.add(new DialogueOptions.Option("pc_stazione", PaginaVolontari.t("stazione." + s.id() + ".prova"), 0));
			}
		} else if (key.startsWith("campo/")) {
			boolean boss = key.endsWith("/capo");
			if (boss) {
				out.add(new DialogueOptions.Option(key.startsWith("campo/prova") ? "pc_prova" : "pc_campo", PaginaVolontari.t(key.startsWith("campo/prova") ? "chiedi.prova" : "chiedi.campo"), 0));
			}
			out.add(new DialogueOptions.Option("pc_parla", PaginaVolontari.t("chiedi.parla"), 2));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("pc_")) {
			return null;
		}
		String key = Custodi.chiave(r.id());
		long day = giorno(p), who = CityHash.mix(r.id().getLeastSignificantBits());
		switch (id) {
			case "pc_base", "pc_campo", "pc_prova" -> {
				Pagine.mostra(p, "protezione:" + (id.equals("pc_base") ? "" : id.substring(3)));
				return new DialogueOptions.Reply(null, true);
			}
			case "pc_parla" -> {
				String kind = key != null && key.startsWith("campo/scuola") ? "scuola" : key == null || key.startsWith("campo/prova") ? "prova" : Volontariato.accoglienza(day).equals("pioggia") ? "pioggia" : "estate";
				return DialogueOptions.Reply.of(Spoken.key(K + "parla." + (key != null && key.endsWith("/cuoco") ? "cuoco." + Math.floorMod(day, 3L) : kind + "." + Math.floorMod(who, 5L))));
			}
			case "pc_stazione" -> {
				if (key != null && key.startsWith("campo/prova/stazione_") && !InCorso.occupato(p)) {
					Stazione s = Stazione.valueOf(key.substring(21).toUpperCase(java.util.Locale.ROOT));
					InCorso.comincia(p, lavoro(p, s, p.getUUID().getLeastSignificantBits() ^ day), (q, city, w, vote, points) -> stazione(q, city, s, vote));
					if (InCorso.di(p).fogli() != null) {
						Pagine.mostra(p, "quesito:");
					}
				}
				return new DialogueOptions.Reply(null, true);
			}
			default -> {
				return null;
			}
		}
	}

	// ------------------------------------------------------------------ what one does

	private static Lavoro lavoro(ServerPlayer p, Stazione s, long seed) {
		return switch (s) {
			case RADIO -> new Lavoro.Fogli(p, p.getX(), p.getZ(), Serie.RADIO, seed);
			case POMPA -> new Lavoro.Fogli(p, p.getX(), p.getZ(), Serie.POMPA, seed);
			case TENDA -> new Lavoro.Ritmo(p, p.getX(), p.getZ(), new int[] {46, 42, 38, 36, 34, 32, 30, 30}, "tenda");
			case SACCHI -> new Lavoro.Ritmo(p, p.getX(), p.getZ(), new int[] {40, 34, 30, 28, 26, 26, 24, 24, 22, 22}, "sacchi");
			case APPELLO -> new Lavoro.Fogli(p, p.getX(), p.getZ(), Serie.APPELLO, seed);
		};
	}

	private static void stazione(ServerPlayer p, ServerLevel city, Stazione s, int vote) {
		if (vote == 0) {
			dice(p, ChatFormatting.YELLOW, "stazione.rifare");
			return;
		}
		long day = giorno(p);
		Volontariato then = di(p).passa(s, day);
		salva(p, then);
		dice(p, ChatFormatting.GREEN, "stazione.fatta", PaginaVolontari.t("stazione." + s.id()));
		if (then.tutte(day)) {
			city.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1f);
			Civili.dai(p, "attestato_protezione_civile");
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 4));
			sms(p, "prova");
		}
	}

	/** A button of one of the sheets. */
	private static void ordina(ServerPlayer p, String action) {
		Volontariato v = di(p);
		Enti.Ente e = Enti.di(BASE);
		long day = giorno(p), seed = p.getUUID().getLeastSignificantBits() ^ day * 7919L + v.turni();
		if (action.equals("basta")) {
			InCorso.basta(p, true);
		} else if (action.startsWith("ass_")) {
			salva(p, v.iscrive(action.substring(4)));
			sms(p, "iscritto", PaginaVolontari.nome(action.substring(4)));
		} else if (action.equals("lascia")) {
			InCorso.basta(p, false);
			salva(p, v.lascia());
		} else if (action.equals("dove_prova") || action.equals("dove_campo")) {
			CampoMobile c = action.equals("dove_prova") ? prova() : accoglienza();
			Pagine.portami(p, PaginaVolontari.t(action.equals("dove_prova") ? "prova.titolo" : "campo.titolo"), c.x(0, 12), c.z(0, 12));
		} else if (!InCorso.occupato(p) && action.startsWith("corso_") && v.iscritto()) {
			Corso c = Corso.valueOf(action.substring(6).toUpperCase(java.util.Locale.ROOT));
			InCorso.comincia(p, lavoro(p, Stazione.valueOf(c.name()), seed), (q, city, w, vote, points) -> corso(q, city, c, vote));
			InCorso.apri(p);
		} else if (!InCorso.occupato(p) && action.startsWith("turno_") && v.puoUscire(day)) {
			switch (Turno.valueOf(action.substring(6).toUpperCase(java.util.Locale.ROOT))) {
				case MAGAZZINO -> {
					InCorso.comincia(p, new Lavoro.Fogli(p, e.x(), e.z(), Serie.MAGAZZINO, seed), (q, city, w, vote, points) -> fatto(q, vote, 0));
					InCorso.apri(p);
				}
				case VIGILANZA -> esce(p, e, seed);
				case ALLUVIONE -> {
					Allagamenti.Pozza near = pozza(p, day);
					if (near == null) {
						dice(p, ChatFormatting.GRAY, "asciutto");
					} else {
						Pagine.portami(p, PaginaVolontari.t("allagata"), near.x(), near.z());
						dice(p, ChatFormatting.GRAY, "allagata.vai");
						Pagine.chiudi(p);
						p.closeContainer();
					}
				}
			}
		} else if (!InCorso.occupato(p) && action.startsWith("campo_") && v.oggi() != day && !Volontariato.accoglienza(day).isEmpty()) {
			CampoMobile c = accoglienza();
			Lavoro w = switch (action) {
				case "campo_tenda" -> new Lavoro.Ritmo(p, c.x, c.z, new int[] {46, 42, 38, 36, 34, 32, 30, 30}, "tenda");
				case "campo_mensa" -> new Lavoro.Ritmo(p, c.x, c.z, new int[] {52, 34, 46, 28, 38, 30}, "mensa");
				default -> new Lavoro.Fogli(p, c.x, c.z, Serie.MAGAZZINO, seed);
			};
			InCorso.comincia(p, w, (q, city, done, vote, points) -> aiutato(q, vote));
			InCorso.apri(p);
		}
	}

	/** The nearest street with water in it, within a mile of the yard or of whoever asks. */
	private static Allagamenti.Pozza pozza(ServerPlayer p, long day) {
		Allagamenti.Pozza best = null;
		for (int dx = -8; dx <= 8; dx++) {
			for (int dz = -8; dz <= 8; dz++) {
				Allagamenti.Pozza a = Allagamenti.oggi(p.getX() + dx * Allagamenti.LATO, p.getZ() + dz * Allagamenti.LATO, day);
				if (a != null && (best == null || Math.hypot(a.x() - p.getX(), a.z() - p.getZ()) < Math.hypot(best.x() - p.getX(), best.z() - p.getZ()))) {
					best = a;
				}
			}
		}
		return best;
	}

	private static void corso(ServerPlayer p, ServerLevel city, Corso c, int vote) {
		if (vote == 0) {
			dice(p, ChatFormatting.YELLOW, "stazione.rifare");
			return;
		}
		Volontariato was = di(p), then = was.supera(c);
		salva(p, then);
		dice(p, ChatFormatting.GREEN, "corso.passato", PaginaVolontari.t("corso." + c.id()));
		if (then.abilitato() && !was.abilitato()) {
			city.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1f);
			Civili.dai(p, "giacca_protezione");
			Civili.dai(p, "pantaloni_protezione");
			dice(p, ChatFormatting.GOLD, "abilitato");
			Ferme.mamma(p, "pc");
		}
	}

	/** The pick-up is by the kerb, three heights to go to. */
	private static void esce(ServerPlayer p, Enti.Ente e, long seed) {
		if (!(p.level() instanceof ServerLevel city) || !Autoscuola.licensed(p, VehicleType.UTILITARIA)) {
			return;
		}
		VehicleEntity v = VehiclesFeature.type(VehicleType.FUORISTRADA).create(city, EntitySpawnReason.EVENT);
		if (v == null) {
			return;
		}
		double x = e.x(5, 5) + 0.5, z = e.z(5, 5) + 0.5;
		float yaw = (e.way() * 90 + 180) % 360;
		v.setColor(0);
		v.snapTo(x, CityTerrain.surfaceY(city, x, z), z, yaw, 0f);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
		VehiclesFeature.affida(v, p.getUUID());
		if (!city.addFreshEntity(v)) {
			return;
		}
		FUORI.put(p.getUUID(), v.getUUID());
		List<int[]> all = Volontariato.regole().vedette(), three = List.of(all.get(0), all.get(1), all.get((seed & 1) == 0 ? 2 : 3));
		InCorso.comincia(p, new Fuori.Vedette(p, e.x(), e.z(), seed, three) {
			@Override
			void finisce(ServerLevel level) {
				UUID truck = FUORI.remove(chi.getUUID());
				if (truck != null) {
					RIENTRO.put(truck, level.getGameTime() + 12_000);
				}
			}
		}, (q, level, w, vote, points) -> fatto(q, vote, Volontariato.regole().rimborso()));
		Pagine.chiudi(p);
		p.closeContainer();
	}

	/** A turn is over. */
	private static void fatto(ServerPlayer p, int vote, long refund) {
		Volontariato v = di(p), then = v.smonta(giorno(p));
		if (then == v) {
			return;
		}
		salva(p, then);
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, vote == 2 ? 2 : 1));
		dice(p, ChatFormatting.GREEN, "turno.fatto." + vote);
		if (refund > 0) {
			EconomyService.earn(p, refund, true, "trapani_mafia.ledger.rimborso_volontari", "Protezione civile");
			dice(p, ChatFormatting.GRAY, "rimborso", Money.format(refund));
		}
	}

	/** Help given in a camp, or where the water has come: a turn for who is a volunteer, thanks for everybody. */
	static void aiutato(ServerPlayer p, int vote) {
		if (di(p).puoUscire(giorno(p))) {
			fatto(p, vote, 0);
		} else {
			salva(p, new Volontariato(di(p).associazione(), di(p).corsi(), di(p).turni(), giorno(p), di(p).stazioni(), di(p).prova(), di(p).prove()));
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			dice(p, ChatFormatting.GREEN, "aiuto.grazie");
		}
	}

	// ------------------------------------------------------------------ what comes by itself

	private static final Oggi AVVISO = new Oggi("pc_avviso");

	/** Every five seconds: who is a volunteer is told of the exercise the evening before, and called when the rain is bad. */
	static void giornata(MinecraftServer server) {
		if (!Sistema.SERVIZIO_CIVILE.acceso()) {
			return;
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			long day = giorno(p);
			double hour = ora(p);
			if (!di(p).iscritto() || AVVISO.getOrDefault(p.getUUID(), -1L) == day) {
				continue;
			}
			if (Volontariato.esercitazione(day + 1) && hour >= 18) {
				AVVISO.put(p.getUUID(), day);
				sms(p, "domani", Agenda.data(day + 1));
				Agenda.segna(p, day + 1, Volontariato.regole().provaDalle(), K + "agenda.prova");
			} else if (di(p).abilitato() && di(p).oggi() != day && acqua(day, hour) && hour >= 7) {
				AVVISO.put(p.getUUID(), day);
				sms(p, "acqua");
			}
		}
	}
}
