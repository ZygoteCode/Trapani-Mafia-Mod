package it.trapanimafia.realestate.bottega;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.bottega.Gestione.Assortimento;
import it.trapanimafia.realestate.bottega.Gestione.Orario;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Bottega;
import it.trapanimafia.world.guide.Luoghi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

/** The shops of the players as they run them (phase 22 [CO-48]); their hours go to every map. The rules are in {@link Gestione}. Server thread. */
public final class Botteghe {
	private static final DelMondo<Map<String, Gestione>> GESTIONI = new DelMondo<>("gestione_botteghe", Codec.unboundedMap(Codec.STRING, Gestione.CODEC), Map.of());

	/** Server -> client: the hours of the shops of the players, by the number of the shop: the number of the hours, sixteen more when it is open on Sundays too. */
	public record OrariPropri(Map<Long, Integer> ore) implements CustomPacketPayload {
		public static final Type<OrariPropri> TYPE = new Type<>(TrapaniIds.id("orari_propri"));
		public static final StreamCodec<RegistryFriendlyByteBuf, OrariPropri> CODEC = StreamCodec.composite(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.VAR_LONG, ByteBufCodecs.VAR_INT, 512), o -> new HashMap<>(o.ore), OrariPropri::new);

		@Override
		public Type<OrariPropri> type() {
			return TYPE;
		}
	}

	/** Other papers of a shop, kept by later features: what the button says, the kind of the page; the page is about the shop. */
	private record Altro(String testo, String pagina, java.util.function.BiPredicate<MinecraftServer, String> quando) {
	}

	private static final java.util.List<Altro> ALTRI = new java.util.ArrayList<>();

	/** Adds a button to the register of every shop. */
	public static void altro(String textKey, String page) {
		altro(textKey, page, (server, key) -> true);
	}

	/** The same, only for the shops it is about. */
	public static void altro(String textKey, String page, java.util.function.BiPredicate<MinecraftServer, String> when) {
		ALTRI.add(new Altro(textKey, page, when));
	}

	/** A shop that opens today: everything in the middle, and customers who have yet to come. */
	static void nuova(MinecraftServer server, String key, double faith) {
		Gestione g = Gestione.NUOVA;
		salva(server, key, new Gestione(g.orario(), g.prezzi(), g.assortimento(), g.domenica(), g.inRegola(), faith, g.registro(), g.ultimo()));
		dichiara(server);
	}

	private Botteghe() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(OrariPropri.TYPE, OrariPropri.CODEC);
		ServerLifecycleEvents.SERVER_STARTED.register(Botteghe::dichiara);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> Bottega.proprie(Map.of()));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerPlayNetworking.send(handler.player, new OrariPropri(orari(server))));
		Pagine.register("bottega", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Ownership o = mia(p, about);
				if (o == null) {
					return null;
				}
				Pagina own = PaginaBottega.di(di(p.level().getServer(), about), o.label(), RealEstateService.conDipendente(p.level().getServer(), about));
				java.util.List<Pagina.Voce> all = new java.util.ArrayList<>(own.voci());
				ALTRI.stream().filter(a -> a.quando.test(p.level().getServer(), about)).forEach(a -> all.add(new Pagina.Voce(Pagina.Tipo.TASTO, Component.translatable(a.testo), Component.empty(), "bottega:altro:" + a.pagina)));
				return new Pagina(own.id(), java.util.List.copyOf(all));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.startsWith("altro:") && ALTRI.stream().anyMatch(a -> a.pagina.equals(action.substring(6)))) {
					Pagine.apri(p, action.substring(6) + ":" + about);
					return;
				}
				Botteghe.tasto(p, about, action);
			}
		});
	}

	private static Ownership mia(ServerPlayer p, String key) {
		Ownership o = RealEstateService.proprieta(p.level().getServer(), key);
		return o != null && o.ownedBy(p.getUUID()) && o.kind().equals(RealEstateService.BUSINESS) ? o : null;
	}

	/** How a shop of a player is run. */
	public static Gestione gestione(MinecraftServer server, String key) {
		return di(server, key);
	}

	static Gestione di(MinecraftServer server, String key) {
		return GESTIONI.di(server).getOrDefault(key, Gestione.NUOVA);
	}

	private static void salva(MinecraftServer server, String key, Gestione g) {
		Map<String, Gestione> all = new HashMap<>(GESTIONI.di(server));
		all.put(key, g);
		GESTIONI.salva(server, Map.copyOf(all));
	}

	/** The hours of the shops whose owners have decided something. */
	private static Map<Long, Integer> orari(MinecraftServer server) {
		Map<Long, Integer> out = new HashMap<>();
		GESTIONI.di(server).forEach((key, g) -> {
			if (key.startsWith("shop/") && out.size() < 500) {
				out.put(Long.parseLong(key.substring(5)), g.orario().ordinal() + (g.domenica() ? 16 : 0));
			}
		});
		return out;
	}

	/** Tells the shutters, the shopkeepers and the maps. */
	private static void dichiara(MinecraftServer server) {
		Map<Long, Integer> all = orari(server);
		applica(all);
		server.getPlayerList().getPlayers().forEach(p -> ServerPlayNetworking.send(p, new OrariPropri(all)));
	}

	/** What the numbers mean, on either side. */
	public static void applica(Map<Long, Integer> hours) {
		Map<Long, Bottega.Propria> out = new HashMap<>();
		hours.forEach((ref, n) -> out.put(ref, new Bottega.Propria(Orario.values()[(n & 15) % Orario.values().length].ore(), (n & 16) != 0)));
		Bottega.proprie(Map.copyOf(out));
	}

	private static void tasto(ServerPlayer p, String key, String action) {
		if (mia(p, key) == null) {
			return;
		}
		MinecraftServer server = p.level().getServer();
		Gestione g = di(server, key);
		String[] w = action.split(":");
		String what = w.length > 1 ? w[1] : "";
		switch (w[0]) {
			case "orario" -> {
				for (Orario o : Orario.values()) {
					g = o.name().equals(what) ? g.con(o) : g;
				}
			}
			case "domenica" -> g = g.laDomenica(!g.domenica());
			case "prezzi" -> {
				for (int pct : Gestione.PREZZI) {
					g = String.valueOf(pct).equals(what) ? g.con(pct) : g;
				}
			}
			case "assortimento" -> {
				for (Assortimento a : Assortimento.values()) {
					g = a.name().equals(what) ? g.con(a) : g;
				}
			}
			case "regola" -> g = g.regola(!g.inRegola());
			default -> {
			}
		}
		salva(server, key, g);
		dichiara(server);
	}

	/** How many more customers a place brings to a trade on a day, one for the usual (phase 28 [FA-8]: the barracks round the corner). */
	@FunctionalInterface
	public interface Affluenza {
		double di(PoiKind kind, long ref, long day);
	}

	public static volatile Affluenza affluenza = (kind, ref, day) -> 1;

	/** The day of a shop when the morning comes: what is left of it, that may be less than nothing. */
	public static long giornata(ServerPlayer owner, String key, Ownership o, long base, long day) {
		MinecraftServer server = owner.level().getServer();
		Poi shop = Luoghi.di(Long.parseLong(key.substring(5)), o.x(), o.z());
		Contratto lease = Locali.di(server, key);
		PoiKind trade = lease != null ? lease.mestiere() : shop == null ? PoiKind.SHOP_OTHER : shop.kind();
		Gestione.Giornata g = di(server, key).lavora(key, trade, Math.round(base * affluenza.di(trade, Long.parseLong(key.substring(5)), day)), day, RealEstateService.conDipendente(server, key));
		salva(server, key, g.dopo());
		if (g.multa() != null) {
			owner.sendSystemMessage(Component.translatable(PaginaBottega.K + "multa." + g.multa(), o.label(), Money.format(g.multa().equals("prezzi") ? Gestione.MULTA_PREZZI : Gestione.MULTA_IGIENE)).withStyle(ChatFormatting.RED));
		}
		return g.resta();
	}
}
