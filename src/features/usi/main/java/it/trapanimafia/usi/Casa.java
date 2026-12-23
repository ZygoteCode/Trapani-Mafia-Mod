package it.trapanimafia.usi;

import it.trapanimafia.residents.sim.Seating;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The small things of the rooms: the taps, the gym, and those that only have something to say. */
final class Casa {
	/** What answers with a line and nothing else ("trapani_mafia.usi.caption.&lt;piece&gt;"). */
	static final List<String> CAPTIONS = List.of("fotocopiatrice", "schedario", "pila_pratiche", "parchimetro", "colonnina_ricarica", "foto_famiglia", "quadro_saline", "quadro_egadi", "quadro_erice", "quadro_barca", "carta_geografica",
			"defibrillatore", "meridiana", "lavatrice", "banco_corallaro", "scaffale_attrezzi", "damigiana", "trecce_aglio", "meloni_appesi", "manifesto_comitato", "lavagna_scuola", "nassa", "lampara", "ancora", "castello_sabbia",
			"chiavi_albergo");
	/** How many blows, or turns of the pedals, each has given since they began. */
	private static final Map<UUID, int[]> EFFORT = new HashMap<>();

	private Casa() {
	}

	static void register() {
		Usi.on((p, level, pos, state) -> it.trapanimafia.realestate.abitare.Abitare.manca(p, pos, it.trapanimafia.realestate.abitare.Utenze.ACQUA) || water(p, level, pos, state), "distributore_acqua", "lavabo", "cucina_lavello_*");
		Usi.on(Casa::flush, "wc");
		Usi.on(Casa::punch, "sacco_boxe");
		Usi.on(Casa::train, "cyclette", "panca_pesi");
		Usi.on((p, level, pos, state) -> {
			Usi.tell(p, "caption." + BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
			return true;
		}, CAPTIONS.toArray(String[]::new));
	}

	static void clear() {
		EFFORT.clear();
	}

	/** A glass of water, or a bottle to fill, or a bucket. */
	private static boolean water(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		ItemStack hand = p.getMainHandItem();
		// the water by turns (phase 19 [UL-5]): out of the hours of the quarter, and with the tank of home empty, the tap coughs air
		if (!it.trapanimafia.civic.Acqua.tap(p, level, pos, hand.is(Items.BUCKET))) {
			return true;
		}
		boolean bottle = hand.is(Items.GLASS_BOTTLE);
		if (bottle || hand.is(Items.BUCKET)) {
			ItemStack full = bottle ? PotionContents.createItemStack(Items.POTION, Potions.WATER) : new ItemStack(Items.WATER_BUCKET);
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemUtils.createFilledResult(hand, p, full));
			level.playSound(null, pos, bottle ? SoundEvents.BOTTLE_FILL : SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8f, 1);
			return true;
		}
		p.clearFire();
		level.playSound(null, pos, SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS, 0.7f, 1.1f);
		level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 5, 0.1, 0.02, 0.1, 0.02);
		Usi.tell(p, "water");
		return true;
	}

	private static boolean flush(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7f, 0.6f);
		Usi.tell(p, "flush");
		return true;
	}

	private static int effort(ServerPlayer p, long now) {
		int[] e = EFFORT.computeIfAbsent(p.getUUID(), k -> new int[2]);
		if (now - e[1] > 100) {
			e[0] = 0;
		}
		e[0]++;
		e[1] = (int) now;
		p.causeFoodExhaustion(0.15f);
		return e[0];
	}

	private static boolean punch(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		int n = effort(p, level.getGameTime());
		level.playSound(null, pos, n % 5 == 0 ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.8f, 0.8f);
		Usi.tell(p, n < 40 ? "gym.punches" : "gym.enough", n);
		return true;
	}

	private static boolean train(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		if (!p.isPassenger() && Seating.height(state) > 0) {
			Seating.sit(level, pos, p, 0.1);
		}
		int n = effort(p, level.getGameTime());
		boolean bicycle = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().equals("cyclette");
		level.playSound(null, pos, bicycle ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, bicycle ? 0.6f : 0.12f, 1.5f);
		Usi.tell(p, bicycle ? "gym.bicycle" : "gym.weights", bicycle ? n * 25 : n);
		return true;
	}
}
