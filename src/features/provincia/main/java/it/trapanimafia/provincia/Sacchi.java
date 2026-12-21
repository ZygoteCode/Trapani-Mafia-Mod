package it.trapanimafia.provincia;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Allagamenti.Porta;
import it.trapanimafia.provincia.Allagamenti.Pozza;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A hand to the volunteers before the water comes (phase 20 [PV-40]): one takes some sandbags from the heap, or from who fills them, and puts them beside the doors that have none
 * yet; each house done is one less for them. No money: the thanks of the street, and the trust of who lives behind those doors.
 */
final class Sacchi implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.sacchi.", MARK = "protezione";
	/** How many bags one carries at a time; how near a door they must be put. */
	static final int CARICO = 4;
	private static final double VICINO = 3.4;

	static final SoundEvent POSATO = TrapaniSounds.register("sacco_sabbia");

	private static long day = Long.MIN_VALUE;
	/** The doors a player has seen to today, and who has already been thanked. */
	private static final Map<UUID, Set<String>> FATTE = new HashMap<>();
	private static final Set<UUID> RINGRAZIATI = new HashSet<>();

	private Sacchi() {
	}

	static void register() {
		DialogueOptions.register(new Sacchi());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != TrapaniWorld.LEVEL) {
				return;
			}
			if (level.getGameTime() % 40 == 9) {
				squadre(level);
			}
			if (level.getGameTime() % 10 == 3) {
				segna(level);
			}
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL) {
				return InteractionResult.PASS;
			}
			ItemStack held = p.getItemInHand(hand);
			if (mio(held)) {
				return posa(city, p, held, hit.getBlockPos());
			}
			if (hand == InteractionHand.MAIN_HAND && held.isEmpty() && city.getBlockState(hit.getBlockPos()).is(ArrediInterni.all().get("sacchi_sabbia"))) {
				Pozza pool = qui(city, hit.getBlockPos().getX(), hit.getBlockPos().getZ());
				int[] heap = pool == null ? null : Allagamenti.mucchio(pool, Allagamenti.oggi(city));
				if (heap != null && Math.hypot(heap[0] - hit.getBlockPos().getX(), heap[1] - hit.getBlockPos().getZ()) < 5) {
					p.sendOverlayMessage(prende(city, p, pool));
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});
	}

	private static boolean mio(ItemStack s) {
		CustomData data = s.get(DataComponents.CUSTOM_DATA);
		return data != null && data.copyTag().getBooleanOr(MARK, false);
	}

	/** The street under water where the volunteers are now, near a place; null when there is none. */
	private static Pozza qui(ServerLevel city, double x, double z) {
		long today = CityCalendar.day(city.getOverworldClockTime());
		if (!Allagamenti.lavorano(today, CityCalendar.hour(city.getOverworldClockTime()))) {
			return null;
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				Pozza p = Allagamenti.oggi(x + dx * 64, z + dz * 64, today);
				if (p != null && Math.hypot(p.x() - x, p.z() - z) < 70) {
					return p;
				}
			}
		}
		return null;
	}

	/** The doors that still have no bags. */
	private static List<Porta> mancano(ServerLevel city, Pozza pool) {
		CityRepository.Loaded data = CityRepository.ready(pool.x(), pool.z());
		return data == null ? List.of() : Allagamenti.porte(data, pool, Allagamenti.oggi(city)).stream()
				.filter(d -> !SetUps.up(SetUps.FAR + "sacco/" + d.id()) && !SetUps.up("aiuto/" + d.id())).toList();
	}

	private static Component prende(ServerLevel city, ServerPlayer p, Pozza pool) {
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			if (mio(p.getInventory().getItem(k))) {
				return Component.translatable(KEY + "gia").withStyle(ChatFormatting.GRAY);
			}
		}
		int n = Math.min(CARICO, mancano(city, pool).size());
		if (n == 0) {
			return Component.translatable(KEY + "finito").withStyle(ChatFormatting.GRAY);
		}
		ItemStack bags = new ItemStack(ArrediInterni.all().get("sacchi_sabbia"), n);
		CompoundTag tag = new CompoundTag();
		tag.putBoolean(MARK, true);
		bags.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		if (!p.getInventory().add(bags)) {
			return Component.translatable(KEY + "mani_piene").withStyle(ChatFormatting.GRAY);
		}
		city.playSound(null, p.blockPosition(), POSATO, SoundSource.PLAYERS, 0.8f, 1.1f);
		return Component.translatable(KEY + "presi", n).withStyle(ChatFormatting.YELLOW);
	}

	/** Puts a load beside the door it is for; anywhere else it stays in the hands. */
	private static InteractionResult posa(ServerLevel city, ServerPlayer p, ItemStack held, BlockPos at) {
		Pozza pool = qui(city, at.getX(), at.getZ());
		Porta door = pool == null ? null : mancano(city, pool).stream().filter(d -> Math.hypot(d.outX() - at.getX(), d.outZ() - at.getZ()) <= VICINO).findFirst().orElse(null);
		if (door == null) {
			p.sendOverlayMessage(Component.translatable(KEY + (pool == null ? "tardi" : "non_qui")).withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		SetUps.add(Allagamenti.sacco(door, "aiuto/", CityCalendar.hour(city.getOverworldClockTime()) - 0.05));
		held.shrink(1);
		city.playSound(null, at, POSATO, SoundSource.PLAYERS, 1f, 1f);
		Set<String> mine = FATTE.computeIfAbsent(p.getUUID(), k -> new HashSet<>());
		mine.add(door.id());
		for (Resident r : Paesani.neighbours(door.x(), door.z(), 2, r -> r.identity().age() >= 16, 4)) {
			r.relation(p.getUUID()).trust += 1;
			r.relation(p.getUUID()).remember("sacchi_porta");
		}
		ResidentsFeature.markDirty();
		int left = mancano(city, pool).size() - 1; // the one just put goes up in a moment
		p.sendOverlayMessage(Component.translatable(KEY + (left > 0 ? "posato" : "ultimo"), Math.max(0, left)).withStyle(ChatFormatting.GREEN));
		if ((mine.size() >= CARICO || left <= 0) && RINGRAZIATI.add(p.getUUID())) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
			PhoneService.notify(p, Component.translatable("trapani_mafia.allerta.mittente"), "comune", Component.translatable(KEY + "grazie", mine.size()));
		}
		return InteractionResult.SUCCESS;
	}

	/** The volunteers at the heaps near the players: one fills the bags, one carries them, one says where. */
	private static void squadre(ServerLevel city) {
		long today = CityCalendar.day(city.getOverworldClockTime());
		if (today != day) {
			day = today;
			FATTE.clear();
			RINGRAZIATI.clear();
			for (ServerPlayer p : city.players()) { // the bags of yesterday go back to the heap
				for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
					if (mio(p.getInventory().getItem(k))) {
						p.getInventory().setItem(k, ItemStack.EMPTY);
					}
				}
			}
		}
		Set<String> now = new HashSet<>();
		for (ServerPlayer p : city.players()) {
			Pozza pool = qui(city, p.getX(), p.getZ());
			if (pool == null) {
				continue;
			}
			int[] heap = Allagamenti.mucchio(pool, today);
			String key = "sacchi/" + pool.x() + "," + pool.z();
			if (now.add(key)) {
				Volontari.tiene(city, key, heap[0], heap[1], 3, true, (e, k) -> {
					switch (k) {
						case 0 -> Volontari.veste(e, Accessorio.CAPPELLINO_BLU, Accessorio.BADILE, Gesto.SPALA);
						case 1 -> Volontari.veste(e, null, null, Gesto.PORTA);
						default -> Volontari.veste(e, Accessorio.CAPPELLINO_BLU, Accessorio.TACCUINO, Gesto.CHIACCHIERA);
					}
				});
			}
		}
		Volontari.soltanto("sacchi/", now);
	}

	/** Shows the doors to do to who has the bags. */
	private static void segna(ServerLevel city) {
		for (ServerPlayer p : city.players()) {
			boolean has = false;
			for (int k = 0; k < p.getInventory().getContainerSize() && !has; k++) {
				has = mio(p.getInventory().getItem(k));
			}
			Pozza pool = has ? qui(city, p.getX(), p.getZ()) : null;
			if (pool != null) {
				for (Porta d : mancano(city, pool)) {
					city.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, false, d.outX() + 0.5, CityTerrain.streetY(d.outX(), d.outZ()) + 1.6, d.outZ() + 0.5, 3, 0.35, 0.6, 0.35, 0);
				}
			}
		}
	}

	// ------------------------------------------------------------------ a word with them

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Volontari.posto("sacchi/", r.id()) != null) {
			out.add(new DialogueOptions.Option("sacchi_mano", Component.translatable(KEY + "opzione"), 5));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("sacchi_mano") || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		Pozza pool = qui(city, npc.getX(), npc.getZ());
		if (pool == null) {
			return null;
		}
		p.sendOverlayMessage(prende(city, p, pool));
		String key = KEY + "risposta." + (mancano(city, pool).isEmpty() ? "finito" : String.valueOf(r.identity().age() % 2));
		Racconto<String> scn = Racconto.voce(ModLang.SICILIAN), ita = Racconto.voce(ModLang.ITALIAN), eng = Racconto.voce(ModLang.ENGLISH);
		return DialogueOptions.Reply.of(Spoken.of(scn.say(key), ita.say(key), eng.say(key), "comune"));
	}
}
