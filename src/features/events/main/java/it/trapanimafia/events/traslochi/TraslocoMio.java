package it.trapanimafia.events.traslochi;

import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.abitare.Abitare;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.palazzo.Palazzi;
import it.trapanimafia.realestate.palazzo.Voci;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Moving in (phase 21 [CI-11]): from the page of a new home one chooses the day and whether to call a firm; that morning the van is before the door, the boxes go from it into the home, one at a time
 * in one's arms or on the shoulders of two men. What is in the boxes is a bed, a table, two chairs and the rest of what one needs the first night. The rules are in {@link Trasloco}. Server thread.
 */
public final class TraslocoMio {
	private static final String K = "trapani_mafia.trasloco_mio.";
	private static final DelMondo<Map<String, Trasloco>> TUTTI = new DelMondo<>("traslochi_miei", Codec.unboundedMap(Codec.STRING, Trasloco.CODEC), Map.of());
	/** What comes out of the boxes. */
	static final List<String> CORREDO = List.of("letto_singolo_azzurro", "comodino_castagno", "tavolo_quadri", "sedia_moderna", "sedia_moderna", "appendiabiti", "plafoniera", "foto_famiglia");
	private static final Map<String, FurgoneEntity> FURGONI = new HashMap<>();
	private static final Set<UUID> IN_BRACCIO = new HashSet<>();

	private TraslocoMio() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			FURGONI.clear();
			IN_BRACCIO.clear();
		});
		Abitare.trasloco = (p, key) -> {
			MinecraftServer server = p.level().getServer();
			Ownership o = RealEstateService.proprieta(server, key);
			Trasloco t = TUTTI.di(server).get(key);
			return o != null && (t != null && !t.fatto() || t == null && giorno(server) - o.since() <= Trasloco.ENTRO);
		};
		Pagine.register("trasloco", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Ownership o = mia(p, about);
				MinecraftServer server = p.level().getServer();
				return o == null ? null : scheda(TUTTI.di(server).get(about), o.label(), Trasloco.scatole(Abitare.metri(server, about)), giorno(server));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				TraslocoMio.tasto(p, about, action);
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 10 == 6) {
				passa(level);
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

	private static void salva(MinecraftServer server, String key, Trasloco t) {
		Map<String, Trasloco> all = new HashMap<>(TUTTI.di(server));
		all.put(key, t);
		TUTTI.salva(server, Map.copyOf(all));
	}

	private static MutableComponent t(String what, Object... args) {
		return Component.translatable(K + what, args);
	}

	static Pagina scheda(Trasloco now, String label, int boxes, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).testo(Component.literal(label));
		if (now != null) {
			if (now.fatto()) {
				w.buono(t("fatto"));
			} else {
				w.testo(now.giorno() <= day ? t("oggi") : t("tra_giorni", now.giorno() - day)).testo(t(now.ditta() ? "viene_ditta" : "da_solo"));
				w.dato(t("scatole"), Component.literal(now.portate() + "/" + now.scatole()));
			}
		} else {
			w.piccolo(t("quante", boxes));
			for (int firm = 0; firm < 2; firm++) {
				w.riga().titolo(t(firm == 1 ? "con_ditta" : "con_furgone", Money.format(Trasloco.costo(firm == 1, boxes))));
				for (int k = 0; k < 3; k++) {
					w.tasto(t("giorno." + k, Trasloco.giorno(k, day) - day), "trasloco:" + firm + ":" + k);
				}
			}
			w.riga().avviso(t("domenica"));
		}
		return w.tasto(Component.translatable("trapani_mafia.abitare.tasto.torna"), "trasloco:torna").pagina("trasloco");
	}

	private static void tasto(ServerPlayer p, String key, String action) {
		Ownership o = mia(p, key);
		if (action.equals("torna")) {
			Pagine.apri(p, "casa:" + key);
			return;
		}
		MinecraftServer server = p.level().getServer();
		if (o == null || TUTTI.di(server).containsKey(key) || !action.matches("[01]:[012]")) {
			return;
		}
		boolean firm = action.charAt(0) == '1';
		int boxes = Trasloco.scatole(Abitare.metri(server, key));
		long cost = Trasloco.costo(firm, boxes);
		if (!EconomyService.pay(p, cost, "trapani_mafia.ledger.trasloco", o.label())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cost)).withStyle(ChatFormatting.RED));
			return;
		}
		salva(server, key, new Trasloco(firm, Trasloco.giorno(action.charAt(2) - '0', giorno(server)), boxes, 0, false));
		p.sendSystemMessage(t("prenotato").withStyle(ChatFormatting.GREEN));
	}

	private static Item scatola() {
		var b = ArrediInterni.all().get("scatolone");
		return b == null ? null : b.asItem();
	}

	/** Somebody has put their hands in a van: a box, if it is the van of their own removal. */
	public static boolean usa(ServerPlayer p, FurgoneEntity van) {
		for (Map.Entry<String, FurgoneEntity> e : FURGONI.entrySet()) {
			if (e.getValue() != van) {
				continue;
			}
			Trasloco now = TUTTI.di(p.level().getServer()).get(e.getKey());
			Item box = scatola();
			if (mia(p, e.getKey()) == null || now == null || now.fatto() || box == null) {
				return false;
			}
			if (!IN_BRACCIO.add(p.getUUID())) {
				p.sendOverlayMessage(t("gia_in_braccio").withStyle(ChatFormatting.GOLD));
				return true;
			}
			p.getInventory().placeItemBackInInventory(new ItemStack(box), Prediction.SERVER_ONLY);
			p.sendOverlayMessage(t("in_braccio").withStyle(ChatFormatting.YELLOW));
			p.level().playSound(null, p.blockPosition(), SoundEvents.BARREL_CLOSE, SoundSource.PLAYERS, 1f, 0.7f);
			return true;
		}
		return false;
	}

	private static void passa(ServerLevel city) {
		MinecraftServer server = city.getServer();
		long day = giorno(server);
		double hour = CityCalendar.hour(server.overworld().getOverworldClockTime());
		for (Map.Entry<String, Trasloco> e : List.copyOf(TUTTI.di(server).entrySet())) {
			String key = e.getKey();
			Trasloco now = e.getValue();
			Ownership o = RealEstateService.proprieta(server, key);
			if (now.fatto() || day < now.giorno() || o == null) {
				via(key);
				if (o == null) {
					Map<String, Trasloco> all = new HashMap<>(TUTTI.di(server));
					all.remove(key);
					TUTTI.salva(server, Map.copyOf(all));
				}
				continue;
			}
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(o.owner()));
			if (p == null) {
				via(key);
				continue;
			}
			if (day > now.giorno() || hour >= Trasloco.ALLE) { // tomorrow again; the hired van is to be paid again
				via(key);
				if (IN_BRACCIO.remove(p.getUUID())) {
					posa(p);
				}
				if (!now.ditta()) {
					EconomyService.pay(p, Trasloco.ANCORA, "trapani_mafia.ledger.trasloco", o.label());
				}
				salva(server, key, new Trasloco(now.ditta(), day, now.scatole(), now.portate(), false).domani());
				PhoneService.notify(p, t("mittente"), "trasloco", t(now.ditta() ? "sms.domani_ditta" : "sms.domani", now.scatole() - now.portate(), Money.format(Trasloco.ANCORA)));
				continue;
			}
			if (hour < Trasloco.DALLE) {
				continue;
			}
			furgone(city, key, o);
			Trasloco next = now;
			if (now.ditta()) {
				for (int k = 0; k < 2; k++) {
					CittadinoEntity man = InServizio.tiene(city, "trasloco/" + key + "/" + k, o.x() + (k == 0 ? 1 : -1), o.z() + 1, Abito.MURATORE, k == 0 ? Accessorio.SCATOLA_TRASLOCO : null);
					if (man != null && city.getRandom().nextInt(30) == 0) {
						city.playSound(null, man.blockPosition(), SoundEvents.BARREL_CLOSE, SoundSource.NEUTRAL, 0.8f, 0.7f);
					}
				}
				next = now.porta(now.daSoli(hour));
			} else if (IN_BRACCIO.contains(p.getUUID()) && p.level() == city && o.equals(RealEstateService.casaIn(server, p.getBlockX(), p.getBlockZ()))
					&& Math.hypot(p.getX() - o.x(), p.getZ() - o.z()) >= 2.5) {
				IN_BRACCIO.remove(p.getUUID());
				posa(p);
				next = now.porta(now.portate() + 1);
				city.playSound(null, p.blockPosition(), SoundEvents.BARREL_CLOSE, SoundSource.PLAYERS, 1f, 0.6f);
				p.sendOverlayMessage(t("posata", next.portate(), next.scatole()).withStyle(ChatFormatting.GOLD));
			}
			if (!next.equals(now)) {
				salva(server, key, next);
				if (next.fatto()) {
					fine(p, key, next, day);
				}
			}
		}
	}

	/** The box one had in one's arms is on the floor. */
	private static void posa(ServerPlayer p) {
		Item box = scatola();
		if (box != null) {
			p.getInventory().clearOrCountMatchingItems(s -> s.is(box), false, 1, p.inventoryMenu.getCraftSlots());
		}
	}

	private static void fine(ServerPlayer p, String key, Trasloco t, long day) {
		for (String id : CORREDO) {
			var b = ArrediInterni.all().get(id);
			if (b != null) {
				p.getInventory().placeItemBackInInventory(new ItemStack(b), Prediction.SERVER_ONLY);
			}
		}
		MinecraftServer server = p.level().getServer();
		Palazzi.voce(server, key, Voci.Fatto.TRASLOCO);
		if (Trasloco.disturba(day)) {
			Abitare.stima(server, key, -4);
		}
		p.sendSystemMessage(t(t.ditta() ? "finito_ditta" : "finito").withStyle(ChatFormatting.GREEN));
		p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 0.7f, 1f);
	}

	/** The van before the door, with its back open. */
	private static void furgone(ServerLevel city, String key, Ownership o) {
		FurgoneEntity van = FURGONI.get(key);
		CityRepository.Loaded data = CityRepository.ready(o.x(), o.z());
		CityLocator.StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, o.x(), o.z(), 30);
		double[] at = hit == null ? null : RoadWalk.park(hit.road(), o.x(), o.z());
		if (at == null) {
			return;
		}
		if (van == null || van.isRemoved()) {
			if (city.getChunkSource().getChunkNow((int) Math.floor(at[0]) >> 4, (int) Math.floor(at[1]) >> 4) == null) {
				return;
			}
			van = EventsFeature.FURGONE.create(city, EntitySpawnReason.EVENT);
			if (van == null) {
				return;
			}
			van.keep(at[0], CityTerrain.standY(at[0], at[1]), at[1], (float) at[2]);
			city.addFreshEntity(van);
			FURGONI.put(key, van);
		}
		van.keep(at[0], CityTerrain.standY(at[0], at[1]), at[1], (float) at[2]);
		van.open(true);
	}

	private static void via(String key) {
		FurgoneEntity van = FURGONI.remove(key);
		if (van != null) {
			van.discard();
		}
	}
}
