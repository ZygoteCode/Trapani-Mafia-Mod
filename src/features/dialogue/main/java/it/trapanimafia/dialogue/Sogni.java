package it.trapanimafia.dialogue;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Personal goals (phase 16 [NC-29]): who likes the player enough tells what they hope for, always the same thing, their own: a shop of their own, the
 * grandson out of the wrong company, the son back from the North, the Granata up a division, the corner pitch given back to the children.
 */
public final class Sogni implements DialogueOptions.Provider {
	public static final int DREAMS = 12, AFFINITY = 15;

	static void register() {
		DialogueOptions.register(new Sogni());
	}

	/** The dream of a resident: one of the list, from their hash, the young and the old dreaming different things. */
	public static int dream(Resident r) {
		int age = r.identity().age();
		long h = CityHash.mix(r.id().getMostSignificantBits() ^ 0x5096A1L);
		int base = age < 30 ? 0 : age < 60 ? 4 : 8;
		return base + (int) Math.floorMod(h, 4L);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.identity().age() >= 14 && r.relation(p.getUUID()).affinity >= AFFINITY) {
			out.add(new DialogueOptions.Option("sogno", Component.translatable("trapani_mafia.sogni.domanda"), 33));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"sogno".equals(id)) {
			return null;
		}
		String key = "trapani_mafia.sogni." + dream(r);
		String it = ModLang.text("it_it", key), en = ModLang.text("en_us", key), scn = ModLang.text("scn_it", key);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> it;
			case "en" -> en;
			default -> scn;
		};
		return DialogueOptions.Reply.of(new Spoken(main, it, en, "comune"));
	}
}
