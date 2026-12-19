package it.trapanimafia.racket.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.dialogue.client.DialogueScreen;
import it.trapanimafia.dialogue.net.DialoguePayloads;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.factions.ProvinceWorld;
import it.trapanimafia.factions.ProvincialGroup;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.missions.PizzinoItem;
import it.trapanimafia.racket.ProvinceMessage;
import it.trapanimafia.residents.ResidentHooks;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Autotest of «Il messaggio per la provincia»: a referente of the Signori della Busta gets a sealed letter for a
 * group of the province; the group's car waits at the edge of the comune and the sealed letter brings the group
 * closer. A second letter is opened on the way (the mission notices) and handed to an officer on duty: the career
 * ends and an operation of the DDA against the group or its network makes the news of the day.
 */
final class ProvinceLetterAutotest {
	private static String missionId = "";
	private static ProvincialGroup group;
	private static int relationBefore;
	private static int npcId = -1;
	/** Where the player stood before the letters: the tests that follow (homes on offer) need the town around. */
	private static double[] start;

	private ProvinceLetterAutotest() {
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void joinBusta(ServerPlayer p) {
		Profile old = FactionsFeature.profile(p);
		FactionsFeature.setProfile(p, new Profile(true, "famiglia", Faction.BUSTA.id(), 2, old.reputation(), 0, old.family(), old.familyName(),
				List.of()));
	}

	private static ItemStack letter(ServerPlayer p, String id) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (st.is(MissionsFeature.PIZZINO) && PizzinoItem.mission(st).equals(id)) {
				return st;
			}
		}
		return ItemStack.EMPTY;
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		// the first letter: delivered sealed at the car
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				start = new double[]{p.getX(), p.getY(), p.getZ()};
				joinBusta(p);
				s.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "trapani famiglia incarico " + ProvinceMessage.TEMPLATE);
				Mission m = ProvinceMessage.active(p);
				ctx.check(m != null, "the boss sends a letter to the province");
				if (m == null) {
					return;
				}
				missionId = m.id();
				group = ProvinceMessage.group(m);
				ctx.check(group != null, "the letter has an addressee: " + group);
				ItemStack st = letter(p, m.id());
				ctx.check(!st.isEmpty() && PizzinoItem.isSealed(st), "a sealed letter in the pocket");
				CityRepository.Loaded city = CityRepository.get();
				CityPlaces.Here here = CityPlaces.describe(city, m.targetX() + 0.5, m.targetZ() + 0.5);
				ctx.check(city.data().comune().containsBlock(m.targetX(), m.targetZ()), "the car waits inside the comune of Trapani: "
						+ here.street() + " (" + here.quarter() + ")");
				ctx.log("letter for " + group + " (" + m.args().get(2) + "), car in " + here.street());
				if (group != null) {
					relationBefore = ProvinceWorld.relation(FactionsFeature.province(s), group, Faction.BUSTA);
				}
				p.teleportTo(TrapaniWorld.level(s), m.targetX() + 22.5, it.trapanimafia.world.CityTerrain.standY(m.targetX() + 22.5, m.targetZ() + 0.5), m.targetZ() + 0.5, Set.of(), 90f, 0f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Mission m = ProvinceMessage.active(p);
				if (m == null) {
					ctx.check(false, "the letter mission is still open on the way");
					return;
				}
				List<VehicleEntity> cars = TrapaniWorld.level(s).getEntitiesOfClass(VehicleEntity.class,
						new AABB(m.targetX() - 12, it.trapanimafia.world.CityTerrain.standY(m.targetX(), m.targetZ()) - 8, m.targetZ() - 12, m.targetX() + 12, it.trapanimafia.world.CityTerrain.standY(m.targetX(), m.targetZ()) + 8, m.targetZ() + 12),
						VehicleEntity::isParked);
				ctx.check(!cars.isEmpty(), "the car of the province waits by the road");
				// the title of the previous ending would cover the scene
				p.connection.send(new net.minecraft.network.protocol.game.ClientboundClearTitlesPacket(true));
				if (!cars.isEmpty()) {
					VehicleEntity car = cars.getFirst();
					// a few steps away, looking at the car
					double x = car.getX() + 7, z = car.getZ() + 3;
					float yaw = (float) Math.toDegrees(Math.atan2(-(car.getX() - x), car.getZ() - z));
					p.teleportTo(TrapaniWorld.level(s), x, it.trapanimafia.world.CityTerrain.standY(x, z), z, Set.of(), yaw, 12f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(50));
		steps.add(ctx -> {
			ctx.screenshot("64-la-macchina-della-provincia");
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Mission m = ProvinceMessage.active(p);
				if (m != null) {
					p.teleportTo(TrapaniWorld.level(s), m.targetX() + 0.5, it.trapanimafia.world.CityTerrain.standY(m.targetX() + 0.5, m.targetZ() + 0.5), m.targetZ() + 0.5, Set.of(), 90f, 0f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ctx.check(ProvinceMessage.active(p) == null && MissionsFeature.log(p).history().contains(ProvinceMessage.TEMPLATE + ":ok"),
						"the sealed letter changes hands at the car");
				ctx.check(letter(p, missionId).isEmpty(), "the letter is no longer in the pocket");
				if (group != null) {
					int after = ProvinceWorld.relation(FactionsFeature.province(s), group, Faction.BUSTA);
					ctx.check(after > relationBefore, "the group and the Signori della Busta get closer: " + relationBefore + " -> " + after);
				}
			});
			return true;
		});
		// the second letter: back in town (the chunks load), opened on the way, and handed to the Carabinieri
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				if (start != null) {
					p.teleportTo(TrapaniWorld.level(s), start[0], start[1], start[2], Set.of(), 90f, 0f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Mission m = ProvinceMessage.start(p);
				ctx.check(m != null, "a second letter for the province");
				if (m == null) {
					return;
				}
				missionId = m.id();
				group = ProvinceMessage.group(m);
				ItemStack st = letter(p, m.id());
				int slot = p.getInventory().findSlotMatchingItem(st);
				if (slot >= 0) {
					p.getInventory().setItem(slot, ItemStack.EMPTY);
				}
				ItemStack held = p.getItemInHand(InteractionHand.MAIN_HAND).copy();
				p.setItemInHand(InteractionHand.MAIN_HAND, st);
				p.setShiftKeyDown(true);
				st.use(p.level(), p, InteractionHand.MAIN_HAND);
				p.setShiftKeyDown(false);
				Mission opened = ProvinceMessage.active(p);
				ctx.check(!PizzinoItem.isSealed(p.getItemInHand(InteractionHand.MAIN_HAND)), "crouching, the seal is broken and the letter read");
				ctx.check(opened != null && opened.stage() == 1, "the mission knows the letter was opened");
				if (!held.isEmpty()) {
					p.getInventory().add(held);
				}
				// an officer on duty
				// on duty if anyone is at this hour; otherwise the first officer is called in (the test is about the letter)
				Resident onDuty = null, any = null;
				for (Resident r : ResidentsFeature.census().residents()) {
					if (r.alive && r.profession().lawEnforcement()) {
						any = any == null ? r : any;
						if (r.activity == Activity.WORK) {
							onDuty = r;
							break;
						}
					}
				}
				if (onDuty == null && any != null) {
					any.activity = Activity.WORK;
					onDuty = any;
				}
				CittadinoEntity officer = onDuty == null ? null : ResidentsFeature.director().materializeAt(TrapaniWorld.level(s), onDuty,
						new net.minecraft.core.BlockPos(p.getBlockX() + 2, p.getBlockY(), p.getBlockZ()), 600);
				ctx.check(officer != null, "an officer on duty can be reached");
				npcId = -1;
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
			if (npcId >= 0) {
				boolean offered = ctx.mc.gui.screen() instanceof DialogueScreen d && d.view().options().stream().anyMatch(o -> o.id().equals("lettera_denuncia"));
				ctx.check(offered, "the officer can take the letter");
				ClientPlayNetworking.send(new DialoguePayloads.Choice(npcId, "lettera_denuncia"));
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Profile profile = FactionsFeature.profile(p);
				ctx.check(MissionsFeature.log(p).history().contains(ProvinceMessage.TEMPLATE + ":denounced"), "the letter goes to the DDA");
				ctx.check(profile.faction().isEmpty() && profile.has("collaboratore_giustizia"), "the career is over: a collaborator of justice");
				ctx.check(letter(p, missionId).isEmpty(), "the letter was handed over");
				long day = RoutinePlanner.day(s.overworld().getOverworldClockTime());
				String news = ProvinceWorld.news(FactionsFeature.province(s), day);
				ctx.check(news != null && news.startsWith("trapani_mafia.news.province.operation_report|="),
						"an operation of the DDA makes the news of the day: " + news);
				if (news != null) {
					String text = it.trapanimafia.phone.client.PhoneClient.headline(news).getString();
					ctx.check(!text.contains("%") && !text.contains("trapani_mafia."), "the news app shows it: " + text);
				}
				var e = p.level().getEntity(npcId);
				if (e instanceof CittadinoEntity ce) {
					ce.setNoAi(false);
				}
			});
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
