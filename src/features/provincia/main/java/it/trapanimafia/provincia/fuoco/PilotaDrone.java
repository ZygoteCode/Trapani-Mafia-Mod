package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Somebody pilots a drone (phase 26 [VF-48]): that of the command post over a great fire, that of a search for somebody lost. The screen of who flies works out the flight and the picture by itself ({@link PianoDrone},
 * client/fuoco/DroneScreen); here one says what there is to look at, believes only what can be, moves the drone the others see and brings it home when nobody has it any more. What has been looked at is for the {@link Missione} to write
 * down. Server thread.
 */
public final class PilotaDrone {
	public static final byte FRONTE = 0, CASA = 1, MEZZO = 2, GAZEBO = 3, ZONA = 4;
	/** Of a front: out, burning, read. Of a house, or of a side of the country where somebody is lost: not looked at yet, somebody (or trees too thick to tell), nobody. */
	public static final byte SPENTO = 0, ARDE = 1, LETTO = 2, IGNOTA = 0, GENTE = 1, VUOTA = 2;
	/** What the server says: it is yours; how things are now; it is over. */
	public static final byte PARTE = 0, ORA = 1, FINE = 2;
	/** What the pilot says: I am here; I have looked at this; it is down, or I have let go. */
	public static final byte QUI = 0, VISTO = 1, LASCIO = 2;

	/** Something to look at: which one, where, how it is; of a front how hot it is, once read, and how many blocks its head is from a house (-1 for none); of a house whether anybody is warm before its door, of a side whether some rabbit is. */
	public record Bersaglio(byte che, byte numero, float x, float y, float z, byte stato, byte calore, short casa) {
		static final StreamCodec<RegistryFriendlyByteBuf, Bersaglio> CODEC = StreamCodec.of((buf, b) -> {
			buf.writeByte(b.che);
			buf.writeByte(b.numero);
			buf.writeFloat(b.x);
			buf.writeFloat(b.y);
			buf.writeFloat(b.z);
			buf.writeByte(b.stato);
			buf.writeByte(b.calore);
			buf.writeShort(b.casa);
		}, buf -> new Bersaglio(buf.readByte(), buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readByte(), buf.readByte(), buf.readShort()));
	}

	/** Server -> client: the pad, and what there is to look at. */
	public record Quadro(byte fase, int x, int y, int z, List<Bersaglio> bersagli) implements CustomPacketPayload {
		public static final Type<Quadro> TYPE = new Type<>(TrapaniIds.id("drone_quadro"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Quadro> CODEC = StreamCodec.of((buf, q) -> {
			buf.writeByte(q.fase);
			buf.writeInt(q.x);
			buf.writeInt(q.y);
			buf.writeInt(q.z);
			buf.writeVarInt(q.bersagli.size());
			q.bersagli.forEach(b -> Bersaglio.CODEC.encode(buf, b));
		}, buf -> {
			byte phase = buf.readByte();
			int x = buf.readInt(), y = buf.readInt(), z = buf.readInt(), n = Math.min(64, buf.readVarInt());
			List<Bersaglio> all = new ArrayList<>();
			for (int k = 0; k < n; k++) {
				all.add(Bersaglio.CODEC.decode(buf));
			}
			return new Quadro(phase, x, y, z, List.copyOf(all));
		});

		@Override
		public Type<Quadro> type() {
			return TYPE;
		}
	}

	/** Client -> server: a word of who pilots. */
	public record Voce(byte dice, byte che, byte numero, float x, float y, float z, float yaw) implements CustomPacketPayload {
		public static final Type<Voce> TYPE = new Type<>(TrapaniIds.id("drone_voce"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Voce> CODEC = StreamCodec.of((buf, v) -> {
			buf.writeByte(v.dice);
			buf.writeByte(v.che);
			buf.writeByte(v.numero);
			buf.writeFloat(v.x);
			buf.writeFloat(v.y);
			buf.writeFloat(v.z);
			buf.writeFloat(v.yaw);
		}, buf -> new Voce(buf.readByte(), buf.readByte(), buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()));

		@Override
		public Type<Voce> type() {
			return TYPE;
		}
	}

	/** What somebody flies for: where the pad is, what there is to look at, what has been looked at. */
	public interface Missione {
		/** The column of the pad: {x, z}. */
		int[] pedana();

		List<Bersaglio> bersagli(long now);

		/** Who pilots has kept one of them in the middle of the picture, from a place (x, z). */
		void visto(ServerPlayer p, byte che, int numero, double x, double z, long now);

		/** It is on its pad again. */
		void tornato(long now);
	}

	/** After how many ticks without a word from who pilots it comes home. */
	private static final int SILENZIO = 80;

	/** A flight. */
	private static final class Volo {
		final Missione per;
		final int[] pad;
		final double casa;
		final long partito;
		UUID chi;
		long sentito;
		double x, y, z, px, py, pz;
		float yaw;
		AnimaleEntity corpo;

		Volo(Missione per, UUID chi, long now) {
			this.per = per;
			this.chi = chi;
			pad = per.pedana();
			casa = CityTerrain.standY(pad[0], pad[1]);
			partito = sentito = now;
			px = x = pad[0] + 0.5;
			py = y = casa;
			pz = z = pad[1] + 0.5;
		}

		/** Follows who pilots, or comes home. @return false when it is on its pad */
		boolean va(ServerLevel city, long now) {
			if (chi != null && (now - sentito > SILENZIO || now - partito > PianoDrone.BATTERIA + 100)) {
				chi = null;
			}
			boolean home = chi == null;
			double tx = home ? pad[0] + 0.5 : px, tz = home ? pad[1] + 0.5 : pz, to = Math.hypot(tx - x, tz - z), pace = Math.min(to, PianoDrone.VELOCE * 1.25), dx = to < 0.01 ? 0 : (tx - x) / to, dz = to < 0.01 ? 0 : (tz - z) / to;
			x += dx * pace;
			z += dz * pace;
			double high = !home ? py : to > 3 ? Math.max(y, CityTerrain.terrainY(Mth.floor(x), Mth.floor(z)) + 18) : casa;
			y += Math.clamp(high - y, -PianoDrone.SALE * 1.25, PianoDrone.SALE * 1.25);
			corpo = mostra(city, corpo, x, y + 0.1, z, home && to > 0.5 ? (float) Math.toDegrees(Math.atan2(-dx, dz)) : yaw, !home, now);
			return !home || to > 0.5 || y - casa > 0.3;
		}
	}

	private static final List<Volo> VOLI = new ArrayList<>();

	private PilotaDrone() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Quadro.TYPE, Quadro.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Voce.TYPE, Voce.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Voce.TYPE, (v, context) -> context.server().execute(() -> dice(context.player(), v)));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> server.execute(() -> VOLI.stream().filter(o -> handler.player.getUUID().equals(o.chi)).forEach(o -> o.chi = null)));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> VOLI.clear());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && !VOLI.isEmpty()) {
				tick(level);
			}
		});
	}

	/** Whether somebody has the screen it takes. */
	public static boolean puo(ServerPlayer p) {
		return ServerPlayNetworking.canSend(p, Quadro.TYPE) && VOLI.stream().noneMatch(v -> p.getUUID().equals(v.chi));
	}

	/** The drone is theirs. */
	public static void parte(ServerPlayer p, Missione m) {
		long now = p.level().getGameTime();
		Volo v = new Volo(m, p.getUUID(), now);
		VOLI.add(v);
		ServerPlayNetworking.send(p, quadro(v, PARTE, now));
	}

	/** Whether somebody looks at the country through the camera of the drone of a mission. */
	static boolean guarda(UUID who, Missione m) {
		return VOLI.stream().anyMatch(v -> v.per == m && who.equals(v.chi));
	}

	/** There is nothing left to fly for: who pilots is told, and the drone goes. */
	public static void finisce(MinecraftServer server, Missione m) {
		VOLI.removeIf(v -> {
			if (v.per != m) {
				return false;
			}
			if (v.chi != null && server.getPlayerList().getPlayer(v.chi) instanceof ServerPlayer p && ServerPlayNetworking.canSend(p, Quadro.TYPE)) {
				ServerPlayNetworking.send(p, quadro(v, FINE, p.level().getGameTime()));
			}
			if (v.corpo != null) {
				v.corpo.discard();
			}
			return true;
		});
	}

	private static Quadro quadro(Volo v, byte phase, long now) {
		return new Quadro(phase, v.pad[0], (int) v.casa, v.pad[1], List.copyOf(v.per.bersagli(now)));
	}

	private static void tick(ServerLevel city) {
		long now = city.getGameTime();
		for (Volo v : List.copyOf(VOLI)) {
			if (!v.va(city, now)) {
				VOLI.remove(v);
				if (v.corpo != null) {
					v.corpo.discard();
				}
				v.per.tornato(now);
			} else if (v.chi != null && now % 40 == 0 && city.getServer().getPlayerList().getPlayer(v.chi) instanceof ServerPlayer p) {
				ServerPlayNetworking.send(p, quadro(v, ORA, now));
			}
		}
	}

	private static void dice(ServerPlayer p, Voce w) {
		Volo v = VOLI.stream().filter(o -> p.getUUID().equals(o.chi)).findFirst().orElse(null);
		if (v == null) {
			return;
		}
		if (w.dice == LASCIO) {
			v.chi = null;
			return;
		}
		long now = p.level().getGameTime();
		if (!Float.isFinite(w.x) || !Float.isFinite(w.y) || !Float.isFinite(w.z) || !Float.isFinite(w.yaw) || !PianoDrone.possibile(Math.hypot(w.x - v.pad[0] - 0.5, w.z - v.pad[1] - 0.5), w.y - v.casa, now - v.partito + 40)) {
			return;
		}
		v.px = w.x;
		v.py = w.y;
		v.pz = w.z;
		v.yaw = w.yaw;
		v.sentito = now;
		if (w.dice == VISTO) {
			v.per.visto(p, w.che, w.numero, w.x, w.z, now);
			ServerPlayNetworking.send(p, quadro(v, ORA, now));
		}
	}

	/** The one that is seen, where the country is there to be seen; looking down or not. @return it, or null */
	static AnimaleEntity mostra(ServerLevel city, AnimaleEntity corpo, double x, double y, double z, float yaw, boolean looks, long now) {
		if (city.getChunkSource().getChunkNow(Mth.floor(x) >> 4, Mth.floor(z) >> 4) == null) {
			if (corpo != null) {
				corpo.discard();
			}
			return null;
		}
		AnimaleEntity e = corpo;
		if (e == null || e.isRemoved()) {
			e = PersonaggiFeature.DRONE.create(city, EntitySpawnReason.EVENT);
			if (e == null) {
				return null;
			}
			e.snapTo(x, y, z, 0, 0);
			city.addFreshEntity(e);
		}
		e.keep(x, y, z, yaw, 9);
		e.act(looks ? Atto.BRUCA : Atto.RIPOSO);
		if (now % 8 == 0) {
			city.playSound(null, e.blockPosition(), SoundEvents.BEE_LOOP, SoundSource.NEUTRAL, 0.5f, 1.7f);
		}
		return e;
	}
}
