package it.trapanimafia.provincia.vendita;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.BancoMercato;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.provincia.podere.Campagna;
import it.trapanimafia.provincia.podere.Frutteti;
import it.trapanimafia.provincia.podere.Raccolti;
import it.trapanimafia.provincia.podere.Terreni;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The stands before the gates of the farms and of the orchards (phase 25 [IT-30]): only what one has grown or made goes on them; people take, and leave the money in the tin. Another player can buy there
 * too, the same way. Server thread.
 */
public final class Banchetti {
	private static final String K = PaginaVendita.K;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("banchetti", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	/** By place: "podere/salemi/1", "frutteto/vita/0". */
	private static final Map<String, Banchetto> TUTTI = new HashMap<>();
	private static final double VICINO = 60;

	private Banchetti() {
	}

	public static void register() {
		SetUps.register(Banchetti::intorno);
		Programme.register(Banchetti::duty);
		Usi.on(Banchetti::tocca, "banchetto_podere_*");
		Campagna.voci(p -> TUTTI.entrySet().stream().filter(e -> mio(e.getValue(), p)).sorted(Map.Entry.comparingByKey())
				.map(e -> new Campagna.Voce(PaginaVendita.t("banchetto", dove(e.getKey())), "banchetto:" + e.getKey())).toList());
		Pagine.register("banchetto", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Banchetto b = TUTTI.get(about);
				if (b == null) {
					return tiene(p.getUUID().toString(), about) ? offerta(about) : null;
				}
				return mio(b, p) ? PaginaVendita.banchetto(b, righe(b, Quaderni.giorno(p)), borsa(p, b), dove(about), vicino(p, about)) : PaginaVendita.passante(b, righe(b, Quaderni.giorno(p)));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Banchetti.tasto(p, about, action.split(":"));
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			TUTTI.clear();
			DATI.di(server).forEach((k, v) -> TUTTI.put(k, GSON.fromJson(v, Banchetto.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TUTTI.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 61 && !TUTTI.isEmpty()) {
				vive(server);
			}
		});
	}

	private static Pagina offerta(String place) {
		return new Pagina.Penna().titolo(PaginaVendita.t("banchetto", dove(place))).testo(PaginaVendita.t("banchetto_come"))
				.tasto(PaginaVendita.t("tasto.banchetto", Money.format(Tabella.cents("vendita.banchetto"))), "banchetto:apri").pagina("banchetto");
	}

	private static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		TUTTI.forEach((k, b) -> all.put(k, GSON.toJson(b)));
		DATI.salva(server, Map.copyOf(all));
	}

	private static boolean mio(Banchetto b, ServerPlayer p) {
		return b.chi.equals(p.getUUID().toString());
	}

	// ------------------------------------------------------------------ the places

	private static boolean tiene(String who, String place) {
		return place.startsWith("podere/") ? Terreni.tiene(who, place.substring(7)) : place.startsWith("frutteto/") && Frutteti.tiene(who, place.substring(9));
	}

	private static String comune(String place) {
		return place.split("/")[1];
	}

	private static Component dove(String place) {
		return PaginaVendita.t(place.startsWith("podere/") ? "al_podere" : "al_frutteto", it.trapanimafia.core.provincia.Comuni.of(comune(place)).nome());
	}

	private static boolean vicino(ServerPlayer p, String place) {
		int[] at = Posa.cancello(place);
		return at != null && Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < VICINO;
	}

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Map.Entry<String, Banchetto> e : TUTTI.entrySet()) {
			int[] at = Posa.cancello(e.getKey());
			if (at != null && at[0] >= x0 && at[0] < x0 + side && at[1] >= z0 && at[1] < z0 + side) {
				SetUps.SetUp s = Posa.banchetto(e.getKey(), e.getValue().pezzo());
				if (s == null) {
					return null; // the map is not there yet: asked again
				}
				out.add(s);
			}
		}
		return out;
	}

	/** People talk about somebody: all their stands are better known. */
	public static void noti(String who, int more) {
		TUTTI.values().stream().filter(b -> b.chi.equals(who)).forEach(b -> b.noto = Math.min(100, b.noto + more));
	}

	// ------------------------------------------------------------------ the days

	/** What a piece is worth on a stand in the country, before one's own price: a little less than in town, for who has come as far as there. */
	private static long vale(String item, String town) {
		return Math.max(1, Math.round(BancoMercato.prezzo(item, town, 0) * 0.92 * Quote.mercato().riferimento(town, Domanda.di(item))));
	}

	private static void vive(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		boolean changed = false;
		for (Map.Entry<String, Banchetto> e : List.copyOf(TUTTI.entrySet())) {
			Banchetto b = e.getValue();
			if (!tiene(b.chi, e.getKey())) { // the land is somebody else's now; the money and the goods wait for who had them
				ServerPlayer p = server.getPlayerList().getPlayer(java.util.UUID.fromString(b.chi));
				if (p != null) {
					b.merce.forEach((item, n) -> Raccolti.da(p, item, n));
					if (b.cassetta > 0) {
						Imprese.vende(p, b.cassetta, "trapani_mafia.ledger.banchetto", "");
					}
					TUTTI.remove(e.getKey());
					SetUps.again();
					changed = true;
				}
				continue;
			}
			if (b.giorno >= day) {
				continue;
			}
			String look = b.pezzo();
			for (Banchetto.Venduto v : b.fino(day, item -> vale(item, b.comune))) {
				Quaderni.di(b.chi).ricava(v.cents(), day);
				Quote.vende(server, b.comune, java.util.UUID.fromString(b.chi), v.item(), v.cents(), v.pct());
			}
			Quaderni.salva(server);
			changed = true;
			if (!look.equals(b.pezzo())) {
				SetUps.again();
			}
		}
		if (changed) {
			salva(server);
		}
	}

	/** On Saturdays and Sundays the families come out of town and stop. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (TUTTI.isEmpty() || hour < 9.5 || hour >= 12.8 || CityCalendar.weekday(day) < 5 || r.identity().age() < 18) {
			return null;
		}
		for (Map.Entry<String, Banchetto> e : TUTTI.entrySet()) {
			if (e.getValue().merce.isEmpty()) {
				continue;
			}
			BlockPos at = SetUps.posto(Posa.banchetto(e.getKey()));
			if (at == null || Math.hypot(r.home().doorX() - at.getX(), r.home().doorZ() - at.getZ()) > 1_800) {
				continue;
			}
			long h = CityHash.mix(r.id().getLeastSignificantBits() * 13 + day);
			double comes = 9.5 + Math.floorMod(h >>> 12, 28L) / 10.0;
			if (Math.floorMod(h, 1_000L) < 9 && hour >= comes && hour < comes + 0.5) {
				return new Programme.Duty(Activity.MARKET, at.getX() + (int) Math.floorMod(h >>> 20, 3L) - 1, at.getZ() + (int) Math.floorMod(h >>> 24, 3L) - 1);
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ the sheet

	private static List<PaginaVendita.Riga> righe(Banchetto b, long day) {
		return b.merce.entrySet().stream().map(e -> new PaginaVendita.Riga(e.getKey(), e.getValue(), 0, e.getValue(), prezzo(b, e.getKey()), b.pct(e.getKey()), PaginaVendita.voglia(e.getKey(), b.pct(e.getKey()), day))).toList();
	}

	private static long prezzo(Banchetto b, String item) {
		return Math.max(1, Math.round(vale(item, b.comune) * b.pct(item) / 100.0));
	}

	/** How many pieces of one's own one has in the bag, that would find room. */
	private static int borsa(ServerPlayer p, Banchetto b) {
		Registro r = Quaderni.di(p);
		int n = 0;
		for (String item : List.copyOf(r.miei.keySet())) {
			n += Math.min(Math.min(r.ho(item), Raccolti.ha(p, item)), BancoMercato.prezzo(item, b.comune, 0) > 0 ? b.posto(item) : 0);
		}
		return n;
	}

	private static boolean tocca(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		for (String place : TUTTI.keySet()) {
			BlockPos at = SetUps.posto(Posa.banchetto(place));
			if (at != null && at.distSqr(pos) < 16) {
				Pagine.mostra(p, "banchetto:" + place);
				return true;
			}
		}
		return false;
	}

	private static void tasto(ServerPlayer p, String place, String[] w) {
		MinecraftServer server = p.level().getServer();
		Banchetto b = TUTTI.get(place);
		String who = p.getUUID().toString();
		if (b == null) {
			if (w[0].equals("apri") && tiene(who, place) && EconomyService.pay(p, Tabella.cents("vendita.banchetto"), "trapani_mafia.ledger.banchetto", "")) {
				TUTTI.put(place, Banchetto.nuovo(who, p.getGameProfile().name(), comune(place), Quaderni.giorno(p)));
				salva(server);
				SetUps.again();
			}
			return;
		}
		int k = w.length > 1 && w[1].matches("\\d{1,2}") ? Integer.parseInt(w[1]) : -1;
		List<String> goods = List.copyOf(b.merce.keySet());
		String item = k >= 0 && k < goods.size() ? goods.get(k) : null, look = b.pezzo();
		if (!mio(b, p)) {
			if (w[0].equals("compra") && item != null && vicino(p, place) && EconomyService.pay(p, prezzo(b, item), "trapani_mafia.ledger.banchetto_spesa", b.nome)) {
				long cents = prezzo(b, item);
				b.prende(item, 1);
				b.cassetta += cents;
				b.presi++;
				Quaderni.di(b.chi).ricava(cents, Quaderni.giorno(p));
				Quaderni.salva(server);
				Raccolti.da(p, item, 1);
				suona(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f);
			} else {
				return;
			}
		} else {
			switch (w[0]) {
				case "meno", "piu" -> {
					if (item == null) {
						return;
					}
					b.prezzi.put(item, Domanda.passo(b.pct(item), w[0].equals("piu")));
				}
				case "cassette" -> {
					b.cassette = !b.cassette;
					b.famiglie = b.cassette ? Math.max(b.famiglie, b.noto >= 30 ? 2 : 1) : 0;
				}
				case "togli" -> {
					if (item == null || !vicino(p, place)) {
						return;
					}
					int n = b.merce.get(item);
					b.prende(item, n);
					Quaderni.di(p).sposta(item, n);
					Quaderni.salva(server);
					Raccolti.da(p, item, n);
				}
				case "metti" -> {
					if (!vicino(p, place)) {
						return;
					}
					Registro r = Quaderni.di(p);
					int put = 0;
					for (String one : List.copyOf(r.miei.keySet())) {
						int n = BancoMercato.prezzo(one, b.comune, 0) > 0 ? b.mette(one, Math.min(r.ho(one), Raccolti.ha(p, one))) : 0;
						if (n > 0) {
							Raccolti.prende(p, one, n);
							r.sposta(one, -n);
							put += n;
						}
					}
					Quaderni.salva(server);
					if (put > 0) {
						suona(p, SoundEvents.BARREL_CLOSE, 1.2f);
						p.sendOverlayMessage(Component.translatable(K + "msg.messi", put));
					}
				}
				case "svuota" -> {
					if (b.cassetta <= 0 || !vicino(p, place)) {
						return;
					}
					long cents = b.cassetta;
					b.cassetta = 0;
					b.presi = b.nonPagati = 0;
					suona(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f);
					Imprese.vende(p, cents, "trapani_mafia.ledger.banchetto", "");
					p.sendSystemMessage(Component.translatable(K + "msg.cassetta", Money.format(cents)).withStyle(ChatFormatting.GREEN));
				}
				default -> {
					return;
				}
			}
		}
		salva(server);
		if (!look.equals(b.pezzo())) {
			mostra(p.level(), place, b);
		}
	}

	/** The stand is as full as it is: its blocks change where they are. */
	private static void mostra(ServerLevel city, String place, Banchetto b) {
		BlockPos at = SetUps.posto(Posa.banchetto(place));
		if (at == null) {
			return;
		}
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 2, 2))) {
			BlockState there = city.getBlockState(pos);
			if (BuiltInRegistries.BLOCK.getKey(there.getBlock()).getPath().startsWith("banchetto_podere_")) {
				SetUps.cambia(city, pos.immutable(), SetUps.come(BuiltInRegistries.BLOCK.getValue(it.trapanimafia.core.TrapaniIds.id(b.pezzo())), there));
			}
		}
	}

	private static void suona(ServerPlayer p, net.minecraft.sounds.SoundEvent sound, float pitch) {
		p.level().playSound(null, p.blockPosition(), sound, SoundSource.PLAYERS, 0.7f, pitch);
	}

	/** For a stack that has gone on a stand: nothing else than plain goods. */
	static boolean semplice(ItemStack s) {
		return ItemStack.isSameItemSameComponents(s, new ItemStack(s.getItem()));
	}
}
