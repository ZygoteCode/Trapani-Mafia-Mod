package it.trapanimafia.phone;

import com.mojang.brigadier.arguments.StringArgumentType;
import it.trapanimafia.core.TrapaniCommands;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Exchanging numbers between players (phase 16 [NC-65]): face to face, never at a distance. One asks with {@code /trapani numero <player>}, the other
 * accepts with a click within a minute; then each has the other among the contacts, and touching them opens the messages.
 */
public final class Scambio {
	static final double NEAR = 6;
	static final long WAIT = 1200;
	public static final String KEY = "trapani_mafia.phone.contatto_giocatore";

	/** Who asked whom, and when (game ticks): the key is the one who must accept. */
	private static final Map<UUID, Map.Entry<UUID, Long>> ASKED = new HashMap<>();

	private Scambio() {
	}

	static void register() {
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("numero")
				.then(Commands.argument("giocatore", EntityArgument.player()).executes(c -> {
					ask(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "giocatore"));
					return 1;
				}))
				.then(Commands.literal("accetta").then(Commands.argument("chi", StringArgumentType.word()).executes(c -> {
					accept(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "chi"));
					return 1;
				})))));
	}

	/** Whether two players are near enough to exchange numbers. */
	static boolean near(double distance) {
		return distance <= NEAR;
	}

	static void ask(ServerPlayer from, ServerPlayer to) {
		if (from == to) {
			return;
		}
		if (from.level() != to.level() || !near(from.distanceTo(to))) {
			from.sendSystemMessage(Component.translatable("trapani_mafia.phone.scambio.lontano", to.getName()).withStyle(ChatFormatting.GRAY));
			return;
		}
		ASKED.put(to.getUUID(), Map.entry(from.getUUID(), from.level().getGameTime()));
		String command = "/trapani numero accetta " + from.getGameProfile().name();
		to.sendSystemMessage(Component.translatable("trapani_mafia.phone.scambio.chiede", from.getName())
				.append(" ")
				.append(Component.translatable("trapani_mafia.phone.scambio.accetta").withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true)
						.withClickEvent(new ClickEvent.RunCommand(command))
						.withHoverEvent(new HoverEvent.ShowText(Component.translatable("trapani_mafia.phone.scambio.accetta.hover", from.getName()))))));
		from.sendSystemMessage(Component.translatable("trapani_mafia.phone.scambio.chiesto", to.getName()).withStyle(ChatFormatting.GRAY));
		String who = from.getGameProfile().name();
		it.trapanimafia.core.Scelte.chiedi(to, Component.translatable("trapani_mafia.phone.scambio.finestra"), Component.translatable("trapani_mafia.phone.scambio.chiede", from.getName()),
				java.util.List.of(new it.trapanimafia.core.Scelte.Opzione(Component.translatable("trapani_mafia.phone.scambio.accetta"), me -> accept(me, who)),
						new it.trapanimafia.core.Scelte.Opzione(Component.translatable("trapani_mafia.scelta.non_ora"), me -> ASKED.remove(me.getUUID()))));
	}

	static void accept(ServerPlayer me, String who) {
		Map.Entry<UUID, Long> asked = ASKED.get(me.getUUID());
		ServerPlayer other = me.level().getServer().getPlayerList().getPlayerByName(who);
		if (asked == null || other == null || !asked.getKey().equals(other.getUUID()) || me.level().getGameTime() - asked.getValue() > WAIT) {
			me.sendSystemMessage(Component.translatable("trapani_mafia.phone.scambio.scaduto").withStyle(ChatFormatting.GRAY));
			return;
		}
		ASKED.remove(me.getUUID());
		PhoneService.addContact(me, PhoneService.playerKey(other.getUUID()), other.getGameProfile().name(), KEY);
		PhoneService.addContact(other, PhoneService.playerKey(me.getUUID()), me.getGameProfile().name(), KEY);
		for (ServerPlayer p : new ServerPlayer[] {me, other}) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.phone.scambio.fatto", (p == me ? other : me).getName()).withStyle(ChatFormatting.GREEN));
		}
	}
}
