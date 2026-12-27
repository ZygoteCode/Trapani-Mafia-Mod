package it.trapanimafia.ombre;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Serd;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * The parish between one door and the other (phase 30 [DD-38]): the priest listens, says whom to ask, goes along if one likes; on Sundays, from the churchyard, somebody says when the chairs are out. Nothing is asked for in exchange, and no
 * scene of the other kind ever takes place near a church ({@link Serata#vietato}). Server thread.
 */
final class Ponte implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.ombre.ponte.";
	private static final Oggi SENTITO = new Oggi("ombre_sagrato"), PARLATO = new Oggi("ombre_parroco");
	private static final double SAGRATO = 14;

	static void register() {
		DialogueOptions.register(new Ponte());
	}

	/** Every five seconds: on Sundays, from ten to half past twelve, whoever stands before one of the churches hears it once. */
	static void tick(ServerPlayer p, long day, double hour) {
		if (CityCalendar.weekday(day) != 6 || hour < 10 || hour >= 12.5 || SENTITO.getOrDefault(p.getUUID(), -1L) == day || CityCalendar.solemn(day)) {
			return;
		}
		if (Silenzio.parrocchie().stream().anyMatch(c -> Math.hypot(c.sagrato()[0] + 0.5 - p.getX(), c.sagrato()[1] + 0.5 - p.getZ()) < SAGRATO)) {
			SENTITO.put(p.getUUID(), day);
			p.sendSystemMessage(Component.translatable(T + "sagrato." + Math.floorMod(Math.floorDiv(day, 7L), 3L)).withStyle(ChatFormatting.GOLD));
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.profession() != Profession.PRETE || Perdita.saluto(Ombre.giorno(p))) {
			return;
		}
		out.add(new DialogueOptions.Option("ponte_altri", Component.translatable(T + "opzione.altri"), 30));
		if (!TrapaniConfig.get().gameplay.schoolMode && !Ombre.di(p).mai()) {
			out.add(new DialogueOptions.Option("ponte_io", Component.translatable(T + "opzione.io"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("ponte_") || r.profession() != Profession.PRETE) {
			return null;
		}
		long day = Ombre.giorno(p);
		if (id.equals("ponte_io")) {
			if (PARLATO.getOrDefault(p.getUUID(), -1L) != day) {
				PARLATO.put(p.getUUID(), day);
				Ombre.salva(p, Ombre.di(p).aiuta(10, 2));
			}
			TrapaniScheduler.later(10, server -> Pagine.mostra(p, "percorso:caritas"));
			return new DialogueOptions.Reply(Spoken.key(T + "io"), true);
		}
		Serd.Sede s = Serd.vicina(p.getX(), p.getZ());
		TrapaniScheduler.later(10, server -> Pagine.portami(p, Component.translatable(PaginaPercorso.T + "sede", s.nome()), s.x(), s.z()));
		return new DialogueOptions.Reply(Spoken.key(T + "altri." + Math.floorMod(day, 3L)), true);
	}
}
