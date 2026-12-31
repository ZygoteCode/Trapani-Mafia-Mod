package it.trapanimafia.justice.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.justice.JusticeData;
import it.trapanimafia.justice.JusticeFeature;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.justice.Offence;
import it.trapanimafia.justice.net.JusticePayloads;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Extends the "city" autotest with public order: an assault seen by an officer, the chase and the arrest, the
 * police station with a lawyer, the hearing, the sentence; then a serious case that ends in detention and the
 * release in front of the prison.
 */
final class JusticeAutotest {
	private static long cashBefore;

	private JusticeAutotest() {
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static JusticeData data(ServerPlayer p) {
		JusticeData d = p.getAttached(JusticeFeature.JUSTICE);
		return d == null ? JusticeData.EMPTY : d;
	}

	private static JusticePayloads.View view(ClientAutotest.Context ctx) {
		return ctx.mc.gui.screen() instanceof JusticeScreen s ? s.view() : null;
	}

	private static boolean has(JusticePayloads.View v, String option) {
		return v != null && v.options().stream().anyMatch(o -> o.id().equals(option));
	}

	private static void choose(ClientAutotest.Context ctx, String stage, String option) {
		JusticePayloads.View v = view(ctx);
		ctx.check(has(v, option), "option offered at '" + stage + "': " + option);
		ClientPlayNetworking.send(new JusticePayloads.Choice(stage, option));
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				p.setAttached(JusticeFeature.JUSTICE, JusticeData.EMPTY); // a clean record, in a world that has seen this before too
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "time set 13000");
				int[] at = CityRepository.get().streetMidpoint(TrapaniWorld.ARRIVAL_STREET);
				p.teleportTo(TrapaniWorld.level(s), at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0] + 0.5, at[1] + 0.5), at[1] + 0.5, Set.of(), -90f, 0f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		// an assault under the eyes of an officer on duty
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ServerLevel city = TrapaniWorld.level(s);
				ctx.check(JusticeService.heat(p) == 0, "not wanted before the test");
				Resident officer = null, passerBy = null;
				for (Resident r : ResidentsFeature.census().residents()) {
					if (officer == null && r.alive && r.profession().patrols() && r.activity == Activity.WORK) {
						officer = r;
					}
					if (passerBy == null && r.alive && r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 18
							&& ResidentsFeature.director().entityOf(r.id()) == null) {
						passerBy = r;
					}
				}
				CittadinoEntity cop = officer == null ? null
						: ResidentsFeature.director().materializeAt(city, officer, p.blockPosition().offset(2, 0, 0), 1200);
				CittadinoEntity victim = passerBy == null ? null
						: ResidentsFeature.director().materializeAt(city, passerBy, p.blockPosition().offset(-2, 0, 0), 1200);
				ctx.check(cop != null && victim != null, "an officer and a passer-by next to the player");
				if (victim != null) {
					victim.hurtServer(city, p.damageSources().playerAttack(p), 1f);
				}
				ctx.check(JusticeService.heat(p) >= 2, "wanted after hitting a citizen in front of an officer: " + JusticeService.heat(p));
				ctx.check(data(p).pending().stream().anyMatch(o -> o.kind().equals("aggressione")), "the assault is on the record");
				cashBefore = EconomyService.wallet(p).total();
			});
			return true;
		});
		// the officer is next to the player: check the HUD before the arrest (two seconds of contact)
		steps.add(ClientAutotest.waitTicks(4));
		steps.add(ctx -> {
			ctx.check(JusticeClient.heat() >= 2, "wanted level synced to the client HUD: " + JusticeClient.heat());
			ctx.screenshot("20-ricercato");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(100));
		steps.add(ctx -> {
			JusticePayloads.View v = view(ctx);
			ctx.check(v != null && "fermo".equals(v.stage()), "caught by the officer: police station procedure");
			ctx.check(has(v, "avvocato") && has(v, "processo"), "lawyer and trial offered");
			ctx.onServer(s -> ctx.check(JusticeService.heat(player(s)) == 0, "the arrest clears the wanted level"));
			ctx.screenshot("21-fermo-in-questura");
			choose(ctx, "fermo", "avvocato");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			JusticePayloads.View v = view(ctx);
			ctx.check(v != null && "fermo".equals(v.stage()) && !has(v, "avvocato"), "a lawyer was appointed");
			ctx.onServer(s -> ctx.check(EconomyService.wallet(player(s)).total() == cashBefore - TrapaniConfig.get().justice.lawyerFeeCents,
					"lawyer fee paid: " + EconomyService.wallet(player(s)).total()));
			choose(ctx, "fermo", "processo");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			JusticePayloads.View v = view(ctx);
			ctx.check(v != null && "udienza".equals(v.stage()) && has(v, "ammetto") && has(v, "innocente"), "hearing in court with the pleas");
			ctx.screenshot("22-udienza-in-tribunale");
			choose(ctx, "udienza", "ammetto");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			JusticePayloads.View v = view(ctx);
			ctx.check(v != null && "sentenza".equals(v.stage()), "sentence read");
			ctx.screenshot("23-sentenza");
			if (has(v, "paga")) {
				choose(ctx, "sentenza", "paga");
			} else if (v != null && !v.options().isEmpty()) {
				choose(ctx, "sentenza", v.options().getFirst().id());
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.check(!(ctx.mc.gui.screen() instanceof JusticeScreen), "the procedure closes after the sentence");
			ctx.onServer(s -> {
				JusticeData d = data(player(s));
				ctx.check(d.pending().isEmpty() && d.convictions() == 1, "conviction recorded, nothing pending");
				Offence last = d.record().isEmpty() ? null : d.record().getLast();
				ctx.check(last != null && Offence.CONVICTED.equals(last.status()), "record entry: " + (last == null ? "-" : last.outcome()));
			});
			return true;
		});
		// a serious case for a repeat offender ends in detention
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				JusticeService.report(p, "omicidio", 5, 3, true);
				JusticeService.report(p, "aggressione", 2, 2, true);
				JusticeService.arrest(p, net.minecraft.network.chat.Component.literal("Test"), false);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			choose(ctx, "fermo", "processo");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			choose(ctx, "udienza", "ammetto");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			JusticePayloads.View v = view(ctx);
			ctx.check(has(v, "sconta") && has(v, "cauzione"), "detention, with bail offered");
			choose(ctx, "sentenza", "sconta");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				JusticeData d = data(p);
				ctx.check(d.detained(), "detained: " + d.detentionLeft() + " s left");
				ctx.check(p.gameMode() == GameType.ADVENTURE, "adventure mode in the cell");
				// first the last stretch on foot between two officers, then the registration office: the cell comes after
				ctx.log("on the way to the prison: " + p.blockPosition().toShortString());
			});
			ctx.screenshot("24-cella");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "trapani giustizia libera");
				ctx.check(!data(p).detained(), "released");
				ctx.check(p.gameMode() == GameType.CREATIVE, "game mode restored: " + p.gameMode());
				ctx.check(p.getY() > it.trapanimafia.world.CityTerrain.groundY(p.getBlockX(), p.getBlockZ()) - 2, "back in the street, in front of the prison");
			});
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
