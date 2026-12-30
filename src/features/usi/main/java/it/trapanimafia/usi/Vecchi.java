package it.trapanimafia.usi;

import it.trapanimafia.core.Scelte;
import it.trapanimafia.personaggi.Abitudini;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.carte.Briscola;
import it.trapanimafia.usi.carte.Carte;
import it.trapanimafia.usi.carte.Gioco;
import it.trapanimafia.usi.carte.Scopa;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The old men really play (phase 32 [NC3-114]): two who sit at a card table of a club play card after card by the rules, one every six seconds, as long as somebody is near enough to see. One may stay and look on, say which card one would
 * throw, and be sent away politely the third time. The count is that of the afternoon.
 */
final class Vecchi {
	private static final double VEDE = 20;
	private static final int PENSA = 120;

	private static final class Partitella {
		final BlockPos table;
		final CittadinoEntity[] due;
		final Random random = new Random();
		final int[] vinte = {0, 0};
		Gioco game;
		int wait = 40;

		Partitella(BlockPos table, CittadinoEntity a, CittadinoEntity b) {
			this.table = table;
			due = new CittadinoEntity[] {a, b};
		}

		String nome(int who) {
			Resident r = due[who].resident();
			return r == null ? "…" : r.identity().firstName();
		}
	}

	private static final Map<BlockPos, Partitella> TAVOLI = new HashMap<>();
	/** How many times somebody has already said what they thought today: by player and table. */
	private static final Map<UUID, Integer> CONSIGLI = new HashMap<>();
	private static long giorno = -1;

	private Vecchi() {
	}

	static void clear() {
		TAVOLI.clear();
		CONSIGLI.clear();
		giorno = -1;
	}

	/** Whether somebody sits and plays in a game of theirs. */
	static boolean gioca(CittadinoEntity e) {
		return TAVOLI.values().stream().anyMatch(t -> t.due[0] == e || t.due[1] == e);
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % 40 == 21) {
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				cerca(p);
			}
			long day = it.trapanimafia.core.CityCalendar.day(server.overworld().getOverworldClockTime());
			if (day != giorno) {
				giorno = day;
				CONSIGLI.clear();
			}
		}
		for (Partitella t : List.copyOf(TAVOLI.values())) {
			ServerLevel level = (ServerLevel) t.due[0].level();
			boolean near = level.players().stream().anyMatch(p -> p.distanceToSqr(t.table.getX() + 0.5, t.table.getY(), t.table.getZ() + 0.5) < VEDE * VEDE);
			if (!near || !siede(t.due[0]) || !siede(t.due[1]) || Tavolino.occupato(t.table)) {
				alza(level, t);
				continue;
			}
			if (server.getTickCount() % 40 == 5) {
				tiene(t.due[0]);
				tiene(t.due[1]);
			}
			if (--t.wait > 0) {
				continue;
			}
			passo(level, t);
		}
	}

	private static boolean siede(CittadinoEntity e) {
		return !e.isRemoved() && e.seated();
	}

	/** Looks for a table with two old people at it who have nothing to do. */
	private static void cerca(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel level) || TAVOLI.size() > 5 || !it.trapanimafia.world.Arrivo.intorno(p, 9)) {
			return;
		}
		for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-8, -1, -8), p.blockPosition().offset(8, 1, 8))) {
			if (level.getBlockState(at).isAir() || !BuiltInRegistries.BLOCK.getKey(level.getBlockState(at).getBlock()).getPath().equals("tavolo_carte") || TAVOLI.containsKey(at) || Tavolino.occupato(at)) {
				continue;
			}
			List<CittadinoEntity> sit = new ArrayList<>(level.getEntitiesOfClass(CittadinoEntity.class, new net.minecraft.world.phys.AABB(at).inflate(1.7, 1, 1.7),
					e -> e.resident() != null && e.seated() && e.occasion() == null && e.resident().identity().age() >= 55 && !Tavolino.gioca(e) && !gioca(e)));
			if (sit.size() >= 2) {
				// the two who sit farthest from each other look at each other
				CittadinoEntity a = sit.getFirst(), b = sit.get(1);
				for (CittadinoEntity x : sit) {
					for (CittadinoEntity y : sit) {
						if (x.distanceToSqr(y) > a.distanceToSqr(b)) {
							a = x;
							b = y;
						}
					}
				}
				BlockPos table = at.immutable();
				TAVOLI.put(table, new Partitella(table, a, b));
				tiene(a);
				tiene(b);
				return;
			}
		}
	}

	private static void tiene(CittadinoEntity e) {
		Resident.Identity i = e.resident().identity();
		CitizenAccessories.part(e, Abito.CIVILE, Abitudini.coppola(i.female(), i.age(), i.index()) ? Accessorio.COPPOLA : null, null, Accessorio.CARTE_SICILIANE, Gesto.TIENE_CARTE);
		e.pinnedUntil = Math.max(e.pinnedUntil, e.level().getGameTime() + 200);
	}

	private static void alza(ServerLevel level, Partitella t) {
		TAVOLI.remove(t.table);
		for (CittadinoEntity e : t.due) {
			if (!e.isRemoved()) {
				CitizenAccessories.release(e);
			}
		}
		Attorno.carte(level, t.table, null, "", "", 0, 0);
	}

	private static double bravo(CittadinoEntity e) {
		return Math.min(0.94, 0.5 + e.resident().identity().age() / 170.0);
	}

	private static void passo(ServerLevel level, Partitella t) {
		if (t.game == null || t.game.turn() < 0) {
			int first = t.random.nextInt(2);
			t.game = Math.floorMod(t.table.hashCode() + t.vinte[0] + t.vinte[1], 3) == 0 ? new Briscola(t.random, first) : new Scopa(t.random, first);
			t.wait = 60;
			level.playSound(null, t.table, SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 0.7f, 1.5f);
			mostra(level, t);
			return;
		}
		int who = t.game.turn();
		int[] choice = t.game.think(who, bravo(t.due[who]), t.random);
		Gioco.Mossa m = t.game.play(who, choice[0], choice[1]);
		t.due[who].gesture(Gesto.GIOCA_CARTA);
		t.wait = PENSA - 30 + t.random.nextInt(60);
		if (m != null && !m.event().isEmpty()) {
			dice(t.due[m.to() >= 0 ? m.to() : who], "vecchi." + m.event());
		}
		if (t.game.turn() < 0) {
			int won = t.game.winner();
			if (won >= 0) {
				t.vinte[won]++;
				t.due[won].gesture(Gesto.RIDE);
				t.due[1 - won].gesture(Gesto.MANO_A_CARCIOFO);
				dice(t.due[1 - won], "vecchi.perde." + t.random.nextInt(3));
			} else {
				dice(t.due[0], "vecchi.patta");
			}
			t.wait = 200;
		}
		mostra(level, t);
	}

	private static void mostra(ServerLevel level, Partitella t) {
		Attorno.carte(level, t.table, t.game, t.nome(0), t.nome(1), t.vinte[0], t.vinte[1]);
	}

	private static void dice(CittadinoEntity e, String key, Object... args) {
		it.trapanimafia.dialogue.Spoken line = it.trapanimafia.dialogue.Spoken.key("trapani_mafia.usi." + key, args);
		e.say(line.main(), line.it(), line.en(), 70);
	}

	/** Somebody has touched the table while they play: what do they want? @return false when nobody plays there */
	static boolean tocca(ServerPlayer p, ServerLevel level, BlockPos pos) {
		Partitella t = TAVOLI.get(pos);
		if (t == null) {
			return false;
		}
		String k = "trapani_mafia.usi.vecchi.";
		List<Scelte.Opzione> options = new ArrayList<>();
		if (t.game != null && t.game.turn() >= 0) {
			options.add(new Scelte.Opzione(Component.translatable(k + "consiglia", t.nome(t.game.turn())), who -> consiglia(who, level, t)));
		}
		options.add(new Scelte.Opzione(Component.translatable(k + "posso"), who -> {
			alza(level, t);
			Tavolino.siede(who, level, pos);
		}));
		options.add(Scelte.Opzione.esce(Component.translatable(k + "guarda"), who -> {
		}));
		Scelte.chiedi(p, Component.translatable(k + "titolo"), Component.translatable(k + "testo", t.nome(0), t.vinte[0], t.nome(1), t.vinte[1]), options);
		return true;
	}

	/** One stands behind whoever has to play, and sees their cards. */
	private static void consiglia(ServerPlayer p, ServerLevel level, Partitella t) {
		if (TAVOLI.get(t.table) != t || t.game == null || t.game.turn() < 0) {
			return;
		}
		int turn = t.game.turn(), times = CONSIGLI.getOrDefault(p.getUUID(), 0);
		if (times >= 3) {
			dice(t.due[turn], "vecchi.vattene");
			return;
		}
		int[] hand = t.game.hand(turn);
		t.wait = Math.max(t.wait, 400); // he waits for what one says
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int k = 0; k < hand.length; k++) {
			int card = k;
			options.add(new Scelte.Opzione(Component.translatable("trapani_mafia.carte.carta", Component.translatable(Carte.rankKey(hand[k])), Component.translatable(Carte.suitKey(hand[k]))), who -> detta(who, level, t, turn, hand, card)));
		}
		Scelte.chiedi(p, Component.translatable("trapani_mafia.usi.vecchi.titolo"), Component.translatable("trapani_mafia.usi.vecchi.quale", t.nome(turn)), options);
	}

	private static void detta(ServerPlayer p, ServerLevel level, Partitella t, int turn, int[] hand, int card) {
		if (TAVOLI.get(t.table) != t || t.game == null || t.game.turn() != turn || t.game.hand(turn).length != hand.length) {
			return;
		}
		int times = CONSIGLI.merge(p.getUUID(), 1, Integer::sum);
		int[] best = t.game.think(turn, 1, new Random(7));
		boolean right = best[0] == card;
		Resident r = t.due[turn].resident();
		t.wait = 30;
		if (times >= 3) {
			dice(t.due[turn], "vecchi.basta");
		} else if (right) {
			dice(t.due[turn], "vecchi.giusto");
			t.due[turn].gesture(Gesto.RIDE);
			r.relation(p.getUUID()).changeAffinity(1);
			ResidentsFeature.markDirty();
			Gioco.Mossa m = t.game.play(turn, best[0], best[1]);
			if (m != null) {
				t.due[turn].gesture(Gesto.GIOCA_CARTA);
			}
			t.wait = PENSA;
			mostra(level, t);
		} else {
			dice(t.due[turn], "vecchi.sbagliato");
			t.due[turn].gesture(Gesto.NZU);
		}
	}
}
