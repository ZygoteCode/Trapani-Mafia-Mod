package it.trapanimafia.usi;

import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.personaggi.Abitudini;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.residents.sim.Seating;
import it.trapanimafia.usi.carte.Briscola;
import it.trapanimafia.usi.carte.Gioco;
import it.trapanimafia.usi.carte.Scopa;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The card tables of the clubs (I-45): one sits down before a pensioner and plays briscola or scopa with them, for the glory. The server deals and keeps the cards: a player is told their own,
 * what lies on the table, and how many the other has.
 */
final class Tavolino {
	private static final int SLOW = 20 * 40, FAR = 6;

	private static final class Partita {
		final ServerPlayer player;
		final CittadinoEntity rival;
		final Resident who;
		final BlockPos table;
		final double skill;
		Gioco game;
		Gioco.Mossa last;
		int wait, idle, moves;

		Partita(ServerPlayer player, CittadinoEntity rival, BlockPos table) {
			this.player = player;
			this.rival = rival;
			this.who = rival.resident();
			this.table = table;
			// the old ones have played all their lives; nobody is perfect
			this.skill = Math.min(0.92, 0.45 + who.identity().age() / 160.0);
		}
	}

	private static final Map<UUID, Partita> PLAYING = new HashMap<>();
	private static final Random RANDOM = new Random();

	private Tavolino() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Tavolo.TYPE, Tavolo.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Tavolo.Giocata.TYPE, Tavolo.Giocata.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Tavolo.Giocata.TYPE, (g, context) -> play(context.player(), g));
		Usi.on(Tavolino::sit, "tavolo_carte");
	}

	static void clear() {
		PLAYING.clear();
	}

	/** Somebody who sits at the table and has nothing better to do. */
	private static boolean free(CittadinoEntity e) {
		return e.resident() != null && e.seated() && e.occasion() == null && e.resident().identity().age() >= 14 && PLAYING.values().stream().noneMatch(p -> p.rival == e);
	}

	private static boolean sit(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		Partita now = PLAYING.get(p.getUUID());
		if (now != null) {
			show(now);
			return true;
		}
		CittadinoEntity rival = Usi.near(level, pos, 2.2, Tavolino::free);
		if (rival == null) {
			Usi.tell(p, "cards.nobody");
			return true;
		}
		if (!p.isPassenger()) {
			for (Direction d : Direction.Plane.HORIZONTAL) {
				if (Seating.height(level.getBlockState(pos.relative(d))) > 0 && Seating.sit(level, pos.relative(d), p, 0.1)) {
					break;
				}
			}
		}
		Partita n = new Partita(p, rival, pos.immutable());
		PLAYING.put(p.getUUID(), n);
		hold(n);
		Dialogue.say(rival, n.who, p, "carte_saluto", null);
		net.minecraft.network.chat.Component stake = TorneoCircolo.posta(p, pos);
		if (stake != null) {
			p.sendSystemMessage(stake);
		}
		show(n);
		return true;
	}

	/** The cards in the left hand, the cap where it was. */
	private static void hold(Partita n) {
		Resident.Identity i = n.who.identity();
		CitizenAccessories.part(n.rival, Abito.CIVILE, Abitudini.coppola(i.female(), i.age(), i.index()) ? Accessorio.COPPOLA : null, null, Accessorio.CARTE_SICILIANE, Gesto.TIENE_CARTE);
		n.rival.pinnedUntil = Math.max(n.rival.pinnedUntil, n.rival.level().getGameTime() + 200);
	}

	private static void play(ServerPlayer p, Tavolo.Giocata g) {
		Partita n = PLAYING.get(p.getUUID());
		if (n == null) {
			return;
		}
		switch (g.what()) {
			case "briscola", "scopa" -> {
				if (n.game == null || n.game.turn() < 0) {
					int first = RANDOM.nextInt(2);
					n.game = g.what().equals("briscola") ? new Briscola(RANDOM, first) : new Scopa(RANDOM, first);
					n.last = null;
					n.moves = 0;
					n.idle = 0;
					n.wait = 30;
					p.level().playSound(null, n.table, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1.5f);
					show(n);
				}
			}
			case "carta" -> {
				Gioco.Mossa m = n.game == null ? null : n.game.play(0, g.index(), g.way());
				if (m != null) {
					moved(n, m);
				}
			}
			case "lascia" -> end(n);
			default -> {
			}
		}
	}

	private static void moved(Partita n, Gioco.Mossa m) {
		n.last = m;
		n.moves++;
		n.idle = 0;
		n.wait = 24 + RANDOM.nextInt(26) + (m.to() >= 0 ? 12 : 0);
		// some cards one puts down, some one slams
		boolean loud = m.who() == 0 && (m.event().equals("scopa") || m.event().equals("carico")); // the hand of the other one is heard when it comes down (Contatto)
		n.player.level().playSound(null, n.table, loud ? SoundEvents.WOODEN_BUTTON_CLICK_ON : SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, loud ? 0.9f : 0.6f, loud ? 0.8f : 1.4f);
		if (m.who() == 1) {
			n.rival.gesture(Gesto.GIOCA_CARTA);
		}
		if (n.game.turn() < 0) {
			finished(n);
		} else if (m.event().equals("scopa")) {
			speak(n, m.who() == 1 ? "carte_scopa" : "carte_subisce");
		} else if (m.event().equals("presa") || m.event().equals("settebello")) {
			speak(n, m.to() == 1 ? "carte_presa" : "carte_subisce");
		}
		show(n);
	}

	private static void finished(Partita n) {
		int winner = n.game.winner();
		Classifica.played(n.player, n.game.id(), winner == 0);
		TorneoCircolo.giocata(n.player, n.table, n.game.id(), winner == 0, winner < 0, n.who);
		speak(n, winner < 0 ? "carte_pari" : winner == 0 ? "carte_perde" : "carte_vince");
		n.rival.gesture(winner == 1 ? Gesto.RIDE : Gesto.STRETTA_DI_MANO);
		Resident.Relation rel = n.who.relation(n.player.getUUID());
		String today = "carte:" + RoutinePlanner.day(n.player.level().getOverworldClockTime());
		if (!rel.memories.contains(today)) {
			// an afternoon at cards together is worth more than many words
			rel.remember(today);
			rel.changeAffinity(5);
			rel.changeTrust(3);
			ResidentsFeature.markDirty();
		}
	}

	private static void speak(Partita n, String topic) {
		Dialogue.say(n.rival, n.who, n.player, topic, null);
	}

	static void tick(MinecraftServer server) {
		for (Partita n : List.copyOf(PLAYING.values())) {
			if (n.player.hasDisconnected() || !n.player.isAlive() || n.rival.isRemoved() || n.player.level() != n.rival.level()
					|| n.player.distanceToSqr(n.table.getX() + 0.5, n.table.getY(), n.table.getZ() + 0.5) > FAR * FAR) {
				end(n);
				continue;
			}
			if (server.getTickCount() % 40 == 9) {
				hold(n);
			}
			if (n.game == null || n.game.turn() < 0) {
				continue;
			}
			if (n.game.turn() == 1) {
				if (--n.wait <= 0) {
					int[] choice = n.game.think(1, n.skill, RANDOM);
					moved(n, n.game.play(1, choice[0], choice[1]));
				}
			} else if (++n.idle == SLOW) {
				speak(n, "carte_fretta");
			}
		}
	}

	private static void end(Partita n) {
		PLAYING.remove(n.player.getUUID());
		if (!n.rival.isRemoved()) {
			CitizenAccessories.release(n.rival);
		}
		if (!n.player.hasDisconnected()) {
			ServerPlayNetworking.send(n.player, Tavolo.closed());
		}
	}

	private static void show(Partita n) {
		Gioco g = n.game;
		Resident.Relation rel = n.who.relationOrNull(n.player.getUUID());
		String name = rel != null && rel.knowsName ? n.who.displayName() : "";
		if (g == null) {
			ServerPlayNetworking.send(n.player, Tavolo.invitation(n.rival.look(), name));
			return;
		}
		List<List<int[]>> ways = new ArrayList<>();
		for (int k = 0; k < g.hand(0).length; k++) {
			ways.add(g.ways(0, k));
		}
		boolean over = g.turn() < 0;
		ServerPlayNetworking.send(n.player, new Tavolo(true, n.rival.look(), name, g.id(), g.hand(0), ways, g.hand(1).length, g.table(), g.deck(), g.trump(), g.points(0), g.points(1), g.cards(0), g.cards(1),
				g.turn(), n.moves, n.last, over ? g.winner() : -2, over ? g.count() : List.of()));
	}
}
