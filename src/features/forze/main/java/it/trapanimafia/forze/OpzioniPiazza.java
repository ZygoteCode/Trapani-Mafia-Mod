package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;

/** What one asks of who is at a ceremony, and only that ({@link DialogueOptions.Provider#alone}); and of the men of a certain age, how the draft was (phase 28 [FA-11, FA-12, FA-16, FA-17]). */
final class OpzioniPiazza implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.forze.piazza.chiedi.";

	static void register() {
		DialogueOptions.register(new OpzioniPiazza());
	}

	private static DialogueOptions.Option o(String what, int order) {
		return new DialogueOptions.Option("piazza_" + what, Component.translatable(K + what), order);
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return InPiazza.parte(r.id()) != null;
	}

	/** Whether the talk may fall on the draft: at the club's table, on the two days, at the bar; elsewhere with one man in five. */
	static boolean neParla(Resident r, long day) {
		boolean theDay = Ricorrenze.oggi("unita_nazionale", day) || Ricorrenze.oggi("repubblica", day);
		if (CasermeAperte.alTavolo(r.id())) {
			return true;
		}
		return r.identity().age() >= 18 && r.profession() != it.trapanimafia.residents.model.Profession.MILITARE
				&& (Leva.di(r) != Leva.Come.MAI ? theDay || r.activity == Activity.BAR || Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ 0x4A1AL), 5L) == 0 : theDay && Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ 0x4A1AL), 3L) == 0);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String part = InPiazza.parte(r.id());
		if (part != null) {
			out.add(o("che_si_fa", 1));
			out.add(o("tu", 2));
			return;
		}
		if (Sistema.CERIMONIE.acceso() && neParla(r, CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime()))) {
			out.add(o(Leva.di(r) == Leva.Come.MAI ? "leva" : "naia", 62));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("piazza_")) {
			return null;
		}
		String what = id.substring(7);
		if (what.equals("naia") || what.equals("leva")) {
			return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, Leva.argomento(r), Map.of()).orElse(null));
		}
		String part = InPiazza.parte(r.id());
		Cerimonia.Quale q = Cerimonia.quale(CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime()));
		if (part == null || q == null) {
			return null;
		}
		return DialogueOptions.Reply.of(what.equals("che_si_fa") ? Spoken.key("trapani_mafia.forze.piazza." + q.key() + ".dice") : Dialogue.sayWith(npc, r, p, "cerimonia_" + switch (part) {
			case "picchetto", "portatori" -> "soldati";
			case "classe", "lettori" -> "ragazzi";
			case "maestra" -> "maestra";
			case "autorita" -> "autorita";
			case "banda" -> "banda";
			case "premiati" -> "premiati";
			case "vigili" -> "vigili";
			case "congedati" -> "congedati";
			default -> "pubblico";
		}, Map.of()).orElse(null));
	}
}
