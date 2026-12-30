package it.trapanimafia.ombre;

import it.trapanimafia.armi.Largo;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.events.Mamma;
import it.trapanimafia.ombre.Fortuna.Passo;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.sanita.Serd;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The story of the twenty euros, on the server (phase 30 [DD-44]): somebody one knows a little, of a certain age. They write; or one finds them where they have their coffee, at the door on the avenue. Server thread. */
final class Venti implements DialogueOptions.Provider {
	static final String T = "trapani_mafia.ombre.fortuna.";
	private static final long PRESTITO = 2_000;
	private static final Map<UUID, int[]> DETTO = new HashMap<>();
	private static final Map<String, int[]> DOVE = new HashMap<>();

	static void clear() {
		DETTO.clear();
		DOVE.clear();
	}

	static void register() {
		DialogueOptions.register(new Venti());
		Custodi.veduta("venti", 60, 14);
		Agenda.register((p, from, to, out) -> {
			Fortuna f = Taccuino.fortuna(p);
			if (f.aperto() && f.scritto() && !f.passo().telefono() && f.giorno() >= from && f.giorno() <= to) {
				out.accept(new Agenda.Impegno(f.giorno(), f.passo().da(), Agenda.Tipo.PERSONE, t("agenda." + f.passo().id(), f.nome())));
			}
		});
		Pagine.register("fortuna", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Fortuna f = Taccuino.fortuna(p);
				int[] said = DETTO.get(p.getUUID());
				if (about.equals("dopo")) {
					return said == null ? null : PaginaFortuna.dopo(Passo.values()[said[0]], said[1], f.nome(), f.amico());
				}
				return f.aperto() && f.scritto() && (f.passo().telefono() || accanto(p, f)) ? PaginaFortuna.di(f.passo(), f.nome()) : null;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Fortuna f = Taccuino.fortuna(p);
				if (action.length() == 1 && action.charAt(0) >= '0' && action.charAt(0) <= '2' && f.aperto() && f.scritto() && (f.passo().telefono() || accanto(p, f))) {
					risponde(p, f, action.charAt(0) - '0');
				}
			}
		});
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	private static Resident chi(Fortuna f) {
		try {
			return f.chi().isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(f.chi()));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static String chiave(ServerPlayer p) {
		return "venti/" + p.getUUID().toString().substring(0, 8);
	}

	private static boolean accanto(ServerPlayer p, Fortuna f) {
		UUID who = Custodi.chi(chiave(p));
		CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
		return e != null && e.distanceTo(p) < 9 && f.ora(Ombre.giorno(p), Taccuino.ora(p));
	}

	private static void risponde(ServerPlayer p, Fortuna f, int answer) {
		if (f.passo() == Passo.VENTI && answer == 0 && !EconomyService.pay(p, PRESTITO, "trapani_mafia.ledger.prestato_amico", f.nome())) {
			p.sendOverlayMessage(Component.translatable(PaginaAmico.T + "non_basta"));
			return;
		}
		Fortuna next = f.risponde(answer, Ombre.giorno(p));
		Taccuino.salva(p, next);
		DETTO.put(p.getUUID(), new int[] {f.passo().ordinal(), answer});
		Resident r = chi(f);
		if (r != null) {
			char what = Fortuna.che(f.passo(), answer);
			r.relation(p.getUUID()).changeTrust(what == 'v' ? 8 : what == 'c' ? 1 : -3);
			r.relation(p.getUUID()).changeAffinity(what == 'v' ? 5 : what == 'c' ? 2 : -2);
			r.relation(p.getUUID()).remember("ombre_fortuna");
			ResidentsFeature.markDirty();
		}
		Pagine.apri(p, "fortuna:dopo");
	}

	// ------------------------------------------------------------------ where, by the clock

	/** Where they are for a scene, about: the place where they have their coffee, the door on the avenue. */
	private static int[] dove(Fortuna f) {
		if (f.passo() == Passo.SPORTELLO) {
			Serd.Sede s = Serd.sedi().getFirst();
			return new int[] {s.x() - 2, s.z() - 2};
		}
		Resident r = chi(f);
		return r == null ? null : r.habits().barX() != 0 || r.habits().barZ() != 0 ? new int[] {r.habits().barX(), r.habits().barZ()} : new int[] {r.home().doorX(), r.home().doorZ()};
	}

	private static Resident scegli(ServerPlayer p) {
		Resident mother = Mamma.mother(p);
		String friend = Taccuino.amico(p).chi();
		long day = Ombre.giorno(p);
		return ResidentsFeature.census().residents().stream().filter(r -> r.alive && Custodi.ADULTI.test(r) && r.identity().age() >= 45 && r.relationOrNull(p.getUUID()) != null && r.relationOrNull(p.getUUID()).affinity >= 5 && Cammino.di(r, day) == null
						&& !r.id().toString().equals(friend) && (mother == null || !r.home().equals(mother.home())))
				.max(Comparator.comparingInt((Resident r) -> r.relationOrNull(p.getUUID()).affinity).thenComparing(r -> r.id().toString())).orElse(null);
	}

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p) {
		if (!Regole.permesso(Cosa.STORIE) || p.level().dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		long day = Ombre.giorno(p);
		double hour = Taccuino.ora(p);
		Fortuna f = Taccuino.fortuna(p);
		if (f.passo() == Passo.FINITO) {
			return;
		}
		if (f.passo() == Passo.NIENTE) {
			Fortuna seen = f.visto(day);
			if (seen != f) {
				Taccuino.salva(p, seen);
			}
			Resident r = seen.puoCominciare(day) && hour >= 9 && hour < 11 ? scegli(p) : null;
			if (r != null) {
				Taccuino.salva(p, seen.comincia(r.id().toString(), r.identity().firstName(), day));
			}
			return;
		}
		Resident r = chi(f);
		if (r == null || !r.alive) {
			Taccuino.salva(p, new Fortuna(Passo.FINITO, day, f.chi(), f.nome(), f.coperte(), f.vicino(), true));
			return;
		}
		Fortuna next = f.passa(day);
		if (next != f) {
			Taccuino.salva(p, next);
			sms(p, f, false, "mancata");
			return;
		}
		if (!f.scritto() && f.ora(day, hour)) {
			Taccuino.salva(p, f = f.detto());
			sms(p, f, f.passo() == Passo.SCONTRINI, "sms." + f.passo().id());
			int[] at = f.passo().telefono() ? null : dove(f);
			if (at != null) {
				Pagine.portami(p, t("agenda." + f.passo().id(), f.nome()), at[0], at[1]);
			} else {
				Pagine.quandoVuole(p, "fortuna:");
			}
		}
	}

	private static void sms(ServerPlayer p, Fortuna f, boolean home, String key) {
		PhoneService.notify(p, home ? t("casa", f.nome()) : Component.literal(f.nome()), home ? "famiglia" : "amico", t(key, f.nome()));
	}

	/** Every second: they are where they have said. */
	static void gente(ServerLevel city, ServerPlayer p) {
		Fortuna f = Taccuino.fortuna(p);
		if (!f.aperto() || !f.scritto() || f.passo().telefono() || !f.ora(Ombre.giorno(p), Taccuino.ora(p)) || !Regole.permesso(Cosa.STORIE)) {
			return;
		}
		Resident r = chi(f);
		int[] about = r == null ? null : dove(f);
		if (about == null || Math.hypot(about[0] - p.getX(), about[1] - p.getZ()) > 60) {
			return;
		}
		int[] at = DOVE.computeIfAbsent(p.getUUID() + "/" + f.passo(), k -> {
			List<int[]> found = Largo.di(about[0], about[1], 1, 9, Largo.mondo(city));
			return found.isEmpty() ? null : found.getFirst();
		});
		if (at != null) {
			Custodi.tieni(city, chiave(p), r, at[0], CityTerrain.standY(at[0], at[2]), at[2], Largo.verso(about[0] - at[0], about[1] - at[2]), null, null, null, f.passo() == Passo.VETRINA ? Gesto.BRACCIA_CONSERTE : f.passo() == Passo.SPORTELLO ? Gesto.GUARDA_OROLOGIO : null);
		}
	}

	private static boolean suo(ServerPlayer p, Resident r) {
		return chiave(p).equals(Custodi.chiave(r.id()));
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return suo(p, r);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (suo(p, r)) {
			out.add(new DialogueOptions.Option("ombre_venti", t("opzione." + Taccuino.fortuna(p).passo().id()), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("ombre_venti") || !suo(p, r)) {
			return null;
		}
		TrapaniScheduler.later(10, server -> Pagine.mostra(p, "fortuna:"));
		return new DialogueOptions.Reply(Spoken.key(T + "dice." + Taccuino.fortuna(p).passo().id()), true);
	}
}
