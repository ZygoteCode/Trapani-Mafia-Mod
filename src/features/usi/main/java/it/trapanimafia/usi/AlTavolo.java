package it.trapanimafia.usi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The coffee at the table (phase 22 [NC3-131]): it costs a euro more, the barman brings it, one pays when it is there; the empty cup stays on the table until he comes for it. One order at a time for
 * each barman: who comes second waits for their turn. Server thread.
 */
final class AlTavolo {
	static final long TAVOLO = 100;
	private static final String COFFEE = "trapani_mafia:caffe";
	private static final int FARE = 70, PORTARE = 90;
	/** For how long the cup stays, in hours of the game: about two minutes. */
	static final double RESTA = 2.4;
	/** The barmen who are bringing something. */
	private static final Set<UUID> IN_GIRO = new HashSet<>();

	private AlTavolo() {
	}

	static void clear() {
		IN_GIRO.clear();
	}

	/** The nearest table to a player with nothing on it, in the same bar as the machine; null when there is none. */
	static BlockPos tavolo(ServerPlayer p, ServerLevel level, BlockPos machine) {
		BlockPos best = null;
		double near = 49;
		for (BlockPos at : BlockPos.betweenClosed(machine.offset(-9, -1, -9), machine.offset(9, 1, 9))) {
			String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(at).getBlock()).getPath();
			if (id.equals("tavolino_bar") && (level.getBlockState(at.above()).isAir() || BuiltInRegistries.BLOCK.getKey(level.getBlockState(at.above()).getBlock()).getPath().equals("set_tavolo_bar"))) {
				double d = at.distSqr(p.blockPosition());
				if (d < near) {
					near = d;
					best = at.immutable();
				}
			}
		}
		return best;
	}

	static void ordina(ServerPlayer p, ServerLevel level, BlockPos machine, BlockPos table, CittadinoEntity who) {
		if (who == null) {
			Usi.tell(p, "nobody");
			return;
		}
		if (who.occasion() != null || !IN_GIRO.add(who.residentId())) {
			Usi.tell(p, "caffe.aspetta");
			return;
		}
		Usi.tell(p, "caffe.arriva");
		who.gesture(Gesto.BATTE_FILTRO);
		TrapaniScheduler.later(Gesto.BATTE_FILTRO.ticks(), s -> level.playSound(null, machine, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.25f, 1.7f));
		TrapaniScheduler.later(FARE, s -> {
			if (!who.isRemoved()) {
				CitizenAccessories.part(who, Abito.BARISTA, null, Accessorio.TAZZINA, null, null);
				who.follow(p, 0.6, PORTARE);
			}
		});
		TrapaniScheduler.later(FARE + PORTARE, s -> {
			IN_GIRO.remove(who.residentId());
			if (who.isRemoved()) {
				return;
			}
			who.stopFollowing();
			who.placeSought = Long.MIN_VALUE;
			CitizenAccessories.release(who);
			if (p.hasDisconnected() || p.level() != level || p.distanceToSqr(table.getX() + 0.5, table.getY(), table.getZ() + 0.5) > 36) { // whoever has gone away owes nothing
				Usi.tell(p, "caffe.andato");
				return;
			}
			ItemStack[] cup = {ItemStack.EMPTY};
			var answer = EconomyFeature.buy(p, who, COFFEE, stack -> cup[0] = stack);
			if (cup[0].isEmpty()) {
				who.say(answer.main(), answer.it(), answer.en(), 80);
				return;
			}
			EconomyService.pay(p, TAVOLO, "trapani_mafia.ledger.caffe_tavolo", who.resident() == null ? "" : who.resident().fullName());
			who.gesture(Gesto.SERVE);
			p.getInventory().placeItemBackInInventory(cup[0], Prediction.SERVER_ONLY);
			if (level.getBlockState(table.above()).isAir()) {
				double now = CityCalendar.hour(level.getOverworldClockTime());
				SetUps.add(new SetUps.SetUp("tazzina/" + table.asLong() + "/" + level.getGameTime(), table.getX(), table.getZ(), now, Math.min(24, now + RESTA), () -> new Pieces().add("tazzina_vuota", table.getX(), table.getY() + 1, table.getZ(), 0).blocks()));
			}
			if (who.resident() != null) {
				Dialogue.say(who, who.resident(), p, "caffe_pronto", null);
			}
		});
	}
}
