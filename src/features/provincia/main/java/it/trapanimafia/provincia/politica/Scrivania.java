package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Opere;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.pompieri.Presidi;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The desk of the mayor in a player's hands, and the petitions of everybody (phase 24 [PE-22 to PE-36]). Server thread. */
public final class Scrivania implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.mandato.";
	/** Which sheet each has before them, and the part of the budget they are moving. */
	private static final Map<UUID, String> FOGLIO = new HashMap<>();
	private static final Map<UUID, Integer> PRESA = new HashMap<>();
	/** Who has been asked to sign a petition, "player/resident"; the last letter each mayor has been told of, by comune. */
	private static final Set<String> CHIESTI = new HashSet<>();
	private static final Map<String, Long> AVVISATI = new HashMap<>();

	private Scrivania() {
	}

	public static void register() {
		DialogueOptions.register(new Scrivania());
		Pagine.register("mandato", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				StatoProvincia s = ProvinciaServer.today(p.level().getServer());
				return !mio(s, about, p) ? null : PaginaMandato.di(s, Comuni.of(about), FOGLIO.getOrDefault(p.getUUID(), "scrivania"), PRESA.getOrDefault(p.getUUID(), -1), giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (mio(ProvinciaServer.today(p.level().getServer()), about, p)) {
					Scrivania.tasto(p, Comuni.of(about), action.split(":"));
				}
			}
		});
		Pagine.register("albo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				StatoProvincia s = ProvinciaServer.today(p.level().getServer());
				return !Comuni.IDS.contains(about) || s.paesi.get(about).giocatore == null ? null : PaginaMandato.albo(s, Comuni.of(about), giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Pagine.apri(p, "politica:" + about);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			FOGLIO.clear();
			PRESA.clear();
			CHIESTI.clear();
			AVVISATI.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 131 && ProvinciaServer.seen != null) {
				posta(server);
			}
		});
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static boolean mio(StatoProvincia s, String comune, ServerPlayer p) {
		Corsa k = Comuni.IDS.contains(comune) ? s.paesi.get(comune).giocatore : null;
		return k != null && k.chi.equals(p.getUUID().toString());
	}

	/** A letter has come: the mayor is told, once. */
	private static void posta(MinecraftServer server) {
		for (Map.Entry<String, StatoProvincia.Paese> e : ProvinciaServer.seen.paesi.entrySet()) {
			Corsa k = e.getValue().giocatore;
			if (k == null || k.governo == null || k.governo.lettera < 0 || AVVISATI.getOrDefault(e.getKey(), Long.MIN_VALUE) == k.governo.posta) {
				continue;
			}
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(k.chi));
			if (p != null) {
				AVVISATI.put(e.getKey(), k.governo.posta);
				PhoneService.notify(p, Component.translatable(K + "segreteria"), "segreteria", Component.translatable(K + "sms", Component.translatable(K + "lettera.oggetto." + k.governo.lettera)));
			}
		}
	}

	private static void tasto(ServerPlayer p, Comuni.Profilo c, String[] w) {
		MinecraftServer server = p.level().getServer();
		StatoProvincia s = ProvinciaServer.today(server);
		StatoProvincia.Paese town = s.paesi.get(c.id());
		Governo g = town.giocatore.governo;
		long day = giorno(p);
		String arg = w.length > 1 ? w[1] : "";
		switch (w[0]) {
			case "partecipa" -> {
				Pagine.apri(p, "partecipa:" + c.id());
				return;
			}
			case "foglio" -> {
				if (PaginaMandato.FOGLI.contains(arg)) {
					FOGLIO.put(p.getUUID(), arg);
					PRESA.remove(p.getUUID());
				}
				return;
			}
			case "lettera" -> {
				int letter = g.lettera;
				Governo.Effetto e = arg.length() == 1 ? g.risponde(arg.charAt(0) - '0') : null;
				if (e != null) {
					if (e.dove() != null) {
						s.muovi(c.id(), e.dove(), e.quanto());
					}
					town.consenso = Math.clamp(town.consenso + e.gente(), 5, 95);
					g.atto(day, "lettera", String.valueOf(letter));
					dice(p, e.gente() >= 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD, "eco." + letter + "." + arg);
					FOGLIO.put(p.getUUID(), "scrivania");
				}
			}
			case "assessore" -> {
				int which = arg.length() == 1 ? arg.charAt(0) - '0' : -1;
				if (which >= 0 && which < g.giunta.length && w.length > 2) {
					int who = w[2].length() == 1 && Character.isDigit(w[2].charAt(0)) ? w[2].charAt(0) - '0' : -1;
					if (who < 0 && g.giunta[which] >= 0) { // who is sent away has friends in the council
						town.consenso = Math.max(5, town.consenso - 1);
					}
					g.giunta[which] = who < 3 ? who : -1;
					if (who >= 0 && who < 3) {
						g.atto(day, "nomina", Governo.candidati(c, town.mandato, Problema.values()[which]).get(who).nome());
					}
				}
			}
			case "parte" -> {
				int k = arg.length() == 1 ? arg.charAt(0) - '0' : -1;
				Integer from = PRESA.remove(p.getUUID());
				if (from == null) {
					if (k >= 0 && k < Governo.VOCI && g.proposta[k] > 0) {
						PRESA.put(p.getUUID(), k);
					}
				} else {
					g.sposta(from, k);
				}
			}
			case "ordinanza" -> {
				for (Governo.Ordinanza o : Governo.Ordinanza.values()) {
					if (o.key().equals(arg) && !g.ordinanze.containsKey(o.name()) && g.ordinanze.size() < Governo.INSIEME) {
						g.ordinanze.put(o.name(), day + Governo.ORDINANZA);
						g.atto(day, "ordinanza", o.key());
						p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
					}
				}
			}
			case "busta" -> {
				int k = arg.length() == 1 ? arg.charAt(0) - '0' : -1;
				if (town.opera.fase == Opere.Fase.GARA && g.busta < 0 && k >= 0 && k < 3) {
					List<Governo.Busta> all = Governo.buste(c, town.opera);
					g.assegna(k, all, day);
					if (k == Governo.consigliata(all)) { // the worst of the three has won, and somebody had said so
						g.ombre += 2;
						dice(p, ChatFormatting.RED, "gara.male");
					} else {
						dice(p, ChatFormatting.GREEN, "gara.fatta", k + 1);
					}
					FOGLIO.put(p.getUUID(), "scrivania");
				}
			}
			case "presidio" -> {
				if (Presidi.perche(s, c.id(), g.cassa, day) != null) {
					return;
				}
				Presidi.Stato what = Presidi.chiede(s, c.id());
				g.cassa -= Presidi.costo(what);
				Presidi.domanda(s, c.id(), day);
				g.atto(day, "presidio_chiesto", what.id());
				dice(p, ChatFormatting.GREEN, "soccorso.partita", Presidi.RISPOSTA);
			}
			case "dimissioni" -> {
				s.nota(day, c.id(), "dimissioni", town.giocatore.nome);
				town.giocatore = null;
				town.commissariato = true;
			}
			default -> {
				return;
			}
		}
		ProvinciaServer.save(server);
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	// ------------------------------------------------------------------ the petitions, the opposition

	/** A button of the sheet of the elections that is of everybody. @return whether it was one of these */
	static boolean cittadino(ServerPlayer p, StatoProvincia s, Comuni.Profilo c, String[] w, long day) {
		StatoProvincia.Paese town = s.paesi.get(c.id());
		if (w[0].equals("albo")) {
			Pagine.apri(p, "albo:" + c.id());
			return true;
		}
		if (w[0].equals("petizione") && town.petizione == null && w.length > 1) {
			for (Problema q : Problema.values()) {
				if (PaginaPolitica.key(q).equals(w[1])) {
					town.petizione = Petizione.nuova(p.getUUID().toString(), p.getGameProfile().name(), q, day);
					dice(p, ChatFormatting.GREEN, "petizione.via", Petizione.FIRME);
				}
			}
			return true;
		}
		if (w[0].equals("interrogazione") && consigliere(town, p.getUUID().toString()) && day >= town.interrogazione + 7) { // the opposition asks: what is asked aloud is done sooner
			Problema worst = s.guaio(c.id()) != null ? s.guaio(c.id()) : Problema.STRADE;
			town.interrogazione = day;
			s.muovi(c.id(), worst, 1.5);
			town.consenso = Math.max(5, town.consenso - 1);
			s.nota(day, c.id(), "interrogazione", p.getGameProfile().name(), PaginaPolitica.key(worst));
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			return true;
		}
		return false;
	}

	/** Whether somebody sits in the council without governing. */
	static boolean consigliere(StatoProvincia.Paese town, String who) {
		return (town.insediate.stream().anyMatch(k -> k.chi.equals(who)) || town.eletti.stream().anyMatch(a -> a.chi.equals(who))) && (town.giocatore == null || !town.giocatore.chi.equals(who)) && !town.commissariato;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Comuni.Profilo c = r.identity().age() < 16 || ProvinciaServer.seen == null ? null : Politica.comune(r);
		Petizione q = c == null ? null : ProvinciaServer.seen.paesi.get(c.id()).petizione;
		if (q != null && !q.pronta() && q.chi.equals(p.getUUID().toString()) && !CHIESTI.contains(p.getUUID() + "/" + r.id())) {
			out.add(new DialogueOptions.Option("petizione_firma", Component.translatable(K + "opzione.petizione", Component.translatable(PaginaPolitica.K + "promessa." + PaginaPolitica.key(q.per))), 25));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("petizione_firma")) {
			return null;
		}
		Comuni.Profilo c = Politica.comune(r);
		StatoProvincia s = ProvinciaServer.today(p.level().getServer());
		Petizione q = c == null ? null : s.paesi.get(c.id()).petizione;
		if (q == null || !CHIESTI.add(p.getUUID() + "/" + r.id())) {
			return null;
		}
		// the worse it is, the more sign
		boolean signs = Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ q.giorno), 100L) < 95 - s.paesi.get(c.id()).indice(q.per) * 0.6;
		if (signs) {
			q.firme++;
			p.sendOverlayMessage(Component.translatable(K + "petizione.firme", q.firme, Petizione.FIRME));
			ProvinciaServer.save(p.level().getServer());
		}
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, signs ? "politica_firma_si" : "politica_firma_no", null).orElse(null));
	}
}
