package it.trapanimafia.usi;

import it.trapanimafia.arredi.ArredoBlock;
import it.trapanimafia.arredi.MultiArredoBlock;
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
import it.trapanimafia.usi.biliardo.Biliardo;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** The billiard tables of the clubs (I-49): somebody of the club takes a cue and plays to thirty with who asks, by the rules of the five pins ({@link Biliardo}). */
final class Biliardi {
	private static final int FAR = 8;

	private static final class Partita {
		final ServerPlayer player;
		final CittadinoEntity rival;
		final Resident who;
		final Vec3 middle;
		final double skill;
		double[] before = Biliardo.start(), after = Biliardo.start(), shot = {-1, 0, 0};
		int[] points = {0, 0}, gained = {0, 0};
		int turn, shots, wait, winner = -2;
		String event = "";

		Partita(ServerPlayer player, CittadinoEntity rival, Vec3 middle) {
			this.player = player;
			this.rival = rival;
			this.who = rival.resident();
			this.middle = middle;
			this.skill = 0.2 + Math.floorMod(who.id().getLeastSignificantBits(), 60L) / 100.0; // in every club there is one who never misses
		}
	}

	private static final Map<UUID, Partita> PLAYING = new HashMap<>();
	private static final Random RANDOM = new Random();

	private Biliardi() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Panno.TYPE, Panno.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Panno.Colpo.TYPE, Panno.Colpo.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Panno.Colpo.TYPE, (c, context) -> play(context.player(), c));
		Usi.on(Biliardi::begin, "biliardo");
	}

	static void clear() {
		PLAYING.clear();
	}

	private static boolean free(CittadinoEntity e) {
		return e.resident() != null && e.occasion() == null && e.arrived() && e.resident().identity().age() >= 16 && e.activity() != it.trapanimafia.residents.model.Activity.WORK
				&& PLAYING.values().stream().noneMatch(p -> p.rival == e);
	}

	private static boolean begin(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		Partita now = PLAYING.get(p.getUUID());
		if (now != null) {
			show(now);
			return true;
		}
		BlockPos origin = pos;
		Direction facing = state.getValue(ArredoBlock.FACING);
		if (state.getBlock() instanceof MultiArredoBlock table) {
			origin = table.origin(pos, state);
		}
		// three long and two deep: the middle of the cloth
		Vec3 middle = Vec3.atBottomCenterOf(origin).add(Vec3.atLowerCornerOf(facing.getClockWise().getUnitVec3i())).add(Vec3.atLowerCornerOf(facing.getUnitVec3i()).scale(0.5));
		for (Partita other : PLAYING.values()) {
			if (other.middle.distanceToSqr(middle) < 1) {
				Usi.tell(p, "billiards.taken");
				return true;
			}
		}
		CittadinoEntity rival = Usi.near(level, pos, 9, Biliardi::free);
		BlockPos side = rival == null ? null : side(level, origin, middle, p.position());
		if (side == null) {
			Usi.tell(p, "billiards.nobody");
			return true;
		}
		rival.stopRiding();
		Vec3 to = Vec3.atBottomCenterOf(side);
		float yaw = (float) (Mth.atan2(to.x - middle.x, middle.z - to.z) * Mth.RAD_TO_DEG);
		rival.snapTo(to.x, to.y, to.z, yaw, 0);
		rival.setYHeadRot(yaw);
		rival.setYBodyRot(yaw);
		Partita n = new Partita(p, rival, middle);
		PLAYING.put(p.getUUID(), n);
		hold(n);
		Dialogue.say(rival, n.who, p, "biliardo_saluto", null);
		show(n);
		return true;
	}

	/** Where somebody can stand by the table, on the side where the player is not. */
	private static BlockPos side(ServerLevel level, BlockPos table, Vec3 middle, Vec3 player) {
		BlockPos best = null;
		double most = -1;
		for (BlockPos at : BlockPos.betweenClosed(table.offset(-4, 0, -4), table.offset(4, 0, 4))) {
			double off = Vec3.atBottomCenterOf(at).distanceTo(middle), far = Vec3.atBottomCenterOf(at).distanceTo(player);
			if (off < 2.9 && far > most && it.trapanimafia.residents.sim.PopulationDirector.walkable(level, at)) {
				most = far;
				best = at.immutable();
			}
		}
		return best;
	}

	private static void hold(Partita n) {
		Resident.Identity i = n.who.identity();
		CitizenAccessories.part(n.rival, Abito.CIVILE, Abitudini.coppola(i.female(), i.age(), i.index()) ? Accessorio.COPPOLA : null, Accessorio.STECCA, null, null);
		n.rival.pinnedUntil = Math.max(n.rival.pinnedUntil, n.rival.level().getGameTime() + 200);
		n.rival.getNavigation().stop();
	}

	private static void play(ServerPlayer p, Panno.Colpo c) {
		Partita n = PLAYING.get(p.getUUID());
		if (n == null || !Double.isFinite(c.angle()) || !Double.isFinite(c.power())) {
			return;
		}
		if (c.power() == -2 && n.winner > -2) {
			n.before = Biliardo.start();
			n.after = Biliardo.start();
			n.shot = new double[] {-1, 0, 0};
			n.points = new int[] {0, 0};
			n.gained = new int[] {0, 0};
			n.turn = 1 - n.winner; // who has lost begins
			n.winner = -2;
			n.shots = 0;
			n.event = "";
			n.wait = 40;
			show(n);
		} else if (c.power() <= 0) {
			end(n);
		} else if (n.turn == 0 && n.wait <= 0) {
			shoot(n, 0, c.angle(), Math.min(1, c.power()));
		}
	}

	private static void shoot(Partita n, int who, double angle, double power) {
		double[] time = {0};
		Biliardo.Esito e = Biliardo.play(n.after, who, angle, power, (t, balls, down) -> time[0] = t);
		n.before = n.after;
		n.after = e.balls();
		n.shot = new double[] {who, angle, power};
		n.gained = who == 0 ? new int[] {e.mine(), e.theirs()} : new int[] {e.theirs(), e.mine()};
		n.points = new int[] {n.points[0] + n.gained[0], n.points[1] + n.gained[1]};
		n.event = e.event();
		n.shots++;
		n.turn = 1 - who;
		n.wait = (int) (time[0] * 20) + 24;
		n.player.level().playSound(null, BlockPos.containing(n.middle), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
		if (who == 1) {
			n.rival.gesture(Gesto.STECCA);
		}
		if (n.points[0] >= Biliardo.GAME || n.points[1] >= Biliardo.GAME) {
			n.winner = n.points[0] >= n.points[1] ? 0 : 1;
			n.turn = -1;
		}
		show(n);
	}

	/** What he says when the balls have stopped. */
	private static void comment(Partita n) {
		int who = (int) n.shot[0];
		if (n.winner > -2) {
			Classifica.played(n.player, "biliardo", n.winner == 0);
			Dialogue.say(n.rival, n.who, n.player, n.winner == 0 ? "carte_perde" : "carte_vince", null);
			n.rival.gesture(n.winner == 1 ? Gesto.RIDE : Gesto.STRETTA_DI_MANO);
			Resident.Relation rel = n.who.relation(n.player.getUUID());
			String today = "biliardo:" + RoutinePlanner.day(n.player.level().getOverworldClockTime());
			if (!rel.memories.contains(today)) {
				rel.remember(today);
				rel.changeAffinity(5);
				rel.changeTrust(2);
				ResidentsFeature.markDirty();
			}
		} else if (n.event.equals("fallo")) {
			Dialogue.say(n.rival, n.who, n.player, who == 0 ? "biliardo_fallo" : "biliardo_mio_fallo", null);
		} else if (n.gained[who] >= 6) {
			Dialogue.say(n.rival, n.who, n.player, who == 0 ? "carte_subisce" : "biliardo_bello", null);
		}
	}

	static void tick(MinecraftServer server) {
		for (Partita n : List.copyOf(PLAYING.values())) {
			if (n.player.hasDisconnected() || !n.player.isAlive() || n.rival.isRemoved() || n.player.level() != n.rival.level() || n.player.distanceToSqr(n.middle) > FAR * FAR) {
				end(n);
				continue;
			}
			if (server.getTickCount() % 40 == 19) {
				hold(n);
			}
			if (n.wait > 0 && --n.wait == 0 && n.shots > 0) {
				comment(n);
				n.wait = n.turn == 1 ? -30 - RANDOM.nextInt(30) : 0;
			} else if (n.wait <= 0 && n.turn == 1 && ++n.wait >= 0) {
				double[] shot = Biliardo.think(n.after, 1, n.skill, RANDOM);
				shoot(n, 1, shot[0], shot[1]);
			}
		}
	}

	private static void end(Partita n) {
		PLAYING.remove(n.player.getUUID());
		if (!n.rival.isRemoved()) {
			CitizenAccessories.release(n.rival);
			n.rival.placeSought = Long.MIN_VALUE; // back to a chair
		}
		if (!n.player.hasDisconnected()) {
			ServerPlayNetworking.send(n.player, Panno.closed());
		}
	}

	private static void show(Partita n) {
		Resident.Relation rel = n.who.relationOrNull(n.player.getUUID());
		ServerPlayNetworking.send(n.player, new Panno(true, n.rival.look(), rel != null && rel.knowsName ? n.who.displayName() : "", n.before, n.shot, n.after, n.points, n.gained, n.turn, n.shots, n.event, n.winner));
	}
}
