package it.trapanimafia.provincia.vendita;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.shop.ShopStock;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.podere.Campagna;
import it.trapanimafia.provincia.vendita.Domanda.Genere;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

/** How much who plays counts in the markets of the towns (phase 25 [IT-53]): kept with the world, a day at a time; the prices of the shops follow. Server thread. */
public final class Quote implements DialogueOptions.Provider {
	private static final DelMondo<String> DATI = new DelMondo<>("mercato_locale", Codec.STRING, "");
	private static final Gson GSON = new Gson();
	private static MercatoLocale mercato = new MercatoLocale();

	private Quote() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			String saved = DATI.di(server);
			mercato = saved.isEmpty() ? new MercatoLocale() : GSON.fromJson(saved, MercatoLocale.class);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> mercato = new MercatoLocale());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 133) {
				vive(server);
			}
		});
		ShopStock.zona = (item, x, z, day) -> {
			if (mercato.quote.isEmpty()) {
				return 1;
			}
			Comuni.Profilo c = Comuni.at(x, z);
			return c == null ? 1 : mercato.negozi(c.id(), Domanda.di(item));
		};
		DialogueOptions.register(new Quote());
		Campagna.voci(p -> mercato.quote.values().stream().anyMatch(q -> q.chi.containsKey(p.getUUID().toString())) ? List.of(new Campagna.Voce(Component.translatable(PaginaVendita.K + "quote"), "quote:")) : List.of());
		Pagine.register("quote", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaVendita.quote(mercato, p.getUUID().toString(), about, Quaderni.giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.startsWith("paese:") && Comuni.IDS.contains(action.substring(6))) {
					Pagine.apri(p, "quote:" + action.substring(6));
				} else if (action.equals("indietro")) {
					Pagine.apri(p, "quote:");
				}
			}
		});
	}

	public static MercatoLocale mercato() {
		return mercato;
	}

	/** Somebody has sold something in a town. */
	public static void vende(MinecraftServer server, String town, UUID who, String item, long cents, int pct) {
		mercato.vende(town, who.toString(), Domanda.di(item), cents, pct);
		DATI.salva(server, GSON.toJson(mercato));
	}

	private static void vive(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		if (mercato.giorno >= day) {
			return;
		}
		List<MercatoLocale.Fatto> news = mercato.fino(day);
		DATI.salva(server, GSON.toJson(mercato));
		for (MercatoLocale.Fatto f : news) {
			ServerPlayer p = f.chi().isEmpty() ? null : server.getPlayerList().getPlayer(UUID.fromString(f.chi()));
			if (p != null) {
				PhoneService.notify(p, Component.translatable(PaginaVendita.K + "mittente." + f.che()), "campagna", Component.translatable(PaginaVendita.K + "sms." + f.che(), Comuni.of(f.comune()).nome(),
						Component.translatable(PaginaVendita.K + "genere." + f.genere().id())));
			}
		}
	}

	// ------------------------------------------------------------------ who keeps a shop there

	/** The kind of goods one sells the most of in a town, when it is enough for the shops to notice; or null. */
	private static Genere sentito(ServerPlayer p, String town) {
		Genere best = null;
		double most = 0.12;
		for (Genere g : Genere.values()) {
			double q = mercato.quota(town, g, p.getUUID().toString());
			if (q > most) {
				most = q;
				best = g;
			}
		}
		return best;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (mercato.quote.isEmpty() || !r.work().hasPlace() || npc.distanceTo(p) > 8 || it.trapanimafia.economy.EconomyFeature.merce(p, npc).isEmpty()) {
			return;
		}
		Comuni.Profilo c = Comuni.at(npc.getX(), npc.getZ());
		if (c != null && sentito(p, c.id()) != null) {
			out.add(new DialogueOptions.Option("affari_zona", Component.translatable(PaginaVendita.K + "opzione.affari"), 29));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Comuni.Profilo c = id.equals("affari_zona") ? Comuni.at(npc.getX(), npc.getZ()) : null;
		Genere g = c == null ? null : sentito(p, c.id());
		if (g == null) {
			return null;
		}
		MercatoLocale.Quota q = mercato.quote.get(c.id() + "/" + g.id());
		String topic = q.prezzo < 90 ? "mercato_locale.sotto" : q.prezzo > 110 ? "mercato_locale.sopra" : "mercato_locale.pari";
		return it.trapanimafia.dialogue.Dialogue.say(npc, r, p, topic, null).map(DialogueOptions.Reply::of).orElse(null);
	}
}
