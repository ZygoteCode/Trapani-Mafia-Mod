package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.provincia.podere.Campagna;
import it.trapanimafia.provincia.podere.Cantine;
import it.trapanimafia.provincia.podere.Raccolti;
import it.trapanimafia.provincia.podere.Terreni;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** The whole farm of who plays seen together (phase 25 [IT-43]): land, cellar, mill, stand, rooms, with the books of the year, the label on the bottles, and the order that comes once a year from far away. Server thread. */
public final class Aziende {
	private static final String K = PaginaVendita.K;
	/** What goes in the jars of the order. */
	private static final List<String> VASI = List.of("trapani_mafia:marmellata_arance", "trapani_mafia:marmellata_limoni", "trapani_mafia:fichi_secchi", "trapani_mafia:capperi", "trapani_mafia:mostarda", "trapani_mafia:olive_condite");

	private Aziende() {
	}

	public static void register() {
		Campagna.voci(p -> Terreni.ne(p) ? List.of(new Campagna.Voce(Component.translatable(K + "azienda"), "azienda:")) : List.of());
		Pagine.register("azienda", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Registro r = Quaderni.di(p);
				r.conto.giorno(Quaderni.giorno(p));
				return PaginaVendita.azienda(r, p.getGameProfile().name(), Terreni.riassunto(p), mie(p, List.of("trapani_mafia:olio_nuovo")), mie(p, VASI), Quaderni.giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Aziende.tasto(p, action.split(":"));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 != 153) {
				return;
			}
			long day = CityCalendar.day(server.overworld().getOverworldClockTime());
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				Registro r = Terreni.ne(p) ? Quaderni.di(p) : null;
				if (r == null || r.estero != null && r.estero.anno == Math.floorDiv(day, (long) CityCalendar.CYCLE)) {
					continue;
				}
				int[] has = Terreni.riassunto(p);
				Estero e = Estero.arriva(p.getUUID().toString(), day, has[1] > 0, has[2] > 0, r.miei.keySet().stream().anyMatch(VASI::contains), r.estero);
				if (e != null) {
					r.estero = e;
					Quaderni.salva(server);
					PhoneService.notify(p, Component.translatable(K + "citta." + e.citta), "campagna", Component.translatable(K + "sms.estero", Component.translatable(K + "citta." + e.citta)));
				}
			}
		});
	}

	/** How many of some things one has in the bag that are of one's own. */
	private static int mie(ServerPlayer p, List<String> items) {
		Registro r = Quaderni.di(p);
		return items.stream().mapToInt(i -> Math.min(r.ho(i), Raccolti.ha(p, i))).sum();
	}

	private static void tasto(ServerPlayer p, String[] w) {
		Registro r = Quaderni.di(p);
		long day = Quaderni.giorno(p);
		if (w[0].equals("etichetta") && w.length > 1 && w[1].matches("[0-3]")) {
			int k = Integer.parseInt(w[1]);
			if (r.etichetta != k && (r.etichetta >= 0 || EconomyService.pay(p, Tabella.cents("azienda.etichetta"), "trapani_mafia.ledger.azienda", ""))) {
				r.etichetta = k;
				Quaderni.salva(p.level().getServer());
			}
			return;
		}
		Estero e = r.estero;
		if (!w[0].equals("parte") || w.length < 2 || e == null || !e.aperto(day)) {
			return;
		}
		double more = Estero.paga() * Quaderni.etichetta(p);
		long cents = 0;
		int n = 0;
		switch (w[1]) {
			case "botte" -> {
				cents = e.botte ? Cantine.parte(p, Tabella.numero("azienda.estero_vino"), more) : -1;
				if (cents < 0) {
					p.sendSystemMessage(Component.translatable(K + "msg.niente_botte", Tabella.intero("azienda.estero_vino")).withStyle(ChatFormatting.GRAY));
					return;
				}
			}
			case "latte", "vasi" -> {
				int left = w[1].equals("latte") ? e.latte : e.vasi;
				for (String item : w[1].equals("latte") ? List.of("trapani_mafia:olio_nuovo") : VASI) {
					int one = Math.min(left - n, Math.min(r.ho(item), Raccolti.ha(p, item)));
					if (one > 0) {
						Raccolti.prende(p, item, one);
						r.sposta(item, -one);
						cents += Math.round(ShopCatalog.valore(item) * one * more);
						n += one;
					}
				}
				if (n == 0) {
					return;
				}
			}
			default -> {
				return;
			}
		}
		boolean last = e.parte(w[1], n, cents);
		r.ricava(cents, day);
		Quaderni.salva(p.level().getServer());
		Imprese.vende(p, cents, "trapani_mafia.ledger.azienda_estero", "");
		if (last) { // no money more: a letter, and people who talk about it
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
			Banchetti.noti(p.getUUID().toString(), 30);
			PhoneService.notify(p, Component.translatable(K + "citta." + e.citta), "campagna", Component.translatable(K + "sms.estero_grazie", Money.format(e.pagato)));
		}
	}
}
