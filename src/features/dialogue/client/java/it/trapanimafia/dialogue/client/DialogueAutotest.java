package it.trapanimafia.dialogue.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.dialogue.DialogueLibrary;
import it.trapanimafia.dialogue.net.DialoguePayloads;
import it.trapanimafia.residents.ResidentHooks;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Extends the "city" autotest: a full conversation with a citizen over the network. */
final class DialogueAutotest {
	private static int npcId = -1;
	private static String residentName;

	private DialogueAutotest() {
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		// on the main street, at eleven of a morning: whoever comes first there is somebody to talk to
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set 5000");
				int[] at = it.trapanimafia.world.CityRepository.get().streetMidpoint(it.trapanimafia.world.TrapaniWorld.ARRIVAL_STREET);
				player.teleportTo(it.trapanimafia.world.TrapaniWorld.level(server), at[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(at[0] + 0.5, at[1] + 0.5), at[1] + 0.5, Set.of(), 90f, 0f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			boolean[] somebody = new boolean[1];
			ctx.onServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				somebody[0] = !player.level().getEntitiesOfClass(CittadinoEntity.class, player.getBoundingBox().inflate(80), e -> e.resident() != null).isEmpty();
			});
			return somebody[0] || ctx.stepTicks > 600;
		});
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ctx.check(DialogueLibrary.get().lineCount() >= 100, "dialogue lines loaded from data packs: " + DialogueLibrary.get().lineCount());
				// the new topics of v0.3.0: a vendor's cry and the answer to the greeting of respect
				ServerPlayer first = server.getPlayerList().getPlayers().getFirst();
				CittadinoEntity any = first.level().getEntitiesOfClass(CittadinoEntity.class, first.getBoundingBox().inflate(80), e -> e.resident() != null)
						.stream().findFirst().orElse(null);
				if (any != null) {
					var cry = it.trapanimafia.dialogue.Dialogue.say(any, any.resident(), null, "abbanniata_pisci", null);
					ctx.check(cry.isPresent() && any.speaking(), "a fishmonger's cry at the market: " + cry.map(s -> "«" + s.main() + "»").orElse("none"));
					ctx.check(it.trapanimafia.dialogue.Dialogue.say(any, any.resident(), null, "sabbinirica", null).isPresent()
							&& it.trapanimafia.dialogue.Dialogue.say(any, any.resident(), null, "memoria", null).isPresent(),
							"lines for the greeting of respect and for the day of memory");
				}
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				CittadinoEntity npc = player.level().getEntitiesOfClass(CittadinoEntity.class, player.getBoundingBox().inflate(80),
						e -> e.resident() != null).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
				ctx.check(npc != null, "a citizen to talk to");
				if (npc == null) {
					return;
				}
				Resident r = npc.resident();
				residentName = r.displayName();
				npcId = npc.getId();
				npc.setNoAi(true);
				Vec3 front = npc.position().add(npc.getLookAngle().scale(2.2));
				player.teleportTo(player.level(), front.x, npc.getY(), front.z, Set.of(), npc.getYRot() + 180f, 10f, true);
				ctx.check(ResidentHooks.fireInteract(player, npc, r), "interaction handled by the dialogue feature");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			boolean open = ctx.mc.gui.screen() instanceof DialogueScreen;
			ctx.check(open, "conversation screen opened from the server payload");
			if (open) {
				DialogueScreen s = (DialogueScreen) ctx.mc.gui.screen();
				ctx.check(!s.view().line().isBlank(), "greeting line: «" + s.view().line() + "» / " + s.view().italian());
				ctx.check(s.view().options().stream().anyMatch(o -> o.id().equals("presentati")), "introduce option offered to a stranger");
				var stranger = ctx.mc.level == null ? null : ctx.mc.level.getEntity(npcId);
				ctx.check(stranger != null && !it.trapanimafia.residents.client.ResidentsClient.knowsName(stranger.getUUID()),
						"a stranger's name tag stays hidden");
				ctx.screenshot("08-dialogo-saluto");
			}
			ClientPlayNetworking.send(new DialoguePayloads.Choice(npcId, "presentati"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			if (ctx.mc.gui.screen() instanceof DialogueScreen s) {
				ctx.check(s.view().known() && s.view().name().equals(residentName), "name revealed after introductions: " + s.view().name());
				var known = ctx.mc.level == null ? null : ctx.mc.level.getEntity(npcId);
				ctx.check(known != null && it.trapanimafia.residents.client.ResidentsClient.knowsName(known.getUUID()),
						"name tag shown once introduced (contact synced to the phone)");
			} else {
				ctx.fail("screen closed after introductions");
			}
			ClientPlayNetworking.send(new DialoguePayloads.Choice(npcId, "chiacchiera"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.screenshot("09-dialogo-chiacchiera");
			ctx.onServer(server -> {
				var e = server.getPlayerList().getPlayers().getFirst().level().getEntity(npcId);
				ctx.check(e instanceof CittadinoEntity c && c.speaking(), "citizen speaks with a bubble");
				if (e instanceof CittadinoEntity c) {
					var rel = c.resident().relation(server.getPlayerList().getPlayers().getFirst().getUUID());
					ctx.check(rel.knowsName && rel.affinity > 0 && rel.timesMet == 1, "relationship updated (affinity " + rel.affinity + ")");
				}
			});
			ClientPlayNetworking.send(new DialoguePayloads.Choice(npcId, "saluta"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.check(!(ctx.mc.gui.screen() instanceof DialogueScreen), "goodbye closes the conversation");
			ctx.screenshot("10-fumetto-saluto");
			ctx.onServer(server -> {
				var e = server.getPlayerList().getPlayers().getFirst().level().getEntity(npcId);
				if (e instanceof CittadinoEntity c) {
					c.setNoAi(false);
				}
			});
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
