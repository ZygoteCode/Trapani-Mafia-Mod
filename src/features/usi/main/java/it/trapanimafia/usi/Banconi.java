package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Contatto;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The counters, the shelves and the stalls (I-01, I-04…I-31, E-44…E-48): a click on the goods calls who sells them; and the coffee, made while one looks on (I-02). */
final class Banconi {
	/** How far from the goods who sells them may be, in blocks: as far as one can talk. */
	private static final double VOICE = 6.5;
	private static final String COFFEE = "trapani_mafia:caffe";

	private Banconi() {
	}

	static void register() {
		Usi.on(Banconi::buy, "bancone_bar", "vetrina_dolci", "vetrina_tavola_calda", "pozzetto_granita", "banco_gelati", "cassa_bar", "frigo_bibite", "banco_panificio", "scaffale_pane", "cesta_pane", "banco_pesce",
				"cassetta_pesce", "banco_macelleria", "ceppo_macellaio", "scaffale_alimentari", "cassetta_frutta_*", "espositore_frutta_*", "banco_tabacchi", "parete_tabacchi",
				"pannello_attrezzi", "stand_abiti", "manichino", "scaffale_scarpe", "vetrinetta_gioielli", "tavolo_libri", "bancarella_*", "banchetto_calia", "casetta_natale", "edicola_giornali", "chiosco",
				"scaffale_bottiglie", "vetrina_strada_vera");
		Usi.on(Banconi::coffee, "macchina_caffe_leva", "macinadosatore");
		Usi.on(Banconi::weigh, "bilancia_bottega");
		Usi.on(Banconi::slice, "affettatrice");
	}

	private static boolean buy(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		CittadinoEntity who = Usi.near(level, pos, VOICE, EconomyFeature::sells);
		if (who == null || who.distanceToSqr(p) > 60 || !Dialogue.ask(p, who, "negozio")) {
			Usi.tell(p, "nobody");
		}
		return true;
	}

	/** The barman bangs the filter, the steam blows, the cup comes: two seconds of scene for a euro and twenty. */
	private static boolean coffee(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		BlockPos table = AlTavolo.tavolo(p, level, pos);
		if (table != null) { // «Al banco o s'assittassi?»
			it.trapanimafia.core.Scelte.chiedi(p, Component.translatable("trapani_mafia.usi.caffe.dove"), Component.translatable("trapani_mafia.usi.caffe.domanda", it.trapanimafia.economy.Money.format(AlTavolo.TAVOLO)), java.util.List.of(
					new it.trapanimafia.core.Scelte.Opzione(Component.translatable("trapani_mafia.usi.caffe.banco"), q -> alBanco(q, level, pos)),
					new it.trapanimafia.core.Scelte.Opzione(Component.translatable("trapani_mafia.usi.caffe.tavolo"), q -> AlTavolo.ordina(q, level, pos, table, Usi.near(level, pos, VOICE, e -> EconomyFeature.sells(e, COFFEE))))));
			return true;
		}
		return alBanco(p, level, pos);
	}

	private static boolean alBanco(ServerPlayer p, ServerLevel level, BlockPos pos) {
		CittadinoEntity who = Usi.near(level, pos, VOICE, e -> EconomyFeature.sells(e, COFFEE));
		if (who == null) {
			Usi.tell(p, "nobody");
			return true;
		}
		if (who.occasion() != null) {
			return true; // he is already making one
		}
		ItemStack[] cup = {ItemStack.EMPTY};
		it.trapanimafia.dialogue.Spoken answer = EconomyFeature.buy(p, who, COFFEE, stack -> cup[0] = stack);
		if (cup[0].isEmpty()) {
			who.say(answer.main(), answer.it(), answer.en(), 80);
			return true;
		}
		Vec3 to = Vec3.atCenterOf(pos).subtract(who.position());
		who.turn((float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG), 46);
		CitizenAccessories.part(who, Abito.BARISTA, null, Accessorio.PORTAFILTRO, null, null);
		who.gesture(Gesto.BATTE_FILTRO);
		int bangs = Gesto.BATTE_FILTRO.ticks(), steam = bangs + 14; // the bangs are heard where the hand falls (Contatto)
		noise(level, pos, SoundEvents.FIRE_EXTINGUISH, 0.25f, 1.7f, bangs - 4);
		TrapaniScheduler.later(steam, server -> {
			if (!who.isRemoved()) {
				CitizenAccessories.part(who, Abito.BARISTA, null, Accessorio.TAZZINA, null, null);
				who.face(p, 60);
				who.gesture(Gesto.SERVE);
			}
		});
		TrapaniScheduler.later(steam + Contatto.di(Gesto.SERVE).primo() + 2, server -> { // the cup is there when he has put it down
			if (!p.hasDisconnected() && !p.getInventory().add(cup[0])) {
				Containers.dropItemStack(p.level(), p.getX(), p.getY(), p.getZ(), cup[0]);
			}
			if (!who.isRemoved()) {
				CitizenAccessories.release(who);
				if (who.resident() != null && !p.hasDisconnected()) {
					Dialogue.say(who, who.resident(), p, "caffe_pronto", null);
				}
			}
		});
		return true;
	}

	private static void noise(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch, int after) {
		TrapaniScheduler.later(after, server -> level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch));
	}

	/** On the scales: who sells says how honest they are. */
	private static boolean weigh(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		CittadinoEntity who = Usi.near(level, pos, VOICE, EconomyFeature::sells);
		level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6f, 1.4f);
		if (who == null || who.resident() == null || Dialogue.say(who, who.resident(), p, "bilancia", null).isEmpty()) {
			Usi.tell(p, "scales");
		}
		return true;
	}

	private static boolean slice(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		CittadinoEntity who = Usi.near(level, pos, VOICE, EconomyFeature::sells);
		if (who == null) {
			Usi.tell(p, "nobody");
			return true;
		}
		level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.25f, 1.6f);
		who.gesture(Gesto.SERVE);
		return Dialogue.ask(p, who, "negozio");
	}
}
