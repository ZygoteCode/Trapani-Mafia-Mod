package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The marble works of Custonaci (phase 20 [PV-23]). Whoever works there takes on a pair of eyes for the day: the slabs come off the saw one at a time and stand on the easel; those that are
 * sound go on the rack, also when they have veins, because the veins are the beauty of it, those with a crack go into the skip. The helmet stays on the head: without it nobody touches
 * anything, and it is the foreman who stops the work, not the saw.
 */
public final class Marmo implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.marmo.";
	/** The easel, with nothing on it; with a slab it is {@code cavalletto_lastra_} and what it is like. */
	static final String CAVALLETTO = "cavalletto_vuoto";
	private static final String[] LASTRE = {"perfetta", "venata", "crepata"};
	static final int LASTRE_AL_GIORNO = 10;
	static final long A_LASTRA = 680;

	private static final class Turno {
		final Opificio dove;
		final long day;
		int fatte, giuste, lastra = -1;
		long prossima;

		Turno(Opificio dove, long day, long now) {
			this.dove = dove;
			this.day = day;
			this.prossima = now + 40;
		}
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();
	private static final it.trapanimafia.core.Oggi FATTO = new it.trapanimafia.core.Oggi("marmo");

	private Marmo() {
	}

	static void register() {
		DialogueOptions.register(new Marmo());
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			Turno t = hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL ? TURNI.get(p.getUUID()) : null;
			return t == null ? InteractionResult.PASS : tocca((ServerLevel) level, (ServerPlayer) player, t, hit.getBlockPos());
		});
		// who leaves is paid for what has been done
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			Turno t = TURNI.remove(handler.player.getUUID());
			if (t != null && t.giuste > 0) {
				fine(handler.player, t);
			}
		});
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 6) {
				tick(level);
			}
		});
	}

	private static Item casco() {
		return PersonaggiFeature.item(Accessorio.ELMETTO_CANTIERE);
	}

	/** What comes off the saw: half of them clean, some with veins, one in four cracked. */
	static int lastra(long roll) {
		long n = Math.floorMod(roll, 100L);
		return n < 44 ? 0 : n < 74 ? 1 : 2;
	}

	// ------------------------------------------------------------------ taken on

	/** The works somebody is at now, or null. */
	private static Opificio dove(CittadinoEntity npc, Resident r) {
		String town = r.activity == Activity.WORK ? Paesani.town(r.id()) : null;
		Opificio o = town == null ? null : Opificio.di(town, "segheria");
		return o != null && r.targetX == o.lavoroX() && r.targetZ == o.lavoroZ() ? o : null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.distanceTo(p) > 8 || dove(npc, r) == null) {
			return;
		}
		long clock = npc.level().getOverworldClockTime();
		if (!TURNI.containsKey(p.getUUID()) && FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != CityCalendar.day(clock) && CityCalendar.hour(clock) < 14.5) {
			out.add(new DialogueOptions.Option("marmo_turno", Component.translatable(KEY + "opzione.turno"), 14));
		}
		out.add(new DialogueOptions.Option("marmo_come", Component.translatable(KEY + "opzione.come"), 27));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Opificio o = id.startsWith("marmo_") ? dove(npc, r) : null;
		if (o == null || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		if (id.equals("marmo_come")) {
			return dice("come." + r.identity().index() % 3);
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (TURNI.containsKey(p.getUUID()) || FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day || cavalletto(city, o).isEmpty()) {
			return null;
		}
		if (TURNI.values().stream().anyMatch(t -> t.dove == o)) {
			return dice("occupato");
		}
		TURNI.put(p.getUUID(), new Turno(o, day, city.getGameTime()));
		Item helmet = casco();
		if (!p.getInventory().contains(s -> s.is(helmet)) && !p.getItemBySlot(EquipmentSlot.HEAD).is(helmet)) {
			p.getInventory().placeItemBackInInventory(new ItemStack(helmet), net.minecraft.util.Prediction.SERVER_ONLY);
		}
		p.sendSystemMessage(Component.translatable(KEY + "comincia", LASTRE_AL_GIORNO, Money.format(A_LASTRA)).withStyle(ChatFormatting.YELLOW));
		return dice("si." + r.identity().index() % 2);
	}

	private static DialogueOptions.Reply dice(String what) {
		String key = KEY + "dice." + what;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}

	// ------------------------------------------------------------------ the slabs

	private static String nome(BlockState s) {
		return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
	}

	/** The cells of the easel in the yard of a works. */
	private static List<BlockPos> cavalletto(ServerLevel city, Opificio o) {
		List<BlockPos> out = new ArrayList<>();
		int y = CityTerrain.streetY(o.x(), o.z());
		for (BlockPos at : BlockPos.betweenClosed(o.x() - 2, y, o.z() - 2, o.x() + o.largo() + 2, y + 3, o.z() + o.lungo() + 2)) {
			if (it.trapanimafia.world.Arrivo.ce(city, at) && nome(city.getBlockState(at)).startsWith("cavalletto_")) {
				out.add(at.immutable());
			}
		}
		return out;
	}

	/** Puts a slab on the easel, or takes it away with -1. */
	private static void mostra(ServerLevel city, Opificio o, int which) {
		Block block = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("trapani_mafia", which < 0 ? CAVALLETTO : "cavalletto_lastra_" + LASTRE[which]));
		for (BlockPos at : cavalletto(city, o)) {
			SetUps.cambia(city, at, SetUps.come(block, city.getBlockState(at)));
		}
	}

	private static InteractionResult tocca(ServerLevel city, ServerPlayer p, Turno t, BlockPos at) {
		String name = nome(city.getBlockState(at));
		boolean good = name.equals("rastrelliera_lastre"), bad = name.equals("cassone_scarti"), look = name.startsWith("cavalletto_");
		if (!good && !bad && !look || Math.hypot(at.getX() - t.dove.x(), at.getZ() - t.dove.z()) > 40) {
			return InteractionResult.PASS;
		}
		if (!p.getItemBySlot(EquipmentSlot.HEAD).is(casco())) {
			p.sendOverlayMessage(Component.translatable(KEY + "casco").withStyle(ChatFormatting.RED));
			return InteractionResult.SUCCESS;
		}
		if (t.lastra < 0) {
			p.sendOverlayMessage(Component.translatable(KEY + "aspetta").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		if (look) {
			p.sendOverlayMessage(Component.translatable(KEY + "guarda").withStyle(ChatFormatting.WHITE));
			return InteractionResult.SUCCESS;
		}
		boolean cracked = t.lastra == 2, right = good != cracked;
		t.fatte++;
		t.giuste += right ? 1 : 0;
		city.playSound(null, at, bad ? SoundEvents.ANVIL_LAND : SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, bad ? 0.3f : 0.4f, bad ? 0.8f : 1.7f);
		p.sendOverlayMessage(Component.translatable(KEY + (right ? cracked ? "bene_scarto" : t.lastra == 1 ? "bene_vena" : "bene" : cracked ? "male_crepa" : "male_buona"), t.fatte, LASTRE_AL_GIORNO).withStyle(right ? ChatFormatting.GREEN : ChatFormatting.GOLD));
		t.lastra = -1;
		t.prossima = city.getGameTime() + 50;
		mostra(city, t.dove, -1);
		if (t.fatte >= LASTRE_AL_GIORNO) {
			TURNI.remove(p.getUUID());
			fine(p, t);
		}
		return InteractionResult.SUCCESS;
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		for (Iterator<Map.Entry<UUID, Turno>> i = TURNI.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Turno> e = i.next();
			Turno t = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p == null || t.day != day || hour >= 17 || p.level() != city || Math.hypot(p.getX() - t.dove.x(), p.getZ() - t.dove.z()) > 90) {
				i.remove();
				mostra(city, t.dove, -1);
				if (p != null) {
					fine(p, t);
				}
				continue;
			}
			if (t.lastra < 0 && now >= t.prossima) {
				t.lastra = lastra(it.trapanimafia.world.gen.CityHash.mix(now * 31 + t.fatte));
				mostra(city, t.dove, t.lastra);
				city.playSound(null, new BlockPos(t.dove.x() + t.dove.largo() / 2, CityTerrain.streetY(t.dove.x(), t.dove.z()) + 1, t.dove.z() + t.dove.lungo() / 2), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8f, 0.8f);
			}
		}
		// the saw one hears from the road
		if (now % 160 == 6 && hour >= 7.5 && hour < 16.5) {
			for (Opificio o : Opificio.tutti()) {
				int x = o.x() + o.largo() / 2, z = o.z() + o.lungo() / 2;
				// first who is there to hear it: the height of the ground of a town far away is a map to read
				if (o.cosa().equals("segheria") && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < 48) && Opifici.aperto(o, day, hour)) {
					city.playSound(null, new BlockPos(x, CityTerrain.streetY(o.x(), o.z()) + 2, z), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.6f, 0.5f);
				}
			}
		}
	}

	private static void fine(ServerPlayer p, Turno t) {
		FATTO.put(p.getUUID(), t.day);
		if (t.giuste == 0) {
			p.sendSystemMessage(Component.translatable(KEY + "niente").withStyle(ChatFormatting.GRAY));
			return;
		}
		long pay = t.giuste * A_LASTRA;
		String town = Comuni.of(t.dove.comune()).nome();
		EconomyService.earn(p, pay, true, "trapani_mafia.ledger.marmo", town);
		StatoProvincia s = ProvinciaServer.today(p.level().getServer());
		s.muovi(t.dove.comune(), Problema.SPOPOLAMENTO, 0.03 * t.giuste);
		ProvinciaServer.save(p.level().getServer());
		if (t.giuste == LASTRE_AL_GIORNO) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		}
		p.sendSystemMessage(Component.translatable(KEY + (t.giuste == LASTRE_AL_GIORNO ? "perfetto" : "fine"), t.giuste, t.fatte, Money.format(pay)).withStyle(ChatFormatting.GREEN));
	}
}
