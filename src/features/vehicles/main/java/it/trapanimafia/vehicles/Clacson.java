package it.trapanimafia.vehicles;

import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The horn of whoever drives (phase 16 [NC-71]): a key, a toot, heard by all around; the short Trapani toot that says hello as much as «move». Not more
 * than one a second.
 */
public final class Clacson {
	/** Client -> server: the driver sounds the horn. */
	public record Suona() implements CustomPacketPayload {
		public static final Type<Suona> TYPE = new Type<>(TrapaniIds.id("clacson"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Suona> CODEC = StreamCodec.unit(new Suona());

		@Override
		public Type<Suona> type() {
			return TYPE;
		}
	}

	private static final Map<UUID, Long> LAST = new HashMap<>();

	private Clacson() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Suona.TYPE, Suona.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Suona.TYPE, (payload, context) -> toot(context.player()));
	}

	/** Whether its horn is the one with the air of the brakes: the lorries, the coaches, the big bus. */
	static boolean pesante(VehicleType kind) {
		return kind == VehicleType.CAMION || kind == VehicleType.CISTERNA || kind == VehicleType.PIANALE || kind == VehicleType.CORRIERA || kind == VehicleType.AUTOBUS;
	}

	static void toot(ServerPlayer p) {
		if (!(p.getVehicle() instanceof VehicleEntity v) || v.isTaxi()) {
			return;
		}
		long now = p.level().getGameTime();
		if (now - LAST.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) < 20) {
			return;
		}
		LAST.put(p.getUUID(), now);
		if (v.kind().pedals()) {
			// on a bike the horn key rings the bell (phase 19 [UL-25])
			p.level().playSound(null, v.blockPosition(), Bici.CAMPANELLO, SoundSource.NEUTRAL, 1f, 1f);
			return;
		}
		if (v.kind().emergenza()) {
			// here the horn key works the siren: the lights and the two notes, the lights alone, nothing
			Precedenza.accende(v, v.siren() == 0 ? 2 : v.siren() - 1);
			p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("trapani_mafia.vehicle.sirena." + v.siren()));
			return;
		}
		if (pesante(v.kind())) {
			p.level().playSound(null, v.blockPosition(), VehiclesFeature.CLACSON_PESANTE, SoundSource.NEUTRAL, 1.6f, v.kind().bus() ? 1.18f : v.kind() == VehicleType.CISTERNA ? 0.94f : 1f);
			return;
		}
		float pitch = v.kind() == VehicleType.MOTORINO ? 1.35f : v.kind() == VehicleType.MOTOCARRO ? 1.15f : 1f;
		p.level().playSound(null, v.blockPosition(), VehiclesFeature.CLACSON, SoundSource.NEUTRAL, 1.2f, pitch);
	}
}
