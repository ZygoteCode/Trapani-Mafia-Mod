package it.trapanimafia.core;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Quick choices (phase 16 [NC-101]): a question of the game asked with the dialogs of Minecraft itself, a window with its buttons, instead of a line
 * of chat to click. Each button runs {@code /trapani scelta <token> <n>}: the token is drawn at random, is good for that player only, once, and
 * for a few minutes; a second click, or somebody else's, finds nothing.
 */
public final class Scelte {
	/** A button: what it says, and what it does for who presses it. */
	public record Opzione(Component label, Consumer<ServerPlayer> then) {
	}

	/** The questions waiting for their answer: pure, so the rules of the tokens are tested without the game. */
	public static final class Registro {
		private record Attesa(UUID who, int options, long until) {
		}

		private final Map<String, Attesa> waiting = new HashMap<>();
		private final SecureRandom random;

		public Registro(SecureRandom random) {
			this.random = random;
		}

		/** A new token for a question to somebody, with so many options, good until a tick. */
		public String put(UUID who, int options, long now, long lasts) {
			waiting.values().removeIf(a -> a.until < now);
			String token;
			do {
				StringBuilder s = new StringBuilder();
				for (int k = 0; k < 10; k++) {
					s.append("abcdefghjkmnpqrstuvwxyz23456789".charAt(random.nextInt(31)));
				}
				token = s.toString();
			} while (waiting.containsKey(token));
			waiting.put(token, new Attesa(who, options, now + lasts));
			return token;
		}

		/** The option chosen, or -1: a token that is not there, or not of this player, or gone, or an option that is not there. The token is used up. */
		public int take(String token, UUID who, int choice, long now) {
			Attesa a = waiting.get(token);
			if (a == null || !a.who.equals(who)) {
				return -1;
			}
			waiting.remove(token);
			return a.until < now || choice < 0 || choice >= a.options ? -1 : choice;
		}

		public int size() {
			return waiting.size();
		}
	}

	/** How long a question waits for its answer: five minutes. */
	static final long LASTS = 6000;
	private static final Registro REGISTRO = new Registro(new SecureRandom());
	private static final Map<String, List<Opzione>> ACTIONS = new HashMap<>();

	private Scelte() {
	}

	static void register() {
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("scelta")
				.then(Commands.argument("token", StringArgumentType.word()).then(Commands.argument("n", IntegerArgumentType.integer(0, 9)).executes(c -> {
					answer(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "token"), IntegerArgumentType.getInteger(c, "n"));
					return 1;
				})))));
	}

	/** Asks somebody a question with a window of buttons; the last one, when there is more than one, also closes it with Escape. */
	public static synchronized void chiedi(ServerPlayer p, Component title, Component body, List<Opzione> options) {
		String token = REGISTRO.put(p.getUUID(), options.size(), p.level().getGameTime(), LASTS);
		ACTIONS.keySet().removeIf(t -> !t.equals(token) && REGISTRO.waiting.get(t) == null);
		ACTIONS.put(token, List.copyOf(options));
		List<ActionButton> buttons = new ArrayList<>();
		for (int k = 0; k < options.size(); k++) {
			buttons.add(new ActionButton(new CommonButtonData(options.get(k).label(), Optional.empty(), 150),
					Optional.of(new StaticAction(new ClickEvent.RunCommand("/trapani scelta " + token + " " + k)))));
		}
		Optional<ActionButton> exit = buttons.size() > 1 ? Optional.of(buttons.getLast()) : Optional.empty();
		Dialog dialog = new MultiActionDialog(new CommonDialogData(title, Optional.empty(), true, false, DialogAction.CLOSE, List.of(new PlainMessage(body, 260)), List.of()),
				buttons, exit, Math.min(2, buttons.size()));
		p.openDialog(Holder.direct(dialog));
	}

	private static synchronized void answer(ServerPlayer p, String token, int n) {
		int choice = REGISTRO.take(token, p.getUUID(), n, p.level().getGameTime());
		List<Opzione> options = choice < 0 ? null : ACTIONS.remove(token);
		if (options == null) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.scelta.scaduta").withStyle(ChatFormatting.GRAY));
			return;
		}
		options.get(choice).then().accept(p);
	}
}
