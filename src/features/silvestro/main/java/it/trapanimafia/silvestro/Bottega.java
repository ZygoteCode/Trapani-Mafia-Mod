package it.trapanimafia.silvestro;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.Vendita.Esito;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.live.LotLife;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The party shops (phase 31 [CB-3, CB-6]): three, with a name of ours, open all the year for paper hats and balloons; in the last days of December they have a licence for what sparkles and, behind a lock, for what bangs. Whoever is behind the
 * counter asks for a paper first, and shows the label before the price. In the supermarkets, at the tobacconist's and at the stationer's there is a little of what only gives light. Server thread.
 */
final class Bottega {
	/** One of them: its name, where it is looked for. */
	record Una(String id, String nome, int x, int z) {
	}

	static final List<Una> TUTTE = OurPlaces.feste().stream().map(p -> new Una(p.name().substring(p.name().lastIndexOf(' ') + 1).toLowerCase(java.util.Locale.ROOT), p.name(), p.doorX(), p.doorZ())).toList();
	private static final int VICINO = 150;
	private static final String KIND = "bottega_festa", T = "trapani_mafia.silvestro.bottega.";
	/** Who has shown a paper today; what has been taken from each shelf today. */
	private static final Map<UUID, Long> VISTI = new HashMap<>();
	private static final Map<String, Integer> PRESI = new HashMap<>();
	private static final Set<UUID> APPENA = new HashSet<>();
	private static long giorno = Long.MIN_VALUE;

	private Bottega() {
	}

	static void clear() {
		VISTI.clear();
		PRESI.clear();
		APPENA.clear();
		giorno = Long.MIN_VALUE;
	}

	static Una di(String id) {
		return TUTTE.stream().filter(b -> b.id.equals(id)).findFirst().orElse(null);
	}

	/** Where a shop is, once its square of the map has been read; null before. */
	static OurPlaces.Place luogo(Una b) {
		CityRepository.Loaded l = CityRepository.ready(b.x, b.z);
		return l == null ? null : OurPlaces.all(l.data(), l.index()).stream().filter(p -> p.trade() == Trade.FESTA && p.name().equals(b.nome)).findFirst().orElse(null);
	}

	static boolean aperta(long day, double hour) {
		double[] h = LotLife.oreFesta(day);
		for (int k = 0; k + 1 < h.length; k += 2) {
			if (hour >= h[k] && hour < h[k + 1]) {
				return true;
			}
		}
		return false;
	}

	/** Before the door: x, z and the way out to the street; null before its square of the map has been read. */
	static int[] fuori(Una b) {
		CityRepository.Loaded l = CityRepository.ready(b.x, b.z);
		OurPlaces.Place at = luogo(b);
		int[] out = at == null || l == null ? null : CityTerrain.doorSide(l.data(), l.index(), at.doorX(), at.doorZ());
		return out == null ? null : new int[] {out[0], out[1], it.trapanimafia.armi.Largo.verso(out[0] - at.doorX(), out[1] - at.doorZ())};
	}

	static void register() {
		Usi.on((p, level, pos, state) -> {
			Una b = qui(p);
			if (b == null) {
				return false;
			}
			CittadinoEntity who = mastro(b);
			if (who == null) {
				p.sendOverlayMessage(Component.translatable(T + "nessuno").withStyle(ChatFormatting.GRAY));
				return true;
			}
			who.face(p, 80);
			Pagine.mostra(p, KIND + ":" + b.id);
			return true;
		}, "banco_festa");
		Usi.on((p, level, pos, state) -> {
			p.sendOverlayMessage(Component.translatable(T + "chiave").withStyle(ChatFormatting.GRAY));
			return true;
		}, "vetrina_botti");
		Usi.on((p, level, pos, state) -> {
			p.sendOverlayMessage(Component.translatable(T + "legge").withStyle(ChatFormatting.GRAY));
			return true;
		}, "cartello_botti");
		Usi.on((p, level, pos, state) -> {
			p.sendOverlayMessage(Component.translatable(T + "dentro").withStyle(ChatFormatting.GRAY));
			return true;
		}, "espositore_luci", "espositore_stelline");
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				String[] w = about.split("/");
				Una b = di(w[0]);
				if (b == null) {
					return null;
				}
				long day = Libretto.giorno(p);
				double hour = Libretto.ora(p);
				if (w.length > 1 && w[1].equals("ordinanza")) {
					return Libretto.ordinanza(Libretto.comune(p), day);
				}
				if (w.length > 1 && (w[1].equals("luci") || w[1].equals("vetro"))) {
					return PaginaBottega.scaffale(b.nome, w[1].equals("vetro"), one -> restano(b, one, day, hour));
				}
				Prodotto one = w.length > 2 ? Catalogo.di(w[2]) : null;
				if (one != null) {
					return PaginaBottega.una(one, restano(b, one, day, hour), Ordinanza.vieta(one, Libretto.comune(p), day, false), APPENA.contains(p.getUUID()));
				}
				Esito open = Vendita.aperta(day, hour) ? Esito.SI : Esito.STAGIONE;
				return PaginaBottega.ingresso(b.id, b.nome, open, Ordinanza.regola(Libretto.comune(p), day) != Ordinanza.Regola.NESSUNA, VISTI.getOrDefault(p.getUUID(), -1L) == day, Annali.di(p).negato() == day);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Una b = di(about.split("/")[0]);
				if (b == null || mastro(b) == null) {
					return;
				}
				APPENA.remove(p.getUUID());
				switch (action) {
					case "luci", "ordinanza" -> Pagine.apri(p, KIND + ":" + b.id + "/" + action);
					case "documento" -> {
						VISTI.put(p.getUUID(), Libretto.giorno(p));
						gesto(b, Gesto.LEVA_OCCHIALI);
						Pagine.apri(p, KIND + ":" + b.id);
					}
					case "vetro" -> Pagine.apri(p, KIND + ":" + b.id + (VISTI.getOrDefault(p.getUUID(), -1L) == Libretto.giorno(p) ? "/vetro" : ""));
					case "indietro" -> Pagine.apri(p, KIND + ":" + b.id);
					default -> {
						Prodotto one = action.contains("/") ? Catalogo.di(action.substring(action.indexOf('/') + 1)) : null;
						if (one != null && action.startsWith("compra/")) {
							compra(p, b, one);
						}
						if (one != null) {
							Pagine.apri(p, KIND + ":" + b.id + "/una/" + one.id());
						}
					}
				}
			}
		});
		ShopCatalog.stagionale(Bottega::scaffaletto);
		ShopCatalog.stagionale(Bottega::tavola);
	}

	/** Four things that only give light, in the other shops that may have some: which ones depends on the shop. */
	static List<ShopCatalog.Offer> scaffaletto(PoiKind kind, long ref, long day) {
		String shop = switch (kind) {
			case SUPERMARKET -> Vendita.SUPERMERCATO;
			case TOBACCO -> Vendita.TABACCHI;
			case BOOKS, NEWSAGENT -> Vendita.CARTOLERIA;
			default -> null;
		};
		if (shop == null || !SanSilvestro.stagione(day)) {
			return List.of();
		}
		List<Prodotto> may = Vendita.scaffale(shop).stream().filter(p -> !p.vietato()).toList();
		List<ShopCatalog.Offer> out = new ArrayList<>();
		int from = (int) Math.floorMod(CityHash.mix(ref), (long) may.size());
		for (int k = 0; k < 4; k++) {
			Prodotto p = may.get((from + k * 3) % may.size());
			if (out.stream().noneMatch(o -> o.itemId().endsWith(p.cosa()))) {
				out.add(new ShopCatalog.Offer("trapani_mafia:" + p.cosa(), Math.max(10, Math.round(p.prezzo() / (double) p.pezzi() / 5) * 5), 30));
			}
		}
		return List.copyOf(out);
	}

	/** What goes on the table of the last evening of the year [CB-14]: where one buys it on any other day. */
	static List<ShopCatalog.Offer> tavola(PoiKind kind, long ref, long day) {
		if (!SanSilvestro.stagione(day)) {
			return List.of();
		}
		return switch (kind) {
			case BAKERY -> List.of(new ShopCatalog.Offer("trapani_mafia:sfincione", 450, 24));
			case PASTRY -> List.of(new ShopCatalog.Offer("trapani_mafia:cassata", 1_800, 10));
			case BUTCHER -> List.of(new ShopCatalog.Offer("trapani_mafia:involtini", 700, 20));
			case SUPERMARKET, CONVENIENCE -> List.of(new ShopCatalog.Offer("trapani_mafia:lenticchie", 380, 40), new ShopCatalog.Offer("trapani_mafia:bollicine", 650, 40));
			case BAR, CAFE, WINE -> List.of(new ShopCatalog.Offer("trapani_mafia:bollicine", 900, 20));
			default -> List.of();
		};
	}

	/** The shop a player is in, or null. */
	static Una qui(ServerPlayer p) {
		for (Una b : TUTTE) {
			if (Math.abs(p.getX() - b.x) < 160 && Math.abs(p.getZ() - b.z) < 160) {
				OurPlaces.Place at = luogo(b);
				return at != null && Math.hypot(p.getX() - at.doorX(), p.getZ() - at.doorZ()) < 32 ? b : null;
			}
		}
		return null;
	}

	/** Who is behind the counter now, or null. */
	static CittadinoEntity mastro(Una b) {
		UUID who = Custodi.chi("festa/" + b.id);
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}

	private static void gesto(Una b, Gesto g) {
		CittadinoEntity who = mastro(b);
		if (who != null) {
			who.gesture(g);
		}
	}

	private static int porta(Una b) {
		return b.x * 31 + b.z;
	}

	private static int restano(Una b, Prodotto p, long day, double hour) {
		oggi(day);
		return Scorte.restano(porta(b), p, day, hour, PRESI.getOrDefault(b.id + "/" + p.id(), 0));
	}

	private static void oggi(long day) {
		if (day != giorno) {
			giorno = day;
			PRESI.clear();
		}
	}

	private static void compra(ServerPlayer p, Una b, Prodotto what) {
		long day = Libretto.giorno(p);
		double hour = Libretto.ora(p);
		boolean shown = VISTI.getOrDefault(p.getUUID(), -1L) == day;
		if (Vendita.chiede(what.categoria() == Catalogo.Categoria.F1 || shown ? 30 : 0, what, Vendita.FESTA, day, hour) != Esito.SI || restano(b, what, day, hour) <= 0 || Annali.di(p).negato() == day) {
			return;
		}
		if (!EconomyService.pay(p, what.prezzo(), "trapani_mafia.ledger.botti", b.nome)) {
			p.sendOverlayMessage(Component.translatable(T + "soldi").withStyle(ChatFormatting.YELLOW));
			return;
		}
		PRESI.merge(b.id + "/" + what.id(), 1, Integer::sum);
		Bilancio.segna(p.level().getServer(), day, Bilancio.Che.SPESO, (int) (what.prezzo() / 100));
		Annali.cambia(p, d -> d.speso(what.prezzo()));
		ItemStack pack = new ItemStack(SilvestroFeature.cosa(what), what.pezzi());
		if (!p.getInventory().add(pack)) {
			p.drop(pack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		APPENA.add(p.getUUID());
		p.level().playSound(null, p.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8f, 1);
		gesto(b, Gesto.PORGE);
		if (what.vietato()) {
			TrapaniScheduler.later(40, server -> Ragazzo.aspetta(p, b));
		}
	}

	// ------------------------------------------------------------------ every second

	static void tick(ServerLevel city, long day, double hour) {
		for (Una b : TUTTE) {
			if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - b.x, p.getZ() - b.z) < VICINO)) {
				continue;
			}
			OurPlaces.Place at = luogo(b);
			if (at == null || !aperta(day, hour)) {
				continue;
			}
			Premises.Place in = Premises.at(at.doorX(), at.doorZ(), Util.backgroundExecutor());
			if (in != null && !in.posts().isEmpty()) {
				Premises.Spot s = in.posts().getFirst();
				Custodi.tiene(city, "festa/" + b.id, 4_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 45, s.x(), s.y(), s.z(), s.way(), null, null, null, Gesto.ASCIUGA);
			}
			fila(city, b, day, hour);
		}
	}

	/** How many wait outside: on the last two days of the season, before lunch and before supper. Pure. */
	static int inFila(long day, double hour) {
		Fase f = SanSilvestro.di(day);
		boolean busy = hour >= 10 && hour < 13 || hour >= 16.5 && hour < 18.9;
		return f == Fase.SILVESTRO && busy ? 6 : f == Fase.STAGIONE && busy ? 3 : 0;
	}

	private static void fila(ServerLevel city, Una b, long day, double hour) {
		int many = inFila(day, hour);
		int[] out = many == 0 ? null : fuori(b);
		if (out == null) {
			return;
		}
		int dx = out[2] == 1 ? 1 : out[2] == 3 ? -1 : 0, dz = out[2] == 2 ? 1 : out[2] == 0 ? -1 : 0;
		for (int k = 0; k < many; k++) { // along the wall, one behind the other
			int x = out[0] + dz * (2 + k + k / 3), z = out[1] - dx * (2 + k + k / 3), way = dz != 0 ? (dz > 0 ? 3 : 1) : (dx > 0 ? 2 : 0);
			int y = CityTerrain.standY(x, z);
			if (!it.trapanimafia.armi.Largo.mondo(city).di(x, y, z)) {
				break;
			}
			Custodi.tiene(city, "fila_festa/" + b.id + k, 900, r -> Custodi.ADULTI.test(r) && r.identity().age() < 66, x, y, z, way, null, null, k % 3 == 1 ? Accessorio.BUSTA_NEGOZIO : null, k % 3 == 0 ? Gesto.CHIACCHIERA : k % 3 == 1 ? Gesto.GUARDA_OROLOGIO : Gesto.BRACCIA_CONSERTE);
		}
	}
}
