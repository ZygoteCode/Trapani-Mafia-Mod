package it.trapanimafia.world.live;

import com.mojang.brigadier.context.CommandContext;
import it.trapanimafia.arredi.Appesi;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Pendio;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.Linea;
import it.trapanimafia.world.gen.Pieghe;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;

/**
 * Where the walls that run askew stand on their true line and the streets that climb are slopes (phase 32-bis [NC2-12, 13]): the settings of the server say it, and the screens follow, for one must bump
 * into the same wall on both sides. {@code /trapani disegno} changes them while one looks: to see a street as it was and as it is, from the same place.
 */
public final class MuriVeri {
	/** What the server says to the screens; {@code again} when they have to draw everything again even if nothing of this has changed. */
	public record Dove(int which, int slopes, boolean again) implements CustomPacketPayload {
		public static final Type<Dove> TYPE = new Type<>(TrapaniIds.id("muri_veri"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Dove> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Dove::which, ByteBufCodecs.VAR_INT, Dove::slopes, ByteBufCodecs.BOOL, Dove::again, Dove::new);

		@Override
		public Type<Dove> type() {
			return TYPE;
		}
	}

	private static final String K = "trapani_mafia.disegno.";
	/** Where one looks at the trials from: x, z, the way one looks. */
	private static final double[] MURI = {-529.5, 199.5, 285}, SALITA = {3806.5, 57.5, 193};

	private MuriVeri() {
	}

	public static void register() {
		Appesi.urto(Pieghe::urto);
		decide();
		PayloadTypeRegistry.clientboundPlay().register(Dove.TYPE, Dove.CODEC);
		ServerLifecycleEvents.SERVER_STARTING.register(server -> decide());
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> dice(handler.player, false));
		TrapaniCommands.contribute((root, context) -> {
			var here = Commands.literal("disegno").executes(MuriVeri::come);
			for (String what : new String[] {"muri", "salite"}) {
				var part = Commands.literal(what);
				for (String where : new String[] {"no", "prova", "tutto"}) {
					part.then(Commands.literal(where).executes(c -> cambia(c, what, where)));
				}
				here.then(part);
			}
			here.then(Commands.literal("materiali").then(Commands.literal("larghi").executes(c -> cambia(c, "materiali", "larghi"))).then(Commands.literal("piccoli").executes(c -> cambia(c, "materiali", "piccoli"))));
			here.then(Commands.literal("guarda").then(Commands.literal("muri").executes(c -> guarda(c, MURI))).then(Commands.literal("salita").executes(c -> guarda(c, SALITA))));
			root.then(here);
		});
	}

	private static void decide() {
		Linea.dove(Linea.Dove.di(TrapaniConfig.get().graphics.trueWalls));
		Pendio.dove(Linea.Dove.di(TrapaniConfig.get().graphics.trueSlopes));
	}

	private static void dice(ServerPlayer p, boolean again) {
		if (ServerPlayNetworking.canSend(p, Dove.TYPE)) {
			ServerPlayNetworking.send(p, new Dove(Linea.dove().ordinal(), Pendio.dove().ordinal(), again));
		}
	}

	/** On a screen: as the server says. */
	public static void follow(Dove d) {
		Linea.dove(Linea.Dove.values()[Math.floorMod(d.which, Linea.Dove.values().length)]);
		Pendio.dove(Linea.Dove.values()[Math.floorMod(d.slopes, Linea.Dove.values().length)]);
	}

	// ------------------------------------------------------------------ the command

	/** Whoever keeps the server, and in one's own world oneself. */
	private static boolean puo(CommandContext<CommandSourceStack> c) {
		MinecraftServer server = c.getSource().getServer();
		if (TrapaniCommands.ADMIN.test(c.getSource()) || !server.isDedicatedServer() && server.getPlayerCount() < 2) {
			return true;
		}
		c.getSource().sendFailure(Component.translatable(K + "non_puoi"));
		return false;
	}

	private static int come(CommandContext<CommandSourceStack> c) {
		var g = TrapaniConfig.get().graphics;
		c.getSource().sendSuccess(() -> Component.translatable(K + "ora", Component.translatable(K + g.trueWalls), Component.translatable(K + g.trueSlopes), Component.translatable(K + (g.wideMaterials ? "larghi" : "piccoli"))), false);
		return 1;
	}

	private static int cambia(CommandContext<CommandSourceStack> c, String what, String how) {
		if (!puo(c)) {
			return 0;
		}
		var g = TrapaniConfig.get().graphics;
		switch (what) {
			case "muri" -> g.trueWalls = how;
			case "salite" -> g.trueSlopes = how;
			default -> g.wideMaterials = how.equals("larghi");
		}
		TrapaniConfig.salva();
		decide();
		for (ServerPlayer p : c.getSource().getServer().getPlayerList().getPlayers()) {
			dice(p, true);
		}
		return come(c);
	}

	private static int guarda(CommandContext<CommandSourceStack> c, double[] from) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer p = c.getSource().getPlayerOrException();
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		if (!puo(c) || city == null) {
			return 0;
		}
		p.teleportTo(city, from[0], CityTerrain.streetStandY(from[0], from[1]), from[1], Set.of(), (float) from[2], 2, true);
		return come(c);
	}
}
