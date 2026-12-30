package it.trapanimafia.dialogue.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.dialogue.NameDayWishes;
import it.trapanimafia.dialogue.net.DialoguePayloads;
import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentHooks;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Autotest of the name days: on a citizen's name day the conversation offers the wishes, which warm the
 * relationship; the phone reminds whose name day it is among the contacts, and a call with the wishes warms it too.
 * The clock is moved to that day for the test and put back afterwards.
 */
final class NameDayAutotest {
	private static long savedTime = -1;
	private static int npcId = -1;
	private static Resident wished;
	private static Resident called;
	private static long day;
	private static int before;

	private NameDayAutotest() {
	}

	private static void run(MinecraftServer server, String command) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> { // on the Corso in the morning, where there is somebody whatever has been done before
			ctx.onServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				run(server, "time set " + ((RoutinePlanner.day(server.overworld().getOverworldClockTime()) + 1) * 24000L + 4000L));
				player.teleportTo(it.trapanimafia.world.TrapaniWorld.level(server), -529.5, it.trapanimafia.world.CityTerrain.standY(-529.5, 199.5), 199.5, Set.of(), 90f, 0f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(400));
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				CittadinoEntity npc = player.level().getEntitiesOfClass(CittadinoEntity.class, player.getBoundingBox().inflate(80),
								e -> e.resident() != null && e.resident().alive && NameDays.cycleDay(e.resident().identity().firstName()) >= 0)
						.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
				ctx.check(npc != null, "a citizen whose first name has a saint's day");
				if (npc == null) {
					return;
				}
				Resident r = npc.resident();
				int target = NameDays.cycleDay(r.identity().firstName());
				savedTime = player.level().getOverworldClockTime();
				// ten in the morning of that day of the calendar, when people answer the phone
				run(server, "time set " + ((long) target * 24000L + 4000L));
				day = RoutinePlanner.day(player.level().getOverworldClockTime());
				ctx.check(NameDays.isNameDay(r.identity().firstName(), day), "today is the name day of " + r.identity().firstName()
						+ " (" + String.join(", ", NameDays.names(CityCalendar.cycleDay(day))) + ")");
				r.relation(player.getUUID()).knowsName = true;
				wished = r;
				npcId = npc.getId();
				npc.setNoAi(true);
				Vec3 front = npc.position().add(npc.getLookAngle().scale(2.2));
				player.teleportTo(player.level(), front.x, npc.getY(), front.z, Set.of(), npc.getYRot() + 180f, 10f, true);
				ResidentHooks.fireInteract(player, npc, r);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			if (wished == null) {
				return true;
			}
			boolean open = ctx.mc.gui.screen() instanceof DialogueScreen;
			ctx.check(open && ((DialogueScreen) ctx.mc.gui.screen()).view().options().stream().anyMatch(o -> o.id().equals("auguri")),
					"on the name day the conversation offers the wishes to " + wished.displayName());
			ctx.screenshot("60-auguri-per-l-onomastico");
			ctx.onServer(server -> before = wished.relation(server.getPlayerList().getPlayers().getFirst().getUUID()).affinity);
			ClientPlayNetworking.send(new DialoguePayloads.Choice(npcId, "auguri"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			if (wished == null) {
				return true;
			}
			if (ctx.mc.gui.screen() instanceof DialogueScreen s) {
				ctx.check(!s.view().line().isBlank(), "the citizen thanks for the wishes: «" + s.view().line() + "» / " + s.view().italian());
				ctx.check(s.view().options().stream().noneMatch(o -> o.id().equals("auguri")), "the wishes are made once");
			} else {
				ctx.fail("the conversation closed after the wishes");
			}
			ctx.onServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				int after = wished.relation(player.getUUID()).affinity;
				ctx.check(after - before == NameDayWishes.BONUS && NameDayWishes.wished(wished, player.getUUID(), day),
						"the wishes warm the relationship: affinity " + before + " -> " + after);
				// a contact with the same name day: the phone's reminder, then a call with the wishes
				called = null;
				for (Resident r : ResidentsFeature.census().residents()) {
					if (r != wished && r.alive && NameDays.isNameDay(r.identity().firstName(), day)) {
						called = r;
						break;
					}
				}
				ctx.check(called != null, "another citizen with the same name day");
				if (called == null) {
					return;
				}
				Resident.Relation rel = called.relation(player.getUUID());
				rel.knowsName = true;
				rel.lastMetDay = -1;
				before = rel.affinity;
				PhoneService.addContact(player, called.id().toString(), called.displayName(), called.profession().key());
				ctx.check(NameDayWishes.remind(player, true), "the phone's calendar reminds the name day of a contact");
			});
			ClientPlayNetworking.send(new DialoguePayloads.Choice(npcId, "saluta"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			if (called == null) {
				return true;
			}
			PhoneData d = ctx.mc.player.getAttached(PhoneFeature.PHONE);
			ctx.check(d != null && d.messages().stream().anyMatch(m -> m.senderKey().equals("calendario") && m.text().contains(called.displayName())),
					"the reminder arrives in the phone: " + called.displayName());
			ClientPlayNetworking.send(new PhoneFeature.Call(called.id().toString()));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				if (called != null) {
					int after = called.relation(player.getUUID()).affinity;
					ctx.check(after - before == NameDayWishes.BONUS && NameDayWishes.wished(called, player.getUUID(), day),
							"a call on the name day carries the wishes: affinity " + before + " -> " + after);
				}
				var e = player.level().getEntity(npcId);
				if (e instanceof CittadinoEntity c) {
					c.setNoAi(false);
				}
				if (savedTime >= 0) {
					run(server, "time set " + savedTime);
				}
			});
			ctx.mc.gui.setScreen(null);
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
