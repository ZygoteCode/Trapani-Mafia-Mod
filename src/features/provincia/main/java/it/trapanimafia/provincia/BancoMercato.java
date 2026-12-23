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
import it.trapanimafia.residents.entity.CittadinoEntity;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * A stall of one's own at the weekly market of a town (phase 20 [PV-24, PV-34]): the place is let for a morning with its receipt; one puts on it what one has bought elsewhere, and whoever
 * passes buys it, a piece or two at a time, as long as one stands there. What a town makes is worth little in that town and more the farther one has brought it: the capers of Pantelleria
 * at Salemi, the oil of Partanna at San Vito. The more of a thing is sold in a morning the less people give for it. What is left comes back to its owner, always.
 */
public final class BancoMercato implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.banco_mercato.";
	/** What the place costs for a morning, how many kinds of things there is room for, how many of each. */
	public static final long POSTO = 1_500;
	static final int GENERI = 4, PEZZI = 64;
	private static final double RESTA = 16;

	/** The stall of somebody: the town, the day, what is on it, what has been sold of each thing, the money in the tin. */
	record Banco(String comune, long giorno, Map<String, Integer> merce, Map<String, Integer> venduti, long incasso) {
		static final Codec<Banco> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("comune").forGetter(Banco::comune), Codec.LONG.fieldOf("giorno").forGetter(Banco::giorno),
				Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("merce").forGetter(Banco::merce), Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("venduti").forGetter(Banco::venduti),
				Codec.LONG.fieldOf("incasso").forGetter(Banco::incasso)).apply(i, Banco::new));

		Banco con(Map<String, Integer> goods, Map<String, Integer> sold, long money) {
			return new Banco(comune, giorno, Map.copyOf(goods), Map.copyOf(sold), money);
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

	private BancoMercato() {
	}

	static void register() {
		banchi = new DelMondo<>("banchi_mercato", Codec.unboundedMap(UUIDUtil.STRING_CODEC, Banco.CODEC), Map.of());
		PayloadTypeRegistry.serverboundPlay().register(Affitta.TYPE, Affitta.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Affitta.TYPE, (c, context) -> affitta(context.player(), c.comune()));
		DialogueOptions.register(new BancoMercato());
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
		String why = m == null || !m.oggi(day) || hour < 6 || hour >= Mercati.CHIUDE - 1 ? "non_ora" : all.containsKey(p.getUUID()) ? "gia" : taken ? "preso" : null;
		boolean own = why == null && Municipio.suolo(p, comune, day); // who has the permit of the town pays nothing in the morning
		if (why == null && !own && !EconomyService.pay(p, POSTO, "trapani_mafia.ledger.banco_posto", Comuni.of(comune).nome())) {
			why = "soldi";
		}
		if (why != null) {
			p.sendSystemMessage(Component.translatable(KEY + why).withStyle(ChatFormatting.GRAY));
			return;
		}
		Banco b = new Banco(comune, day, Map.of(), Map.of(), 0);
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
		return new SetUps.SetUp(SetUps.FAR + "banco_mio/" + b.comune + "/" + who, at[0], at[2], 6, Mercati.CHIUDE + 0.6, () -> pezzo(at, false).add("ombrellone_mercato_verde", at[0] - dx(at[3]), at[1] + 1, at[2] - dz(at[3]), at[3]).blocks());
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
				rende(p, b);
				b = b.con(Map.of(), b.venduti, b.incasso);
				salva(city, p.getUUID(), b);
				mostra(city, m, false);
				p.sendOverlayMessage(Component.translatable(KEY + "ripreso").withStyle(ChatFormatting.WHITE));
			} else {
				stato(p, b);
			}
			return InteractionResult.SUCCESS;
		}
		String item = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
		int there = b.merce.getOrDefault(item, 0);
		if (ShopCatalog.valore(item) <= 0 || !ItemStack.isSameItemSameComponents(held, new ItemStack(held.getItem()))) {
			p.sendOverlayMessage(Component.translatable(KEY + "non_si_vende").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		if (there == 0 && b.merce.size() >= GENERI || there >= PEZZI) {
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
		p.sendOverlayMessage(Component.translatable(KEY + "messo", there + put, name, Money.format(prezzo(item, b.comune, b.venduti.getOrDefault(item, 0)))).withStyle(ChatFormatting.WHITE));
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

	private static void stato(ServerPlayer p, Banco b) {
		p.sendSystemMessage(Component.translatable(KEY + "stato", Money.format(b.incasso), b.venduti.values().stream().mapToInt(Integer::intValue).sum()).withStyle(ChatFormatting.YELLOW));
		new LinkedHashMap<>(b.merce).forEach((item, n) -> p.sendSystemMessage(Component.translatable(KEY + "riga", n, new ItemStack(item(item)).getHoverName(), Money.format(prezzo(item, b.comune, b.venduti.getOrDefault(item, 0)))).withStyle(ChatFormatting.GRAY)));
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
			if (b.merce.isEmpty() || hour < Mercati.APRE || hour >= Mercati.CHIUDE || p.level() != city || Math.hypot(p.getX() - m.mio()[0], p.getZ() - m.mio()[2]) > RESTA) {
				continue;
			}
			// who is at the market and near the stall, each once in a while
			List<CittadinoEntity> about = city.getEntitiesOfClass(CittadinoEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(m.mio()[0], m.mio()[1], m.mio()[2])).inflate(18), n -> n.resident() != null && n.resident().activity == Activity.MARKET);
			if (about.isEmpty() || city.getRandom().nextDouble() > 0.22 + 0.07 * about.size()) {
				continue;
			}
			List<String> goods = b.merce.keySet().stream().sorted().toList();
			String item = goods.get(city.getRandom().nextInt(goods.size()));
			int sold = b.venduti.getOrDefault(item, 0), n = Math.min(b.merce.get(item), 1 + city.getRandom().nextInt(3));
			long each = prezzo(item, b.comune, sold);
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
			EconomyService.earn(p, b.incasso, false, "trapani_mafia.ledger.banco_mercato", town);
			StatoProvincia s = ProvinciaServer.today(city.getServer());
			s.muovi(b.comune, Problema.SPOPOLAMENTO, Math.min(0.4, sold * 0.01));
			ProvinciaServer.save(city.getServer());
		}
		p.sendSystemMessage(Component.translatable(KEY + (sold == 0 ? "fine_niente" : "fine"), town, sold, Money.format(b.incasso)).withStyle(sold == 0 ? ChatFormatting.GRAY : ChatFormatting.GREEN));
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
