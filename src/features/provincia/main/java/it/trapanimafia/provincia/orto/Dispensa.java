package it.trapanimafia.provincia.orto;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.guide.Guida;
import it.trapanimafia.world.guide.Luoghi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What one does with what one has grown (phase 25 [IT-22 to IT-24, IT-30, IT-31]): the sauce in the pot, the strattu and the tomatoes in the sun, the aubergines in oil; the order of a trattoria taken to its
 * door; the box for some families every Saturday. What is made in the courtyard is for the house and for presents: to sell it takes a kitchen with its papers. Server thread.
 */
public final class Dispensa {
	private static final String K = "trapani_mafia.dispensa.";
	private record Fuoco(BlockPos dove, Salsa salsa) {
	}

	private static final Map<UUID, Fuoco> FUOCHI = new HashMap<>();
	/** The bottles of sauce the board takes, the tomatoes the rack takes; what comes off them. */
	static final int BOTTIGLIE = 4, POMODORI = 12;

	private Dispensa() {
	}

	static void register() {
		Usi.on(Dispensa::quadara, "quadara");
		Usi.on(Dispensa::tavola, "scannaturu_fresco", "scannaturu_scuro", "graticcio_pomodori", "tavolo_lungo");
		Pagine.register("dispensa", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Orto o = Orti.di(about);
				return o == null || !Orti.mio(o, p) ? null : Dispensa.pagina(o, proposta(o, Orti.giorno(p)), conta(p, o), Orti.giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Dispensa.tasto(p, about, action);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> FUOCHI.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (Iterator<Map.Entry<UUID, Fuoco>> i = FUOCHI.entrySet().iterator(); i.hasNext(); ) {
				Map.Entry<UUID, Fuoco> e = i.next();
				ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
				if (p == null || e.getValue().dove.distToCenterSqr(p.getX(), p.getY(), p.getZ()) > 30) {
					if (p != null) { // the tomatoes are not lost: they come back, a little cooked
						da(p, "trapani_mafia:pomodori", e.getValue().salsa.pomodori());
					}
					i.remove();
				} else if (server.getTickCount() % 2 == 0) {
					Salsa s = e.getValue().salsa;
					p.sendOverlayMessage(Component.empty().append(Component.translatable(K + "passo." + Salsa.PASSI[s.passo()])).append(" " + s.riga(server.getTickCount())));
				}
			}
			if (server.getTickCount() % 20 == 3) {
				server.getPlayerList().getPlayers().forEach(Dispensa::consegna);
			}
		});
		// who leaves in the middle takes the tomatoes home
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			Fuoco f = FUOCHI.remove(handler.player.getUUID());
			if (f != null) {
				da(handler.player, "trapani_mafia:pomodori", f.salsa.pomodori());
			}
		});
	}

	private static Item cosa(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	private static void da(ServerPlayer p, String id, int n) {
		for (int left = n; left > 0; left -= 16) {
			p.getInventory().placeItemBackInInventory(new ItemStack(cosa(id), Math.min(16, left)), Prediction.SERVER_ONLY);
		}
	}

	private static int ha(ServerPlayer p, String id) {
		return p.getInventory().countItem(cosa(id));
	}

	private static void prende(ServerPlayer p, String id, int n) {
		Item item = cosa(id);
		p.getInventory().clearOrCountMatchingItems(s -> s.is(item), false, n, p.inventoryMenu.getCraftSlots());
	}

	private static Orto mio(ServerPlayer p, BlockPos pos) {
		Orto o = Orti.di(Orti.dove(pos, new BlockPos[1]));
		return o == null || !Orti.mio(o, p) ? null : o;
	}

	// ------------------------------------------------------------------ the pot and the board

	public static boolean quadara(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		if (mio(p, pos) == null) {
			return false;
		}
		long now = city.getServer().getTickCount();
		Fuoco f = FUOCHI.get(p.getUUID());
		if (f != null) {
			if (now < f.salsa.da()) {
				return true;
			}
			int worth = f.salsa.vale(now);
			Salsa next = f.salsa.colpo(now);
			city.playSound(null, pos, worth >= 2 ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.8f, 0.9f + worth * 0.15f);
			if (!next.finita()) {
				FUOCHI.put(p.getUUID(), new Fuoco(f.dove, next));
				return true;
			}
			FUOCHI.remove(p.getUUID());
			da(p, "trapani_mafia:salsa_pomodoro", next.bottiglie());
			city.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1, 1);
			p.sendSystemMessage(Component.translatable(K + (next.punti() >= 10 ? "salsa.bene" : next.punti() >= 6 ? "salsa.cosi" : "salsa.male"), next.bottiglie()).withStyle(ChatFormatting.GREEN));
			for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(12, 4, 12), e -> e.resident() != null)) {
				e.resident().relation(p.getUUID()).changeAffinity(1);
				ResidentsFeature.markDirty();
			}
			return true;
		}
		if (p.getMainHandItem().is(cosa("trapani_mafia:melanzane"))) {
			if (ha(p, "trapani_mafia:melanzane") >= 6 && ha(p, "trapani_mafia:olio_nuovo") >= 1) {
				prende(p, "trapani_mafia:melanzane", 6);
				prende(p, "trapani_mafia:olio_nuovo", 1);
				da(p, "trapani_mafia:melanzane_sottolio", 3);
				city.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1, 0.8f);
				p.sendOverlayMessage(Component.translatable(K + "sottolio"));
			} else {
				p.sendOverlayMessage(Component.translatable(K + "sottolio_manca"));
			}
			return true;
		}
		int month = Tempo.mese(Orti.giorno(p)), have = ha(p, "trapani_mafia:pomodori");
		if (month < 6 || month > 10 || have < Salsa.MINIMO) {
			p.sendOverlayMessage(Component.translatable(K + (month < 6 || month > 10 ? "salsa.fuori" : "salsa.pochi"), Salsa.MINIMO));
			return true;
		}
		Salsa s = Salsa.nuova(have, now + 10);
		prende(p, "trapani_mafia:pomodori", s.pomodori());
		FUOCHI.put(p.getUUID(), new Fuoco(pos.immutable(), s));
		p.sendSystemMessage(Component.translatable(K + "salsa.via", s.pomodori()).withStyle(ChatFormatting.YELLOW));
		return true;
	}

	/** The board in the sun: sauce becomes strattu, tomatoes cut in two dry; three days of good weather. */
	public static boolean tavola(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		Orto o = mio(p, pos);
		if (o == null) {
			return false;
		}
		if (o.pronta()) {
			boolean paste = o.tavola.equals("strattu");
			da(p, paste ? "trapani_mafia:strattu" : "trapani_mafia:pomodori_secchi", paste ? o.tavolaQuanti / BOTTIGLIE : o.tavolaQuanti / 3);
			p.sendSystemMessage(Component.translatable(K + (paste ? "strattu.pronto" : "secchi.pronti")).withStyle(ChatFormatting.GREEN));
			stende(city, o, "", 0);
		} else if (!o.tavola.isEmpty()) {
			p.sendOverlayMessage(Component.translatable(K + "sole", PaginaOrto.giorni(Orto.SOLE - o.sole)));
			return true;
		} else if (ha(p, "trapani_mafia:salsa_pomodoro") >= BOTTIGLIE && !p.getMainHandItem().is(cosa("trapani_mafia:pomodori"))) {
			int n = Math.min(3 * BOTTIGLIE, ha(p, "trapani_mafia:salsa_pomodoro") / BOTTIGLIE * BOTTIGLIE);
			prende(p, "trapani_mafia:salsa_pomodoro", n);
			stende(city, o, "strattu", n);
			p.sendOverlayMessage(Component.translatable(K + "strattu.steso"));
		} else if (ha(p, "trapani_mafia:pomodori") >= POMODORI && ha(p, "trapani_mafia:sale_trapani") >= 1) {
			prende(p, "trapani_mafia:pomodori", POMODORI);
			prende(p, "trapani_mafia:sale_trapani", 1);
			stende(city, o, "secchi", POMODORI);
			p.sendOverlayMessage(Component.translatable(K + "secchi.stesi"));
		} else {
			p.sendOverlayMessage(Component.translatable(K + "tavola_come", BOTTIGLIE, POMODORI));
			return true;
		}
		city.playSound(null, pos, SoundEvents.CROP_PLANTED.value(), SoundSource.BLOCKS, 0.8f, 0.7f);
		Orti.salva(city.getServer());
		return true;
	}

	/** The board has something else on it: both its halves change, wherever one has touched it. */
	private static void stende(ServerLevel city, Orto o, String what, int many) {
		o.tavola = what;
		o.tavolaQuanti = many;
		o.sole = 0;
		BlockPos sign = it.trapanimafia.world.live.SetUps.posto(Lotti.nome(o.comune, o.lotto));
		String piece = o.pezzoTavola().isEmpty() ? "tavolo_lungo" : o.pezzoTavola();
		for (int k = -2; sign != null && k <= 2; k++) {
			BlockPos at = sign.offset(9, 0, 2 + k);
			BlockState there = city.getBlockState(at);
			String name = BuiltInRegistries.BLOCK.getKey(there.getBlock()).getPath();
			if (name.startsWith("scannaturu") || name.equals("graticcio_pomodori") || name.equals("tavolo_lungo")) {
				it.trapanimafia.world.live.SetUps.cambia(city, at, it.trapanimafia.world.live.SetUps.come(BuiltInRegistries.BLOCK.getValue(TrapaniIds.id(piece)), there));
			}
		}
	}

	// ------------------------------------------------------------------ the orders and the Saturday box

	/** What a trattoria of the town asks for today; null when nobody calls, or while the map is not there. */
	private static Ordine proposta(Orto o, long day) {
		if (o.chiuso == day / 2) {
			return null;
		}
		int[] sign = Lotti.di(it.trapanimafia.core.provincia.Comuni.of(o.comune)).get(o.lotto);
		CityRepository.Loaded data = CityRepository.ready(sign[0], sign[1]);
		if (data == null) {
			return null;
		}
		List<String> names = new ArrayList<>();
		List<int[]> doors = new ArrayList<>();
		for (var poi : Luoghi.vicini(data, sign[0], sign[1], 1_800, k -> k == PoiKind.RESTAURANT)) {
			String name = data.data().string(poi.name());
			if (name != null && !name.isEmpty() && names.size() < 9) {
				names.add(name);
				doors.add(Guida.door(data, poi));
			}
		}
		return Ordine.di(o.comune, day, names, doors, ShopCatalog::valore);
	}

	/** How many pieces of vegetables one has in the bag, and of how many kinds. */
	private static int[] conta(ServerPlayer p, Orto o) {
		int all = 0, kinds = 0;
		for (Ortaggio one : Ortaggio.tutti()) {
			int n = ha(p, one.oggetto());
			all += n;
			kinds += n > 0 ? 1 : 0;
		}
		return new int[] {all, kinds};
	}

	/** @param offer what is asked for today; {@code bag} how many vegetables one has, and of how many kinds */
	static Pagina pagina(Orto o, Ordine offer, int[] bag, long day) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(Component.translatable(K + "titolo"));
		w.testo(Component.translatable(K + "come"));
		if (!o.tavola.isEmpty()) {
			w.buono(Component.translatable(K + (o.pronta() ? "tavola_pronta" : "tavola_sole"), Component.translatable(K + "tavola." + o.tavola), PaginaOrto.giorni(Orto.SOLE - o.sole)));
		}
		w.piccolo(Component.translatable(K + "in_casa"));
		w.riga();
		w.titolo(Component.translatable(K + "ordini"));
		Ordine now = o.ordine != null ? o.ordine : offer;
		if (now == null) {
			w.testo(Component.translatable(K + "nessun_ordine"));
		} else {
			w.testo(Component.translatable(K + "ordine", now.locale, now.quanti, PaginaOrto.nome(now.che), PaginaOrto.giorni(Math.max(0, now.entro - day))));
			w.dato(Component.translatable(K + "paga"), Component.literal(Money.format(now.prezzo)));
			if (o.ordine == null) {
				w.tasto(Component.translatable(K + "tasto.accetta"), "dispensa:accetta");
			} else {
				w.piccolo(Component.translatable(K + "porta", now.x, now.z));
				w.tasto(Component.translatable(K + "tasto.lascia"), "dispensa:lascia");
			}
		}
		w.riga();
		w.titolo(Component.translatable(K + "cassette"));
		boolean saturday = CityCalendar.weekday(day) == 5;
		if (o.abbonati == 0) {
			w.testo(Component.translatable(K + "cassette.come", Orto.IN_CASSETTA, Orto.GENERI, Money.format(Orto.CASSETTA)));
			w.tasto(Component.translatable(K + "tasto.apri"), "dispensa:apri");
		} else {
			w.dato(Component.translatable(K + "famiglie"), Component.literal(String.valueOf(o.abbonati)));
			int need = o.abbonati * Orto.IN_CASSETTA;
			if (o.cassetta == day) {
				w.buono(Component.translatable(K + "cassette.fatte"));
			} else if (!saturday) {
				w.testo(Component.translatable(K + "cassette.sabato", need, Orto.GENERI));
			} else if (bag[0] >= need && bag[1] >= Orto.GENERI) {
				w.tasto(Component.translatable(K + "tasto.cassette", Money.format(o.abbonati * Orto.CASSETTA)), "dispensa:cassette");
			} else {
				w.avviso(Component.translatable(K + "cassette.manca", bag[0], need, bag[1], Orto.GENERI));
			}
		}
		w.riga();
		w.tasto(Component.translatable(K + "indietro"), "dispensa:indietro");
		return w.pagina("dispensa");
	}

	private static void tasto(ServerPlayer p, String key, String action) {
		Orto o = Orti.di(key);
		if (o == null || !Orti.mio(o, p)) {
			return;
		}
		long day = Orti.giorno(p);
		switch (action) {
			case "accetta" -> {
				Ordine offer = o.ordine == null ? proposta(o, day) : null;
				if (offer != null) {
					offer.accettato = true;
					o.ordine = offer;
				}
			}
			case "lascia" -> {
				o.ordine = null;
				o.chiuso = day / 2;
			}
			case "apri" -> {
				if (o.abbonati == 0) {
					o.abbonati = 2;
					o.cassetta = day; // the first box is for the Saturday that comes
				}
			}
			case "cassette" -> {
				int need = o.abbonati * Orto.IN_CASSETTA;
				int[] bag = conta(p, o);
				if (CityCalendar.weekday(day) == 5 && o.cassetta != day && bag[0] >= need && bag[1] >= Orto.GENERI) {
					for (int left = need; left > 0; ) { // a little of everything, not all of one thing
						for (Ortaggio one : Ortaggio.tutti()) {
							if (left > 0 && ha(p, one.oggetto()) > 0) {
								prende(p, one.oggetto(), 1);
								left--;
							}
						}
					}
					it.trapanimafia.provincia.impresa.Imprese.vende(p, o.abbonati * Orto.CASSETTA, "trapani_mafia.ledger.cassette", "");
					o.cassetta = day;
					o.abbonati = Math.min(Orto.FAMIGLIE, o.abbonati + 1);
					p.sendSystemMessage(Component.translatable(K + "msg.cassette", o.abbonati).withStyle(ChatFormatting.GREEN));
				}
			}
			case "indietro" -> Pagine.apri(p, "orto:" + key);
			default -> {
				return;
			}
		}
		Orti.salva(p.level().getServer());
	}

	/** Before the door of the trattoria with what it has asked for: it is taken in, and paid. */
	private static void consegna(ServerPlayer p) {
		Orto o = Orti.del(p);
		if (o == null || o.ordine == null) {
			return;
		}
		Ordine q = o.ordine;
		if (Orti.giorno(p) > q.entro) {
			o.ordine = null;
			p.sendSystemMessage(Component.translatable(K + "msg.tardi", q.locale).withStyle(ChatFormatting.GOLD));
		} else if (Math.hypot(p.getX() - q.x, p.getZ() - q.z) < 6 && ha(p, Ortaggio.di(q.che).oggetto()) >= q.quanti) {
			prende(p, Ortaggio.di(q.che).oggetto(), q.quanti);
			it.trapanimafia.provincia.impresa.Imprese.vende(p, q.prezzo, "trapani_mafia.ledger.ordine_orto", q.locale);
			o.ordine = null;
			o.chiuso = Orti.giorno(p) / 2;
			p.level().playSound(null, p.blockPosition(), SoundEvents.BARREL_CLOSE, SoundSource.PLAYERS, 0.8f, 1);
			p.sendSystemMessage(Component.translatable(K + "msg.consegnato", q.locale, Money.format(q.prezzo)).withStyle(ChatFormatting.GREEN));
		} else {
			return;
		}
		Orti.salva(p.level().getServer());
	}
}
