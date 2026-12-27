package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Set;

/**
 * What one may say to who is unwell in the street, to the lifeguard, to who has come home with a plaster, to who is in a bed since yesterday (phase 27 [OS-17, OS-30, OS-31]). Server thread.
 */
final class OpzioniStrada implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.casi.";
	private static final Oggi BUONO = new Oggi("casi_aiuto");
	/** For which of them some water and somebody beside are a good part of the cure. */
	private static final Set<String> BASTA_POCO = Set.of("caldo", "malore", "caduta", "scooter", "incidente", "lavoro", "mare", "tavola", "capodanno");

	static void register() {
		DialogueOptions.register(new OpzioniStrada());
	}

	private static DialogueOptions.Option o(String id, int order) {
		return new DialogueOptions.Option("casi_" + id, Component.translatable(K + "opzione." + id), order);
	}

	private static DialogueOptions.Reply r(String key, Object... args) {
		return DialogueOptions.Reply.of(Spoken.key(K + key, args));
	}

	private static double ora(ServerPlayer p) {
		return Ricoveri.ora(p.level().getServer());
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return Emergenze.di(r.id()) != null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Emergenze.Scena s = Emergenze.di(r.id());
		if (s != null) {
			out.add(o("come", 0));
			if (s.ambulanza && !s.chiamato) {
				out.add(o("118", 1));
			}
			if (BASTA_POCO.contains(s.tipo) && !p.getUUID().equals(s.aiuto)) {
				out.add(o("acqua", 2));
			}
			return;
		}
		if (Spiaggia.bagnino(npc, r) != null) {
			Condizione c = SaluteServer.di(p).cosa();
			if (c != null && !SaluteServer.di(p).curato() && Spiaggia.SUO.contains(c.id())) {
				out.add(o("bagnino_aiuto", 0));
			}
			out.add(o("bagnino_mare", 5));
			return;
		}
		Ricoveri.Ricovero had = Ricoveri.di(r.id());
		if (had != null && had.dentro(ora(p)) && Turni.degente(r.id())) {
			out.add(o("letto", 0));
		} else if (!Ricoveri.segno(r.id(), ora(p)).isEmpty()) {
			out.add(o("segno", 6));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("casi_") || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		Emergenze.Scena s = Emergenze.di(r.id());
		int one = Math.floorMod(r.id().hashCode() + (int) day, 2);
		switch (id.substring(5)) {
			case "come" -> {
				return s == null ? null : r(s.aTerra ? "terra." + one : s.tipo + "." + (1 - Math.floorMod(s.chi.hashCode(), 2)));
			}
			case "118" -> {
				if (s == null || s.chiamato) {
					return null;
				}
				Soccorso sent = Emergenze.chiama(city, new Emergenze.Una(s.chi, s.condizione, s.x + 0.5, s.z + 0.5), p.getUUID());
				if (sent == null) {
					return r("occupate");
				}
				bravo(p, r, day);
				p.sendSystemMessage(Component.translatable(K + "arriva", sent.mezzo.da().nome(), Malori.sa.test(p) ? Math.max(2, sent.mezzo.minuti() * 7 / 10) : sent.mezzo.minuti()).withStyle(net.minecraft.ChatFormatting.AQUA));
				if (Malori.sa.test(p)) {
					p.sendSystemMessage(Component.translatable(K + "chiara").withStyle(net.minecraft.ChatFormatting.GREEN));
				}
				return r("chiamato." + one);
			}
			case "acqua" -> {
				if (s == null) {
					return null;
				}
				Emergenze.acqua(p, s);
				bravo(p, r, day);
				return r("acqua." + one);
			}
			case "bagnino_aiuto" -> {
				Salute mine = SaluteServer.di(p);
				if (mine.cosa() == null || !Spiaggia.SUO.contains(mine.condizione())) {
					return null;
				}
				SaluteServer.metti(p, mine.curata(SaluteServer.ora(p)));
				SaluteServer.dici(p);
				String what = mine.condizione();
				return r("bagnino." + (what.equals("medusa") || what.equals("riccio") ? what : what.equals("colpo_di_calore") ? "caldo" : "altro"));
			}
			case "bagnino_mare" -> {
				return r("bagnino.mare." + Math.floorMod(day + r.id().hashCode(), 4));
			}
			case "segno" -> {
				Ricoveri.Ricovero had = Ricoveri.di(r.id());
				return had == null ? null : p.getUUID().toString().equals(had.aiuto()) ? r("segno.aiuto." + one) : r("segno." + had.cosa().segno() + "." + one);
			}
			case "letto" -> {
				Ricoveri.Ricovero had = Ricoveri.di(r.id());
				boolean mine = had != null && p.getUUID().toString().equals(had.aiuto());
				if (mine) {
					bravo(p, r, day);
				}
				return r(mine ? "letto.aiuto." + one : "letto." + Math.floorMod(r.id().hashCode() + day, 4L));
			}
			default -> {
				return null;
			}
		}
	}

	/** Once a day for each of them the town thinks a little better of who has stopped. */
	private static void bravo(ServerPlayer p, Resident r, long day) {
		String who = p.getUUID() + "/" + r.id();
		if (BUONO.getOrDefault(who, Long.MIN_VALUE) != day) {
			BUONO.put(who, day);
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, Malori.sa.test(p) ? 2 : 1));
		}
	}
}
