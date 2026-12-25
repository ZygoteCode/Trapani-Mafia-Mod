package it.trapanimafia.provincia.orto;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.attrezzi.Attrezzi;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.abitare.Abitare;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The gardens at home (phase 25 [IT-1]): who has a home buys planters, puts them down in the courtyard or on the terrace, where the sky can be seen, and works them as the plots of the Comune. A tank, a
 * box for the compost, a shed near the house belong to the same garden. Server thread.
 */
public final class OrtiCasa {
	private static final String K = PaginaOrto.K;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("orti_casa", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	/** By player. */
	private static final Map<String, OrtoCasa> ORTI = new HashMap<>();
	private static final Set<String> DETTI = new HashSet<>();
	/** What the home page sells, brought to the door. */
	private static final List<String> PEZZI = List.of("cassone_terra", "cisterna_orto", "compostiera", "capanno_orto");

	private OrtiCasa() {
	}

	static void register() {
		List<String> pieces = new ArrayList<>(List.of("cassone_terra", "cassone_erbacce"));
		Ortaggio.tutti().forEach(o -> pieces.add("cassone_" + o.id() + "_*"));
		Usi.on(OrtiCasa::cassone, pieces.toArray(String[]::new));
		Attrezzi.diChi("casa", (p, key) -> key.equals(p.getUUID().toString()) && ORTI.containsKey(key));
		Abitare.altro(K + "casa.tasto", "orto_casa");
		Pagine.register("orto_casa", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return casa(p) == null ? null : PaginaOrto.casa(ORTI.get(chi(p)), Orti.giorno(p), Orti.pressione(comune(p)) > 15);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				OrtiCasa.tasto(p, action.split(":"));
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			ORTI.clear();
			DATI.di(server).forEach((k, v) -> ORTI.put(k, GSON.fromJson(v, OrtoCasa.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ORTI.clear();
			DETTI.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 179 && !ORTI.isEmpty()) {
				vive(server);
			}
		});
		// what has been put down is looked at once it is there
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer p && level instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL && player.getItemInHand(hand).getItem() instanceof BlockItem item) {
				String piece = BuiltInRegistries.BLOCK.getKey(item.getBlock()).getPath();
				if (PEZZI.contains(piece)) {
					BlockPos clicked = hit.getBlockPos(), at = city.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(hit.getDirection());
					boolean before = city.getBlockState(at).is(item.getBlock());
					city.getServer().execute(() -> {
						if (!before && city.getBlockState(at).is(item.getBlock())) {
							posato(p, city, at.immutable(), piece);
						}
					});
				}
			}
			return InteractionResult.PASS;
		});
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel city) || !OrtoCasa.cassone(nome(state)) || leva(p, city, pos));
	}

	private static String chi(ServerPlayer p) {
		return p.getUUID().toString();
	}

	private static String nome(BlockState s) {
		return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
	}

	/** The home of a player nearest to where they are, or null. */
	private static int[] casa(ServerPlayer p) {
		return RealEstateService.holdings(p.level().getServer(), p.getUUID()).stream().map(Map.Entry::getValue).filter(RealEstateService::casa).map(o -> new int[] {o.x(), o.z()})
				.min(java.util.Comparator.comparingDouble(o -> Math.hypot(o[0] - p.getX(), o[1] - p.getZ()))).orElse(null);
	}

	private static boolean vicino(ServerPlayer p) {
		int[] home = casa(p);
		return home != null && Math.hypot(home[0] - p.getX(), home[1] - p.getZ()) <= Tabella.numero("orto_casa.distanza");
	}

	private static String comune(ServerPlayer p) {
		int[] home = casa(p);
		Comuni.Profilo c = home == null ? null : Comuni.at(home[0], home[1]);
		return c == null ? "trapani" : c.id();
	}

	/** The garden at home of a player, or null. */
	static Orto di(ServerPlayer p) {
		OrtoCasa o = ORTI.get(chi(p));
		return o == null || o.dove.isEmpty() ? null : o.orto;
	}

	/** The garden of who plays when a thing that stands here is of it: a tank, a box. */
	static Orto con(ServerPlayer p, BlockPos pos, Predicate<OrtoCasa> has) {
		OrtoCasa o = ORTI.get(chi(p));
		return o != null && has.test(o) && vicino(p) ? o.orto : null;
	}

	static void salva(MinecraftServer server) {
		if (ORTI.isEmpty() && DATI.di(server).isEmpty()) {
			return;
		}
		Map<String, String> all = new HashMap<>();
		ORTI.forEach((k, o) -> all.put(k, GSON.toJson(o)));
		DATI.salva(server, Map.copyOf(all));
	}

	private static void vive(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		boolean changed = false;
		for (Map.Entry<String, OrtoCasa> e : ORTI.entrySet()) {
			OrtoCasa o = e.getValue();
			if (o.orto.giorno < day) {
				o.fino(day, Orti.pressione(o.orto.comune));
				changed = true;
			}
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(e.getKey()));
			ServerLevel city = TrapaniWorld.level(server);
			for (int k = 0; k < o.dove.size(); k++) {
				Orto.Cella c = o.orto.celle.get(k);
				BlockPos at = BlockPos.of(o.dove.get(k));
				if (city != null && city.isLoaded(at) && OrtoCasa.cassone(nome(city.getBlockState(at))) && !nome(city.getBlockState(at)).equals(OrtoCasa.pezzo(c))) {
					cambia(city, at, c); // it has grown in the night
				}
				if (p != null && c.stadio() == 4 && DETTI.add(e.getKey() + "/" + c.che + "/" + (day - c.matura))) {
					PhoneService.notify(p, Component.translatable(K + "casa.mittente"), "orti", Component.translatable(K + "casa.sms", PaginaOrto.nome(c.che)));
				}
			}
		}
		if (changed) {
			salva(server);
		}
	}

	private static void cambia(ServerLevel city, BlockPos at, Orto.Cella c) {
		Block block = BuiltInRegistries.BLOCK.getValue(TrapaniIds.id(OrtoCasa.pezzo(c)));
		city.setBlock(at, SetUps.come(block, city.getBlockState(at)), Block.UPDATE_ALL);
	}

	// ------------------------------------------------------------------ what one puts down, what one takes up

	private static void posato(ServerPlayer p, ServerLevel city, BlockPos at, String piece) {
		if (!vicino(p)) {
			if (piece.equals("cassone_terra")) {
				p.sendOverlayMessage(Component.translatable(K + "casa.lontano").withStyle(ChatFormatting.GRAY));
			}
			return;
		}
		if (piece.equals("cassone_terra") && !city.canSeeSky(at.above())) {
			p.sendOverlayMessage(Component.translatable(K + "casa.buio").withStyle(ChatFormatting.GOLD));
			return;
		}
		OrtoCasa o = ORTI.computeIfAbsent(chi(p), who -> OrtoCasa.nuovo(who, p.getGameProfile().name(), comune(p), Orti.giorno(p)));
		switch (piece) {
			case "cassone_terra" -> p.sendOverlayMessage(o.mette(at.asLong()) ? Component.translatable(K + "casa.posato", o.dove.size(), OrtoCasa.massimo()).withStyle(ChatFormatting.GREEN)
					: Component.translatable(K + "casa.troppi", OrtoCasa.massimo()).withStyle(ChatFormatting.GRAY));
			case "cisterna_orto" -> o.cisterna = true;
			case "compostiera" -> o.compostiera = true;
			default -> {
			}
		}
		salva(city.getServer());
	}

	/** Takes up a planter: whose it is gets it back empty; nobody takes that of another. @return whether the game goes on breaking it */
	private static boolean leva(ServerPlayer p, ServerLevel city, BlockPos pos) {
		for (Map.Entry<String, OrtoCasa> e : ORTI.entrySet()) {
			int k = e.getValue().quale(pos.asLong());
			if (k < 0) {
				continue;
			}
			if (!e.getKey().equals(chi(p))) {
				p.sendOverlayMessage(Component.translatable(K + "msg.di", e.getValue().orto.nome));
				return false;
			}
			e.getValue().toglie(k);
			salva(city.getServer());
			break;
		}
		city.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		city.playSound(null, pos, SoundEvents.CROP_BREAK.value(), SoundSource.BLOCKS, 1, 0.7f);
		if (!p.isCreative()) {
			da(p, "cassone_terra");
		}
		return false;
	}

	private static void da(ServerPlayer p, String piece) {
		p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id(piece))), Prediction.SERVER_ONLY);
	}

	// ------------------------------------------------------------------ working them

	public static boolean cassone(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		for (Map.Entry<String, OrtoCasa> e : ORTI.entrySet()) {
			OrtoCasa o = e.getValue();
			int k = o.quale(pos.asLong());
			if (k >= 0) {
				long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
				o.fino(day, Orti.pressione(o.orto.comune));
				Orti.lavora(p, city, pos, o.orto, k, e.getKey().equals(chi(p)), day, new Orti.Letti() {
					@Override
					public void cambia(int bed) {
						OrtiCasa.cambia(city, BlockPos.of(o.dove.get(bed)), o.orto.celle.get(bed));
					}

					@Override
					public void semi() {
						Pagine.mostra(p, "orto_casa:");
					}
				});
				salva(city.getServer());
				return true;
			}
		}
		p.sendOverlayMessage(Component.translatable(K + "casa.solo_terra").withStyle(ChatFormatting.GRAY));
		return true;
	}

	private static void tasto(ServerPlayer p, String[] w) {
		OrtoCasa o = ORTI.get(chi(p));
		MinecraftServer server = p.level().getServer();
		switch (w[0]) {
			case "compra" -> {
				if (w.length < 2 || !PEZZI.contains(w[1])) {
					return;
				}
				if (!vicino(p)) {
					p.sendSystemMessage(Component.translatable(K + "casa.vieni").withStyle(ChatFormatting.GRAY));
					return;
				}
				long cost = Tabella.cents("orto_casa." + (w[1].equals("cassone_terra") ? "cassone" : w[1]));
				if (EconomyService.pay(p, cost, "trapani_mafia.ledger.orto", "")) {
					da(p, w[1]);
				} else {
					p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cost)).withStyle(ChatFormatting.RED));
				}
				return;
			}
			case "rubinetto" -> {
				ItemStack can = p.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(Orti.ANNAFFIATOIO)).findFirst().orElse(ItemStack.EMPTY);
				if (can.isEmpty()) {
					can = new ItemStack(Orti.ANNAFFIATOIO);
					can.setDamageValue(can.getMaxDamage() - 1);
					p.getInventory().placeItemBackInInventory(can, Prediction.SERVER_ONLY);
					p.sendOverlayMessage(Component.translatable(K + "msg.annaffiatoio"));
				} else if (vicino(p) && Orti.pressione(comune(p)) > 15 && EconomyService.pay(p, Tabella.cents("orto_casa.rubinetto"), "trapani_mafia.ledger.casa_bollette", "")) {
					can.setDamageValue(0);
					p.level().playSound(null, p.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.8f, 1.1f);
				}
				return;
			}
			default -> {
			}
		}
		if (o == null) {
			return;
		}
		switch (w[0]) {
			case "semi" -> {
				Ortaggio what = w.length > 1 ? Ortaggio.di(w[1]) : null;
				if (what != null && what.semina().contains(Tempo.mese(Orti.giorno(p)))) {
					o.orto.scelta = what.id();
					p.sendOverlayMessage(Component.translatable(K + "msg.semi", PaginaOrto.nome(what.id())));
				}
			}
			case "terriccio" -> {
				int n = 0;
				for (int k = 0; k < o.orto.celle.size(); k++) {
					n += o.orto.concima(k) ? 1 : 0;
				}
				p.sendOverlayMessage(Component.translatable(K + "msg.terriccio", n));
			}
			default -> {
				return;
			}
		}
		salva(server);
	}
}
