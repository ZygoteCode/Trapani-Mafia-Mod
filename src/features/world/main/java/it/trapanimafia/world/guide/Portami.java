package it.trapanimafia.world.guide;

import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** The server sets the navigator of a player: somebody has asked to be taken somewhere, a job is in that street. */
public record Portami(Component name, int x, int z, int colour) implements CustomPacketPayload {
	public static final Type<Portami> TYPE = new Type<>(TrapaniIds.id("portami"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Portami> CODEC = StreamCodec.of((buf, p) -> {
		ComponentSerialization.STREAM_CODEC.encode(buf, p.name);
		buf.writeInt(p.x);
		buf.writeInt(p.z);
		buf.writeInt(p.colour);
	}, buf -> new Portami(ComponentSerialization.STREAM_CODEC.decode(buf), buf.readInt(), buf.readInt(), buf.readInt()));

	@Override
	public Type<Portami> type() {
		return TYPE;
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}

	/** Points a player to a place, {@code colour} being the one of the pin. */
	public static void send(ServerPlayer player, Component name, int x, int z, int colour) {
		if (ServerPlayNetworking.canSend(player, TYPE)) {
			ServerPlayNetworking.send(player, new Portami(name, x, z, colour));
		}
	}
}
