package it.trapanimafia.ombre;

import it.trapanimafia.core.Antiusura;
import it.trapanimafia.dialogue.Voci;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.ombre.Catalogo.Sostanza;
import it.trapanimafia.ombre.Serata.Offerte;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** The day after (phase 30 [DD-8, DD-11]): some money that is not there any more, somebody who has paid the evening and would like it back, what the quarter says; and, after a no, now and then, a message one did not expect. Server thread. */
final class Domani {
	private static final String T = "trapani_mafia.ombre.domani.";

	private Domani() {
	}

	static void register() {
		Ombre.DOPO.add((p, s, before, after) -> {
			long day = Ombre.giorno(p);
			Taccuino.salva(p, Taccuino.conti(p).domani(day + 1, Conti.manca(after.volte(), p.getUUID().getLeastSignificantBits() ^ day * 0x2545F491L)));
			visto(p, s, day);
		});
	}

	/** If it was out in the open, whoever lives there has seen somebody who did not look well: nothing else, and never from whom. */
	private static void visto(ServerPlayer p, Sostanza s, long day) {
		if (p.level() instanceof ServerLevel city && city.canSeeSky(p.blockPosition().above())) {
			Voci.nasce("trapani_mafia.voce.ombre." + Math.floorMod(p.getUUID().hashCode() + day, 3), p.getX(), p.getZ(), day, p.getName().getString(), Voci.street(p.getX(), p.getZ()));
		}
	}

	private static Resident chi(String id) {
		try {
			return id.isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(id));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static void sms(ServerPlayer p, Resident r, String key, Object... args) {
		PhoneService.notify(p, r == null ? Component.translatable(T + "qualcuno") : Component.literal(r.identity().firstName()), "amico", Component.translatable(T + key, args));
	}

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p) {
		long day = Ombre.giorno(p);
		double hour = Taccuino.ora(p);
		Offerte o = Taccuino.offerte(p);
		if (!o.come().isEmpty() && day > o.ultima() && hour >= 11) {
			Resident r = chi(o.chi());
			if (r != null && o.ciHaPensato(day)) {
				sms(p, r, "buttata." + Math.floorMod(r.id().hashCode(), 2));
				r.relation(p.getUUID()).changeAffinity(6);
				ResidentsFeature.markDirty();
			}
			Taccuino.salva(p, o = o.passata());
		}
		Conti c = Taccuino.conti(p);
		if (c.mattina(day) && hour >= 8.5) {
			long had = EconomyService.wallet(p).total(), gone = Math.min(had, c.cents());
			if (gone > 0 && EconomyService.pay(p, gone, "trapani_mafia.ledger.mancano", "")) {
				p.sendSystemMessage(Component.translatable(T + "mancano." + Math.floorMod(day, 3L), Money.format(gone)).withStyle(ChatFormatting.GRAY));
			}
			boolean before = c.debito() > 0;
			Taccuino.salva(p, c = c.trovato(gone, o.chi(), day));
			if (c.debito() > 0 && !before) {
				sms(p, chi(c.chi()), "prestato", Money.format(c.debito()), Agenda.data(c.entro()));
			}
		}
		int asks = hour >= 18 ? c.scrive(day) : 0;
		if (asks > 0) {
			Resident r = chi(c.chi());
			sms(p, r, "chiede." + asks, Money.format(c.debito()));
			Taccuino.salva(p, c.chiesto());
			if (asks == 2) {
				if (r != null) {
					r.relation(p.getUUID()).changeTrust(-15);
					r.relation(p.getUUID()).changeAffinity(-8);
					ResidentsFeature.markDirty();
				}
				Antiusura.behind.accept(p, ""); // before anybody else offers to help
			}
		}
	}

	/** One gives it back. @return whether there was enough */
	static boolean restituisce(ServerPlayer p) {
		Conti c = Taccuino.conti(p);
		Resident r = chi(c.chi());
		if (c.debito() <= 0 || !EconomyService.pay(p, c.debito(), "trapani_mafia.ledger.restituito", r == null ? "" : r.fullName())) {
			return false;
		}
		Taccuino.salva(p, c.restituito());
		if (r != null) {
			r.relation(p.getUUID()).changeTrust(c.detto() > 1 ? 8 : 4);
			ResidentsFeature.markDirty();
			sms(p, r, c.detto() > 1 ? "grazie_tardi" : "grazie");
		}
		return true;
	}
}
