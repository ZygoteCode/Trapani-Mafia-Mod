package it.trapanimafia.armi;

import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Tells who plays on a server which parts of the module are on there (phase 29 [AR-1]): the pages of the phone and what is drawn follow the server, not their own file. */
public record Interruttori(int accesi) implements CustomPacketPayload {
	public static final Type<Interruttori> TYPE = new Type<>(TrapaniIds.id("armi_interruttori"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Interruttori> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Interruttori::accesi, Interruttori::new);

	@Override
	public Type<Interruttori> type() {
		return TYPE;
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> manda(handler.player));
	}

	private static void manda(ServerPlayer p) {
		if (ServerPlayNetworking.canSend(p, TYPE)) {
			ServerPlayNetworking.send(p, new Interruttori(Parte.maschera()));
		}
	}

	/** Something has been switched on or off. */
	static void cambia(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			manda(p);
		}
	}
}
