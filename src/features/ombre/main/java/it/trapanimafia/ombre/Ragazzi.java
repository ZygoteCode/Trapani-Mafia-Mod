package it.trapanimafia.ombre;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

/** Whoever worries for one of the young (phase 30 [DD-42]): a teacher, a parent. Nobody under age is ever part of the scene. Server thread. */
final class Ragazzi implements DialogueOptions.Provider {
	static final String T = "trapani_mafia.ombre.ragazzi.";
	/** One in so many of those who could, on a day. */
	private static final int OGNI = 6;

	static void register() {
		DialogueOptions.register(new Ragazzi());
		Pagine.register("ragazzo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Ragazzo r = Taccuino.ragazzo(p);
				return r.passo() == 0 ? null : PaginaCitta.ragazzo(insegna(r.chi()), r.scelta());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.length() == 1) {
					dice(p, action.charAt(0) - '0');
					Pagine.apri(p, "ragazzo:");
				}
			}
		});
	}

	private static Resident chi(String who) {
		try {
			return who.isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(who));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static boolean insegna(String who) {
		Resident r = chi(who);
		return r != null && r.profession() == Profession.INSEGNANTE;
	}

	private static void dice(ServerPlayer p, int what) {
		Ragazzo r = Taccuino.ragazzo(p), next = r.dice(what, Ombre.giorno(p));
		if (next.equals(r)) {
			return;
		}
		Taccuino.salva(p, next);
		Resident who = chi(r.chi());
		if (who != null) {
			who.relation(p.getUUID()).changeTrust(what == Ragazzo.NIENTE ? -6 : 8);
			who.relation(p.getUUID()).changeAffinity(what == Ragazzo.NIENTE ? -3 : 4);
			ResidentsFeature.markDirty();
		}
		if (what != Ragazzo.NIENTE) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
		}
	}

	/** Every five seconds: how it has gone. */
	static void tick(ServerPlayer p, long day, double hour) {
		Ragazzo r = Taccuino.ragazzo(p);
		if (r.passo() == 0) {
			return;
		}
		Ragazzo now = r.passa(day);
		if (hour >= 17 && hour < 21 && now.siSa(day)) {
			Resident who = chi(now.chi());
			PhoneService.notify(p, who == null ? Component.translatable(T + "mittente") : Component.literal(who.identity().firstName()), "amico", Component.translatable(T + "sms." + now.scelta()));
			now = now.chiuso(day);
		}
		if (!now.equals(r)) {
			Taccuino.salva(p, now);
		}
	}

	/** A teacher, or whoever has a child between thirteen and seventeen. */
	private static boolean pensieri(Resident r) {
		return r.identity().age() >= 28 && r.faction.isEmpty() && (r.profession() == Profession.INSEGNANTE || r.family().children().stream().map(ResidentsFeature::resident).anyMatch(c -> c != null && c.alive && c.identity().age() >= 13 && c.identity().age() <= 17));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = Ombre.giorno(p);
		if (!Regole.permesso(Cosa.STORIE) || TrapaniConfig.get().gameplay.schoolMode || !Taccuino.ragazzo(p).libero(day) || Custodi.chiave(r.id()) != null || r.relation(p.getUUID()).timesMet < 1
				|| Math.floorMod(CityHash.mix(r.id().getMostSignificantBits() ^ day * 0x51ED27L), (long) OGNI) != 0 || !pensieri(r)) {
			return;
		}
		out.add(new DialogueOptions.Option("ragazzo_cosa", Component.translatable(T + "opzione"), 6));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("ragazzo_cosa") || !pensieri(r)) {
			return null;
		}
		Taccuino.salva(p, Taccuino.ragazzo(p).ascolta(r.id().toString(), Ombre.giorno(p)));
		TrapaniScheduler.later(10, server -> Pagine.mostra(p, "ragazzo:"));
		return new DialogueOptions.Reply(Spoken.key(T + "voce"), true);
	}
}
