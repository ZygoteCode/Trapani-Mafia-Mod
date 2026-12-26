package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * What happens to a player from the door of the hospital on (phase 27 [OS-7...OS-12, OS-28]): they are looked at, they are told what it was in plain words, it is written on their telephone; nothing they had is lost. Server thread.
 */
public final class Accoglienza {
	/** What one pays for a white code, in cents: nothing for the others. */
	static final long TICKET = 2_500;

	private Accoglienza() {
	}

	/** Whether a player is in the hands of a hospital. */
	static boolean inCorso(ServerPlayer p) {
		return false;
	}

	/** Which one, empty for none. */
	static String dove(ServerPlayer p) {
		return SaluteServer.di(p).affidato();
	}

	static void esce(ServerPlayer p) {
	}

	/** Through the door, on a stretcher; or on foot with the crew, where no ambulance could come. */
	static void arriva(ServerPlayer p, Soccorso s, boolean piedi) {
		Soccorsi.sveglia(p);
		entra(p, s.dove.verso(), s.condizione, piedi);
	}

	/** One has not waited. */
	static void salta(ServerPlayer p, Soccorso s) {
		Condizione c = SaluteServer.di(p).cosa();
		Presidio to = s != null ? s.dove.verso() : Destinazione.scegli(c == null ? Condizione.di("svenimento") : c, p.getX(), p.getZ(), CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime())).verso();
		entra(p, to, SaluteServer.di(p).condizione(), true);
	}

	/** One had left the game meanwhile. */
	static void riprende(ServerPlayer p) {
		Presidio to = Presidio.di(SaluteServer.di(p).affidato());
		entra(p, to == null ? Presidio.di(Presidio.TRAPANI) : to, SaluteServer.di(p).condizione(), true);
	}

	/** Everything in one go: at the door, looked after, with the paper in one's hand. */
	private static void entra(ServerPlayer p, Presidio to, String condition, boolean shut) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		if (city == null) {
			return;
		}
		if (shut) {
			SaluteServer.stacco(p, Soccorso.BUIO, Component.literal(to.nome()), Component.translatable("trapani_mafia.sanita.sveglio"));
		}
		int[] ps = to.ps();
		p.stopRiding();
		p.teleportTo(city, ps[0] + 0.5, CityTerrain.standY(ps[0] + 0.5, ps[1] + 0.5) + 0.1, ps[1] + 0.5, Set.of(), p.getYRot(), 0f, true);
		dimetti(p, to, condition);
	}

	/** The end of it: what it was, what one pays, what is written. */
	static void dimetti(ServerPlayer p, Presidio where, String condition) {
		Condizione c = Condizione.di(condition);
		long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		p.setHealth(Math.max(p.getHealth(), Svenimento.SVEGLIO));
		Salute s = SaluteServer.di(p).affidata("");
		if (c == null) {
			SaluteServer.metti(p, s);
			return;
		}
		long due = c.livello() == 5 && EconomyService.pay(p, TICKET, "trapani_mafia.ledger.ticket_ps", where.nome()) ? TICKET : 0;
		s = s.curata(SaluteServer.ora(p)).ricorda(new Salute.Episodio(day, CityCalendar.hour(clock), where.id(), condition, c.livello(), c.esito().key(), c.esami().stream().map(Condizione.Esame::key).toList(), due));
		if (!c.cura().isEmpty()) {
			s = s.prescritta(c.cura(), day);
		}
		SaluteServer.metti(p, s);
		p.sendSystemMessage(Component.translatable(c.referto()).withStyle(ChatFormatting.GREEN));
		if (due > 0) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.ticket", Money.format(due)).withStyle(ChatFormatting.GRAY));
		}
	}

	/** Looked after where they were, or left there because they would not come. */
	static void sulPosto(ServerPlayer p, Soccorso s) {
		Condizione c = s.cosa();
		Soccorsi.sveglia(p);
		if (c != null && c.livello() >= 4) {
			SaluteServer.metti(p, SaluteServer.di(p).curata(SaluteServer.ora(p)));
			p.setHealth(Math.max(p.getHealth(), Svenimento.SVEGLIO));
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.sul_posto").withStyle(ChatFormatting.GREEN));
		} else {
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.rifiuto").withStyle(ChatFormatting.YELLOW));
		}
	}

	/** Who has asked not to go through all this is only told so. */
	static void riassunto(ServerPlayer p, String condition) {
		SaluteServer.stacco(p, 60, Component.translatable("trapani_mafia.sanita.curato"), Component.empty());
		p.setHealth(Math.max(p.getHealth(), Svenimento.SVEGLIO));
		SaluteServer.metti(p, SaluteServer.di(p).guarita());
		p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.curato").withStyle(ChatFormatting.GREEN));
	}

	/** One of the town has been taken away: they will be back in some days. */
	static void residente(ServerLevel city, UUID who, Soccorso s) {
	}

	static List<String> nomi() {
		return Presidio.tutti().stream().map(Presidio::nome).toList();
	}
}
