package it.trapanimafia.provincia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.provincia.vendita.Domanda;
import it.trapanimafia.provincia.vendita.PaginaVendita;
import it.trapanimafia.provincia.vendita.Quaderni;
import it.trapanimafia.provincia.vendita.Quote;
import it.trapanimafia.provincia.vendita.Registro;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Ambulanti;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Mercati;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * A stall of one's own at the weekly market of a town (phase 20 [PV-24, PV-34]): the place is let for a morning with its receipt; one puts on it what one has bought elsewhere, and whoever
 * passes buys it, a piece or two at a time, as long as one stands there. What a town makes is worth little in that town and more the farther one has brought it: the capers of Pantelleria
 * at Salemi, the oil of Partanna at San Vito. The more of a thing is sold in a morning the less people give for it. What is left comes back to its owner, always.
 * <p>
 * The price is one's own, within a band about the usual one, and who passes decides (phase 25 [IT-28]): by the thing, the month, the rain, the price. The market police comes round now and then: who has no
 * enterprise and no permit sells what they grow, and only a little of others' (phase 25 [IT-29]).
 */
public final class BancoMercato implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.banco_mercato.";
	/** What the place costs for a morning, how many kinds of things there is room for, how many of each. */
	public static final long POSTO = 1_500;
	static final int GENERI = 4, PEZZI = 64;
	private static final double RESTA = 16;

	/** The stall of somebody: the town, the day, what is on it, what has been sold of each thing, the money in the tin. */
	record Banco(String comune, long giorno, Map<String, Integer> merce, Map<String, Integer> venduti, long incasso, Map<String, Integer> prezzi, boolean visto) {
		static final Codec<Banco> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("comune").forGetter(Banco::comune), Codec.LONG.fieldOf("giorno").forGetter(Banco::giorno),
				Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("merce").forGetter(Banco::merce), Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("venduti").forGetter(Banco::venduti),
				Codec.LONG.fieldOf("incasso").forGetter(Banco::incasso), Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("prezzi", Map.of()).forGetter(Banco::prezzi),
				Codec.BOOL.optionalFieldOf("visto", false).forGetter(Banco::visto)).apply(i, Banco::new));

		Banco con(Map<String, Integer> goods, Map<String, Integer> sold, long money) {
			return new Banco(comune, giorno, Map.copyOf(goods), Map.copyOf(sold), money, prezzi, visto);
		}

		Banco costa(String item, int pct) {
			Map<String, Integer> now = new HashMap<>(prezzi);
			now.put(item, pct);
			return new Banco(comune, giorno, merce, venduti, incasso, Map.copyOf(now), visto);
		}

		Banco controllato() {
			return new Banco(comune, giorno, merce, venduti, incasso, prezzi, true);
		}

		int pct(String item) {
			return prezzi.getOrDefault(item, 100);
		}

		/** The things on it, always in the same order. */
		List<String> cose() {
			return merce.keySet().stream().sorted().toList();
		}
	}

	/** Client -> server: from the page of a town, the place of this morning. */
	public record Affitta(String comune) implements CustomPacketPayload {
		public static final Type<Affitta> TYPE = new Type<>(TrapaniIds.id("banco_mercato_affitta"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Affitta> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(40), Affitta::comune, Affitta::new);

		@Override
		public Type<Affitta> type() {
			return TYPE;
		}
	}

	private static DelMondo<Map<UUID, Banco>> banchi;
	/** Until when one's voice brings people, and when one can cry again; since when the market police stands before a stall. Game time. */
	private static final Map<UUID, Long> VOCE = new HashMap<>(), VIGILE = new HashMap<>();
	private static final int VALE = 600, FIATO = 1_500;

	private BancoMercato() {
	}

	static void register() {
		banchi = new DelMondo<>("banchi_mercato", Codec.unboundedMap(UUIDUtil.STRING_CODEC, Banco.CODEC), Map.of());
		PayloadTypeRegistry.serverboundPlay().register(Affitta.TYPE, Affitta.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Affitta.TYPE, (c, context) -> affitta(context.player(), c.comune()));
		DialogueOptions.register(new BancoMercato());
		it.trapanimafia.provincia.vendita.Quaderni.register();
		it.trapanimafia.provincia.vendita.Quote.register();
		it.trapanimafia.provincia.vendita.Banchetti.register();
		it.trapanimafia.provincia.vendita.Cooperative.register();
		it.trapanimafia.provincia.vendita.Agriturismi.register();
		it.trapanimafia.provincia.vendita.Aziende.register();
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			VOCE.clear();
			VIGILE.clear();
		});
		Pagine.register("banco_mio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Banco b = banchi.di(p.level().getServer()).get(p.getUUID());
				return b == null ? null : foglio(p, b);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				BancoMercato.tasto(p, action.split(":"));
			}
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(banchi::di);
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> {
			Map<UUID, Banco> all = banchi.noto();
			return all.entrySet().stream().filter(e -> e.getValue().giorno == day).map(e -> cosa(e.getKey(), e.getValue())).filter(s -> s != null && s.x() >= x0 && s.x() < x0 + side && s.z() >= z0 && s.z() < z0 + side).toList();
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL
				? tocca(city, p, hit.getBlockPos()) : InteractionResult.PASS);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 100 == 37) {
				tick(level);
			}
		});
	}

	// ------------------------------------------------------------------ what things are worth

	/**
	 * What people give for a thing at the market of a town, in cents, when so many have been sold already this morning. Pure.
	 */
	public static long prezzo(String item, String comune, int sold) {
		long worth = ShopCatalog.valore(item);
		if (worth <= 0) {
			return 0;
		}
		double k = 1.08;
		if (ShopCatalog.tipici(comune).stream().anyMatch(o -> o.itemId().equals(item))) {
			k = 0.92; // everybody has it at home
		} else {
			// from the nearest town that makes it: the farther, the more it is worth
			double far = Double.MAX_VALUE;
			for (Comuni.Profilo c : Comuni.all()) {
				if (ShopCatalog.tipici(c.id()).stream().anyMatch(o -> o.itemId().equals(item))) {
					int[] a = Piazze.centro(c.id()), b = Piazze.centro(comune);
					far = Math.min(far, Math.hypot(a[0] - b[0], a[1] - b[1]) * (c.isola() ? 1.6 : 1));
				}
			}
			if (far != Double.MAX_VALUE) {
				k = 1.2 + Math.min(0.6, far / 40_000);
			}
		}
		return Math.max(1, Math.round(worth * k * Math.max(0.55, 1 - 0.008 * sold)));
	}

	/** What one asks for a thing now: the usual price there, less when the town has a lot of it from who plays, and one's own hundredths of it. */
	private static long chiede(Banco b, String item) {
		return Math.max(1, Math.round(prezzo(item, b.comune, b.venduti.getOrDefault(item, 0)) * Quote.mercato().riferimento(b.comune, Domanda.di(item)) * b.pct(item) / 100.0));
	}

	/** How many kinds of things there is room for: fewer where the Comune has asked to leave some to the others [IT-53]. */
	private static int generi(String comune, long day) {
		return Quote.mercato().invito(comune, day) > day ? GENERI / 2 : GENERI;
	}

	/** Whether one may sell anything: an enterprise, or the permit of that town. */
	private static boolean commerciante(ServerPlayer p, String comune, long day) {
		return Imprese.aperta(p) || Municipio.suolo(p, comune, day);
	}

	// ------------------------------------------------------------------ the sheet

	private static Pagina foglio(ServerPlayer p, Banco b) {
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime()), until = Quote.mercato().invito(b.comune, day);
		Registro book = Quaderni.di(p);
		book.giorno(day);
		List<PaginaVendita.Riga> goods = b.cose().stream().map(i -> new PaginaVendita.Riga(i, b.merce.get(i), b.venduti.getOrDefault(i, 0), Math.min(book.ho(i), b.merce.get(i)), chiede(b, i), b.pct(i),
				PaginaVendita.voglia(i, b.pct(i), day))).toList();
		return PaginaVendita.banco(b.comune, goods, b.incasso, b.venduti.values().stream().mapToInt(Integer::intValue).sum(), book, commerciante(p, b.comune, day),
				p.level().getGameTime() >= VOCE.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) + FIATO, generi(b.comune, day), until > day ? until - day : -1);
	}

	private static void tasto(ServerPlayer p, String[] w) {
		Mercati.Mercato m;
		if (!(p.level() instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		Banco b = banchi.di(city.getServer()).get(p.getUUID());
		if (b == null || (m = Mercati.di(b.comune)) == null || Math.hypot(p.getX() - m.mio()[0], p.getZ() - m.mio()[2]) > RESTA) {
			return;
		}
		int k = w.length > 1 && w[1].matches("\\d") ? Integer.parseInt(w[1]) : -1;
		switch (w[0]) {
			case "meno", "piu" -> {
				if (k >= 0 && k < b.merce.size()) {
					String item = b.cose().get(k);
					salva(city, p.getUUID(), b.costa(item, Domanda.passo(b.pct(item), w[0].equals("piu"))));
				}
			}
			case "voce" -> {
				long now = city.getGameTime();
				if (!b.merce.isEmpty() && now >= VOCE.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) + FIATO) {
					VOCE.put(p.getUUID(), now);
					String item = b.cose().get(city.getRandom().nextInt(b.merce.size()));
					Component cry = Component.translatable(PaginaVendita.K + "voce." + Domanda.di(item).id() + "." + city.getRandom().nextInt(2)).withStyle(ChatFormatting.GOLD);
					for (ServerPlayer near : city.players()) {
						if (near.distanceTo(p) < 30) {
							near.sendSystemMessage(Component.translatable(PaginaVendita.K + "grida", p.getDisplayName(), cry));
						}
					}
				}
			}
			case "riprendi" -> riprende(city, p, m, b);
			default -> {
			}
		}
	}

	private static void riprende(ServerLevel city, ServerPlayer p, Mercati.Mercato m, Banco b) {
		rende(p, b);
		salva(city, p.getUUID(), b.con(Map.of(), b.venduti, b.incasso));
		mostra(city, m, false);
		p.sendOverlayMessage(Component.translatable(KEY + "ripreso").withStyle(ChatFormatting.WHITE));
	}

	// ------------------------------------------------------------------ the place

	private static void affitta(ServerPlayer p, String comune) {
		if (!(p.level() instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Mercati.Mercato m = Mercati.di(comune);
		Map<UUID, Banco> all = banchi.di(city.getServer());
		boolean taken = all.values().stream().anyMatch(b -> b.giorno == day && b.comune.equals(comune));
		String why = Quaderni.di(p).fermo(day) ? "fermo" : m == null || !m.oggi(day) || hour < 6 || hour >= Mercati.CHIUDE - 1 ? "non_ora" : all.containsKey(p.getUUID()) ? "gia" : taken ? "preso" : null;
		boolean own = why == null && Municipio.suolo(p, comune, day); // who has the permit of the town pays nothing in the morning
		if (why == null && !own && !EconomyService.pay(p, POSTO, "trapani_mafia.ledger.banco_posto", Comuni.of(comune).nome())) {
			why = "soldi";
		}
		if (why != null) {
			p.sendSystemMessage(Component.translatable(KEY + why).withStyle(ChatFormatting.GRAY));
			return;
		}
		Banco b = new Banco(comune, day, Map.of(), Map.of(), 0, Map.of(), false);
		salva(city, p.getUUID(), b);
		SetUps.add(cosa(p.getUUID(), b));
		p.sendSystemMessage(Component.translatable(KEY + "affittato", Comuni.of(comune).nome(), Money.format(own ? 0 : POSTO), CityCalendar.clock(Mercati.CHIUDE)).withStyle(ChatFormatting.YELLOW));
	}

	private static void salva(ServerLevel city, UUID who, Banco b) {
		Map<UUID, Banco> all = new HashMap<>(banchi.di(city.getServer()));
		if (b == null) {
			all.remove(who);
		} else {
			all.put(who, b);
		}
		banchi.salva(city.getServer(), Map.copyOf(all));
	}

	private static SetUps.SetUp cosa(UUID who, Banco b) {
		Mercati.Mercato m = Mercati.di(b.comune);
		if (m == null) {
			return null;
		}
		int[] at = m.mio();
		return new SetUps.SetUp(SetUps.FAR + "banco_mio/" + b.comune + "/" + who, at[0], at[2], 6, Mercati.CHIUDE + 0.6, () -> {
			Pieces all = pezzo(at, false);
			String card = tessera(who, b.comune, b.giorno);
			// the card stands on the table, in the cell over its second half
			BlockPos second = all.blocks().keySet().stream().filter(q -> q.getX() != at[0] || q.getZ() != at[2]).findFirst().orElse(null);
			if (!card.isEmpty() && second != null) {
				all.add(card, second.getX(), at[1] + 2, second.getZ(), at[3]);
			}
			return all.add("ombrellone_mercato_verde", at[0] - dx(at[3]), at[1] + 1, at[2] - dz(at[3]), at[3]).blocks();
		});
	}

	/** The card on somebody's stall [IT-29]: of who grows, of who trades; none for who is neither. */
	private static String tessera(UUID who, String comune, long day) {
		Registro book = Quaderni.di(who.toString());
		book.giorno(day);
		return Imprese.aperta(who.toString()) ? "tesserino_commercio" : book.prevale() && !book.miei.isEmpty() ? "tesserino_produttore" : "";
	}

	private static Pieces pezzo(int[] at, boolean full) {
		return new Pieces().add(full ? "banco_mio_pieno" : "banco_mio", at[0], at[1] + 1, at[2], at[3]);
	}

	private static int dx(int way) {
		return way == 1 ? 1 : way == 3 ? -1 : 0;
	}

	private static int dz(int way) {
		return way == 2 ? 1 : way == 0 ? -1 : 0;
	}

	// ------------------------------------------------------------------ the goods

	private static InteractionResult tocca(ServerLevel city, ServerPlayer p, BlockPos pos) {
		if (!BuiltInRegistries.BLOCK.getKey(city.getBlockState(pos).getBlock()).getPath().startsWith("banco_mio")) {
			return InteractionResult.PASS;
		}
		Banco b = banchi.di(city.getServer()).get(p.getUUID());
		Mercati.Mercato m = b == null ? null : Mercati.di(b.comune);
		if (m == null || Math.hypot(pos.getX() - m.mio()[0], pos.getZ() - m.mio()[2]) > 2.5) {
			p.sendOverlayMessage(Component.translatable(KEY + "altrui").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		ItemStack held = p.getMainHandItem();
		if (held.isEmpty()) {
			if (p.isShiftKeyDown()) {
				riprende(city, p, m, b);
			} else {
				Pagine.mostra(p, "banco_mio:");
			}
			return InteractionResult.SUCCESS;
		}
		String item = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
		int there = b.merce.getOrDefault(item, 0);
		if (ShopCatalog.valore(item) <= 0 || !ItemStack.isSameItemSameComponents(held, new ItemStack(held.getItem()))) {
			p.sendOverlayMessage(Component.translatable(KEY + "non_si_vende").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		if (there == 0 && b.merce.size() >= generi(b.comune, CityCalendar.day(city.getOverworldClockTime())) || there >= PEZZI) {
			p.sendOverlayMessage(Component.translatable(KEY + "pieno").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		int put = Math.min(held.getCount(), PEZZI - there);
		Component name = held.getHoverName();
		held.shrink(put);
		Map<String, Integer> goods = new HashMap<>(b.merce);
		goods.put(item, there + put);
		b = b.con(goods, b.venduti, b.incasso);
		salva(city, p.getUUID(), b);
		mostra(city, m, true);
		city.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.7f, 1.1f);
		p.sendOverlayMessage(Component.translatable(KEY + "messo", there + put, name, Money.format(chiede(b, item))).withStyle(ChatFormatting.WHITE));
		return InteractionResult.SUCCESS;
	}

	/** The table with goods on it or without: only where the table stands already. */
	private static void mostra(ServerLevel city, Mercati.Mercato m, boolean full) {
		pezzo(m.mio(), full).blocks().forEach((at, state) -> {
			if (city.isLoaded(at) && BuiltInRegistries.BLOCK.getKey(city.getBlockState(at).getBlock()).getPath().startsWith("banco_mio")) {
				SetUps.cambia(city, at, state);
			}
		});
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	private static void rende(ServerPlayer p, Banco b) {
		b.merce.forEach((id, n) -> {
			for (int left = n; left > 0; ) {
				ItemStack stack = new ItemStack(item(id));
				stack.setCount(Math.min(left, stack.getMaxStackSize()));
				left -= stack.getCount();
				p.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
			}
		});
	}

	// ------------------------------------------------------------------ the morning

	private static void tick(ServerLevel city) {
		Map<UUID, Banco> all = banchi.di(city.getServer());
		if (all.isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Map.Entry<UUID, Banco> e : all.entrySet()) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Banco b = e.getValue();
			Mercati.Mercato m = Mercati.di(b.comune);
			if (p == null) {
				continue; // the money and the goods wait for who has gone out
			}
			if (m == null || b.giorno != day || hour >= Mercati.CHIUDE + 0.3) {
				chiude(city, p, b);
				continue;
			}
			if (!b.visto && hour >= 8.8 && hour < 12 && p.level() == city && Math.hypot(p.getX() - m.mio()[0], p.getZ() - m.mio()[2]) <= RESTA && vigile(city, p, b, m, day)) {
				continue; // while they look at the papers nobody buys
			}
			if (b.merce.isEmpty() || hour < Mercati.APRE || hour >= Mercati.CHIUDE || p.level() != city || Math.hypot(p.getX() - m.mio()[0], p.getZ() - m.mio()[2]) > RESTA) {
				continue;
			}
			// who is at the market and near the stall, each once in a while
			List<CittadinoEntity> about = city.getEntitiesOfClass(CittadinoEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(m.mio()[0], m.mio()[1], m.mio()[2])).inflate(18), n -> n.resident() != null && n.resident().activity == Activity.MARKET);
			boolean heard = city.getGameTime() < VOCE.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) + VALE;
			if (about.isEmpty() || city.getRandom().nextDouble() > (0.22 + 0.07 * about.size()) * (heard ? 1.6 : 1)) {
				continue;
			}
			vicino(p, b, about);
			List<String> goods = b.cose();
			String item = goods.get(city.getRandom().nextInt(goods.size()));
			int pct = b.pct(item);
			if (city.getRandom().nextDouble() > PaginaVendita.voglia(item, pct, day)) {
				continue; // looked at it, felt it, put it down
			}
			int n = Math.min(b.merce.get(item), 1 + city.getRandom().nextInt(pct <= 80 ? 4 : 3));
			long each = chiede(b, item);
			Quaderni.vende(p, item, n, each);
			Quote.vende(city.getServer(), b.comune, p.getUUID(), item, each * n, pct);
			Map<String, Integer> left = new HashMap<>(b.merce), gone = new HashMap<>(b.venduti);
			if (left.merge(item, -n, Integer::sum) <= 0) {
				left.remove(item);
			}
			gone.merge(item, n, Integer::sum);
			Banco after = b.con(left, gone, b.incasso + each * n);
			salva(city, p.getUUID(), after);
			if (left.isEmpty()) {
				mostra(city, m, false);
			}
			CittadinoEntity who = about.get(city.getRandom().nextInt(about.size()));
			city.playSound(null, new BlockPos(m.mio()[0], m.mio()[1] + 1, m.mio()[2]), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.35f, 0.8f);
			p.sendOverlayMessage(Component.translatable(KEY + "vende", who.resident().fullName(), n, new ItemStack(item(item)).getHoverName(), Money.format(each * n)).withStyle(ChatFormatting.GREEN));
		}
	}

	/** The end of the market: the money of the tin, and everything that has not been sold. */
	private static void chiude(ServerLevel city, ServerPlayer p, Banco b) {
		salva(city, p.getUUID(), null);
		rende(p, b);
		int sold = b.venduti.values().stream().mapToInt(Integer::intValue).sum();
		String town = Comuni.of(b.comune) == null ? "" : Comuni.of(b.comune).nome();
		if (b.incasso > 0) {
			Imprese.vende(p, b.incasso - b.incasso * Tabella.intero("vendita.commissione") / 100, "trapani_mafia.ledger.banco_mercato", town);
			StatoProvincia s = ProvinciaServer.today(city.getServer());
			s.muovi(b.comune, Problema.SPOPOLAMENTO, Math.min(0.4, sold * 0.01));
			ProvinciaServer.save(city.getServer());
		}
		p.sendSystemMessage(Component.translatable(KEY + (sold == 0 ? "fine_niente" : "fine"), town, sold, Money.format(b.incasso)).withStyle(sold == 0 ? ChatFormatting.GRAY : ChatFormatting.GREEN));
	}

	// ------------------------------------------------------------------ the market police, the stall beside

	/** Now and then a neighbour of the market has something to say about one's prices. */
	private static void vicino(ServerPlayer p, Banco b, List<CittadinoEntity> about) {
		if (p.getRandom().nextInt(26) != 0) {
			return;
		}
		int low = b.merce.keySet().stream().mapToInt(b::pct).min().orElse(100), high = b.merce.keySet().stream().mapToInt(b::pct).max().orElse(100);
		about.stream().filter(e -> !e.speaking() && e.resident().onDuty && it.trapanimafia.world.live.Fair.stall(e.resident().targetX, e.resident().targetZ) != null).findFirst()
				.ifPresent(e -> it.trapanimafia.dialogue.Dialogue.say(e, e.resident(), p, low <= 80 ? "banco.vicino_basso" : high >= 120 ? "banco.vicino_alto" : "banco.vicino", null));
	}

	/** The market police comes round some mornings: stands before the stall, looks, says. @return whether they are there now */
	private static boolean vigile(ServerLevel city, ServerPlayer p, Banco b, Mercati.Mercato m, long day) {
		if (Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(p.getUUID().getLeastSignificantBits() * 31 + day), 100L) >= Tabella.intero("vendita.controllo") || b.merce.isEmpty() && b.venduti.isEmpty()) {
			salva(city, p.getUUID(), b.controllato());
			return false;
		}
		int[] at = m.mio();
		CittadinoEntity e = InServizio.tiene(city, "vigile_mercato/" + p.getUUID(), at[0] + 2 * dx(at[3]), at[2] + 2 * dz(at[3]), Abito.VIGILE, null);
		long now = city.getGameTime(), since = VIGILE.computeIfAbsent(p.getUUID(), k -> now);
		if (now - since < 160 || e != null && !e.inPlace() && now - since < 700) {
			return true;
		}
		VIGILE.remove(p.getUUID());
		String how = Quaderni.di(p).controlla(day, commerciante(p, b.comune, day));
		Quaderni.salva(city.getServer());
		if (e != null) {
			it.trapanimafia.dialogue.Dialogue.say(e, e.resident(), p, "banco.vigile_" + how, null);
		}
		b = b.controllato();
		p.sendSystemMessage(Component.translatable(PaginaVendita.K + "vigile." + how, Quaderni.di(p).quota(), Tabella.intero("vendita.prevalenza"), Money.format(Tabella.cents("vendita.multa")), Tabella.intero("vendita.fermo_giorni"))
				.withStyle(how.equals("bene") || how.equals("commerciante") ? ChatFormatting.GREEN : how.equals("richiamo") ? ChatFormatting.GOLD : ChatFormatting.RED));
		if (how.equals("multa")) { // from the pocket, or from the tin
			long fine = Tabella.cents("vendita.multa");
			if (!EconomyService.pay(p, fine, "trapani_mafia.ledger.banco_multa", Comuni.of(b.comune).nome())) {
				b = b.con(b.merce, b.venduti, Math.max(0, b.incasso - fine));
			}
		}
		salva(city, p.getUUID(), b);
		if (how.equals("fermo")) {
			mostra(city, m, false);
			chiude(city, p, b);
		}
		return true;
	}

	// ------------------------------------------------------------------ the traders tell where they are tomorrow

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Ambulanti.casa(r.id()) != null && npc.distanceTo(p) <= 8) {
			out.add(new DialogueOptions.Option("ambulante_giro", Component.translatable(KEY + "opzione.giro"), 28));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String home = id.equals("ambulante_giro") ? Ambulanti.casa(r.id()) : null;
		if (home == null) {
			return null;
		}
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		Mercati.Mercato next = null;
		int in = 0;
		for (int d = 1; d < 9 && next == null; d++) {
			next = Ambulanti.mercato(r.id(), day + d);
			in = d;
		}
		if (next == null) {
			return null;
		}
		boolean own = next.comune().equals(home);
		String key = KEY + "giro." + (own ? "casa" : in == 1 ? "domani" : "poi") + "." + r.identity().index() % 2, town = Comuni.of(next.comune()).nome(), of = Comuni.of(home).nome(), when = "trapani_mafia.provincia.giorno." + next.giorno();
		return DialogueOptions.Reply.of(new Spoken(ModLang.text(ModLang.SICILIAN, key, town, ModLang.text(ModLang.SICILIAN, when), of), ModLang.text(ModLang.ITALIAN, key, town, ModLang.text(ModLang.ITALIAN, when), of),
				ModLang.text(ModLang.ENGLISH, key, town, ModLang.text(ModLang.ENGLISH, when), of), "comune"));
	}

	/** What is worth taking to a market from elsewhere: the things of the other towns by what one gains, for the page of the town. Pure. */
	public static List<String> conviene(String comune, int most) {
		Set<String> here = ShopCatalog.tipici(comune).stream().map(ShopCatalog.Offer::itemId).collect(Collectors.toSet());
		return Comuni.all().stream().flatMap(c -> ShopCatalog.tipici(c.id()).stream()).map(ShopCatalog.Offer::itemId).distinct().filter(i -> !here.contains(i))
				.sorted(java.util.Comparator.comparingDouble(i -> -(double) prezzo(i, comune, 0) / ShopCatalog.valore(i))).limit(most).toList();
	}
}
