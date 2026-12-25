package it.trapanimafia.usi.sera;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.sera.Freccette.Giocatore;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** A match at the dartboard of a pub, against who keeps it (phase 22 [NC3-116]). What a dart is worth is worked out here, from where the player aimed and for how long. Server thread. */
public final class FreccetteGioco {
	/** Where a dart has landed, and what it was worth; the ones of who plays against you are {@code suo}. */
	public record Dardo(float x, float y, int punti, boolean suo) {
		static final StreamCodec<RegistryFriendlyByteBuf, Dardo> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Dardo::x, ByteBufCodecs.FLOAT, Dardo::y, ByteBufCodecs.VAR_INT, Dardo::punti, ByteBufCodecs.BOOL, Dardo::suo, Dardo::new);
	}

	/**
	 * Server to client: how the match goes.
	 *
	 * @param seme  what the hand of the next throw trembles by
	 * @param esito 0 it goes on, 1 the player has won, 2 the other one has
	 */
	public record Stato(String altro, int mio, int suo, int dardi, long seme, int esito, List<Dardo> ultimi) implements CustomPacketPayload {
		public static final Type<Stato> TYPE = new Type<>(TrapaniIds.id("freccette"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Stato> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(48), Stato::altro, ByteBufCodecs.VAR_INT, Stato::mio, ByteBufCodecs.VAR_INT, Stato::suo, ByteBufCodecs.VAR_INT, Stato::dardi,
				ByteBufCodecs.VAR_LONG, Stato::seme, ByteBufCodecs.VAR_INT, Stato::esito, Dardo.CODEC.apply(ByteBufCodecs.list(12)), Stato::ultimi, Stato::new);

		@Override
		public Type<Stato> type() {
			return TYPE;
		}
	}

	/** Client to server: where one aims, one being the edge of the board, and for how many ticks the arm has been up. */
	public record Tira(float x, float y, int ticks) implements CustomPacketPayload {
		public static final Type<Tira> TYPE = new Type<>(TrapaniIds.id("freccette_tira"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Tira> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Tira::x, ByteBufCodecs.FLOAT, Tira::y, ByteBufCodecs.VAR_INT, Tira::ticks, Tira::new);

		@Override
		public Type<Tira> type() {
			return TYPE;
		}
	}

	private static final class Partita {
		final String pub;
		Giocatore io = Giocatore.NUOVO, lui = Giocatore.NUOVO;
		long seme;
		final List<Dardo> ultimi = new ArrayList<>();

		Partita(String pub, long seed) {
			this.pub = pub;
			seme = seed;
		}
	}

	private static final Map<UUID, Partita> PARTITE = new HashMap<>();

	private FreccetteGioco() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Stato.TYPE, Stato.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Tira.TYPE, Tira.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Tira.TYPE, (q, context) -> tira(context.player(), q));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PARTITE.remove(handler.player.getUUID()));
	}

	/** Takes the darts of a pub: a match that was left half way goes on. */
	static boolean comincia(ServerPlayer p, String pub) {
		Posti.Posto at = Serate.posto(pub);
		if (at == null || !Serate.vivo(at, p.level())) {
			p.sendSystemMessage(Serate.t("lontano").withStyle(ChatFormatting.GRAY));
			return true;
		}
		Partita g = PARTITE.get(p.getUUID());
		if (g == null || !g.pub.equals(pub) || g.io.vince() || g.lui.vince()) {
			g = new Partita(pub, p.getRandom().nextLong() >>> 8);
			PARTITE.put(p.getUUID(), g);
		}
		manda(p, g);
		return true;
	}

	private static void manda(ServerPlayer p, Partita g) {
		ServerPlayNetworking.send(p, new Stato(Posti.locale(g.pub).chi(), g.io.resto(), g.lui.resto(), g.io.dardi(), g.seme, g.io.vince() ? 1 : g.lui.vince() ? 2 : 0, List.copyOf(g.ultimi)));
	}

	private static void tira(ServerPlayer p, Tira q) {
		Partita g = PARTITE.get(p.getUUID());
		Posti.Posto at = g == null ? null : Serate.posto(g.pub);
		if (g == null || at == null || g.io.vince() || g.lui.vince() || !Float.isFinite(q.x) || !Float.isFinite(q.y) || Math.hypot(p.getX() - at.x(), p.getZ() - at.z()) > 26) {
			return;
		}
		if (g.io.dardi() == Freccette.DARDI) {
			g.ultimi.clear(); // the board is cleared when one's turn begins
		}
		double[] hand = Freccette.mano(g.seme, Math.clamp(q.ticks, 0, 200) / 20.0);
		double x = Math.clamp(q.x, -1.4, 1.4) + hand[0], y = Math.clamp(q.y, -1.4, 1.4) + hand[1];
		int points = Freccette.punti(x, y), before = g.io.resto();
		g.io = g.io.dopo(points);
		g.seme = p.getRandom().nextLong() >>> 8;
		g.ultimi.add(new Dardo((float) x, (float) y, points, false));
		p.level().playSound(null, p.blockPosition(), points == 0 ? SoundEvents.ARROW_HIT : Serate.FRECCETTA, SoundSource.PLAYERS, 0.8f, 0.95f + p.getRandom().nextFloat() * 0.1f);
		if (points > before) {
			p.sendOverlayMessage(Serate.t("freccette.sballato").withStyle(ChatFormatting.GOLD));
		}
		if (g.io.dardi() == 0 && !g.io.vince()) {
			lui(p, g);
			g.io = g.io.tocca();
		}
		if (g.io.vince() || g.lui.vince()) {
			fine(p, g);
		}
		manda(p, g);
	}

	/** The turn of who keeps the pub: better at the end of the evening of others than at the beginning of theirs. */
	private static void lui(ServerPlayer p, Partita g) {
		Random r = new Random(p.getRandom().nextLong());
		double skill = switch (g.pub) {
			case "zero" -> 0.78;
			case "gatto" -> 0.52;
			default -> 0.36;
		};
		g.lui = g.lui.tocca();
		while (g.lui.dardi() > 0) {
			double[] at = Freccette.tiro(g.lui.resto(), skill, r);
			int points = Freccette.punti(at[0], at[1]);
			g.ultimi.add(new Dardo((float) at[0], (float) at[1], points, true));
			g.lui = g.lui.dopo(points);
		}
	}

	private static void fine(ServerPlayer p, Partita g) {
		boolean mine = g.io.vince();
		p.level().playSound(null, p.blockPosition(), mine ? SoundEvents.PLAYER_LEVELUP : SoundEvents.VILLAGER_CELEBRATE, SoundSource.PLAYERS, 0.7f, 1);
		p.sendSystemMessage(Serate.t(mine ? "freccette.vinto" : "freccette.perso", Posti.locale(g.pub).chi(), g.lui.resto()).withStyle(mine ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
	}
}
