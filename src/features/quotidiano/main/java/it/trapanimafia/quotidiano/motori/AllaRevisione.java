package it.trapanimafia.quotidiano.motori;

import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.motori.Libretto.Carta;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.Carburante;
import it.trapanimafia.vehicles.Danni;
import it.trapanimafia.vehicles.VehicleEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The check-up at the garage (phase 32 [AD-15]): one drives it oneself, twice along the street, and brakes at the word; or leaves the keys and goes to the bar. The sheet says what is wrong, and one comes back. Server thread.
 */
final class AllaRevisione implements DialogueOptions.Provider {
	/** A trial under way. */
	private static final class Giro {
		final UUID auto;
		final double x, z;
		final long cominciata;
		int prove, migliore, corre, conta = -1;

		Giro(VehicleEntity v, long now) {
			auto = v.getUUID();
			x = v.getX();
			z = v.getZ();
			cominciata = now;
		}
	}

	private static final int TEMPO = 20 * 240, PROVE = 2, AL_BAR = 20 * 25;
	private static final double LONTANO = 260;
	private static final Map<UUID, Giro> ORA = new HashMap<>();

	private AllaRevisione() {
	}

	static void register() {
		DialogueOptions.register(new AllaRevisione());
	}

	static void clear() {
		ORA.clear();
	}

	/** The vehicle by the door that has a check-up due within the month, or already late. */
	private static VehicleEntity mezzo(ServerPlayer p) {
		long day = Vita.giorno(p);
		return p.level().getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(18), v -> p.getUUID().equals(v.owner()) && Carburante.counts(v.kind()) && Scadenze.libretto(p.level().getServer(), v.getUUID(), day).restano(Carta.REVISIONE, day) <= 7).stream()
				.findFirst().orElse(null);
	}

	private static long prezzo() {
		return Dati.intero("motori", "revisione", "officina");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Scadenze.attive() && Danni.meccanico(r) && !ORA.containsKey(p.getUUID()) && mezzo(p) != null) {
			out.add(new DialogueOptions.Option("revisione", Component.translatable(Scadenze.K + "revisione.chiedi", Money.format(prezzo())), 46));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("revisione")) {
			return null;
		}
		VehicleEntity v = mezzo(p);
		if (v == null) {
			return new DialogueOptions.Reply(null, true);
		}
		if (EconomyService.wallet(p).total() < prezzo()) {
			return new DialogueOptions.Reply(Spoken.key(Scadenze.K + "revisione.soldi"), true);
		}
		UUID which = v.getUUID();
		Scelte.chiedi(p, Component.translatable(Scadenze.K + "revisione"), Component.translatable(Scadenze.K + "revisione.come"), List.of(new Scelte.Opzione(Component.translatable(Scadenze.K + "revisione.guido"), who -> comincia(who, which)),
				new Scelte.Opzione(Component.translatable(Scadenze.K + "revisione.bar"), who -> alBar(who, which))));
		return new DialogueOptions.Reply(Spoken.key(Scadenze.K + "revisione.dice"), true);
	}

	private static void comincia(ServerPlayer p, UUID which) {
		if (((ServerLevel) p.level()).getEntity(which) instanceof VehicleEntity v && EconomyService.pay(p, prezzo(), "trapani_mafia.ledger.revisione", "trapani_mafia.controparte.officina")) {
			ORA.put(p.getUUID(), new Giro(v, p.level().getGameTime()));
			Vita.scrive(p, ChatFormatting.AQUA, "scadenze.revisione.sali");
		}
	}

	/** The keys left on the counter: he drives, and he has always had the same foot. */
	private static void alBar(ServerPlayer p, UUID which) {
		if (EconomyService.wallet(p).total() < prezzo()) {
			Vita.sotto(p, ChatFormatting.YELLOW, "anagrafe.msg.soldi");
			return;
		}
		Vita.scrive(p, ChatFormatting.AQUA, "scadenze.revisione.aspetta");
		UUID who = p.getUUID();
		TrapaniScheduler.later(AL_BAR, server -> {
			ServerPlayer still = server.getPlayerList().getPlayer(who);
			if (still != null && ((ServerLevel) still.level()).getEntity(which) instanceof VehicleEntity v) {
				// paid when it is done: whoever has left the world meanwhile has lost nothing
				if (EconomyService.pay(still, prezzo(), "trapani_mafia.ledger.revisione", "trapani_mafia.controparte.officina")) {
					esito(still, v, Prova.freni(20, v.condition()));
				} else {
					Vita.sotto(still, ChatFormatting.YELLOW, "anagrafe.msg.soldi");
				}
			} else if (still != null) {
				Vita.scrive(still, ChatFormatting.GOLD, "scadenze.revisione.sparita");
			}
		});
	}

	static void tick(ServerLevel city) {
		for (Map.Entry<UUID, Giro> e : Map.copyOf(ORA).entrySet()) {
			Giro g = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p == null || p.level() != city || city.getGameTime() - g.cominciata > TEMPO || !(city.getEntity(g.auto) instanceof VehicleEntity v) || Math.hypot(v.getX() - g.x, v.getZ() - g.z) > LONTANO) {
				ORA.remove(e.getKey());
				if (p != null) {
					Vita.scrive(p, ChatFormatting.GOLD, "scadenze.revisione.persa");
				}
				continue;
			}
			if (v.getControllingPassenger() != p) {
				g.corre = 0;
				g.conta = -1;
				continue;
			}
			double pace = v.passo();
			if (g.conta < 0) {
				g.corre = pace > v.kind().maxSpeed() * 1.1 ? g.corre + 1 : 0;
				if (g.corre == 1) {
					Vita.sotto(p, ChatFormatting.AQUA, "scadenze.revisione.piano");
				}
				if (g.corre > 24 && p.getRandom().nextInt(14) == 0) { // now
					g.conta = 0;
					Vita.suona(p, QuotidianoSuoni.FISCHIO, 1, 1);
					p.connection.send(new ClientboundSetTitlesAnimationPacket(0, 16, 6));
					p.connection.send(new ClientboundSetSubtitleTextPacket(Component.empty()));
					p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(Scadenze.K + "revisione.frena").withStyle(ChatFormatting.RED)));
				}
				continue;
			}
			g.conta++;
			if (pace < 0.02 || g.conta > 120) {
				int how = Prova.freni(g.conta, v.condition());
				g.migliore = Math.max(g.migliore, how);
				g.prove++;
				g.conta = -1;
				g.corre = 0;
				Vita.scrive(p, how >= Dati.intero("motori", "revisione", "soglia_freni") ? ChatFormatting.GREEN : ChatFormatting.GOLD, "scadenze.revisione.prova", g.prove, PROVE, how);
				if (g.prove >= PROVE) {
					ORA.remove(e.getKey());
					esito(p, v, g.migliore);
				}
			}
		}
	}

	/** The sheet with the stamp, or with what there is to mend. */
	private static void esito(ServerPlayer p, VehicleEntity v, int best) {
		long day = Vita.giorno(p);
		Prova.Esito how = Prova.esito(best, v.condition());
		List<String> wrong = Prova.difetti(best, v.condition());
		net.minecraft.network.chat.MutableComponent list = Component.empty();
		for (int k = 0; k < wrong.size(); k++) {
			list.append(k == 0 ? "" : ", ").append(Component.translatable(Scadenze.K + "difetto." + wrong.get(k)));
		}
		if (how == Prova.Esito.RIPETERE) {
			Vita.suona(p, QuotidianoSuoni.TIMBRO, 0.8f, 0.7f);
			PhoneService.notify(p, Component.translatable("trapani_mafia.controparte.officina"), "scadenze", Component.translatable(Scadenze.K + "revisione.ripetere", list));
			return;
		}
		Libretto l = Scadenze.libretto(p.level().getServer(), v.getUUID(), day).rinnovata(Carta.REVISIONE, day);
		Scadenze.salva(p.level().getServer(), l);
		Vita.suona(p, QuotidianoSuoni.TIMBRO, 1, 1);
		PhoneService.notify(p, Component.translatable("trapani_mafia.controparte.officina"), "scadenze", how == Prova.Esito.REGOLARE ? Component.translatable(Scadenze.K + "revisione.regolare", l.restano(Carta.REVISIONE, day))
				: Component.translatable(Scadenze.K + "revisione.con_note", l.restano(Carta.REVISIONE, day), list));
	}
}
