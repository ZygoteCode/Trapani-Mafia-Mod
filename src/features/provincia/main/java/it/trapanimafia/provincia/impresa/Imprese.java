package it.trapanimafia.provincia.impresa;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.orto.Lotti;
import it.trapanimafia.provincia.orto.Ortaggio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The enterprises of who plays (phase 25 [IT-27, IT-29, IT-34 to IT-41]): one each, with its workshop beside the gardens of the town it was opened in. What one sells of one's own land goes through its books;
 * without one, only a little can be sold in a year. Server thread.
 */
public final class Imprese {
	private static final String K = PaginaImpresa.K;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("imprese", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final DelMondo<Map<String, Long>> OCCASIONALI = new DelMondo<>("vendite_occasionali", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
	private static final Gson GSON = new Gson();
	private static final Map<String, Impresa> IMPRESE = new HashMap<>();
	/** The offices that have been given back and still have to be as they were. */
	private static final DelMondo<List<String>> DA_RENDERE = new DelMondo<>("uffici_da_rendere", Codec.STRING.listOf(), List.of());
	private static final List<Ufficio> RESI = new ArrayList<>();

	private Imprese() {
	}

	public static void register() {
		SetUps.register(Imprese::intorno);
		Programme.register(Imprese::duty);
		Paesani.register(Imprese::duty);
		Usi.on(Imprese::porta, "laboratorio_*");
		Ditte.register();
		Uffici.register();
		pagine();
		Pagine.register("ditte", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaImpresa.ditte(Ditte.tutte(), about, giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Pagine.apri(p, "impresa");
			}
		});
		Pagine.register("impresa", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Impresa i = mia(chi(p));
				if (i != null && i.attiva() && i.ufficio == null) {
					Uffici.guarda(p);
				}
				return PaginaImpresa.di(i, occasionali(p), borsa(p), giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Imprese.tasto(p, action.split(":"));
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			IMPRESE.clear();
			DATI.di(server).forEach((k, v) -> IMPRESE.put(k, GSON.fromJson(v, Impresa.class)));
			IMPRESE.values().stream().filter(i -> i.ufficio != null).forEach(i -> Uffici.occupa(i.ufficio));
			RESI.clear();
			DA_RENDERE.di(server).forEach(one -> RESI.add(GSON.fromJson(one, Ufficio.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			IMPRESE.clear();
			RESI.clear();
			ALLO_SPORTELLO.clear();
			Uffici.clear();
		});
		Riparo.server(server -> {
			if (server.getTickCount() % 100 == 87 && !IMPRESE.isEmpty()) {
				vive(server);
			}
			ServerLevel city = server.getTickCount() % 40 == 27 && (!RESI.isEmpty() || !IMPRESE.isEmpty()) ? server.getLevel(TrapaniWorld.LEVEL) : null;
			if (city != null) {
				IMPRESE.values().stream().filter(i -> i.ufficio != null).forEach(i -> {
					Uffici.arreda(city, i.ufficio, i.nome);
					Uffici.caffe(city, i);
				});
				if (RESI.removeIf(u -> Uffici.rende(city, u))) {
					DA_RENDERE.salva(server, RESI.stream().map(GSON::toJson).toList());
				}
			}
		});
	}

	private static String chi(ServerPlayer p) {
		return p.getUUID().toString();
	}

	/** Whether somebody has an enterprise that is open. */
	public static boolean aperta(ServerPlayer p) {
		return aperta(chi(p));
	}

	public static boolean aperta(String who) {
		Impresa i = mia(who);
		return i != null && i.attiva();
	}

	/** Every enterprise there is. */
	static java.util.Collection<Impresa> tutte() {
		return IMPRESE.values();
	}

	/** The enterprise of somebody: their own, or the one they have a part in. */
	public static Impresa mia(String who) {
		Impresa own = IMPRESE.get(who);
		if (own != null && own.cessata < 0) {
			return own;
		}
		return IMPRESE.values().stream().filter(i -> i.attiva() && i.societa.di(who) != null).findFirst().orElse(own);
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		IMPRESE.forEach((k, i) -> all.put(k, GSON.toJson(i)));
		DATI.salva(server, Map.copyOf(all));
	}

	// ------------------------------------------------------------------ what one sells of one's own

	private static String anno(ServerPlayer p) {
		return chi(p) + "/" + giorno(p) / Impresa.ANNO;
	}

	private static long occasionali(ServerPlayer p) {
		return OCCASIONALI.di(p.level().getServer()).getOrDefault(anno(p), 0L);
	}

	/**
	 * Somebody has sold what they have grown. With an enterprise the money goes in its till and in its books; without, it goes in their pocket as long as it is little: over the line of the year the market police
	 * warns, and from then on keeps a tenth of it.
	 */
	public static void vende(ServerPlayer p, long cents, String ledger, String counterpart) {
		it.trapanimafia.provincia.vendita.Quaderni.entra(p, ledger, cents);
		Impresa i = mia(chi(p));
		MinecraftServer server = p.level().getServer();
		if (i != null && i.attiva()) {
			i.incassa(cents);
			p.sendSystemMessage(Component.translatable(K + "msg.in_cassa", Money.format(cents), i.nome).withStyle(ChatFormatting.GRAY));
			salva(server);
			return;
		}
		long before = occasionali(p), line = Forma.cents("vendite_occasionali");
		Map<String, Long> all = new HashMap<>(OCCASIONALI.di(server));
		all.keySet().removeIf(k -> k.startsWith(chi(p)) && !k.equals(anno(p)));
		all.put(anno(p), before + cents);
		OCCASIONALI.salva(server, Map.copyOf(all));
		if (before > line) {
			long fine = cents / 10;
			EconomyService.earn(p, cents - fine, true, ledger, counterpart);
			p.sendSystemMessage(Component.translatable(K + "msg.senza_partita", Money.format(fine)).withStyle(ChatFormatting.GOLD));
			return;
		}
		EconomyService.earn(p, cents, true, ledger, counterpart);
		if (before + cents > line) {
			PhoneService.notify(p, Component.translatable(K + "mittente.vigili"), "impresa", Component.translatable(K + "sms.richiamo", Money.format(line)));
		}
	}

	/** Money that comes in by itself, also when who owns the enterprise is not there: straight into its till and its books. @return whether there is one that is open */
	public static boolean incassa(MinecraftServer server, String who, long cents) {
		Impresa i = mia(who);
		if (i == null || !i.attiva()) {
			return false;
		}
		i.incassa(cents);
		salva(server);
		return true;
	}

	/** An enterprise is better known, or less. */
	public static void fama(MinecraftServer server, String who, int more) {
		Impresa i = mia(who);
		if (i != null && i.attiva()) {
			i.fama = Math.clamp(i.fama + more, 0, 100);
			salva(server);
		}
	}

	// ------------------------------------------------------------------ the days

	private static void vive(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		boolean changed = false, looks = false;
		for (Impresa i : IMPRESE.values()) {
			boolean lab = i.laboratorio;
			Ufficio office = i.ufficio;
			if (i.giorno < day) {
				i.fino(day);
				changed = true;
			}
			looks |= lab != i.laboratorio;
			if (office != null && i.ufficio == null) {
				reso(server, office);
			}
			changed |= vota(server, i, day);
			for (Societa.Socio s : i.societa.altri) { // their part waits for who is out
				ServerPlayer q = s.daDare > 0 ? server.getPlayerList().getPlayer(UUID.fromString(s.chi)) : null;
				if (q != null) {
					EconomyService.earn(q, s.daDare, true, "trapani_mafia.ledger.impresa_utile", i.nome);
					q.sendSystemMessage(Component.translatable(K + "msg.tua_parte", Money.format(s.daDare), i.nome).withStyle(ChatFormatting.GREEN));
					s.daDare = 0;
					changed = true;
				}
			}
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(i.chi));
			if (p != null) {
				boolean listed = FactionsFeature.profile(p).flags().contains("white_list") && FactionsFeature.profile(p).faction().isEmpty();
				changed |= listed != i.lista;
				i.lista = listed;
				if (i.attiva() && !FactionsFeature.profile(p).flags().contains("impresa")) { // the Prefecture can hear of it (civic/WhiteList)
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withFlag("impresa"));
				}
			}
			if (p != null && i.societa.daDare > 0) {
				EconomyService.earn(p, i.societa.daDare, true, "trapani_mafia.ledger.impresa_utile", i.nome);
				i.societa.daDare = 0;
				changed = true;
			}
			if (p != null && i.cessata >= 0 && i.cassa > 0) { // what is left when everybody has been paid belongs to who owned it [NC3-312]
				EconomyService.earn(p, i.cassa, true, "trapani_mafia.ledger.impresa_utile", i.nome);
				p.sendSystemMessage(Component.translatable(K + "msg.avanzo", Money.format(i.cassa)).withStyle(ChatFormatting.GREEN));
				i.cassa = 0;
				changed = true;
			}
			if (p == null || i.notizie.isEmpty()) {
				continue;
			}
			// who has been away hears the last things, not a month of them
			for (String one : i.notizie.subList(Math.max(0, i.notizie.size() - 5), i.notizie.size())) {
				String[] w = one.split("\\|");
				if (w[0].startsWith("gente_") || w[0].startsWith("commessa") || w[0].startsWith("fattura") || w[0].startsWith("ufficio")) {
					PhoneService.notify(p, Component.translatable(K + "mittente." + (w[0].startsWith("gente_") ? "gente" : "ufficio")), "impresa", PaginaAzienda.racconto(w));
					continue;
				}
				PhoneService.notify(p, Component.translatable(K + "mittente." + (w[0].startsWith("ispezione") ? "asp" : w[0].startsWith("gara") ? "gare" : w[0].equals("richiesta") || w[0].equals("danno") ? "associazione" : w[0].equals("aperta") || w[0].equals("passo") ? "sportello" : "studio")), "impresa",
						w.length > 2 ? Component.translatable(K + "sms." + w[0], i.nome, w[1], w[2]) : Component.translatable(K + "sms." + w[0], w.length > 1 ? Money.format(Long.parseLong(w[1])) : i.nome));
				if (w[0].equals("diffida")) { // who is short of money gets a telephone call (phase 25 [IT-49])
					it.trapanimafia.provincia.usura.Usure.segna(p);
				}
				if (w[0].equals("turbativa")) { // out of the white list, until the Prefecture believes one again
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withoutFlag("white_list").withReputation(Profile.CITY, -6));
				}
			}
			i.notizie.clear();
			long owed = i.residuo();
			if (owed > 0) { // in one's own name one answers with one's own money, as far as there is any
				long has = Math.min(owed, EconomyService.wallet(p).bank() + EconomyService.wallet(p).cash());
				if (has > 0 && EconomyService.pay(p, has, "trapani_mafia.ledger.impresa_debiti", i.nome)) {
					p.sendSystemMessage(Component.translatable(K + "msg.residuo", Money.format(has)).withStyle(ChatFormatting.RED));
				}
				i.debiti = new long[4];
			}
			changed = true;
		}
		if (changed) {
			salva(server);
		}
		if (looks) {
			SetUps.again();
		}
	}

	// ------------------------------------------------------------------ who else owns it

	private static List<ServerPlayer> padroni(MinecraftServer server, Impresa i) {
		return server.getPlayerList().getPlayers().stream().filter(p -> i.di(chi(p))).toList();
	}

	/** The vote that is open, when enough have voted or the days are over. @return whether something has changed */
	private static boolean vota(MinecraftServer server, Impresa i, long day) {
		Societa.Mozione m = i.societa.mozione;
		Societa.Esito how = m == null ? Societa.Esito.APERTA : i.societa.conta(i.chi, i.teste(), day);
		if (how == Societa.Esito.APERTA) {
			return false;
		}
		i.societa.mozione = null;
		boolean yes = how == Societa.Esito.SI;
		padroni(server, i).forEach(p -> PhoneService.notify(p, Component.literal(i.nome), "impresa", Component.translatable(K + (yes ? "sms.voto_si" : "sms.voto_no"), Component.translatable(K + "tema." + m.che, m.nome))));
		if (!yes) {
			i.litigio();
			return true;
		}
		switch (m.che) {
			case "utile" -> utile(server, i);
			case "prestito" -> i.presta(i.fido());
			case "chiudi" -> chiude(server, i, day);
			case "guida" -> i.societa.guida = m.su.equals(i.chi) ? "" : m.su;
			case "socio" -> {
				ServerPlayer q = server.getPlayerList().getPlayer(UUID.fromString(m.su));
				if (q != null) {
					invita(q, i);
				}
			}
			default -> {
			}
		}
		return true;
	}

	/** What can be taken home is shared out by the parts. */
	private static void utile(MinecraftServer server, Impresa i) {
		long out = i.prelevabile();
		if (out <= 0) {
			return;
		}
		i.cassa -= out;
		i.societa.daDare += i.societa.divide(out, i.chi, i.teste());
	}

	private static void chiude(MinecraftServer server, Impresa i, long day) {
		long left = i.chiude(day);
		ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(i.chi));
		if (left < 0) {
			padroni(server, i).forEach(q -> q.sendSystemMessage(Component.translatable(K + "msg.non_chiude").withStyle(ChatFormatting.GOLD)));
			return;
		}
		long mine = i.societa.divide(left, i.chi, i.teste());
		i.societa.daDare += mine;
		if (p != null) {
			p.sendSystemMessage(Component.translatable(K + "msg.chiusa", Money.format(mine)).withStyle(ChatFormatting.GREEN));
		}
		SetUps.again();
	}

	/** Somebody is asked whether they want a part: they put their money in, or say no. */
	private static void invita(ServerPlayer q, Impresa i) {
		long price = i.ingresso();
		Scelte.chiedi(q, Component.literal(i.nome), Component.translatable(K + (i.teste() ? "invito_coop" : "invito"), Societa.PARTE, Money.format(price)), List.of(new Scelte.Opzione(Component.translatable(K + "invito_si"), one -> {
			if (mia(chi(one)) != null && mia(chi(one)).cessata < 0 || !EconomyService.pay(one, price, "trapani_mafia.ledger.impresa", i.nome)) {
				one.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(price)).withStyle(ChatFormatting.RED));
				return;
			}
			if (i.entra(chi(one), one.getGameProfile().name(), giorno(one), price)) {
				padroni(one.level().getServer(), i).forEach(all -> all.sendSystemMessage(Component.translatable(K + "msg.socio_nuovo", one.getGameProfile().name(), i.nome).withStyle(ChatFormatting.GREEN)));
				salva(one.level().getServer());
			} else {
				EconomyService.earn(one, price, false, "trapani_mafia.ledger.impresa", i.nome);
			}
		}), Scelte.Opzione.esce(Component.translatable(K + "invito_no"), one -> {
		})));
	}

	/** Somebody near who could come in: a player without an enterprise. */
	private static List<ServerPlayer> vicini(ServerPlayer p) {
		return p.level().players().stream().filter(q -> q != p && q instanceof ServerPlayer && q.distanceTo(p) < 12 && (mia(chi((ServerPlayer) q)) == null || mia(chi((ServerPlayer) q)).cessata >= 0)).map(q -> (ServerPlayer) q).limit(4).toList();
	}

	// ------------------------------------------------------------------ the sheets of those who work there, of the clients, of the office, of the partners

	private static void reso(MinecraftServer server, Ufficio u) {
		RESI.add(u);
		DA_RENDERE.salva(server, RESI.stream().map(GSON::toJson).toList());
		SetUps.again();
	}

	/** Who would like to work there these days: people of the town without a job, always the same for three days. */
	private static List<Addetto> candidati(ServerPlayer p, Impresa i) {
		if (!i.laboratorio) {
			return List.of();
		}
		long turn = giorno(p) / 3;
		int[] at = Laboratorio.centro(i.comune, i.settore());
		return Paesani.neighbours(at[0], at[1], 3_000, r -> r.identity().age() >= 18 && r.identity().age() < 64 && r.faction.isEmpty() && (r.profession() == Profession.DISOCCUPATO || r.profession() == Profession.CASALINGO
				|| r.profession() == Profession.STUDENTE && r.identity().age() >= 20) && IMPRESE.values().stream().noneMatch(e -> e.addetti.stream().anyMatch(a -> a.id.equals(r.id().toString())))
				&& Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() * 3 + turn * 101 + i.chi.hashCode()), 7L) == 0, 4)
				.stream().map(r -> Addetto.candidato(r.id().toString(), r.fullName(), r.identity().female(), r.identity().age(), turn * 31 + i.chi.hashCode())).toList();
	}

	private static List<PaginaAzienda.Libero> liberi(List<Uffici.Offerta> all) {
		return all.stream().map(o -> new PaginaAzienda.Libero(o.fronte().via(), o.metri(), o.canone(), o.canone() * it.trapanimafia.realestate.bottega.Contratto.TRE_MESI)).toList();
	}

	private interface Foglio {
		Pagina di(ServerPlayer p, Impresa i);
	}

	private interface Gesto {
		void fa(ServerPlayer p, Impresa i, String what, int k);
	}

	private static void foglio(String kind, Foglio sheet, Gesto button) {
		Pagine.register(kind, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Impresa i = mia(chi(p));
				return i == null || !i.attiva() ? null : sheet.di(p, i);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Impresa i = mia(chi(p));
				if (i == null || !i.attiva()) {
					return;
				}
				if (action.equals("torna")) {
					Pagine.apri(p, "impresa");
					return;
				}
				i.fino(giorno(p));
				String[] w = action.split(":");
				button.fa(p, i, w[0], w.length > 1 && w[1].matches("\\d{1,2}") ? Integer.parseInt(w[1]) : -1);
				salva(p.level().getServer());
			}
		});
	}

	/** Whether a player may decide what is done every day; who only has a part is told. */
	private static boolean decide(ServerPlayer p, Impresa i) {
		if (i.guida(chi(p))) {
			return true;
		}
		p.sendSystemMessage(Component.translatable(K + "msg.non_decidi").withStyle(ChatFormatting.GRAY));
		return false;
	}

	/** Who is at the window of the town hall now, with their papers. */
	private static final Map<UUID, Sportello> ALLO_SPORTELLO = new HashMap<>();

	private static Item marca() {
		return BuiltInRegistries.ITEM.getValue(it.trapanimafia.core.TrapaniIds.id("marca_da_bollo"));
	}

	/** It is one's turn at the town hall: who has an enterprise to open goes on from where they are. */
	private static boolean sportello(ServerPlayer p) {
		Impresa i = IMPRESE.get(chi(p));
		if (i == null || i.cessata >= 0 || i.aperta >= 0) {
			return false;
		}
		ALLO_SPORTELLO.put(p.getUUID(), new Sportello());
		Pagine.mostra(p, "impresa_sportello");
		return true;
	}

	private static void pagine() {
		Usi.COMUNE.add(Imprese::sportello);
		Pagine.register("impresa_sportello", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Impresa i = IMPRESE.get(chi(p));
				Sportello s = ALLO_SPORTELLO.get(p.getUUID());
				return i == null || s == null || i.cessata >= 0 ? null : s.pagina(i, p.getInventory().countItem(marca()) > 0);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Impresa i = IMPRESE.get(chi(p));
				Sportello s = ALLO_SPORTELLO.get(p.getUUID());
				if (i == null || s == null || i.aperta >= 0 || i.cessata >= 0 || i.inCorso >= 0) {
					return;
				}
				String[] w = action.split(":");
				boolean stamp = p.getInventory().countItem(marca()) > 0, wants = Sportello.chiede(i).equals("marca");
				if (s.fa(i, w[0], w.length > 1 && w[1].matches("\\d") ? Integer.parseInt(w[1]) : -1, stamp)) {
					if (wants) {
						p.getInventory().clearOrCountMatchingItems(x -> x.is(marca()), false, 1, p.inventoryMenu.getCraftSlots());
					}
					i.passo(giorno(p));
					p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.8f, 0.9f);
					salva(p.level().getServer());
				}
			}
		});
		foglio("impresa_gente", (p, i) -> PaginaAzienda.gente(i, candidati(p, i), giorno(p)), (p, i, what, k) -> {
			if (!decide(p, i)) {
				return;
			}
			long day = giorno(p);
			if (what.equals("assume")) {
				List<Addetto> all = candidati(p, i);
				if (k >= 0 && k < all.size() && i.assume(all.get(k), day)) {
					p.sendSystemMessage(Component.translatable(K + "msg.assunto", all.get(k).nome).withStyle(ChatFormatting.GREEN));
				}
				return;
			}
			Addetto a = k >= 0 && k < i.addetti.size() ? i.addetti.get(k) : null;
			if (a == null) {
				return;
			}
			switch (what) {
				case "ferie" -> a.concede(day);
				case "rimanda" -> a.rimanda();
				case "rinnova" -> a.rinnova(day);
				case "aumento" -> {
					if (a.umore < 66 && a.aumenti < 3) {
						a.aumenta();
					}
				}
				case "congeda" -> {
					if (dallaCassa(p, i, i.preavviso(a, day))) {
						i.va(a);
					}
				}
				default -> {
				}
			}
		});
		foglio("impresa_clienti", (p, i) -> PaginaAzienda.clienti(i, giorno(p)), (p, i, what, k) -> {
			if (!decide(p, i) || k < 0) {
				return;
			}
			if (what.equals("sollecita")) {
				if (k < i.fatture.size()) {
					i.sollecita(i.fatture.get(k), giorno(p));
				}
				return;
			}
			Commessa c = k < i.commesse.size() ? i.commesse.get(k) : null;
			if (c == null) {
				return;
			}
			switch (what) {
				case "accetta" -> c.accettata = true;
				case "rifiuta" -> i.commesse.remove(c);
				case "spedisce" -> {
					if (i.spedisce(c, giorno(p))) {
						p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.8f, 1);
					}
				}
				default -> {
				}
			}
		});
		foglio("impresa_ufficio", (p, i) -> PaginaAzienda.ufficio(i, i.ufficio == null ? liberi(Uffici.liberi(p, i.comune, giorno(p))) : List.of(), giorno(p)), (p, i, what, k) -> {
			if (what.equals("portami") && i.ufficio != null) {
				Pagine.portami(p, Component.literal(i.nome), i.ufficio.x, i.ufficio.z);
				return;
			}
			if (!decide(p, i)) {
				return;
			}
			long day = giorno(p);
			switch (what) {
				case "prende" -> {
					List<Uffici.Offerta> all = i.ufficio == null ? Uffici.liberi(p, i.comune, day) : List.of();
					if (k < 0 || k >= all.size()) {
						return;
					}
					Ufficio u = Ufficio.di(all.get(k).fronte(), all.get(k).metri(), all.get(k).canone(), day);
					if (dallaCassa(p, i, u.deposito + Forma.cents("scrivania"))) {
						i.ufficio = u;
						Uffici.occupa(u);
						SetUps.again();
						p.sendSystemMessage(Component.translatable(K + "msg.ufficio", u.via).withStyle(ChatFormatting.GREEN));
					}
				}
				case "scrivania" -> {
					if (i.ufficio != null && i.ufficio.disdetta < 0 && i.ufficio.scrivanie < i.ufficio.posto() && dallaCassa(p, i, Forma.cents("scrivania"))) {
						i.ufficio.scrivanie++;
					}
				}
				case "disdetta" -> {
					if (i.ufficio != null && i.ufficio.disdetta < 0) {
						i.ufficio.disdetta = day + it.trapanimafia.realestate.bottega.Contratto.SEI_MESI;
					}
				}
				default -> {
				}
			}
		});
		foglio("impresa_soci", (p, i) -> PaginaSoci.di(i, chi(p), vicini(p).stream().map(q -> q.getGameProfile().name()).toList(), giorno(p)), (p, i, what, k) -> {
			String who = chi(p);
			long day = giorno(p);
			MinecraftServer server = p.level().getServer();
			switch (what) {
				case "invita" -> {
					List<ServerPlayer> near = vicini(p);
					if (k >= 0 && k < near.size() && i.forma() != Forma.INDIVIDUALE) {
						propone(p, i, "socio", chi(near.get(k)), near.get(k).getGameProfile().name(), day);
					}
				}
				case "utile", "prestito", "chiudi" -> propone(p, i, what, "", "", day);
				case "guida" -> {
					String about = k == 0 ? i.chi : k > 0 && k <= i.societa.altri.size() ? i.societa.altri.get(k - 1).chi : "";
					if (!about.isEmpty()) {
						propone(p, i, "guida", about, k == 0 ? i.nomeDi(i.chi) : i.societa.altri.get(k - 1).nome, day);
					}
				}
				case "si", "no" -> {
					if (i.societa.mozione != null) {
						i.societa.mozione.voti.put(who, what.equals("si"));
						vota(server, i, day);
					}
				}
				case "recede" -> {
					long back = i.recede(who);
					if (back >= 0) {
						EconomyService.earn(p, back, true, "trapani_mafia.ledger.impresa_utile", i.nome);
						p.sendSystemMessage(Component.translatable(K + "msg.receduto", i.nome, Money.format(back)).withStyle(ChatFormatting.GRAY));
						padroni(server, i).forEach(q -> q.sendSystemMessage(Component.translatable(K + "msg.socio_via", p.getGameProfile().name(), i.nome).withStyle(ChatFormatting.GOLD)));
					}
				}
				default -> {
				}
			}
		});
	}

	/** Puts something to the vote; alone, it is done at once. */
	private static void propone(ServerPlayer p, Impresa i, String what, String about, String name, long day) {
		if (i.societa.propone(chi(p), what, about, name, day)) {
			vota(p.level().getServer(), i, day);
			if (i.societa.mozione != null) {
				padroni(p.level().getServer(), i).stream().filter(q -> q != p).forEach(q -> PhoneService.notify(q, Component.literal(i.nome), "impresa", Component.translatable(K + "sms.mozione", p.getGameProfile().name(), Component.translatable(K + "tema." + what, name))));
			}
		}
	}

	// ------------------------------------------------------------------ the buttons

	private static int borsa(ServerPlayer p) {
		Impresa mine = mia(chi(p));
		if (mine != null && mine.settore() == Settore.PESCE) { // the kilos of the crates bought at the auction of dawn
			int kilos = 0;
			for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
				var crate = asta(p.getInventory().getItem(k), giorno(p));
				kilos += crate == null ? 0 : crate.getIntOr("kilos", 0);
			}
			return kilos;
		}
		return Ortaggio.tutti().stream().mapToInt(o -> p.getInventory().countItem(cosa(o))).sum();
	}

	private static Item cosa(Ortaggio o) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(o.oggetto()));
	}

	private static boolean paga(ServerPlayer p, long cents, Impresa i) {
		if (EconomyService.pay(p, cents, "trapani_mafia.ledger.impresa", i == null ? "" : i.nome)) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cents)).withStyle(ChatFormatting.RED));
		return false;
	}

	/** Something paid from the till: when there is not enough, one has to put some in first. */
	private static boolean dallaCassa(ServerPlayer p, Impresa i, long cents) {
		if (i.cassa < cents) {
			p.sendSystemMessage(Component.translatable(K + "msg.cassa_vuota", Money.format(cents)).withStyle(ChatFormatting.RED));
			return false;
		}
		i.cassa -= cents;
		i.costi += cents;
		return true;
	}

	private static void tasto(ServerPlayer p, String[] w) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(p);
		Impresa i = mia(chi(p));
		if (i != null) {
			i.fino(day);
		}
		if (i != null && i.attiva() && List.of("gente", "clienti", "ufficio", "soci").contains(w[0])) {
			Pagine.apri(p, "impresa_" + w[0]);
			return;
		}
		if (w[0].equals("apri")) {
			Forma f = w.length > 1 ? Forma.di(w[1]) : null;
			if (f != null && (i == null || i.cessata >= 0 && day >= i.cessata + Impresa.RIPARTE) && paga(p, f.capitale() + f.apertura(), null)) {
				Comuni.Profilo c = Comuni.at(p.getX(), p.getZ());
				IMPRESE.put(chi(p), Impresa.nuova(chi(p), "Ditta " + p.getGameProfile().name(), f, c == null || Lotti.di(c).isEmpty() ? "trapani" : c.id(), day));
				salva(server);
			}
			return;
		}
		if (i == null || i.cessata >= 0) {
			return;
		}
		if (i.aperta < 0) {
			if (w[0].equals("presenta") && i.presenta(day)) {
				p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.8f, 1);
				salva(server);
			}
			return;
		}
		boolean many = !i.societa.altri.isEmpty();
		if (many && List.of("preleva", "prestito", "chiudi").contains(w[0])) { // with more than one it has to be voted
			propone(p, i, w[0].equals("preleva") ? "utile" : w[0], "", "", day);
			salva(server);
			return;
		}
		if (!w[0].equals("versa") && !w[0].equals("denuncia") && !w[0].equals("porta") && !w[0].equals("ditte") && !decide(p, i)) {
			return;
		}
		switch (w[0]) {
			case "versa" -> {
				if (paga(p, PaginaImpresa.VERSA, i)) {
					i.cassa += PaginaImpresa.VERSA;
				}
			}
			case "preleva" -> {
				long out = i.prelevabile();
				if (out > 0) {
					i.cassa -= out;
					EconomyService.earn(p, out, true, "trapani_mafia.ledger.impresa_utile", i.nome);
				}
			}
			case "laboratorio" -> {
				Settore s = w.length > 1 ? Settore.di(w[1]) : null;
				if (s != null && !i.laboratorio && Settore.del(i.comune).contains(s) && dallaCassa(p, i, s.apertura())) {
					i.settore = s.id();
					i.laboratorio = true;
					i.pulizia = 100;
					SetUps.again();
				}
			}
			case "pulisci" -> {
				if (i.laboratorio && i.pulizia < 70 && dallaCassa(p, i, Forma.cents("pulizia"))) {
					i.pulizia = 100;
				}
			}
			case "porta" -> porta(p, i);
			case "compra" -> {
				if (i.laboratorio && i.ortaggi + i.settore().lotto() <= i.settore().magazzino() && dallaCassa(p, i, i.settore().lotto() * i.settore().materia())) {
					i.ortaggi += i.settore().lotto();
				}
			}
			case "gara" -> {
				Gara g = i.gara == null && i.lista && i.dipendenti >= Gara.SERVONO && i.gareTurno != Math.floorDiv(day, (long) Gara.OGNI) && w.length > 1 && w[1].matches("[0-9]{1,2}") ? Gara.aperta(i.comune, day) : null;
				if (g != null) {
					i.gara = g.offre(Integer.parseInt(w[1]), day);
					i.gareTurno = Math.floorDiv(day, (long) Gara.OGNI);
				}
			}
			case "patto" -> i.patto(day);
			case "riferisce" -> {
				String who = i.riferisce(day);
				if (who != null) {
					Ditte.ferma(who, day);
					p.sendSystemMessage(Component.translatable(K + "msg.riferito", who).withStyle(ChatFormatting.GREEN));
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 4));
				}
			}
			case "subappalto" -> i.accettaSubappalto(day);
			case "ditte" -> {
				Pagine.apri(p, "ditte:" + i.comune);
				return;
			}
			case "denuncia" -> {
				long back = i.denuncia(day);
				if (back >= 0) {
					it.trapanimafia.provincia.Anticorpi.denuncia(server, i.comune);
				}
				if (back >= 0) {
					p.sendSystemMessage(Component.translatable(K + (back > 0 ? "msg.denuncia_fondo" : "msg.denuncia"), Money.format(back)).withStyle(ChatFormatting.GREEN));
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 4));
				}
			}
			case "studio" -> i.studio = !i.studio;
			case "prestito" -> i.presta(i.fido());
			case "chiudi" -> chiude(server, i, day);
			default -> {
				return;
			}
		}
		salva(server);
	}

	/** What is written on a crate of the auction still fresh; null for anything else. */
	private static net.minecraft.nbt.CompoundTag asta(net.minecraft.world.item.ItemStack s, long day) {
		var tag = s.isEmpty() ? null : s.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
		return tag != null && tag.getBooleanOr("asta", false) && day - tag.getLongOr("day", 0) <= it.trapanimafia.provincia.Tabella.intero("asta.fresco_giorni") ? tag : null;
	}

	private static void porta(ServerPlayer p, Impresa i) {
		if (i.settore() == Settore.PESCE) {
			long day = giorno(p);
			for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
				var crate = asta(p.getInventory().getItem(k), day);
				if (crate != null && i.cassetta(crate.getIntOr("kilos", 0), crate.getLongOr("start", 0)) > 0) {
					p.getInventory().getItem(k).shrink(1);
				}
			}
			return;
		}
		int room = i.laboratorio && i.settore() == Settore.CONSERVE ? i.settore().magazzino() - i.ortaggi : 0;
		for (Ortaggio o : Ortaggio.tutti()) {
			Item item = cosa(o);
			int n = Math.min(room, p.getInventory().countItem(item));
			if (n > 0) {
				p.getInventory().clearOrCountMatchingItems(s -> s.is(item), false, n, p.inventoryMenu.getCraftSlots());
				i.ortaggi += n;
				room -= n;
			}
		}
	}

	// ------------------------------------------------------------------ the workshop in the town

	/** The door of the workshop: its page, for who owns it; the smell of basil for everybody else. */
	public static boolean porta(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		Impresa i = mia(chi(p));
		if (i != null && i.attiva() && i.laboratorio) {
			Pagine.mostra(p, "impresa");
		} else {
			p.sendOverlayMessage(Component.translatable(K + "msg.profumo"));
		}
		return true;
	}

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (String one : IMPRESE.values().stream().filter(i -> i.attiva() && i.laboratorio).map(i -> i.comune + "/" + i.settore).distinct().toList()) {
			String town = one.substring(0, one.indexOf('/'));
			if (!Laboratorio.noti(town)) {
				return null; // one is still looking for the room
			}
			int[] at = Laboratorio.centro(town, Settore.di(one.substring(town.length() + 1)));
			if (at[0] >= x0 && at[0] < x0 + side && at[1] >= z0 && at[1] < z0 + side) {
				out.add(Laboratorio.di(town, Settore.di(one.substring(town.length() + 1))));
			}
		}
		for (Impresa i : IMPRESE.values()) {
			if (i.attiva() && i.ufficio != null && i.ufficio.sx >= x0 && i.ufficio.sx < x0 + side && i.ufficio.sz >= z0 && i.ufficio.sz < z0 + side) {
				out.addAll(i.ufficio.cose(day));
			}
		}
		return out;
	}

	/** Who has been taken on is at work on the days of work, each at their own place; and who has something to ask is at the office. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < 8 || hour >= 18.5 || IMPRESE.isEmpty() || r.identity().age() < 18 || CityCalendar.weekday(day) >= 5 || CityCalendar.holiday(day)) {
			return null;
		}
		String who = r.id().toString();
		for (Impresa i : IMPRESE.values()) {
			if (!i.attiva() || i.sospesa()) {
				continue;
			}
			for (Addetto a : i.addetti) {
				if (a.id.equals(who)) {
					return a.presente(day) ? posto(i, a.ruolo, hour, Math.floorMod(who.hashCode(), 3)) : null;
				}
			}
			if (i.ufficio != null) {
				Programme.Duty there = Uffici.cliente(i.ufficio, r, day, hour);
				if (there != null) {
					return there;
				}
			}
			long unnamed = i.laboratorio ? i.addetti.stream().filter(a -> a.id.isEmpty() && a.ruolo.equals(Addetto.OPERAIO)).count() : 0;
			if (unnamed > 0 && (r.profession() == Profession.DISOCCUPATO || r.profession() == Profession.OPERAIO)) {
				BlockPos door = SetUps.posto(Laboratorio.nome(i.comune, i.settore()));
				if (door != null && Math.hypot(r.home().doorX() - door.getX(), r.home().doorZ() - door.getZ()) < 1_500 && Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() * 7 + i.chi.hashCode()), 1_000L) < 6L * unnamed) {
					return posto(i, Addetto.OPERAIO, hour, 0);
				}
			}
		}
		return null;
	}

	/** Where somebody works: at a desk of the office, or before the workshop. */
	private static Programme.Duty posto(Impresa i, String role, double hour, int shift) {
		if (role.equals(Addetto.UFFICIO)) {
			return i.ufficio == null || hour < Ufficio.MATTINA[0] || hour >= Ufficio.MATTINA[1] && hour < Ufficio.SERA[0] ? null : new Programme.Duty(Activity.WORK, i.ufficio.x, i.ufficio.z);
		}
		BlockPos door = hour >= 16 ? null : SetUps.posto(Laboratorio.nome(i.comune, i.settore()));
		if (door == null) {
			return null;
		}
		int way = Laboratorio.verso(i.comune, door.getX(), door.getZ()), side = shift - 1;
		return new Programme.Duty(Activity.WORK, door.getX() + (way == 1 ? 3 : way == 3 ? -3 : side), door.getZ() + (way == 2 ? 3 : way == 0 ? -3 : side));
	}
}
