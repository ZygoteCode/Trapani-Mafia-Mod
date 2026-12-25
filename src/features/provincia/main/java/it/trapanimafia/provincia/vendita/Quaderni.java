package it.trapanimafia.provincia.vendita;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.provincia.podere.Campagna;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The notebooks of who sells what they grow, one for each player (phase 25 [IT-29]). Server thread. */
public final class Quaderni {
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("quaderni_vendita", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	private static final Map<String, Registro> TUTTI = new HashMap<>();

	private Quaderni() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			TUTTI.clear();
			DATI.di(server).forEach((k, v) -> TUTTI.put(k, GSON.fromJson(v, Registro.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TUTTI.clear());
		EconomyService.CONTABILI.add((p, cents, reason) -> {
			String item = Conto.voce(reason);
			if (item != null && cents < 0) {
				di(p).conto.esce(item, -cents, giorno(p));
				salva(p.level().getServer());
			}
		});
		Campagna.voci(p -> List.of(new Campagna.Voce(Component.translatable(PaginaVendita.K + "quaderno"), "quaderno:")));
		Pagine.register("quaderno", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Registro r = di(p);
				r.giorno(giorno(p));
				return PaginaVendita.quaderno(r, Imprese.aperta(p), giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
			}
		});
	}

	static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	/** The notebook of a player. */
	public static Registro di(ServerPlayer p) {
		return di(p.getUUID().toString());
	}

	public static Registro di(String who) {
		return TUTTI.computeIfAbsent(who, k -> new Registro());
	}

	public static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		TUTTI.forEach((k, r) -> all.put(k, GSON.toJson(r)));
		DATI.salva(server, Map.copyOf(all));
	}

	/** Something one has picked or made with one's own hands: from now on it is one's own when it is sold. */
	public static void produce(ServerPlayer p, String item, int n) {
		if (n > 0) {
			di(p).produce(item.contains(":") ? item : "trapani_mafia:" + item, n);
			salva(p.level().getServer());
		}
	}

	/** Some wine or some oil has come out, and how good it is. */
	public static void buono(ServerPlayer p, boolean wine, double mark) {
		di(p).buono(wine, mark, giorno(p));
		salva(p.level().getServer());
	}

	/** Money that the land has brought, by the key of the ledger. */
	public static void entra(ServerPlayer p, String ledger, long cents) {
		String item = Conto.voce(ledger);
		if (item != null && cents > 0) {
			di(p).conto.entra(item, cents, giorno(p));
			salva(p.level().getServer());
		}
	}

	/** How much more a bottle of somebody is worth with their own label on it: one for none. */
	public static double etichetta(ServerPlayer p) {
		return di(p).etichetta < 0 ? 1 : 1 + Tabella.numero("azienda.etichetta_piu") / 100;
	}

	/** So many pieces are sold. @return how many were of one's own */
	public static int vende(ServerPlayer p, String item, int n, long each) {
		int own = di(p).vende(item, n, each, giorno(p));
		salva(p.level().getServer());
		return own;
	}
}
