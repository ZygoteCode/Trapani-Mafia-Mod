package it.trapanimafia.usi.calcetto;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.chiesa.Solidale;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The matches at the table football (phase 23 [NC3-116]). The ball rolls here, twenty times a second, and each side gets the whole table in one number; against a child of the neighbourhood until
 * somebody else comes to the other side. Who does not use the mouse well has the old one, a click at the right moment ({@link Solidale#balilla}). Server thread.
 */
public final class CalcettoGioco {
	/** Server to client: a match begins, or somebody has come to the other side. */
	public record Apre(String altro, int lato) implements CustomPacketPayload {
		public static final Type<Apre> TYPE = new Type<>(TrapaniIds.id("calcetto"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Apre> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Apre::altro, ByteBufCodecs.VAR_INT, Apre::lato, Apre::new);

		@Override
		public Type<Apre> type() {
			return TYPE;
		}
	}

	/** Server to client: the table, as {@link Calcetto#numero()} has it. */
	public record Campo(long numero) implements CustomPacketPayload {
		public static final Type<Campo> TYPE = new Type<>(TrapaniIds.id("calcetto_campo"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Campo> CODEC = StreamCodec.composite(ByteBufCodecs.LONG, Campo::numero, Campo::new);

		@Override
		public Type<Campo> type() {
			return TYPE;
		}
	}

	/** Client to server: where the hand goes, from -1 to 1 as that side sees it, and what else: 0 nothing, 1 a kick, 2 one leaves, 3 the simple game instead, 4 again. */
	public record Mano(float verso, int cosa) implements CustomPacketPayload {
		public static final Type<Mano> TYPE = new Type<>(TrapaniIds.id("calcetto_mano"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Mano> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Mano::verso, ByteBufCodecs.VAR_INT, Mano::cosa, Mano::new);

		@Override
		public Type<Mano> type() {
			return TYPE;
		}
	}

	private static final class Tavolo {
		final BlockPos dove;
		final UUID[] chi = new UUID[2];
		/** The child of the other side, and how well they play. */
		final String bimbo;
		double bravura;
		Calcetto partita;
		boolean detta;
		int suono;

		Tavolo(BlockPos at, String child, double skill, long seed) {
			dove = at;
			bimbo = child;
			bravura = skill;
			partita = new Calcetto(seed);
		}

		int lato(UUID who) {
			return who.equals(chi[0]) ? 0 : who.equals(chi[1]) ? 1 : -1;
		}
	}

	private static final Map<BlockPos, Tavolo> TAVOLI = new HashMap<>();
	private static final Random CASO = new Random();
	/** The names of who is there when the neighbourhood has no child awake. */
	private static final List<String> NOMI = List.of("Totò", "Nicuzzu", "Giusy", "Alessia", "Peppuccio", "Martina");

	private CalcettoGioco() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Apre.TYPE, Apre.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Campo.TYPE, Campo.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Mano.TYPE, Mano.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Mano.TYPE, (q, context) -> mano(context.player(), q));
		ServerTickEvents.END_SERVER_TICK.register(CalcettoGioco::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> TAVOLI.clear());
	}

	private static Component t(String key, Object... args) {
		return Component.translatable("trapani_mafia.calcetto." + key, args);
	}

	/** One comes to a table: a new match, or the other side of one where a child was playing. */
	public static boolean comincia(ServerPlayer p, ServerLevel city, BlockPos at) {
		Tavolo t = TAVOLI.values().stream().filter(q -> q.dove.distManhattan(at) <= 2).findFirst().orElse(null);
		if (t != null && t.lato(p.getUUID()) >= 0) {
			apre(p, t);
			return true;
		}
		if (t != null) {
			int free = t.chi[0] == null ? 0 : t.chi[1] == null ? 1 : -1;
			if (free < 0) {
				p.sendOverlayMessage(t("occupato").copy().withStyle(ChatFormatting.GRAY));
				return true;
			}
			t.chi[free] = p.getUUID();
			t.partita = new Calcetto(CASO.nextLong());
			t.detta = false;
			for (UUID id : t.chi) {
				ServerPlayer q = id == null ? null : city.getServer().getPlayerList().getPlayer(id);
				if (q != null) {
					apre(q, t);
				}
			}
			return true;
		}
		Resident child = Paesani.neighbours(at.getX(), at.getZ(), 500, r -> r.alive && r.identity().age() >= 9 && r.identity().age() <= 15, 12).stream().skip(CASO.nextInt(3)).findFirst().orElse(null);
		String name = child == null ? NOMI.get(CASO.nextInt(NOMI.size())) : child.identity().firstName();
		double skill = 0.34 + 0.34 * (child == null ? CASO.nextDouble() : Math.floorMod(child.id().getLeastSignificantBits() >>> 7, 100L) / 100.0);
		t = new Tavolo(at.immutable(), name, skill, CASO.nextLong());
		t.chi[0] = p.getUUID();
		TAVOLI.put(t.dove, t);
		apre(p, t);
		return true;
	}

	private static void apre(ServerPlayer p, Tavolo t) {
		int side = t.lato(p.getUUID());
		UUID other = t.chi[1 - side];
		ServerPlayer q = other == null ? null : p.level().getServer().getPlayerList().getPlayer(other);
		ServerPlayNetworking.send(p, new Apre(q == null ? t.bimbo : q.getName().getString(), side));
		ServerPlayNetworking.send(p, new Campo(t.partita.numero()));
	}

	private static void mano(ServerPlayer p, Mano q) {
		Tavolo t = TAVOLI.values().stream().filter(x -> x.lato(p.getUUID()) >= 0).findFirst().orElse(null);
		if (t == null) {
			return;
		}
		int side = t.lato(p.getUUID());
		switch (q.cosa) {
			case 0, 1 -> {
				t.partita.muovi(side, side == 0 ? q.verso : -q.verso);
				if (q.cosa == 1) {
					t.partita.tira(side);
				}
			}
			case 4 -> {
				if (t.partita.finita()) {
					t.partita = new Calcetto(CASO.nextLong());
					t.detta = false;
				}
			}
			default -> {
				t.chi[side] = null;
				if (q.cosa == 3 && p.level().getBlockState(t.dove).getBlock().getDescriptionId().endsWith("calcio_balilla")) {
					Solidale.balilla(p, p.level(), t.dove);
				}
			}
		}
	}

	private static void tick(MinecraftServer server) {
		for (Iterator<Tavolo> i = TAVOLI.values().iterator(); i.hasNext(); ) {
			Tavolo t = i.next();
			ServerPlayer[] who = new ServerPlayer[2];
			for (int s = 0; s < 2; s++) {
				who[s] = t.chi[s] == null ? null : server.getPlayerList().getPlayer(t.chi[s]);
				if (who[s] != null && who[s].distanceToSqr(t.dove.getX() + 0.5, t.dove.getY(), t.dove.getZ() + 0.5) > 36) {
					who[s] = null;
				}
				if (who[s] == null) {
					t.chi[s] = null;
				}
			}
			if (who[0] == null && who[1] == null) {
				i.remove();
				continue;
			}
			ServerLevel city = (who[0] == null ? who[1] : who[0]).level();
			Calcetto c = t.partita;
			for (int s = 0; s < 2; s++) {
				if (who[s] == null) {
					c.gioca(s, t.bravura, CASO);
				}
			}
			c.passo();
			if (c.segnato >= 0) {
				city.playSound(null, t.dove, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.9f, who[c.segnato] == null ? 0.8f : 1.5f);
			} else if (c.colpo > 0.8 && server.getTickCount() - t.suono > 2) { // the knock of wood on the ball, louder the harder
				t.suono = server.getTickCount();
				city.playSound(null, t.dove, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, (float) Math.min(0.7, 0.12 + c.colpo * 0.07), 0.55f + CASO.nextFloat() * 0.25f);
			}
			for (ServerPlayer p : who) {
				if (p != null) {
					ServerPlayNetworking.send(p, new Campo(c.numero()));
				}
			}
			if (c.finita() && !t.detta) {
				t.detta = true;
				fine(city, t, who);
			}
		}
	}

	private static void fine(ServerLevel city, Tavolo t, ServerPlayer[] who) {
		int won = t.partita.gol[0] > t.partita.gol[1] ? 0 : 1;
		for (int s = 0; s < 2; s++) {
			if (who[s] == null) {
				continue;
			}
			String other = who[1 - s] == null ? t.bimbo : who[1 - s].getName().getString();
			who[s].sendSystemMessage(t(s == won ? "vinta" : "persa", t.partita.gol[s], t.partita.gol[1 - s], other).copy().withStyle(s == won ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
			Solidale.giocato(who[s], city, t.dove);
		}
		if (who[1 - won] == null) { // the child learns
			t.bravura = Math.min(0.92, t.bravura + 0.07);
		}
	}
}
