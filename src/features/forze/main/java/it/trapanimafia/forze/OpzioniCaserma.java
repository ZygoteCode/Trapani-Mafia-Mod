package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** What one asks of the sentry at a gate, of who serves, of who lives and works round a barracks (phase 28 [FA-5, FA-6, FA-7, FA-9]). */
final class OpzioniCaserma implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.forze.caserma.";
	private static final List<String> SENTINELLA = List.of("che_posto", "quando_apre", "bandiera", "stanco");

	static void register() {
		DialogueOptions.register(new OpzioniCaserma());
	}

	/** From how far off a fence one lives beside the barracks, in blocks. */
	private static final double ACCANTO = 170;
	private static final java.util.Map<String, String> PARLA = java.util.Map.of("vicini", "caserma_vicini", "bottega", "caserma_bottega", "vita", "caserma_militare", "casa", "caserma_casa", "uscita", "caserma_uscita", "comando", "caserma_comando");

	private static DialogueOptions.Option o(String what, int order) {
		return new DialogueOptions.Option("forze_" + what, Component.translatable(K + "chiedi." + what), order);
	}

	/** Whether somebody's door is beside a yard with people in it. */
	static boolean accanto(Resident r) {
		int x = r.home().doorX(), z = r.home().doorZ();
		var l = it.trapanimafia.world.CityRepository.ready(x, z);
		return l != null && it.trapanimafia.world.city.ZoneMilitari.contorni(l.data()).stream().anyMatch(c -> c.zona().aperta() && Math.abs(c.zona().varco()[0] - x) < 1_200 && Math.abs(c.zona().varco()[1] - z) < 1_200 && c.forma().distanceToEdge(x * 10, z * 10) < ACCANTO * 10);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String role = Custodi.ruolo(r.id());
		if (role.equals("sentinella")) {
			for (int k = 0; k < SENTINELLA.size(); k++) {
				out.add(o(SENTINELLA.get(k), k));
			}
			return;
		}
		if (r.profession() == it.trapanimafia.residents.model.Profession.MILITARE || role.equals("militare")) {
			long clock = p.level().getServer().overworld().getOverworldClockTime();
			Organico.Dove at = Organico.dove(r.id());
			if (at != null && at.numero() == 0) {
				out.add(o("comando", 3));
			}
			if (LiberaUscita.gruppo(r.id(), CityCalendar.day(clock)) >= 0 && CityCalendar.hour(clock) >= LiberaUscita.DALLE) {
				out.add(o("uscita", 4));
			}
			out.add(o("vita", 5));
			out.add(o("casa", 6));
			return;
		}
		var city = it.trapanimafia.world.CityRepository.get();
		if (r.onDuty && city != null && Indotto.negozi(city.data()).containsKey(r.work().poiRef())) {
			out.add(o("bottega", 58));
		} else if (r.identity().age() >= 14 && accanto(r)) {
			out.add(o("vicini", 59));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String what = id.startsWith("forze_") ? id.substring(6) : "";
		if (PARLA.containsKey(what)) {
			return DialogueOptions.Reply.of(it.trapanimafia.dialogue.Dialogue.sayWith(npc, r, p, PARLA.get(what), java.util.Map.of()).orElse(null));
		}
		if (!SENTINELLA.contains(what)) {
			return null;
		}
		long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		Object[] words = what.equals("bandiera") ? new Object[] {CityCalendar.clock(Orario.feriale(day) ? 8 : 9), CityCalendar.clock(Orario.tramonto(day))} : new Object[0];
		return DialogueOptions.Reply.of(Spoken.key(K + "dice." + what, words));
	}
}
