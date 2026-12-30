package it.trapanimafia.civic.edilizia;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The builder (phase 19 [UL-38]): who has given a hand on a scaffold may take on a front of their own. The foreman has three condominiums that wait; one asks the Comune for the pavement, for so many days and with so many men; the morning after, the
 * permit is there and the scaffold goes up on that very building, with the masons of the town on it. The rain stops the work, not the bill. At the end the condominium pays. {@link Appalto} has the sums.
 */
public final class ImpresaEdile implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.edile.";
	/** The hour the office answers, and the one the day of work is counted at. */
	static final double SPORTELLO = 9, SERA = 17;
	/** What one has chosen on the page so far: which building, how many days, how many men. */
	private static final Map<UUID, int[]> SCELTE = new HashMap<>();

	record Stato(Map<String, Appalto> aperti, long contato) {
		static final Stato VUOTO = new Stato(Map.of(), Long.MIN_VALUE);
		static final Codec<Stato> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Codec.STRING, Appalto.CODEC).fieldOf("aperti").forGetter(Stato::aperti),
				Codec.LONG.fieldOf("contato").forGetter(Stato::contato)).apply(i, Stato::new));
	}

	private static DelMondo<Stato> stato;

	private ImpresaEdile() {
	}

	public static void register() {
		stato = new DelMondo<>("impresa_edile", Stato.CODEC, Stato.VUOTO);
		DialogueOptions.register(new ImpresaEdile());
		Pagine.register("edile", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return ImpresaEdile.pagina(p);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				ImpresaEdile.tasto(p, action);
			}
		});
		Riparo.server(server -> {
			if (server.getTickCount() % 60 == 41) {
				tick(server);
			}
		});
	}

	/** The sites of the players on a day, for the scaffolds. */
	static List<CantiereEdile.Sito> siti(long day) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || stato == null) {
			return List.of();
		}
		List<CantiereEdile.Sito> out = new ArrayList<>();
		for (Appalto a : stato.noto().aperti.values()) {
			if (!a.aperto(day)) {
				continue;
			}
			// as long as there is work it does not come down
			int days = a.finito() ? (int) (day - a.inizio()) + 1 : (int) Math.max(Appalto.previsti(a.metri(), a.uomini()), day - a.inizio() + 1 + CantiereEdile.SETTING_UP);
			CantiereEdile.Sito s = CantiereEdile.site(city.data(), city.index(), a.building(), false, a.inizio(), days);
			if (s != null) {
				out.add(s);
			}
		}
		return out;
	}

	/** Three condominiums that wait for somebody, in these days: not those with a scaffold already. */
	private static List<CantiereEdile.Sito> proposte(long day) {
		return proposte(day, Ponteggi.today(day).stream().map(CantiereEdile.Sito::building).collect(java.util.stream.Collectors.toSet()));
	}

	static List<CantiereEdile.Sito> proposte(long day, java.util.Set<Integer> busy) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return List.of();
		}
		List<Integer> all = CantiereEdile.candidates(city.data());
		long week = Math.floorDiv(day, 7L);
		all.sort(java.util.Comparator.comparingLong(b -> CityHash.mix(city.data().buildings().get(b).osmRef() * 17 + week * 6151L)));
		List<CantiereEdile.Sito> out = new ArrayList<>();
		for (int k = 0; k < all.size() && out.size() < 3 && k < 300; k++) {
			int b = all.get(k);
			if (busy.contains(b)) {
				continue;
			}
			CantiereEdile.Sito s = CantiereEdile.site(city.data(), city.index(), b, false, day, 10);
			if (s != null && !s.name().isBlank()) {
				out.add(s);
			}
		}
		return out;
	}

	private static int columns(CantiereEdile.Sito s) {
		return s.c1() - s.c0() + 1;
	}

	private static net.minecraft.network.chat.MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	// ------------------------------------------------------------------ the page

	private static Pagina pagina(ServerPlayer p) {
		Pagina.Penna w = new Pagina.Penna();
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		w.titolo(t("titolo"));
		Appalto mine = stato.di(p.level().getServer()).aperti.get(p.getUUID().toString());
		if (mine != null) {
			w.testo(t("mio", mine.via(), mine.metri()));
			w.dato(t("avanti"), Component.literal(Math.round(100 * mine.fatto() / Appalto.giornate(mine.metri())) + "%"));
			w.dato(t("permesso"), mine.aperto(day) ? t("giorno_di", day - mine.inizio() + 1, mine.permesso()) : t("domani"));
			w.dato(t("spese"), Component.literal(Money.format(mine.spese())));
			w.dato(t("contratto"), Component.literal(Money.format(Appalto.contratto(mine.metri()))));
			if (mine.sforati() > 0) {
				w.male(t("sforati", mine.sforati(), Money.format(Appalto.prezzi().sforamento())));
			}
			w.piccolo(t("mano"));
			return w.pagina("edile");
		}
		List<CantiereEdile.Sito> three = proposte(day);
		if (three.isEmpty()) {
			return w.testo(t("niente")).pagina("edile");
		}
		int[] c = SCELTE.computeIfAbsent(p.getUUID(), k -> new int[] {0, 1, 1});
		c[0] = Math.min(c[0], three.size() - 1);
		w.testo(t("come"));
		for (int k = 0; k < three.size(); k++) {
			CantiereEdile.Sito s = three.get(k);
			int metres = columns(s) * s.height();
			w.tasto(t(k == c[0] ? "palazzo_scelto" : "palazzo", s.name(), metres, Money.format(Appalto.contratto(metres))), "palazzo:" + k);
		}
		CantiereEdile.Sito s = three.get(c[0]);
		int metres = columns(s) * s.height(), days = Appalto.GIORNI[c[1]], men = Appalto.SQUADRE[c[2]];
		w.riga();
		w.tasto(t("giorni", days, Money.format(Appalto.canone(columns(s), days))), "giorni");
		w.tasto(t("uomini", men, Money.format(men * Appalto.prezzi().operaio())), "uomini");
		int needed = Appalto.previsti(metres, men);
		(needed > days ? w.male(t("previsti", needed)) : w.buono(t("previsti", needed))).piccolo(t("pioggia"));
		long now = Appalto.canone(columns(s), days) + Appalto.materiali(metres);
		w.dato(t("subito"), Component.literal(Money.format(now)));
		w.tasto(t("firma"), "firma");
		return w.pagina("edile");
	}

	private static void tasto(ServerPlayer p, String action) {
		int[] c = SCELTE.computeIfAbsent(p.getUUID(), k -> new int[] {0, 1, 1});
		if (action.startsWith("palazzo:")) {
			c[0] = Math.clamp(Integer.parseInt(action.substring(8)), 0, 2);
		} else if (action.equals("giorni")) {
			c[1] = (c[1] + 1) % Appalto.GIORNI.length;
		} else if (action.equals("uomini")) {
			c[2] = (c[2] + 1) % Appalto.SQUADRE.length;
		} else if (action.equals("firma")) {
			firma(p, c);
		}
	}

	private static void firma(ServerPlayer p, int[] c) {
		MinecraftServer server = p.level().getServer();
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		List<CantiereEdile.Sito> three = proposte(day);
		Stato now = stato.di(server);
		if (now.aperti.containsKey(p.getUUID().toString()) || c[0] >= three.size()) {
			return;
		}
		CantiereEdile.Sito s = three.get(c[0]);
		int columns = columns(s), metres = columns * s.height(), days = Appalto.GIORNI[c[1]];
		long permit = Appalto.canone(columns, days), stuff = Appalto.materiali(metres);
		if (!EconomyService.pay(p, permit + stuff, "trapani_mafia.ledger.suolo_pubblico", "trapani_mafia.cantiere.impresa")) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return;
		}
		long start = day + 1;
		while (CityCalendar.weekday(start) == 6 || CityCalendar.holiday(start)) {
			start++;
		}
		Map<String, Appalto> all = new HashMap<>(now.aperti);
		all.put(p.getUUID().toString(), new Appalto(p.getUUID(), s.building(), s.name(), columns, metres, days, Appalto.SQUADRE[c[2]], day, start, 0, permit + stuff, 0));
		stato.salva(server, new Stato(Map.copyOf(all), Math.max(now.contato, day)));
		Ponteggi.forget();
		PhoneService.notify(p, t("ufficio"), "comune", t("chiesto", s.name(), days, Money.format(permit)));
	}

	// ------------------------------------------------------------------ day after day

	private static void tick(MinecraftServer server) {
		Stato now = stato.di(server);
		ServerLevel city = now.aperti.isEmpty() ? null : TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		// every day once, at five in the afternoon; the days nobody was here too
		long due = CityCalendar.hour(clock) >= SERA ? day : day - 1;
		if (now.contato >= due) {
			return;
		}
		Map<String, Appalto> all = new HashMap<>(now.aperti);
		stato.salva(server, new Stato(now.aperti, due)); // the days are counted before anybody is paid
		for (long d = Math.max(now.contato + 1, due - 60); d <= due; d++) {
			for (Map.Entry<String, Appalto> e : List.copyOf(all.entrySet())) {
				Appalto a = e.getValue();
				ServerPlayer p = server.getPlayerList().getPlayer(a.chi());
				boolean could = CantiereEdile.working(d, 10) && Tempo.di(d).pioggia() == 0;
				long wages = could && a.daFare(d) ? a.uomini() * Appalto.prezzi().operaio() : 0;
				// the men are paid in the evening: who has no money, or is not there, has nobody on the scaffold
				boolean worked = wages > 0 && p != null && EconomyService.pay(p, wages, "trapani_mafia.ledger.paga_operai", "trapani_mafia.cantiere.impresa");
				Appalto after = a.sera(d, worked);
				if (after.sforati() > a.sforati() && p != null) {
					EconomyService.pay(p, Math.min(Appalto.prezzi().sforamento(), EconomyService.wallet(p).total()), "trapani_mafia.ledger.suolo_pubblico", "trapani_mafia.controparte.polizia_municipale");
					PhoneService.notify(p, t("ufficio"), "comune", t("oltre", a.via(), Money.format(Appalto.prezzi().sforamento())));
				}
				if (after.finito() && !a.finito() && p != null) {
					PhoneService.notify(p, Component.translatable("trapani_mafia.cantiere.titolo"), "comune", t("finito", a.via()));
				}
				if (a.finito() && p != null) { // it was done yesterday: today it has come down
					all.remove(e.getKey());
					long pay = Appalto.contratto(a.metri());
					EconomyService.earn(p, pay, true, "trapani_mafia.ledger.contratto_edile", a.via());
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
					PhoneService.notify(p, Component.translatable("trapani_mafia.cantiere.titolo"), "comune", t(after.guadagno() >= 0 ? "pagato" : "pagato_male", a.via(), Money.format(pay), Money.format(Math.abs(after.guadagno()))));
					continue;
				}
				all.put(e.getKey(), after);
			}
		}
		stato.salva(server, new Stato(Map.copyOf(all), due));
		Ponteggi.forget();
		SetUps.again();
	}

	/** A shift on one's own scaffold is work done, not wages: a day of a man. */
	static boolean manoPropria(ServerPlayer p, int building) {
		MinecraftServer server = p.level().getServer();
		Stato now = stato.di(server);
		Appalto a = now.aperti.get(p.getUUID().toString());
		if (a == null || a.building() != building) {
			return false;
		}
		Map<String, Appalto> all = new HashMap<>(now.aperti);
		all.put(p.getUUID().toString(), a.lavora(1, 0));
		stato.salva(server, new Stato(Map.copyOf(all), now.contato));
		p.sendSystemMessage(t("mano_fatta").withStyle(ChatFormatting.GREEN));
		return true;
	}

	// ------------------------------------------------------------------ the foreman

	private static Spoken say(String key) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (r.activity == Activity.WORK && Ponteggi.foreman(r, day) && FactionsFeature.profile(p).flags().contains("ponteggio")) {
			boolean mine = stato.di(p.level().getServer()).aperti.containsKey(p.getUUID().toString());
			out.add(new DialogueOptions.Option("edile_apri", t(mine ? "opzione_mio" : "opzione"), 11));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("edile_apri")) {
			return null;
		}
		if (!FactionsFeature.profile(p).faction().isEmpty()) {
			return DialogueOptions.Reply.of(say(K + "dice.no")); // the anti-mafia certificate: no contract without it
		}
		it.trapanimafia.core.TrapaniScheduler.later(30, server -> {
			ServerPlayer q = server.getPlayerList().getPlayer(p.getUUID());
			if (q != null) {
				Pagine.mostra(q, "edile:");
			}
		});
		return DialogueOptions.Reply.of(say(K + "dice.si"));
	}
}
