package it.trapanimafia.realestate.palazzo;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.abitare.Abitare;
import it.trapanimafia.realestate.abitare.Condominio;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The building seen from the stairs (phase 21): who manages it, when it is a player; what is said of them from floor to floor; a morning in the doorman's lodge. The rules are pure, beside. Server thread. */
public final class Palazzi implements DialogueOptions.Provider {
	static final String K = "trapani_mafia.palazzo.";
	private static final DelMondo<Map<String, Gestione>> GESTIONI = new DelMondo<>("gestioni_palazzo", Codec.unboundedMap(Codec.STRING, Gestione.CODEC), Map.of());
	private static final DelMondo<Map<String, List<Voci.Voce>>> VOCI = new DelMondo<>("voci_palazzo", Codec.unboundedMap(Codec.STRING, Voci.Voce.CODEC.listOf()), Map.of());
	private static final DelMondo<Map<String, Long>> TURNI = new DelMondo<>("portineria", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());

	private Palazzi() {
	}

	public static void register() {
		DialogueOptions.register(new Palazzi());
		Pagine.register("palazzo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Ownership o = mia(p, about);
				Gestione g = o == null ? null : gestione(p.level().getServer(), about);
				return g == null || !g.chi().equals(p.getUUID().toString()) ? null : scheda(g, o.label(), giorno(p.level().getServer()), EconomyService.wallet(p).total());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Palazzi.tasto(p, about, action);
			}
		});
		Riparo.server(server -> {
			if (server.getTickCount() % 80 == 57) {
				passa(server);
			}
		});
	}

	private static long giorno(MinecraftServer server) {
		return CityCalendar.day(server.overworld().getOverworldClockTime());
	}

	private static Ownership mia(ServerPlayer p, String key) {
		Ownership o = RealEstateService.proprieta(p.level().getServer(), key);
		return o != null && o.ownedBy(p.getUUID()) && RealEstateService.casa(o) ? o : null;
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String what, Object... args) {
		p.sendSystemMessage(Component.translatable(K + what, args).withStyle(colour));
	}

	// ------------------------------------------------------------------ who manages it

	/** How the building of a home is managed by a player, or null when nobody of them does. */
	public static Gestione gestione(MinecraftServer server, String key) {
		return GESTIONI.di(server).get(Condominio.palazzo(key));
	}

	private static void salva(MinecraftServer server, String key, Gestione g) {
		Map<String, Gestione> all = new HashMap<>(GESTIONI.di(server));
		if (g == null) {
			all.remove(Condominio.palazzo(key));
		} else {
			all.put(Condominio.palazzo(key), g);
		}
		GESTIONI.salva(server, Map.copyOf(all));
	}

	/** Whether a player may stand for manager: a home of their own there, a building large enough, nobody of the players who does it already. */
	public static boolean puoCandidarsi(MinecraftServer server, String key, int units, int esteem) {
		return units >= Gestione.DA && esteem >= 45 && gestione(server, key) == null;
	}

	/** Stands for manager at the meeting: the owners vote as for any other point. */
	public static void candida(ServerPlayer p, String key, int units, int mine, int esteem) {
		MinecraftServer server = p.level().getServer();
		if (!puoCandidarsi(server, key, units, esteem)) {
			return;
		}
		long day = giorno(server);
		Condominio.Esito e = Condominio.vota(Condominio.altri(key, mine, units, day), mine, 1, Math.min(100, esteem + 20), Condominio.Punto.PULIZIA);
		if (!e.passa()) {
			dice(p, ChatFormatting.GOLD, "candidatura_no", e.si(), e.no());
			return;
		}
		salva(server, key, Gestione.nuova(p.getUUID().toString(), p.getName().getString(), units, day));
		voce(server, key, Voci.Fatto.AMMINISTRATORE);
		dice(p, ChatFormatting.GREEN, "candidatura_si", e.si(), e.no());
		Pagine.apri(p, "palazzo:" + key);
	}

	private static Component t(String what, Object... args) {
		return Component.translatable(K + what, args);
	}

	/** The desk of the manager: the fund, the invoices, who is behind. */
	static Pagina scheda(Gestione g, String label, long day, long own) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo")).testo(Component.literal(label)).piccolo(t("senza_corso"));
		w.dato(t("fondo"), Component.literal(Money.format(g.fondo())));
		w.dato(t("fiducia"), t(g.fiducia() >= 70 ? "fiducia.alta" : g.fiducia() >= 42 ? "fiducia.media" : "fiducia.bassa"));
		w.riga().titolo(t("fatture"));
		if (g.spese().isEmpty()) {
			w.buono(t("fatture_nessuna"));
		}
		for (int k = 0; k < g.spese().size(); k++) {
			Gestione.Spesa s = g.spese().get(k);
			Component what = t("spesa." + s.che().key());
			if (s.scade() < day) {
				w.male(t("fattura_scaduta", what));
			}
			if (s.cents() <= g.fondo()) {
				w.tasto(t("tasto.paga", what, Money.format(s.cents())), "palazzo:paga:" + k);
			} else {
				w.avviso(t("fattura_scoperta", what, Money.format(s.cents())));
				if (own >= s.cents() - g.fondo()) {
					w.tasto(t("tasto.anticipa", Money.format(s.cents() - g.fondo())), "palazzo:anticipa:" + k);
				}
			}
		}
		w.riga().titolo(t("morosi"));
		if (g.morosi().isEmpty()) {
			w.buono(t("morosi_nessuno"));
		}
		for (int k = 0; k < g.morosi().size(); k++) {
			Gestione.Moroso m = g.morosi().get(k);
			w.male(t("moroso", m.interno(), Money.format(m.deve())));
			boolean asked = false;
			for (Gestione.Avviso a : Gestione.Avviso.values()) {
				if (g.puo(k, a, day)) {
					w.tasto(a.costo == 0 ? t("tasto." + a.key()) : t("tasto." + a.key(), Money.format(a.costo)), "palazzo:sollecita:" + k + ":" + a.name());
					asked = true;
				}
			}
			if (!asked) {
				w.piccolo(t("moroso_domani"));
			}
		}
		w.riga().piccolo(t("rendiconto", Money.format(Gestione.COMPENSO * g.unita())));
		return w.tasto(t("tasto.lascia"), "palazzo:lascia").tasto(Component.translatable("trapani_mafia.abitare.tasto.torna"), "palazzo:torna").pagina("palazzo");
	}

	private static void tasto(ServerPlayer p, String key, String action) {
		MinecraftServer server = p.level().getServer();
		Gestione g = gestione(server, key);
		if (action.equals("torna")) {
			Pagine.apri(p, "casa:" + key);
			return;
		}
		if (g == null || mia(p, key) == null || !g.chi().equals(p.getUUID().toString())) {
			return;
		}
		String[] w = action.split(":");
		int n = w.length > 1 && w[1].matches("\\d") ? Integer.parseInt(w[1]) : -1;
		switch (w[0]) {
			case "paga" -> g = g.paga(n);
			case "anticipa" -> {
				if (n < 0 || n >= g.spese().size()) {
					return;
				}
				long more = g.spese().get(n).cents() - g.fondo();
				if (more <= 0 || !EconomyService.pay(p, more, "trapani_mafia.ledger.condominio_anticipo", p.getName().getString())) {
					return;
				}
				g = g.anticipa(more).paga(n);
			}
			case "sollecita" -> {
				for (Gestione.Avviso a : Gestione.Avviso.values()) {
					if (w.length > 2 && a.name().equals(w[2])) {
						Gestione.Passo step = g.sollecita(Condominio.palazzo(key), n, a, giorno(server));
						g = step.gestione();
						step.fatti().forEach(f -> dice(p, f.che().startsWith("paga") ? ChatFormatting.GREEN : ChatFormatting.GOLD, f.che(), f.pezzi().get(0), Money.format((Long) f.pezzi().get(1))));
					}
				}
			}
			case "lascia" -> {
				g = null;
				dice(p, ChatFormatting.GRAY, "lasciato");
			}
			default -> {
				return;
			}
		}
		p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1);
		salva(server, key, g);
		if (g == null) {
			Pagine.apri(p, "casa:" + key);
		}
	}

	// ------------------------------------------------------------------ what is said on the stairs

	/** Something new to talk about in the building of a home. */
	public static void voce(MinecraftServer server, String key, Voci.Fatto what) {
		Map<String, List<Voci.Voce>> all = new HashMap<>(VOCI.di(server));
		all.put(key, Voci.aggiunge(all.getOrDefault(key, List.of()), what, giorno(server)));
		VOCI.salva(server, Map.copyOf(all));
	}

	/** The home of a player behind the same front door as somebody, with something that is said about it; null when there is none. */
	private static Map.Entry<String, Voci.Voce> sentita(ServerPlayer p, Resident r) {
		MinecraftServer server = p.level().getServer();
		for (Map.Entry<String, Ownership> h : RealEstateService.holdings(server, p.getUUID())) {
			Ownership o = h.getValue();
			if (RealEstateService.casa(o) && Math.abs(r.home().doorX() - o.x()) + Math.abs(r.home().doorZ() - o.z()) <= 3) {
				Voci.Voce v = Voci.racconta(VOCI.di(server).getOrDefault(h.getKey(), List.of()), r.id().getLeastSignificantBits(), giorno(server));
				if (v != null) {
					return Map.entry(h.getKey(), v);
				}
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		var heard = r.identity().age() >= 10 ? sentita(p, r) : null;
		if (heard != null) {
			out.add(new DialogueOptions.Option("palazzo_voce", t("opzione.voce"), 36));
			out.add(new DialogueOptions.Option("palazzo_smentita", t(heard.getValue().che().male ? "opzione.smentita" : "opzione.grazie"), 35));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("palazzo_voce") && !id.equals("palazzo_smentita")) {
			return null;
		}
		MinecraftServer server = p.level().getServer();
		var heard = sentita(p, r);
		if (heard == null) {
			return null;
		}
		String text;
		if (id.equals("palazzo_voce")) {
			text = K + "voce." + heard.getValue().che().key() + "." + Voci.versione(heard.getValue(), r.id().getLeastSignificantBits(), giorno(server));
		} else {
			Map<String, List<Voci.Voce>> all = new HashMap<>(VOCI.di(server));
			all.put(heard.getKey(), Voci.smentisce(all.getOrDefault(heard.getKey(), List.of()), heard.getValue()));
			VOCI.salva(server, Map.copyOf(all));
			Abitare.stima(server, heard.getKey(), 2);
			text = K + (heard.getValue().che().male ? "smentita." : "grazie.") + r.identity().index() % 2;
		}
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, text), ModLang.text(ModLang.ITALIAN, text), ModLang.text(ModLang.ENGLISH, text), "palazzo"));
	}

	// ------------------------------------------------------------------ the doorman's lodge

	/** Whether a player may take the doorman's place this morning. */
	public static boolean puoStareInPortineria(MinecraftServer server, UUID who, String key, double hour) {
		return hour >= 8 && hour < 13 && CityCalendar.weekday(giorno(server)) < 6 && TURNI.di(server).getOrDefault(who.toString(), -1L) < giorno(server);
	}

	public static void portineria(ServerPlayer p, String key) {
		MinecraftServer server = p.level().getServer();
		if (!puoStareInPortineria(server, p.getUUID(), key, CityCalendar.hour(server.overworld().getOverworldClockTime()))) {
			return;
		}
		Map<String, Long> all = new HashMap<>(TURNI.di(server));
		all.put(p.getUUID().toString(), giorno(server));
		TURNI.salva(server, Map.copyOf(all));
		caso(p, key, Portineria.mattina(Condominio.palazzo(key), giorno(server)), 0, 0);
	}

	private static void caso(ServerPlayer p, String key, List<Portineria.Caso> all, int n, int right) {
		String k = "trapani_mafia.portineria.";
		if (n >= all.size()) {
			long pay = Portineria.paga(right);
			EconomyService.earn(p, pay, true, "trapani_mafia.ledger.portineria", p.getName().getString());
			Abitare.stima(p.level().getServer(), key, right >= 4 ? 3 : right >= 2 ? 1 : -2);
			p.sendSystemMessage(Component.translatable(k + (right >= 4 ? "fine_bene" : right >= 2 ? "fine_cosi" : "fine_male"), right, all.size(), Money.format(pay)).withStyle(right >= 4 ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
			return;
		}
		Portineria.Caso c = all.get(n);
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int a = 0; a < 3; a++) {
			int answer = a;
			options.add(new Scelte.Opzione(Component.translatable(k + c.key() + "." + a), q -> {
				boolean good = answer == c.giusta;
				q.sendSystemMessage(Component.translatable(k + c.key() + ".esito." + answer).withStyle(good ? ChatFormatting.GREEN : ChatFormatting.GOLD));
				q.level().playSound(null, q.blockPosition(), good ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6f, 1);
				caso(q, key, all, n + 1, right + (good ? 1 : 0));
			}));
		}
		options.add(Scelte.Opzione.basta(q -> caso(q, key, all, all.size(), right)));
		Scelte.chiedi(p, Component.translatable(k + "titolo", n + 1, all.size()), Component.translatable(k + c.key()), options);
	}

	// ------------------------------------------------------------------ the days

	private static void passa(MinecraftServer server) {
		long day = giorno(server);
		if (CityCalendar.hour(server.overworld().getOverworldClockTime()) < 8 || TrapaniWorld.level(server) == null) {
			return;
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			for (Map.Entry<String, Ownership> h : RealEstateService.holdings(server, p.getUUID())) {
				if (!RealEstateService.casa(h.getValue())) {
					continue;
				}
				String key = h.getKey();
				Gestione g = gestione(server, key);
				if (g != null && g.chi().equals(p.getUUID().toString()) && g.ultimo() < day) {
					Gestione.Passo step = g.fino(Condominio.palazzo(key), day, d -> Condominio.assemblea(key, d - 1));
					salva(server, key, step.gestione());
					int told = 0;
					for (Gestione.Fatto f : step.fatti()) {
						if (f.che().equals("confermato") && (Long) f.pezzi().getFirst() > 0) {
							EconomyService.earn(p, (Long) f.pezzi().getFirst(), true, "trapani_mafia.ledger.condominio_compenso", h.getValue().label());
						}
						if (told++ < 5) {
							Object[] pieces = f.pezzi().stream().map(q -> q instanceof Long c ? Money.format(c) : q instanceof String s ? t("spesa." + s) : q).toArray();
							PhoneService.notify(p, t("mittente"), "amministratore", t("sms." + f.che(), pieces));
						}
					}
				}
			}
		}
		// what has grown too much on the stairs costs something, once
		Map<String, List<Voci.Voce>> all = VOCI.di(server);
		Map<String, Long> done = TURNI.di(server);
		if (!all.isEmpty() && done.getOrDefault("voci", -1L) < day) {
			all.forEach((key, voices) -> {
				int harm = Voci.danno(voices, day);
				if (harm > 0) {
					Abitare.stima(server, key, -harm);
				}
			});
			Map<String, Long> next = new HashMap<>(done);
			next.put("voci", day);
			TURNI.salva(server, Map.copyOf(next));
		}
	}

	/** Forgets a home that is of the player no more. */
	public static void lascia(MinecraftServer server, String key) {
		Gestione g = gestione(server, key);
		if (g != null) {
			salva(server, key, null);
		}
		Map<String, List<Voci.Voce>> all = new HashMap<>(VOCI.di(server));
		if (all.remove(key) != null) {
			VOCI.salva(server, Map.copyOf(all));
		}
	}
}
