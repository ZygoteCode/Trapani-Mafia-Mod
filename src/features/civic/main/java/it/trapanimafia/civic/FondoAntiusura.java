package it.trapanimafia.civic;

import it.trapanimafia.core.Antiusura;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The anti-usury fund (phase 16 [NC-59]): at the first payment missed for a house or a shop, the fund of the association offers a loan without interest,
 * so that nobody has to ask the wrong people. The loan goes to the bank account; every morning an instalment is paid back when there is money enough.
 * The debt is written in the profile as {@code fondo:<cents>}.
 */
final class FondoAntiusura {
	static final String FLAG = "fondo:";
	static final long LOAN = 60_000, INSTALMENT = 3_000;
	static final double MORNING = 8;

	private static final Map<UUID, Long> PAID = new HashMap<>();

	private FondoAntiusura() {
	}

	static void register() {
		Antiusura.behind = FondoAntiusura::offer;
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("fondo").executes(c -> {
			lend(c.getSource().getPlayerOrException());
			return 1;
		})));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 400 == 77) {
				repay(server);
			}
		});
	}

	/** What a profile still owes the fund, in cents (0 without a loan). */
	static long owed(Profile p) {
		for (String f : p.flags()) {
			if (f.startsWith(FLAG)) {
				try {
					return Long.parseLong(f.substring(FLAG.length()));
				} catch (NumberFormatException e) {
					return 0;
				}
			}
		}
		return 0;
	}

	static Profile owing(Profile p, long cents) {
		long old = owed(p);
		Profile out = old > 0 ? p.withoutFlag(FLAG + old) : p;
		return cents > 0 ? out.withFlag(FLAG + cents) : out;
	}

	/** The instalment of a morning: what is left, at most the usual instalment. */
	static long instalment(long owed) {
		return Math.min(owed, INSTALMENT);
	}

	private static void offer(ServerPlayer p, String label) {
		if (owed(FactionsFeature.profile(p)) > 0) {
			return;
		}
		// from the listening centre of a parish there is no debt to name (phase 23 [CC-14])
		var words = label.isEmpty() ? Component.translatable("trapani_mafia.fondo.offerta_ascolto", Money.format(LOAN)) : Component.translatable("trapani_mafia.fondo.offerta", label, Money.format(LOAN));
		p.sendSystemMessage(words.copy().withStyle(ChatFormatting.GOLD)
				.append(" ")
				.append(Component.translatable("trapani_mafia.fondo.chiedi").withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true)
						.withClickEvent(new ClickEvent.RunCommand("/trapani fondo")))));
		it.trapanimafia.core.Scelte.chiedi(p, Component.translatable("trapani_mafia.fondo.finestra"), words,
				java.util.List.of(new it.trapanimafia.core.Scelte.Opzione(Component.translatable("trapani_mafia.fondo.chiedi"), FondoAntiusura::lend),
						new it.trapanimafia.core.Scelte.Opzione(Component.translatable("trapani_mafia.scelta.no"), x -> { })));
	}

	private static void lend(ServerPlayer p) {
		Profile profile = FactionsFeature.profile(p);
		if (owed(profile) > 0) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.fondo.gia", Money.format(owed(profile))).withStyle(ChatFormatting.GRAY));
			return;
		}
		FactionsFeature.setProfile(p, owing(profile, LOAN));
		EconomyService.earn(p, LOAN, true, "trapani_mafia.ledger.fondo", "trapani_mafia.controparte.fondo");
		p.sendSystemMessage(Component.translatable("trapani_mafia.fondo.concesso", Money.format(LOAN), Money.format(INSTALMENT)).withStyle(ChatFormatting.GREEN));
	}

	private static void repay(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Profile profile = FactionsFeature.profile(p);
			long owed = owed(profile);
			long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
			if (owed <= 0 || CityCalendar.hour(clock) < MORNING || PAID.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
				continue;
			}
			PAID.put(p.getUUID(), day);
			long rata = instalment(owed);
			if (EconomyService.wallet(p).total() < rata * 2 || !EconomyService.pay(p, rata, "trapani_mafia.ledger.rata_fondo", "trapani_mafia.controparte.fondo")) {
				continue; // a morning without money enough: the fund waits, without interest
			}
			FactionsFeature.setProfile(p, owing(profile, owed - rata));
			if (owed - rata <= 0) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.fondo.restituito").withStyle(ChatFormatting.GREEN));
			}
		}
	}
}
