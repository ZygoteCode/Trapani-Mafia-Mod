package it.trapanimafia.racket.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.dialogue.client.DialogueScreen;
import it.trapanimafia.dialogue.net.DialoguePayloads;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionWorld;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.racket.RacketData;
import it.trapanimafia.racket.RacketFeature;
import it.trapanimafia.racket.RacketService;
import it.trapanimafia.residents.ResidentHooks;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * Client entrypoint of the racket feature (only the autotest lives here): an envelope paid by the player instead
 * of the shopkeeper and delivered to the referente, the meeting of the families, and one of the endings.
 */
public final class RacketClient implements ClientModInitializer {
	private static int npcId = -1;
	private static int relationBefore;

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void setRank(ServerPlayer p, int rank) {
		Profile old = FactionsFeature.profile(p);
		FactionsFeature.setProfile(p, new Profile(true, "famiglia", Faction.COPPOLA_STORTA.id(), rank, old.reputation(), 0, old.family(),
				old.familyName(), old.flags()));
	}

	/** Goes to the mission target and opens a conversation with whoever the function picks. */
	private static void talkTo(List<Step> steps, String label, Function<MinecraftServer, Resident> who) {
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Mission m = RacketService.active(p);
				if (m != null) {
					p.teleportTo(TrapaniWorld.level(s), m.targetX() + 2.5, it.trapanimafia.world.CityTerrain.standY(m.targetX() + 2.5, m.targetZ() + 0.5), m.targetZ() + 0.5, Set.of(), 90f, 0f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			npcId = -1;
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Resident r = who.apply(s);
				CittadinoEntity e = r == null ? null : ResidentsFeature.director().entityOf(r.id());
				ctx.check(e != null, label);
				if (e != null) {
					npcId = e.getId();
					e.setNoAi(true);
					p.teleportTo(TrapaniWorld.level(s), e.getX() + 1.5, e.getY(), e.getZ() + 0.5, Set.of(), 90f, 0f, true);
					ResidentHooks.fireInteract(p, e, r);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
	}

	private static void choose(List<Step> steps, String option) {
		steps.add(ctx -> {
			if (npcId >= 0) {
				boolean offered = ctx.mc.gui.screen() instanceof DialogueScreen d && d.view().options().stream().anyMatch(o -> o.id().equals(option));
				ctx.check(offered, "option offered: " + option);
				ClientPlayNetworking.send(new DialoguePayloads.Choice(npcId, option));
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
	}

	private static Resident targetOf(MinecraftServer s) {
		Mission m = RacketService.active(player(s));
		return m == null || m.targetResident().isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(m.targetResident()));
	}

	@Override
	public void onInitializeClient() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				setRank(p, 1);
				it.trapanimafia.economy.EconomyService.earn(p, 200_000, false, "trapani_mafia.ledger.reward", ""); // who pays it for the shopkeeper needs the money
				Mission other = RacketService.active(p); // the organisation may have asked for something by itself, that same day
				if (other != null) {
					it.trapanimafia.missions.MissionsFeature.finish(p, other, "fail", false);
				}
				Mission m = RacketService.start(p, RacketService.BUSTA);
				ctx.check(m != null, "the organisation asks to collect an envelope");
				if (m != null) {
					ctx.log("envelope at " + m.args().get(0) + " (" + m.args().get(1) + ")");
				}
			});
			return true;
		});
		talkTo(steps, "the shopkeeper is at the shop", RacketClient::targetOf);
		choose(steps, "busta_paga_tu");
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				Mission m = RacketService.active(player(s));
				ctx.check(m != null && m.stage() == 1, "envelope in hand (paid by the player): now to the referente");
			});
			return true;
		});
		talkTo(steps, "the referente waits", RacketClient::targetOf);
		choose(steps, "busta_consegna");
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				RacketData d = p.getAttached(RacketFeature.RACKET);
				ctx.check(RacketService.active(p) == null && d != null && d.envelopes() == 1, "envelope delivered and counted");
				// the meeting of the families
				setRank(p, 2);
				relationBefore = FactionsFeature.relations(s).getOrDefault(FactionWorld.key(Faction.COPPOLA_STORTA, Faction.COMPARI), 0);
				ctx.check(RacketService.start(p, RacketService.RIUNIONE) != null, "the families meet on the seafront");
			});
			return true;
		});
		talkTo(steps, "a representative of another family is there", s -> FactionWorld.referente(Faction.COMPARI));
		choose(steps, "riunione_tregua");
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				int after = FactionsFeature.relations(s).getOrDefault(FactionWorld.key(Faction.COPPOLA_STORTA, Faction.COMPARI), 0);
				ctx.check(FactionsFeature.profile(p).rank() == 3, "promoted after the meeting");
				ctx.check(after > relationBefore, "the truce improves the relation: " + relationBefore + " -> " + after);
				setRank(p, 4);
				ctx.check(RacketService.start(p, RacketService.BIVIO) != null, "the crossroads is reached");
			});
			return true;
		});
		talkTo(steps, "the referente brings the boss's words", RacketClient::targetOf);
		choose(steps, "bivio_lascia");
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.screenshot("29-finale-una-vita-nuova");
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				RacketData d = p.getAttached(RacketFeature.RACKET);
				ctx.check(FactionsFeature.profile(p).faction().isEmpty(), "left the organisation");
				ctx.check(d != null && "lascia".equals(d.ending()), "ending recorded: " + (d == null ? "-" : d.ending()));
			});
			return true;
		});
		// some seconds later, the front page
		steps.add(ClientAutotest.waitTicks(280));
		steps.add(ctx -> {
			ctx.check(ctx.mc.gui.screen() instanceof it.trapanimafia.personaggi.client.GazzettaScreen, "the ending is on the front page of the Gazzetta");
			ctx.screenshot("29b-finale-in-prima-pagina");
			ctx.mc.gui.setScreen(null);
			return true;
		});
		ClientAutotest.scenario("city", steps);
		ProvinceLetterAutotest.register();
	}
}
