package it.trapanimafia.investigation.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.dialogue.net.DialoguePayloads;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.factions.ProvinceWorld;
import it.trapanimafia.factions.ProvincialGroup;
import it.trapanimafia.investigation.InvestigationCase;
import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.investigation.InvestigationFeature;
import it.trapanimafia.investigation.InvestigationService;
import it.trapanimafia.investigation.NetworkCaseGenerator;
import it.trapanimafia.residents.ResidentHooks;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Autotest of a case on a network of the province: the officer opens it, collects the phone records, the harbour
 * master's register, the town hall's files and two statements, marks on the board the groups the red threads join,
 * and sends the informativa: the DDA of Palermo hits the network and the Gazzetta tells it.
 */
final class NetworkCaseAutotest {
	private static int npcId = -1;
	private static final Map<String, Integer> STRENGTH = new HashMap<>();

	private NetworkCaseAutotest() {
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
				// the province as it starts, with both networks standing
				FactionsFeature.setProvince(s, ProvinceWorld.initial(s.overworld().getSeed()));
				s.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "trapani indagine rete");
				InvestigationCase c = serverCase(p);
				ctx.check(c != null && NetworkCaseGenerator.KIND.equals(c.kind()) && InvestigationCase.OPEN.equals(c.status()),
						"a case on a network of the province is opened");
				ctx.check(c != null && c.suspects().size() == ProvincialGroup.values().length && c.leads().size() == 5,
						"the seven groups on the board and five leads");
				if (c != null) {
					ctx.log("network case: " + c.victimName() + ", members " + c.culprit());
					ProvinceWorld.State province = FactionsFeature.province(s);
					STRENGTH.clear();
					for (String id : NetworkCaseGenerator.members(c)) {
						STRENGTH.put(id, province.strength().getOrDefault(id, 0));
					}
				}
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
					if (c != null && !c.leads().get(index).found()) {
						Lead l = c.leads().get(index);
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
					ClientPlayNetworking.send(new DialoguePayloads.Choice(npcId, "caso_testimone"));
				}
				return true;
			});
			steps.add(ClientAutotest.waitTicks(20));
			steps.add(ctx -> {
				ctx.onServer(s -> {
					InvestigationCase c = serverCase(player(s));
					ctx.check(c != null && c.leads().get(index).found(), "network lead " + (index + 1) + " found ("
							+ (c == null ? "-" : c.leads().get(index).id()) + ")");
					if (npcId >= 0 && player(s).level().getEntity(npcId) instanceof CittadinoEntity ce) {
						ce.setNoAi(false);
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
			if (!(ctx.mc.gui.screen() instanceof BoardScreen board) || board.current() == null) {
				ctx.check(false, "the board opens on the network");
				return true;
			}
			InvestigationCase c = board.current();
			Set<String> linked = NetworkCaseGenerator.linked(c);
			ctx.check(c.found() == 5 && linked.size() >= 2, "the red threads join the members: " + linked);
			for (int i = 0; i < c.suspects().size(); i++) {
				if (linked.contains(c.suspects().get(i).id())) {
					board.toggle(i);
				}
			}
			ctx.check(!NetworkCaseGenerator.ruledOut(c).isEmpty(), "some groups are ruled out: " + NetworkCaseGenerator.ruledOut(c));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			if (ctx.mc.gui.screen() instanceof BoardScreen board && board.current() != null) {
				ctx.check(!board.selection().isEmpty(), "the members are marked on the board: " + board.selection());
				ctx.screenshot("65-bacheca-la-rete");
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			if (ctx.mc.gui.screen() instanceof BoardScreen board && board.current() != null) {
				ClientPlayNetworking.send(new InvestigationFeature.Accuse(board.current().id(), board.selection()));
			}
			ctx.mc.gui.setScreen(null);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				InvestigationCase c = serverCase(p);
				ctx.check(c != null && InvestigationCase.SOLVED.equals(c.status()), "the informativa is right: the network is rebuilt");
				ProvinceWorld.State province = FactionsFeature.province(s);
				boolean hit = !STRENGTH.isEmpty();
				for (Map.Entry<String, Integer> e : STRENGTH.entrySet()) {
					hit &= province.strength().getOrDefault(e.getKey(), 0) < e.getValue();
				}
				ctx.check(hit, "the operation weakens every member: " + STRENGTH + " -> " + province.strength());
				long day = RoutinePlanner.day(s.overworld().getOverworldClockTime());
				String news = ProvinceWorld.news(province, day);
				ctx.check(news != null && news.startsWith("trapani_mafia.news.province.operation_board|="), "the Gazzetta tells the operation: " + news);
				if (news != null) {
					String text = it.trapanimafia.phone.client.PhoneClient.headline(news).getString();
					ctx.check(!text.contains("%") && !text.contains("trapani_mafia."), "the news app shows it: " + text);
				}
			});
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
