package it.trapanimafia.investigation.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.dialogue.client.DialogueScreen;
import it.trapanimafia.dialogue.net.DialoguePayloads;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.investigation.InvestigationCase;
import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.investigation.InvestigationData;
import it.trapanimafia.investigation.InvestigationFeature;
import it.trapanimafia.investigation.InvestigationService;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.residents.ResidentHooks;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Extends the "city" autotest with an investigation as an officer: a case is opened, every witness is heard and
 * every clue found in the real places, the board points to one suspect, the warrant is signed and the culprit is
 * arrested.
 */
final class InvestigationAutotest {
	private static int npcId = -1;
	private static long cashBefore;

	private InvestigationAutotest() {
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static InvestigationCase serverCase(ServerPlayer p) {
		return InvestigationService.data(p).current().orElse(null);
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Profile old = FactionsFeature.profile(p);
				FactionsFeature.setProfile(p, new Profile(true, "forze_ordine", "", 0, old.reputation(), 0, old.family(), old.familyName(), old.flags()));
				s.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "trapani indagine");
				InvestigationCase c = serverCase(p);
				ctx.check(c != null && InvestigationCase.OPEN.equals(c.status()), "a case was opened for the officer");
				ctx.check(c != null && c.suspects().size() == 3 && c.leads().size() == 5, "three suspects and five leads");
				ctx.check(MissionsFeature.find(p, InvestigationService.MISSION) != null, "the investigation mission guides the player");
				if (c != null) {
					ctx.log("case: " + c.kind() + " at " + c.place() + ", victim " + c.victimName());
				}
				cashBefore = EconomyService.wallet(p).total();
			});
			return true;
		});
		for (int i = 0; i < 5; i++) {
			int index = i;
			steps.add(ctx -> {
				ctx.mc.gui.setScreen(null);
				ctx.onServer(s -> {
					ServerPlayer p = player(s);
					InvestigationCase c = serverCase(p);
					if (c == null) {
						return;
					}
					Lead l = c.leads().get(index);
					if (!l.found()) {
						p.teleportTo(TrapaniWorld.level(s), l.x() + 1.5, it.trapanimafia.world.CityTerrain.standY(l.x() + 1.5, l.z() + 1.5), l.z() + 1.5, Set.of(), 0f, 0f, true);
					}
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(60));
			steps.add(ctx -> {
				npcId = -1;
				ctx.onServer(s -> {
					ServerPlayer p = player(s);
					InvestigationCase c = serverCase(p);
					if (c == null) {
						return;
					}
					Lead l = c.leads().get(index);
					if (Lead.WITNESS.equals(l.type()) && !l.found()) {
						Resident w = ResidentsFeature.resident(UUID.fromString(l.witness()));
						CittadinoEntity e = w == null ? null : ResidentsFeature.director().entityOf(w.id());
						ctx.check(e != null, "witness " + l.witnessName() + " waits at the place");
						if (e != null) {
							npcId = e.getId();
							e.setNoAi(true);
							p.teleportTo(TrapaniWorld.level(s), e.getX() + 1.5, e.getY(), e.getZ() + 0.5, Set.of(), 90f, 0f, true);
							ResidentHooks.fireInteract(p, e, w);
						}
					}
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(20));
			steps.add(ctx -> {
				if (npcId >= 0) {
					if (ctx.mc.gui.screen() instanceof DialogueScreen screen) {
						ctx.check(screen.view().options().stream().anyMatch(o -> o.id().equals("caso_testimone")), "question to the witness offered");
					}
					ClientPlayNetworking.send(new DialoguePayloads.Choice(npcId, "caso_testimone"));
				}
				return true;
			});
			steps.add(ClientAutotest.waitTicks(20));
			steps.add(ctx -> {
				ctx.onServer(s -> {
					InvestigationCase c = serverCase(player(s));
					ctx.check(c != null && c.leads().get(index).found(), "lead " + (index + 1) + " found ("
							+ (c == null ? "-" : c.leads().get(index).type()) + ")");
					if (npcId >= 0) {
						var e = player(s).level().getEntity(npcId);
						if (e instanceof CittadinoEntity ce) {
							ce.setNoAi(false);
						}
					}
				});
				return true;
			});
		}
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(new BoardScreen());
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			InvestigationCase c = BoardScreen.active();
			ctx.check(c != null && c.found() == 5, "all leads on the client board");
			ctx.check(c != null && c.compatible().size() == 1, "the leads point to a single suspect");
			ctx.screenshot("25-bacheca-investigativa");
			if (c != null && c.compatible().size() == 1) {
				ClientPlayNetworking.send(new InvestigationFeature.Accuse(c.id(), c.compatible().getFirst().id()));
			}
			ctx.mc.gui.setScreen(null);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				InvestigationCase c = serverCase(p);
				ctx.check(c != null && InvestigationCase.CHARGED.equals(c.status()), "warrant signed for the right suspect");
				Resident culprit = c == null ? null : ResidentsFeature.resident(UUID.fromString(c.culprit()));
				if (culprit != null) {
					p.teleportTo(TrapaniWorld.level(s), culprit.targetX + 2.5, it.trapanimafia.world.CityTerrain.standY(culprit.targetX + 2.5, culprit.targetZ + 0.5), culprit.targetZ + 0.5, Set.of(), 90f, 0f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			npcId = -1;
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				InvestigationCase c = serverCase(p);
				Mission m = MissionsFeature.find(p, InvestigationService.MISSION);
				ctx.check(m != null && m.stage() == 1, "the mission now leads to the culprit");
				Resident culprit = c == null ? null : ResidentsFeature.resident(UUID.fromString(c.culprit()));
				CittadinoEntity e = culprit == null ? null : ResidentsFeature.director().entityOf(culprit.id());
				ctx.check(e != null, "the culprit is found");
				if (e != null) {
					npcId = e.getId();
					e.setNoAi(true);
					p.teleportTo(TrapaniWorld.level(s), e.getX() + 1.5, e.getY(), e.getZ() + 0.5, Set.of(), 90f, 0f, true);
					ResidentHooks.fireInteract(p, e, culprit);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			if (npcId >= 0) {
				ClientPlayNetworking.send(new DialoguePayloads.Choice(npcId, "caso_arresto"));
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				InvestigationData d = InvestigationService.data(p);
				ctx.check(d.current().map(c -> InvestigationCase.SOLVED.equals(c.status())).orElse(false), "case solved with the arrest");
				ctx.check(d.solved() == 1, "solved cases: " + d.solved());
				ctx.check(EconomyService.wallet(p).total() > cashBefore, "reward paid: " + EconomyService.wallet(p).total());
				ctx.check(MissionsFeature.find(p, InvestigationService.MISSION) == null, "investigation mission closed");
			});
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
