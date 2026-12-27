package it.trapanimafia.silvestro;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.events.chiesa.Parrocchie;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.guide.Messe;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The churches on those two days (phase 31 [CB-23]): the evening mass of the thirty-first ends with the Te Deum, that gives thanks for the year; the first mass of the new one prays for peace. The hours are those each parish has; no noise near
 * them, and nothing here is a joke. Server thread.
 */
final class InChiesa {
	private static final String T = "trapani_mafia.silvestro.chiesa.";
	private static final Oggi SENTITO = new Oggi("te_deum"), PRIMA = new Oggi("prima_messa");

	private InChiesa() {
	}

	static void register() {
		Agenda.register((p, from, to, out) -> {
			for (long d = from; d <= to; d++) {
				if (SanSilvestro.di(d) == Fase.SILVESTRO) {
					out.accept(new Agenda.Impegno(d, -1, Agenda.Tipo.FESTA, Component.translatable("trapani_mafia.silvestro.agenda.silvestro")));
					Piazza here = Piazza.di(Libretto.comune(p));
					Piazza square = here == null ? Piazza.di("trapani") : here;
					out.accept(new Agenda.Impegno(d, square.dalle(), Agenda.Tipo.FESTA, Component.translatable("trapani_mafia.silvestro.agenda.piazza", square.nome())));
				} else if (SanSilvestro.di(d) == Fase.PRIMO) {
					out.accept(new Agenda.Impegno(d, -1, Agenda.Tipo.FESTA, Component.translatable("trapani_mafia.silvestro.agenda.primo")));
				}
			}
		});
	}

	/** The last mass of the evening of a church, or less than nothing where there is none: that is the one with the Te Deum. Pure. */
	static double teDeum(double[] hours) {
		double last = -1;
		for (double h : hours) {
			last = h >= 16.5 ? h : last;
		}
		return last;
	}

	/** Every five seconds, for each player. */
	static void tick(ServerLevel city, ServerPlayer p, long day, double hour) {
		boolean eve = SanSilvestro.vigilia(day), first = SanSilvestro.di(day) == Fase.PRIMO;
		if (!eve && !first || city.canSeeSky(p.blockPosition().above(2))) {
			return;
		}
		Poi church = Luoghi.vicini(p.getX(), p.getZ(), 30, k -> k == PoiKind.PLACE_OF_WORSHIP).stream().findFirst().orElse(null);
		if (church == null) {
			return;
		}
		Parrocchie.Chiesa c = Parrocchie.di(church.blockX(), church.blockZ());
		double now = Messe.inCorso(c.comunita(), c.ref(), day, hour);
		if (now < 0 || c.comunita() != Messe.Comunita.PARROCCHIA) {
			return;
		}
		if (eve && now == teDeum(Messe.ore(c.comunita(), c.ref(), day)) && hour > now + Messe.dura(day) * 0.6 && SENTITO.getOrDefault(p.getUUID(), -1L) != day) {
			SENTITO.put(p.getUUID(), day);
			p.sendSystemMessage(Component.translatable(T + "te_deum").withStyle(ChatFormatting.WHITE));
		} else if (first && hour > now + Messe.dura(day) * 0.4 && PRIMA.getOrDefault(p.getUUID(), -1L) != day) {
			PRIMA.put(p.getUUID(), day);
			p.sendSystemMessage(Component.translatable(T + "pace").withStyle(ChatFormatting.WHITE));
		}
	}
}
