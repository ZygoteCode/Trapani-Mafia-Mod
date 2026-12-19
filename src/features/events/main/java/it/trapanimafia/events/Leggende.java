package it.trapanimafia.events;

import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The legends told on the walls (phase 16 [NC-37, NC-38]): every evening an old man of the town sits by the Bastione Conca and, to whoever asks, tells a
 * legend: the sickle that made the town, the oxen that would not move the Madonna, Eryx and Venus on the mountain, the «donne di fora» who visit clean
 * houses by night. Folklore told kindly, as the old do.
 */
final class Leggende implements DialogueOptions.Provider {
	static final double FROM = 17.5, TO = 20;
	static final int X = -785, Z = -4;

	private static UUID teller;
	private static Object tellerOf;

	static void register() {
		DialogueOptions.register(new Leggende());
		Programme.register(Leggende::duty);
	}

	/** Who tells: the eldest of the retired of the old town who still walk well, always the same. */
	static synchronized UUID teller() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (tellerOf != census) {
			tellerOf = census;
			teller = census.residents().stream().filter(r -> r.alive && r.profession() == Profession.PENSIONATO && r.identity().age() >= 70 && r.identity().age() <= 85
							&& r.faction.isEmpty() && r.home() != null && Math.hypot(r.home().doorX() - X, r.home().doorZ() - Z) < 900)
					.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0x1E66E4DAL))).map(Resident::id).orElse(null);
		}
		return teller;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		return hour >= FROM && hour < TO && r.id().equals(teller()) ? new Programme.Duty(Activity.FRESCO, X, Z) : null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.id().equals(teller())) {
			out.add(new DialogueOptions.Option("leggenda", Component.translatable("trapani_mafia.leggende.chiedi"), 20));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		return "leggenda".equals(id) ? DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "leggenda", null).orElse(null)) : null;
	}
}
