package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.sim.Seating;
import it.trapanimafia.world.gen.interior.Trade;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Where one queues and where one is looked after: the windows of the town hall and of the post office with the machine of the numbers (I-67, I-68), the desk of the police (I-77) and their board (I-80),
 * the cash machine, the chemist (I-29), the barber (I-33).
 */
final class Banchi {
	/** A number of the queue: which one is served now, and when this one is called. */
	private record Numero(int number, int serving, long at, boolean called) {
	}

	private static final long REMEDY = 490, HAIRCUT = 1500;
	/** How long a number is good for once it has been called, in ticks. */
	private static final int PATIENCE = 20 * 60 * 5;
	private static final Map<UUID, Numero> QUEUE = new HashMap<>();
	/** The cash machine, or the window, each player has before them. */
	private static final Map<UUID, BlockPos> CASH = new HashMap<>();

	private Banchi() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Apri.TYPE, Apri.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Apri.Operazione.TYPE, Apri.Operazione.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Apri.Operazione.TYPE, (o, context) -> {
			BlockPos at = CASH.get(context.player().getUUID());
			if (at != null && context.player().distanceToSqr(Vec3.atCenterOf(at)) < 64 && EconomyService.move(context.player(), o.cents(), o.toBank())) {
				context.player().level().playSound(null, at, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.BLOCKS, 0.5f, 1.5f);
			}
		});
		Usi.on(Banchi::number, "eliminacode");
		Usi.on(Banchi::window, "sportello");
		Usi.on(Banchi::cash, "bancomat");
		Usi.on(Banchi::police, "banco_piantone");
		Usi.on((p, level, pos, state) -> {
			ServerPlayNetworking.send(p, new Apri("lavagna"));
			return true;
		}, "lavagna_indagini");
		Usi.on(Banchi::chemist, "banco_farmacia", "scaffale_farmacia", "scaffale_albarelli");
		Usi.on(Banchi::barber, "poltrona_barbiere");
	}

	static void clear() {
		QUEUE.clear();
		CASH.clear();
	}

	private static boolean working(CittadinoEntity e) {
		return e.resident() != null && (e.activity() == Activity.WORK && e.occasion() == null || Usi.AL_LAVORO.stream().anyMatch(t -> t.test(e)));
	}

	static boolean inFila(ServerPlayer p) {
		return QUEUE.containsKey(p.getUUID()) || Usi.numeri != null && Usi.numeri.inFila(p);
	}

	static boolean tocca(ServerPlayer p) {
		Numero n = QUEUE.get(p.getUUID());
		return n != null && n.called && QUEUE.remove(p.getUUID()) != null || Usi.numeri != null && Usi.numeri.tocca(p);
	}

	// ------------------------------------------------------------------ the queue

	private static boolean number(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		if (Usi.numeri != null && Usi.numeri.numero(p, level, pos)) {
			return true;
		}
		Numero n = QUEUE.get(p.getUUID());
		if (n == null) {
			int number = 60 + p.getRandom().nextInt(39);
			n = new Numero(number, 4 + p.getRandom().nextInt(16), level.getGameTime() + 20 * (16 + p.getRandom().nextInt(14)), false);
			QUEUE.put(p.getUUID(), n);
			level.playSound(null, pos, SoundEvents.DISPENSER_DISPENSE, SoundSource.BLOCKS, 0.6f, 1.6f);
		}
		Usi.tell(p, n.called ? "queue.yours" : "queue.number", n.number, n.serving);
		return true;
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 11) {
			return;
		}
		for (Map.Entry<UUID, Numero> e : List.copyOf(QUEUE.entrySet())) {
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			Numero n = e.getValue();
			if (p == null || p.level().getGameTime() > n.at + PATIENCE) {
				QUEUE.remove(e.getKey());
			} else if (!n.called && p.level().getGameTime() >= n.at) {
				QUEUE.put(e.getKey(), new Numero(n.number, n.number, n.at, true));
				p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.7f, 1.1f);
				Usi.tell(p, "queue.call", n.number, n.serving + 1, n.number - 1);
			}
		}
	}

	private static boolean window(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		CittadinoEntity clerk = Usi.near(level, pos, 4.5, Banchi::working);
		if (clerk == null) {
			Usi.tell(p, "window.closed");
			return true;
		}
		Usi.Turno turn = Usi.numeri == null ? Usi.Turno.ALTROVE : Usi.numeri.turno(p, level, pos);
		Numero n = QUEUE.get(p.getUUID());
		if (turn != Usi.Turno.MIO && (turn != Usi.Turno.ALTROVE || n == null || !n.called)) {
			clerk.face(p, 60);
			Dialogue.say(clerk, clerk.resident(), p, turn == Usi.Turno.SENZA || turn == Usi.Turno.ALTROVE && n == null ? "sportello_numero" : "sportello_aspetti", null);
			return true;
		}
		QUEUE.remove(p.getUUID());
		clerk.face(p, 100);
		clerk.gesture(Gesto.SERVE);
		Dialogue.say(clerk, clerk.resident(), p, "sportello_prego", null);
		for (Usi.Uso other : Usi.SPORTELLO) {
			if (other.use(p, level, pos, state)) {
				return true;
			}
		}
		if (Luogo.comune(pos)) {
			if (Usi.COMUNE.stream().noneMatch(one -> one.test(p))) {
				ServerPlayNetworking.send(p, new Apri("app:comune"));
			}
		} else {
			CASH.put(p.getUUID(), pos.immutable());
			ServerPlayNetworking.send(p, new Apri("bancomat"));
		}
		return true;
	}

	static void contanti(ServerPlayer p, BlockPos where) {
		CASH.put(p.getUUID(), where.immutable());
		ServerPlayNetworking.send(p, new Apri("bancomat"));
	}

	private static boolean cash(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		CASH.put(p.getUUID(), pos.immutable());
		ServerPlayNetworking.send(p, new Apri("bancomat"));
		return true;
	}

	// ------------------------------------------------------------------ the law

	/** The officer at the desk: what one has to tell them is in the conversation, also that one gives oneself up. */
	private static boolean police(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		for (Usi.Uso other : Usi.BANCO) {
			if (other.use(p, level, pos, state)) {
				return true;
			}
		}
		Trade trade = Luogo.trade(pos);
		if (trade != null && trade != Trade.POLICE) { // the same desk stands at the entrance of a hotel, of a library, of a surgery
			CittadinoEntity who = Usi.near(level, pos, 5, Banchi::working);
			if (who == null || who.distanceToSqr(p) > 60 || (trade == Trade.HOTEL ? Dialogue.say(who, who.resident(), p, "albergo", null).isEmpty() : !Dialogue.talk(p, who))) {
				Usi.tell(p, "nobody");
			}
			return true;
		}
		CittadinoEntity officer = Usi.near(level, pos, 5, e -> e.resident() != null && e.isOfficer());
		if (officer == null || officer.distanceToSqr(p) > 60 || !Dialogue.talk(p, officer)) {
			Usi.tell(p, "desk.nobody");
		}
		return true;
	}

	// ------------------------------------------------------------------ the chemist, the barber

	/** Who is hurt, or ill, is given something for it; who is well, a piece of advice. */
	private static boolean chemist(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		CittadinoEntity who = Usi.near(level, pos, 6.5, e -> working(e) && e.resident().profession() == Profession.FARMACISTA);
		if (who == null) {
			Usi.tell(p, "nobody");
			return true;
		}
		who.face(p, 80);
		List<MobEffectInstance> ills = p.getActiveEffects().stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).toList();
		if (p.getHealth() >= p.getMaxHealth() - 1 && ills.isEmpty()) {
			Dialogue.say(who, who.resident(), p, "farmacia_consiglio", null);
			return true;
		}
		if (!EconomyService.pay(p, REMEDY, "trapani_mafia.ledger.farmacia", who.resident().fullName())) {
			Dialogue.say(who, who.resident(), p, "farmacia_credito", null);
			return true;
		}
		ills.forEach(e -> p.removeEffect(e.getEffect()));
		p.heal(8);
		who.gesture(Gesto.SERVE);
		Dialogue.say(who, who.resident(), p, "farmacia_cura", null);
		level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.5f, 1.2f);
		return true;
	}

	/** One sits down, the scissors begin, and so does the barber. */
	private static boolean barber(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		CittadinoEntity who = Usi.near(level, pos, 7, e -> working(e) && e.resident().profession() == Profession.PARRUCCHIERE);
		if (who == null || p.isPassenger()) {
			return false; // only a chair, then
		}
		if (it.trapanimafia.usi.quartiere.Sportelli.inRitardo(p, who.resident().id())) { // who had an hour and let it go by waits like the others
			Usi.tell(p, "barbiere.ritardo");
			return true;
		}
		if (!Seating.sit(level, pos, p, 0.1)) {
			return false;
		}
		long less = it.trapanimafia.usi.quartiere.Sportelli.puntuale(p, who.resident().id());
		who.follow(p, 0.5, 190);
		who.face(p, 190);
		Dialogue.say(who, who.resident(), p, "barbiere", null);
		for (int t = 30; t < 170; t += 9) {
			int at = t;
			TrapaniScheduler.later(t, server -> {
				if (p.isPassenger() && !who.isRemoved()) {
					level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.4f, 1.5f + p.getRandom().nextFloat() * 0.3f);
					if (at == 93) {
						Dialogue.say(who, who.resident(), p, "barbiere", null);
					}
				}
			});
		}
		TrapaniScheduler.later(180, server -> {
			if (p.hasDisconnected() || who.isRemoved()) {
				return;
			}
			who.stopFollowing();
			who.placeSought = Long.MIN_VALUE;
			if (!p.isPassenger()) {
				Dialogue.say(who, who.resident(), p, "barbiere_meta", null);
				return;
			}
			boolean paid = EconomyService.pay(p, HAIRCUT - less, "trapani_mafia.ledger.barbiere", who.resident().fullName());
			Dialogue.say(who, who.resident(), p, paid ? "barbiere_fatto" : "barbiere_credito", null);
			if (paid) { // for some days it shows (phase 22 [CO-40])
				it.trapanimafia.economy.shop.Aspetto.cura(p, it.trapanimafia.economy.shop.Aspetto.Cura.TAGLIO);
			}
			who.gesture(paid ? Gesto.STRETTA_DI_MANO : Gesto.NZU);
		});
		return true;
	}
}
