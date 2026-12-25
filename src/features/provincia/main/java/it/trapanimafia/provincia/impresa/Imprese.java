package it.trapanimafia.provincia.impresa;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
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
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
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

	private Imprese() {
	}

	public static void register() {
		SetUps.register(Imprese::intorno);
		Programme.register(Imprese::duty);
		Paesani.register(Imprese::duty);
		Usi.on(Imprese::porta, "laboratorio_*");
		Ditte.register();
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
				return PaginaImpresa.di(IMPRESE.get(chi(p)), occasionali(p), borsa(p), giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Imprese.tasto(p, action.split(":"));
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			IMPRESE.clear();
			DATI.di(server).forEach((k, v) -> IMPRESE.put(k, GSON.fromJson(v, Impresa.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> IMPRESE.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 87 && !IMPRESE.isEmpty()) {
				vive(server);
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
		Impresa i = IMPRESE.get(who);
		return i != null && i.attiva();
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
		Impresa i = IMPRESE.get(chi(p));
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
		Impresa i = IMPRESE.get(who);
		if (i == null || !i.attiva()) {
			return false;
		}
		i.incassa(cents);
		salva(server);
		return true;
	}

	// ------------------------------------------------------------------ the days

	private static void vive(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		boolean changed = false, looks = false;
		for (Impresa i : IMPRESE.values()) {
			boolean lab = i.laboratorio;
			if (i.giorno < day) {
				i.fino(day);
				changed = true;
			}
			looks |= lab != i.laboratorio;
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(i.chi));
			if (p != null) {
				boolean listed = FactionsFeature.profile(p).flags().contains("white_list") && FactionsFeature.profile(p).faction().isEmpty();
				changed |= listed != i.lista;
				i.lista = listed;
				if (i.attiva() && !FactionsFeature.profile(p).flags().contains("impresa")) { // the Prefecture can hear of it (civic/WhiteList)
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withFlag("impresa"));
				}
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
				PhoneService.notify(p, Component.translatable(K + "mittente." + (w[0].startsWith("ispezione") ? "asp" : w[0].startsWith("gara") ? "gare" : w[0].equals("richiesta") || w[0].equals("danno") ? "associazione" : w[0].equals("aperta") || w[0].equals("passo") ? "sportello" : "studio")), "impresa",
						w.length > 2 ? Component.translatable(K + "sms." + w[0], i.nome, w[1], w[2]) : Component.translatable(K + "sms." + w[0], w.length > 1 ? Money.format(Long.parseLong(w[1])) : i.nome));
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

	// ------------------------------------------------------------------ the buttons

	private static int borsa(ServerPlayer p) {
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
		Impresa i = IMPRESE.get(chi(p));
		if (i != null) {
			i.fino(day);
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
			case "assumi" -> {
				if (i.laboratorio && !i.sospesa() && i.dipendenti < Impresa.DIPENDENTI) {
					i.dipendenti++;
				}
			}
			case "preavviso" -> { // a week of notice, paid
				if (i.dipendenti > 0 && dallaCassa(p, i, 5 * Forma.cents("giornata"))) {
					i.dipendenti--;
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
			case "chiudi" -> {
				long left = i.chiude(day);
				if (left < 0) {
					p.sendSystemMessage(Component.translatable(K + "msg.non_chiude").withStyle(ChatFormatting.GOLD));
				} else {
					if (left > 0) {
						EconomyService.earn(p, left, true, "trapani_mafia.ledger.impresa_utile", i.nome);
					}
					p.sendSystemMessage(Component.translatable(K + "msg.chiusa", Money.format(left)).withStyle(ChatFormatting.GREEN));
					SetUps.again();
				}
			}
			default -> {
				return;
			}
		}
		salva(server);
	}

	private static void porta(ServerPlayer p, Impresa i) {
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
		Impresa i = IMPRESE.get(chi(p));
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
			int[] at = Laboratorio.centro(town, Settore.di(one.substring(town.length() + 1)));
			if (at[0] >= x0 && at[0] < x0 + side && at[1] >= z0 && at[1] < z0 + side) {
				out.add(Laboratorio.di(town, Settore.di(one.substring(town.length() + 1))));
			}
		}
		return out;
	}

	/** Who has been taken on is at work on the days of work. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < 8 || hour >= 16 || IMPRESE.isEmpty() || r.identity().age() < 18 || r.profession() != Profession.DISOCCUPATO && r.profession() != Profession.OPERAIO || CityCalendar.weekday(day) >= 5 || CityCalendar.holiday(day)) {
			return null;
		}
		for (Impresa i : IMPRESE.values()) {
			if (i.attiva() && i.laboratorio && i.dipendenti > 0 && !i.sospesa()) {
				BlockPos door = SetUps.posto(Laboratorio.nome(i.comune, i.settore()));
				if (door != null && Math.hypot(r.home().doorX() - door.getX(), r.home().doorZ() - door.getZ()) < 1_500 && Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() * 7 + i.chi.hashCode()), 1_000L) < 6L * i.dipendenti) {
					int way = Laboratorio.verso(i.comune, door.getX(), door.getZ());
					return new Programme.Duty(Activity.WORK, door.getX() + (way == 1 ? 3 : way == 3 ? -3 : 0), door.getZ() + (way == 2 ? 3 : way == 0 ? -3 : 0));
				}
			}
		}
		return null;
	}
}
