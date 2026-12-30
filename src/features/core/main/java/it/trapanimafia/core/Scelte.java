package it.trapanimafia.core;

import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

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
	/** A button: what it says, what it does for who presses it, and whether it is also what Escape does. */
	public record Opzione(Component label, Consumer<ServerPlayer> then, boolean esce) {
		public Opzione(Component label, Consumer<ServerPlayer> then) {
			this(label, then, false);
		}

		/**
		 * The answer of who would rather not: it stands by itself under the others, and Escape gives it too. Of the answers of a question one at most
		 * is of these, and it must be the one that does no harm: a debt, a theft, a purchase are never taken with a key pressed to close a window.
		 */
		public static Opzione esce(Component label, Consumer<ServerPlayer> then) {
			return new Opzione(label, then, true);
		}

		/** The way out of a job of many questions: what has been done so far counts. */
		public static Opzione basta(Consumer<ServerPlayer> then) {
			return esce(Component.translatable("trapani_mafia.scelta.basta"), then);
		}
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
	/** How long one that comes by itself does. */
	static final long GIORNO = 24_000;
	private static final Registro REGISTRO = new Registro(new SecureRandom());
	private static final Map<String, List<Opzione>> ACTIONS = new HashMap<>();

	private Scelte() {
	}

	static void register() {
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("scelta")
				.then(Commands.argument("token", StringArgument.word()).then(Commands.argument("n", IntegerArgument.integer(0, 9)).executes(c -> {
					answer(c.getSource().getPlayerOrException(), StringArgument.getString(c, "token"), IntegerArgument.getInteger(c, "n"));
					return 1;
				})))));
	}

	/** How many letters a narrow button holds: beyond, the game makes the words run back and forth inside it. */
	private static final int STRETTO = 21;

	/**
	 * Asks somebody a question with a window of buttons. The answer that {@link Opzione#esce closes} stands by itself at the bottom, and Escape gives
	 * it; when none does, at the bottom there is «Non ora», that does nothing. Whoever is driving is asked when they have stopped.
	 */
	public static void chiedi(ServerPlayer p, Component title, Component body, List<Opzione> options) {
		if (p.getControlledVehicle() == null) {
			apre(p, title, body, options);
		} else {
			fermo(p, p.position(), 0, () -> apre(p, title, body, options));
		}
	}

	/**
	 * A question that nobody was waiting for (a vote of the town, a paper to be signed): it does not open a window before the eyes of who is doing
	 * something else, it leaves a line with a button to press when one has the time. It waits for a day of the game.
	 */
	public static void quandoVuole(ServerPlayer p, Component title, Component body, List<Opzione> options) {
		p.sendSystemMessage(Component.translatable("trapani_mafia.scelta.quando_vuoi", title, pulsante(p, Component.translatable("trapani_mafia.scelta.rispondi"), body, q -> chiedi(q, title, body, options)))
				.withStyle(ChatFormatting.GOLD));
	}

	/** Words to press in a line of chat, that do something once, within a day of the game. */
	public static Component pulsante(ServerPlayer p, Component words, Component tip, Consumer<ServerPlayer> then) {
		String token;
		synchronized (Scelte.class) {
			token = REGISTRO.put(p.getUUID(), 1, p.level().getGameTime(), GIORNO);
			ACTIONS.put(token, List.of(new Opzione(words, then)));
		}
		return words.copy().withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true).withClickEvent(new ClickEvent.RunCommand("/trapani scelta " + token + " 0")).withHoverEvent(new HoverEvent.ShowText(tip)));
	}

	/** At the wheel no window comes before one's eyes: it waits half a second at a time that the vehicle stands still, up to its five minutes. */
	private static void fermo(ServerPlayer p, Vec3 where, int waited, Runnable then) {
		TrapaniScheduler.later(10, server -> {
			if (p.hasDisconnected() || p.isRemoved() || waited > LASTS) {
				return;
			}
			if (p.getControlledVehicle() == null || p.position().distanceToSqr(where) < 0.04) {
				then.run();
			} else {
				fermo(p, p.position(), waited + 10, then);
			}
		});
	}

	private static synchronized void apre(ServerPlayer p, Component title, Component body, List<Opzione> options) {
		String token = REGISTRO.put(p.getUUID(), options.size(), p.level().getGameTime(), LASTS);
		ACTIONS.keySet().removeIf(t -> !t.equals(token) && REGISTRO.waiting.get(t) == null);
		ACTIONS.put(token, List.copyOf(options));
		boolean wide = options.stream().anyMatch(o -> o.label().getString().length() > STRETTO);
		List<ActionButton> buttons = new ArrayList<>();
		ActionButton exit = null;
		for (int k = 0; k < options.size(); k++) {
			Opzione o = options.get(k);
			ActionButton one = new ActionButton(new CommonButtonData(o.label(), Optional.empty(), wide ? LARGO : 150),
					Optional.of(new StaticAction(new ClickEvent.RunCommand("/trapani scelta " + token + " " + k))));
			if (o.esce() && options.size() > 1) {
				exit = one;
			} else {
				buttons.add(one);
			}
		}
		if (exit == null && options.size() > 1) {
			exit = new ActionButton(new CommonButtonData(Component.translatable("trapani_mafia.scelta.non_ora"), Optional.empty(), 150), Optional.empty());
		}
		Dialog dialog = new MultiActionDialog(new CommonDialogData(title, Optional.empty(), true, false, DialogAction.CLOSE, List.of(new PlainMessage(body, LARGO)), List.of()),
				buttons, Optional.ofNullable(exit), wide ? 1 : Math.min(2, buttons.size()));
		p.openDialog(Holder.direct(dialog));
	}

	private static final int LARGO = 300;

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
