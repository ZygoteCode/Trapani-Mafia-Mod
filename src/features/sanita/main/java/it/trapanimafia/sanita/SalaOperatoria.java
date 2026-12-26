package it.trapanimafia.sanita;

import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The shift of a surgeon (phase 27 [OS-20, OS-40]): two operations, that one never sees. The eyes shut on the door of the theatre, and what there is to do is a line of light to be followed with a steady hand ({@link Precisione}).
 * It always ends well: how steady the hand was says only how the day has gone. Server thread.
 */
public final class SalaOperatoria {
	/** Opens the field: the seed of the line, which operation of how many. */
	public record Apri(long seme, int quale, int quanti) implements CustomPacketPayload {
		public static final Type<Apri> TYPE = new Type<>(TrapaniIds.id("sanita_precisione"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Apri> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Apri::seme, ByteBufCodecs.VAR_INT, Apri::quale, ByteBufCodecs.VAR_INT, Apri::quanti, Apri::new);

		@Override
		public Type<Apri> type() {
			return TYPE;
		}
	}

	/** It is done: how many ticks one has been on the line, how many rings one has caught; -1 when the others have been left to do it. */
	public record Fatto(long seme, int sopra, int colpi) implements CustomPacketPayload {
		public static final Type<Fatto> TYPE = new Type<>(TrapaniIds.id("sanita_precisione_fatto"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Fatto> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Fatto::seme, ByteBufCodecs.VAR_INT, Fatto::sopra, ByteBufCodecs.VAR_INT, Fatto::colpi, Fatto::new);

		@Override
		public Type<Fatto> type() {
			return TYPE;
		}
	}

	private static final class Turno {
		final Mestiere mestiere;
		final Presidio dove;
		int k, somma;
		long seme, quando;
		boolean aperta;

		Turno(Mestiere m, Presidio where, long when) {
			mestiere = m;
			dove = where;
			quando = when;
		}
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();
	/** The eyes shut before each; after so long without an answer the others have done it. */
	private static final int BUIO = 70, ATTESA = Precisione.DURA + 900;
	/** What it is worth to leave it to the others. */
	static final int ALTRI = 60;

	private SalaOperatoria() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Apri.TYPE, Apri.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Fatto.TYPE, Fatto.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Fatto.TYPE, (packet, context) -> context.server().execute(() -> fatto(context.player(), packet)));
	}

	static void clear() {
		TURNI.clear();
	}

	static boolean di(UUID who) {
		return TURNI.containsKey(who);
	}

	static void inizia(ServerPlayer p, Presidio where, Mestiere m) {
		TURNI.put(p.getUUID(), new Turno(m, where, p.level().getGameTime() + BUIO - 16));
		porta(p, 1, m.quanti());
	}

	private static void porta(ServerPlayer p, int which, int many) {
		SaluteServer.stacco(p, BUIO, Carriere.t("sala.titolo"), Carriere.t("sala.quale", which, many));
	}

	/** Every ten ticks. */
	static void tick(ServerLevel city) {
		long now = city.getGameTime();
		for (Map.Entry<UUID, Turno> e : List.copyOf(TURNI.entrySet())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Turno t = e.getValue();
			if (p == null || p.level() != city) {
				TURNI.remove(e.getKey());
			} else if (!t.aperta && now >= t.quando) {
				t.aperta = true;
				t.quando = now;
				t.seme = city.getRandom().nextLong() & 0xFFFFFFFFFFFFL;
				ServerPlayNetworking.send(p, new Apri(t.seme, t.k + 1, t.mestiere.quanti()));
			} else if (t.aperta && now - t.quando > ATTESA) {
				segna(p, t, ALTRI);
			}
		}
	}

	private static void fatto(ServerPlayer p, Fatto f) {
		Turno t = TURNI.get(p.getUUID());
		if (t == null || !t.aperta || t.seme != f.seme) {
			return;
		}
		// nobody is on it for longer than it has lasted
		int gone = (int) Math.min(Precisione.DURA, p.level().getGameTime() - t.quando + 20);
		segna(p, t, f.sopra < 0 ? ALTRI : Precisione.voto(Math.clamp(f.sopra, 0, gone), Math.clamp(f.colpi, 0, Precisione.anelli(0).length)));
	}

	private static void segna(ServerPlayer p, Turno t, int mark) {
		t.somma += mark;
		t.k++;
		t.aperta = false;
		Carriere.dice(p, ChatFormatting.GREEN, "sala.bene." + (mark >= 80 ? 0 : mark >= 50 ? 1 : 2));
		if (t.k >= t.mestiere.quanti()) {
			TURNI.remove(p.getUUID());
			Carriere.smonta(p, t.mestiere, t.somma / t.mestiere.quanti());
		} else {
			t.quando = p.level().getGameTime() + BUIO + 24;
			porta(p, t.k + 1, t.mestiere.quanti());
		}
	}
}
