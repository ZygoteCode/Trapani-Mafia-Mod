package it.trapanimafia.provincia.podere;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.attrezzi.Attrezzi;
import it.trapanimafia.provincia.attrezzi.Attrezzo;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Pieces;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * The pantries of the houses (phase 25 [IT-24, IT-25]): shelves one puts where one likes; the jars stand on them and one sees them, they keep for their time; there one makes what the season wants. Server
 * thread.
 */
final class Dispense {
	private static final String K = PaginaDispensa.K;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("podere_dispense", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	/** By the place of the first block of each. */
	private static final Map<Long, Scaffale> TUTTE = new HashMap<>();

	private Dispense() {
	}

	static void register() {
		Usi.on(Dispense::apre, "dispensa_casa_*");
		Pagine.register("dispensa_casa", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Scaffale s = mia(p, about);
				return s == null ? null : PaginaDispensa.di(s, item -> Raccolti.ha(p, item), tool -> !Attrezzi.ha(p, Attrezzo.di(tool)).isEmpty(), addosso(p), giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Scaffale s = mia(p, about);
				if (s != null) {
					Dispense.tasto(p, BlockPos.of(Long.parseLong(about)), s, action);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			TUTTE.clear();
			DATI.di(server).forEach((k, v) -> TUTTE.put(Long.parseLong(k), GSON.fromJson(v, Scaffale.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TUTTE.clear());
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer p && level instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL && player.getItemInHand(hand).getItem() instanceof BlockItem item && nome(item.getBlock()).startsWith("dispensa_casa_")) {
				BlockPos clicked = hit.getBlockPos(), at = city.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(hit.getDirection());
				city.getServer().execute(() -> {
					BlockState there = city.getBlockState(at);
					if (there.is(item.getBlock()) && there.getBlock() instanceof MultiArredoBlock big) {
						Scaffale s = new Scaffale();
						s.chi = p.getUUID().toString();
						if (TUTTE.putIfAbsent(big.origin(at, there).asLong(), s) == null) {
							salva(city.getServer());
							p.sendOverlayMessage(Component.translatable(K + "msg.posata").withStyle(ChatFormatting.GREEN));
						}
					}
				});
			}
			return InteractionResult.PASS;
		});
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel city) || !nome(state.getBlock()).startsWith("dispensa_casa_") || leva(p, city, pos, state));
	}

	private static String nome(Block b) {
		return BuiltInRegistries.BLOCK.getKey(b).getPath();
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static Scaffale mia(ServerPlayer p, String where) {
		Scaffale s = where.matches("-?\\d{1,19}") ? TUTTE.get(Long.parseLong(where)) : null;
		return s != null && s.chi.equals(p.getUUID().toString()) && BlockPos.of(Long.parseLong(where)).distToCenterSqr(p.getX(), p.getY(), p.getZ()) < 100 ? s : null;
	}

	private static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		TUTTE.forEach((k, s) -> all.put(String.valueOf(k), GSON.toJson(s)));
		DATI.salva(server, Map.copyOf(all));
	}

	/** How many jars and bottles one has with them. */
	private static int addosso(ServerPlayer p) {
		int n = 0;
		for (ItemStack s : p.getInventory()) {
			n += !s.isEmpty() && Scaffale.durata(BuiltInRegistries.ITEM.getKey(s.getItem()).toString()) > 0 ? s.getCount() : 0;
		}
		return n;
	}

	public static boolean apre(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		if (!(state.getBlock() instanceof MultiArredoBlock big)) {
			return false;
		}
		BlockPos at = big.origin(pos, state);
		Scaffale s = TUTTE.get(at.asLong());
		if (s == null || !s.chi.equals(p.getUUID().toString())) {
			p.sendOverlayMessage(Component.translatable(K + (s == null ? "msg.vuota" : "msg.altrui")));
			return true;
		}
		long day = giorno(p);
		for (String[] w : s.pronte(day)) { // what had to wait has waited
			Catena c = Catena.di(w[0]);
			if (c != null) {
				c.a().forEach((item, n) -> {
					it.trapanimafia.provincia.vendita.Quaderni.produce(p, item, n * Integer.parseInt(w[1]));
					for (int k = 0; k < n * Integer.parseInt(w[1]); k++) {
						if (!s.mette(item, day)) {
							Raccolti.da(p, item, 1);
						}
					}
				});
				p.sendSystemMessage(Component.translatable(K + "msg.pronto", Component.translatable(K + "catena." + c.id())).withStyle(ChatFormatting.GREEN));
			}
		}
		int gone = s.pulisce(day);
		if (gone > 0) {
			p.sendSystemMessage(Component.translatable(K + "msg.andati", gone).withStyle(ChatFormatting.GOLD));
		}
		mostra(city, at, s);
		salva(city.getServer());
		Pagine.mostra(p, "dispensa_casa:" + at.asLong());
		return true;
	}

	/** The shelves are as full as they are: all the blocks of the piece change together. */
	private static void mostra(ServerLevel city, BlockPos at, Scaffale s) {
		BlockState there = city.getBlockState(at);
		if (!nome(there.getBlock()).startsWith("dispensa_casa_") || nome(there.getBlock()).equals(s.pezzo())) {
			return;
		}
		Direction facing = there.getValue(HorizontalDirectionalBlock.FACING);
		int way = facing == Direction.NORTH ? 0 : facing == Direction.EAST ? 1 : facing == Direction.SOUTH ? 2 : 3;
		new Pieces().add(s.pezzo(), at.getX(), at.getY(), at.getZ(), way).blocks().forEach((pos, state) -> city.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
	}

	private static boolean leva(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		if (!(state.getBlock() instanceof MultiArredoBlock big)) {
			return true;
		}
		BlockPos at = big.origin(pos, state);
		Scaffale s = TUTTE.get(at.asLong());
		if (s != null && !s.chi.equals(p.getUUID().toString())) {
			p.sendOverlayMessage(Component.translatable(K + "msg.altrui"));
			return false;
		}
		if (s != null) { // the jars go back in the bag, and what was waiting is lost with its salt
			for (int k = 0; k < s.vasi.size(); k++) {
				Raccolti.da(p, s.vaso(k).oggetto(), 1);
			}
			TUTTE.remove(at.asLong());
			salva(city.getServer());
		}
		Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
		for (int k = big.parts() - 1; k >= 0; k--) {
			city.setBlock(big.partPos(at, facing, k), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		city.playSound(null, at, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.8f, 0.8f);
		if (!p.isCreative()) {
			Raccolti.da(p, "dispensa_casa_0", 1);
		}
		return false;
	}

	private static void tasto(ServerPlayer p, BlockPos at, Scaffale s, String action) {
		long day = giorno(p);
		if (action.equals("mette")) {
			for (ItemStack one : p.getInventory()) {
				String item = one.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(one.getItem()).toString();
				while (!one.isEmpty() && s.mette(item, day)) {
					one.shrink(1);
				}
			}
		} else if (action.startsWith("prende:")) {
			String item = action.substring(7);
			if (s.prende(item, day)) {
				Raccolti.da(p, item, 1);
			}
		} else if (action.startsWith("fa:")) {
			Catena c = Catena.di(action.substring(3));
			if (c == null || !c.tempo(Tempo.mese(day)) || c.volte(i -> Raccolti.ha(p, i)) < 1) {
				return;
			}
			if (!c.serve().isEmpty()) {
				ItemStack tool = Attrezzi.ha(p, Attrezzo.di(c.serve()));
				if (tool.isEmpty() || Attrezzi.usa(p, tool) == 0) {
					return;
				}
			}
			c.da().forEach((item, n) -> Raccolti.prende(p, item, n));
			if (c.da().containsKey("minecraft:honey_bottle")) {
				Raccolti.da(p, "minecraft:glass_bottle", 1);
			}
			if (c.giorni() > 0) {
				s.comincia(c, 1, day);
				p.sendOverlayMessage(Component.translatable(K + "msg.aspetta", PaginaTerre.giorni(c.giorni())));
			} else {
				c.a().forEach((item, n) -> Raccolti.miei(p, item, n));
				p.sendOverlayMessage(Component.translatable(K + "msg.fatto." + c.id()));
			}
			p.level().playSound(null, at, c.giorni() > 0 ? SoundEvents.COMPOSTER_FILL : SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.8f, 1.1f);
		} else {
			return;
		}
		if (p.level() instanceof ServerLevel city) {
			mostra(city, at, s);
			salva(city.getServer());
		}
	}
}
