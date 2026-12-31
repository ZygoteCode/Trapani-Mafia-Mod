package it.trapanimafia.missions.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.dialogue.client.DialogueScreen;
import it.trapanimafia.dialogue.net.DialoguePayloads;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.factions.client.RoleChoiceScreen;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneFeature;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.phone.client.PhoneScreen;
import it.trapanimafia.residents.ResidentHooks;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Extends the "city" autotest with the opening of the game and the first missions. */
final class GameplayAutotest {
	private static int npcId = -1;
	private static String missionId = "";
	private static long cashBefore;

	private GameplayAutotest() {
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				FactionsFeature.setProfile(player(s), Profile.NONE); // somebody who has only just arrived, whatever the parts before have made of them
				s.getCommands().performPrefixedCommand(player(s).createCommandSourceStack(), "trapani entra");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.check(ctx.mc.gui.screen() instanceof RoleChoiceScreen, "role choice opens on the first visit");
			ctx.screenshot("11-scelta-ruolo");
			ClientPlayNetworking.send(new FactionsFeature.Pick("famiglia", "fratellanza_coppola_storta"));
			ctx.mc.gui.setScreen(null);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(220));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Profile profile = FactionsFeature.profile(p);
				ctx.check(profile.chosen() && "fratellanza_coppola_storta".equals(profile.faction()), "profile: role and organisation saved");
				ctx.check(!profile.family().isEmpty(), "a census family was assigned: " + profile.familyName());
				ctx.check(p.getInventory().contains(new ItemStack(PhoneFeature.TELEFONO)), "phone given on the first visit");
				PhoneData phone = p.getAttached(PhoneFeature.PHONE);
				ctx.check(phone != null && phone.messages().size() >= 3, "phone messages (operator, boss, mother): " + (phone == null ? 0 : phone.messages().size()));
				ctx.check(phone != null && !profile.family().isEmpty() && profile.family().stream().allMatch(id ->
								phone.contacts().stream().anyMatch(c -> c.residentId().equals(id.toString()))),
						"the family is in the phone contacts (" + profile.family().size() + " relatives)");
				Resident mum = profile.family().isEmpty() ? null : ResidentsFeature.resident(profile.family().getFirst());
				ctx.check(mum != null && mum.relation(p.getUUID()).knowsName && mum.relation(p.getUUID()).affinity >= 60,
						"the mother knows the player: " + (mum == null ? "-" : mum.displayName()));
				Mission.Log log = MissionsFeature.log(p);
				ctx.check(log.active().stream().anyMatch(m -> m.template().equals("primo_pizzino")), "mission 'primo pizzino' started");
				ctx.check(log.active().stream().anyMatch(m -> m.template().equals("pranzo_mamma")), "mission 'pranzo dalla mamma' started");
				cashBefore = EconomyService.wallet(p).cash();
			});
			ctx.mc.gui.setScreen(new PhoneScreen());
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			if (ctx.mc.gui.screen() instanceof PhoneScreen phone) {
				ctx.screenshot("12-telefono-home");
				phone.open(PhoneApps.apps().stream().filter(a -> a.id().equals("messaggi")).findFirst().orElseThrow());
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.screenshot("13-telefono-messaggi");
			if (ctx.mc.gui.screen() instanceof PhoneScreen phone) {
				phone.open(PhoneApps.apps().stream().filter(a -> a.id().equals("mappa")).findFirst().orElseThrow());
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.screenshot("14-telefono-mappa");
			if (ctx.mc.gui.screen() instanceof PhoneScreen phone) {
				phone.open(PhoneApps.apps().stream().filter(a -> a.id().equals("missioni")).findFirst().orElseThrow());
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.screenshot("15-telefono-missioni");
			ctx.mc.gui.setScreen(null);
			// walk to the meeting point of the organisation
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Mission m = MissionsFeature.log(p).active().stream().filter(x -> x.template().equals("primo_pizzino")).findFirst().orElse(null);
				if (m != null) {
					missionId = m.id();
					p.teleportTo(TrapaniWorld.level(s), m.targetX() + 3.5, it.trapanimafia.world.CityTerrain.standY(m.targetX() + 3.5, m.targetZ() + 0.5), m.targetZ() + 0.5, Set.of(), 90f, 0f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		steps.add(talkToMissionTarget("the organisation's contact appears at the meeting point"));
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			chooseOption(ctx, "manda:" + missionId);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			ctx.screenshot("16-dialogo-contatto");
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Mission m = MissionsFeature.log(p).active().stream().filter(x -> x.id().equals(missionId)).findFirst().orElse(null);
				ctx.check(m != null && m.stage() == 1, "mission advanced to the second step");
				ctx.check(p.getInventory().hasAnyMatching(st -> st.is(MissionsFeature.PIZZINO)), "pizzino received");
				if (m != null) {
					p.teleportTo(TrapaniWorld.level(s), m.targetX() + 3.5, it.trapanimafia.world.CityTerrain.standY(m.targetX() + 3.5, m.targetZ() + 0.5), m.targetZ() + 0.5, Set.of(), 90f, 0f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		steps.add(talkToMissionTarget("the referente appears at the second place"));
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			chooseOption(ctx, "pizzino:" + missionId);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Profile profile = FactionsFeature.profile(p);
				ctx.check(MissionsFeature.log(p).history().contains("primo_pizzino:ok"), "mission completed and recorded");
				ctx.check(profile.rank() == 1, "promoted to collaboratore (rank " + profile.rank() + ")");
				ctx.check(EconomyService.wallet(p).cash() == cashBefore + 10_000, "reward paid once: " + EconomyService.wallet(p).cash());
				ctx.check(!EconomyService.claimOnce(p, "mission:" + missionId), "reward cannot be claimed twice");
				Wallet w = p.getAttached(EconomyFeature.WALLET);
				ctx.check(w != null && w.ledger().stream().anyMatch(t -> t.reason().equals("trapani_mafia.ledger.reward")), "ledger records the payment");
			});
			return true;
		});
		// buy from a barista at work, if one is on duty nearby; at noon, for the arancine come out of the fryer at eleven. The pubs are shut then, and who works there is at home
		steps.add(ctx -> {
			ctx.onServer(s -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "time set " + (Math.floorDiv(s.overworld().getOverworldClockTime(), 24000L) * 24000 + 6000)));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				CittadinoEntity bar = null;
				for (var r : ResidentsFeature.census().residents()) {
					var shop = r.profession() == Profession.BARISTA && r.activity == Activity.WORK && r.work().hasPlace() ? it.trapanimafia.world.guide.Luoghi.di(r.work().poiRef(), r.work().x(), r.work().z()) : null;
					if (shop != null && (shop.kind() == it.trapanimafia.world.city.CityEnums.PoiKind.BAR || shop.kind() == it.trapanimafia.world.city.CityEnums.PoiKind.CAFE)) {
						p.teleportTo(TrapaniWorld.level(s), r.work().x() + 0.5, it.trapanimafia.world.CityTerrain.standY(r.work().x() + 0.5, r.work().z() + 2.5), r.work().z() + 2.5, Set.of(), 180f, 0f, true);
						bar = ResidentsFeature.director().materializeAt(TrapaniWorld.level(s), r,
								new net.minecraft.core.BlockPos(r.work().x(), it.trapanimafia.world.CityTerrain.standY(r.work().x(), r.work().z()), r.work().z()), 600);
						if (bar != null) {
							break;
						}
					}
				}
				if (bar == null) {
					ctx.log("SKIP shop test: no barista on duty right now");
					npcId = -1;
					return;
				}
				npcId = bar.getId();
				cashBefore = EconomyService.wallet(p).total();
				ResidentHooks.fireInteract(p, bar, bar.resident());
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			if (npcId >= 0) {
				chooseOption(ctx, "negozio");
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			if (npcId >= 0) {
				ctx.screenshot("17-bar-listino");
				chooseOption(ctx, "compra:trapani_mafia:arancina");
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			if (npcId >= 0) {
				ctx.log("after the purchase: " + (ctx.mc.gui.screen() instanceof DialogueScreen d ? "«" + d.view().italian() + "»" : "the conversation is closed"));
				ctx.onServer(s -> {
					ServerPlayer p = player(s);
					ctx.check(p.getInventory().contains(st -> st.is(it.trapanimafia.food.FoodFeature.ARANCINA)), "arancina bought at the bar");
					ctx.check(EconomyService.wallet(p).total() == cashBefore - 250, "paid € 2,50: total " + EconomyService.wallet(p).total());
				});
			}
			ctx.mc.gui.setScreen(null);
			// the city scenario hides the HUD for its panoramic screenshots: show it again
			if (ctx.mc.gui.hud.isHidden()) {
				ctx.mc.gui.hud.toggle();
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.check(!ctx.mc.gui.hud.isHidden() && ctx.mc.gui.screen() == null, "HUD visible: cash and mission waypoint");
			ctx.screenshot("18-hud-contanti-e-missione");
			return true;
		});
		addReportScenario(steps);
		ClientAutotest.scenario("city", steps);
	}

	/**
	 * The other road of the first mission: a new player profile joins another organisation, takes the note from
	 * the contact and hands it to an officer on duty instead of the referente.
	 */
	private static void addReportScenario(List<Step> steps) {
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> player(s).setAttached(FactionsFeature.PROFILE, Profile.NONE));
			ClientPlayNetworking.send(new FactionsFeature.Pick("famiglia", "signori_busta"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Mission m = MissionsFeature.log(p).active().stream()
						.filter(x -> x.template().equals("primo_pizzino") && x.faction().equals("signori_busta")).findFirst().orElse(null);
				ctx.check(m != null, "second profile: first mission for the Signori della Busta");
				if (m != null) {
					missionId = m.id();
					p.teleportTo(TrapaniWorld.level(s), m.targetX() + 3.5, it.trapanimafia.world.CityTerrain.standY(m.targetX() + 3.5, m.targetZ() + 0.5), m.targetZ() + 0.5, Set.of(), 90f, 0f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		steps.add(talkToMissionTarget("the second organisation's contact appears"));
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			chooseOption(ctx, "manda:" + missionId);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				CittadinoEntity officer = null;
				for (Resident r : ResidentsFeature.census().residents()) {
					if ((r.profession() == Profession.POLIZIOTTO || r.profession() == Profession.CARABINIERE) && r.activity == Activity.WORK) {
						officer = ResidentsFeature.director().materializeAt(TrapaniWorld.level(s), r,
								new net.minecraft.core.BlockPos(p.getBlockX() + 2, p.getBlockY(), p.getBlockZ()), 600);
						if (officer != null) {
							break;
						}
					}
				}
				ctx.check(officer != null, "an officer on duty can be reached");
				if (officer != null) {
					npcId = officer.getId();
					officer.setNoAi(true);
					p.teleportTo(TrapaniWorld.level(s), officer.getX() + 1.5, officer.getY(), officer.getZ() + 0.5, Set.of(), 90f, 0f, true);
					ResidentHooks.fireInteract(p, officer, officer.resident());
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			chooseOption(ctx, "denuncia:" + missionId);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			ctx.screenshot("19-denuncia-ai-carabinieri");
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Profile profile = FactionsFeature.profile(p);
				ctx.check(MissionsFeature.log(p).history().contains("primo_pizzino:denounced"), "the report is recorded as the outcome");
				ctx.check(profile.faction().isEmpty(), "expelled from the organisation");
				ctx.check(profile.has("collaboratore_giustizia"), "profile marked as a witness for the justice");
				ctx.check(profile.rep(Profile.JUSTICE) > 0, "justice reputation raised to " + profile.rep(Profile.JUSTICE));
				ctx.check(!p.getInventory().hasAnyMatching(st -> st.is(MissionsFeature.PIZZINO)), "the note was handed over");
			});
			return true;
		});
	}

	private static Step talkToMissionTarget(String label) {
		return ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Mission m = MissionsFeature.log(p).active().stream().filter(x -> x.id().equals(missionId)).findFirst().orElse(null);
				if (m == null || m.targetResident().isEmpty()) {
					ctx.fail(label + ": mission missing");
					return;
				}
				Resident r = ResidentsFeature.resident(UUID.fromString(m.targetResident()));
				CittadinoEntity npc = ResidentsFeature.director().entityOf(r.id());
				ctx.check(npc != null, label + " (" + r.displayName() + ")");
				if (npc != null) {
					npcId = npc.getId();
					npc.setNoAi(true);
					p.teleportTo(TrapaniWorld.level(s), npc.getX() + 1.5, npc.getY(), npc.getZ() + 0.5, Set.of(), 90f, 0f, true);
					ResidentHooks.fireInteract(p, npc, r);
				}
			});
			return true;
		};
	}

	private static void chooseOption(ClientAutotest.Context ctx, String option) {
		if (ctx.mc.gui.screen() instanceof DialogueScreen screen) {
			boolean offered = screen.view().options().stream().anyMatch(o -> o.id().equals(option));
			ctx.check(offered, "option offered: " + option + (offered ? "" : " among " + screen.view().options().stream().map(DialoguePayloads.View.Opt::id).toList()));
		} else {
			ctx.fail("no conversation open for option " + option);
		}
		ClientPlayNetworking.send(new DialoguePayloads.Choice(npcId, option));
	}
}
