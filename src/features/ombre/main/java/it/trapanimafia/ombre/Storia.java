package it.trapanimafia.ombre;

import it.trapanimafia.armi.Largo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.events.Mamma;
import it.trapanimafia.ombre.Amico.Passo;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.sanita.Malori;
import it.trapanimafia.sanita.Serd;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The friend, on the server (phase 30 [DD-21, DD-25, DD-34, DD-35]): for each player the one they get on best with among the people of the town, a grown-up of about their age. They write; or one goes where they are: a bench, the entrance of
 * a hospital, a door on the avenue, a gate in the fields, one's own doorstep, a table. Server thread.
 */
final class Storia implements DialogueOptions.Provider {
	static final String T = PaginaAmico.T;
	/** What is asked for on the first evening. */
	private static final long PRESTITO = 5_000;
	/** The last thing one has answered: which scene, what. */
	private static final Map<UUID, int[]> DETTO = new HashMap<>();

	static void clear() {
		DETTO.clear();
		DOVE.clear();
		PANCHE.clear();
	}

	static void register() {
		DialogueOptions.register(new Storia());
		Custodi.veduta("amico", 60, 14);
		SetUps.register((day, x0, z0, side) -> PANCHE.entrySet().stream().filter(e -> e.getKey().endsWith("/" + day) && e.getValue()[0] >= x0 && e.getValue()[0] < x0 + side && e.getValue()[2] >= z0 && e.getValue()[2] < z0 + side).map(e -> {
			int[] at = e.getValue();
			return new SetUps.SetUp("amico/panchina/" + e.getKey().hashCode(), at[0], at[2], 0, 24, () -> new Pieces().add("panchina_pietra", at[0], at[1], at[2], at[3]).blocks());
		}).toList());
		Agenda.register((p, from, to, out) -> {
			Amico a = Taccuino.amico(p);
			if (a.aperto() && a.scritto() && !a.passo().telefono() && a.giorno() >= from && a.giorno() <= to) {
				out.accept(new Agenda.Impegno(a.giorno(), a.passo().da(), Agenda.Tipo.PERSONE, t("agenda." + a.passo().id(), a.nome())));
			}
		});
		Pagine.register("amico", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Amico a = Taccuino.amico(p);
				int[] said = DETTO.get(p.getUUID());
				if (about.equals("dopo")) {
					return said == null ? null : PaginaAmico.dopo(Passo.values()[said[0]], said[1], a.nome(), donna(a), a.capotavola());
				}
				return a.aperto() && a.scritto() && (a.passo().telefono() || accanto(p, a)) ? PaginaAmico.di(a.passo(), a.nome(), donna(a)) : null;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Amico a = Taccuino.amico(p);
				if (action.length() == 1 && action.charAt(0) >= '0' && action.charAt(0) <= '2' && a.aperto() && a.scritto() && (a.passo().telefono() || accanto(p, a))) {
					risponde(p, a, action.charAt(0) - '0');
				}
			}
		});
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	private static Resident chi(Amico a) {
		try {
			return a.chi().isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(a.chi()));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static boolean donna(Amico a) {
		Resident r = chi(a);
		return r != null && r.identity().female();
	}

	private static String chiave(ServerPlayer p) {
		return "amico/" + p.getUUID().toString().substring(0, 8);
	}

	/** Whether the friend is there and one is beside them. */
	private static boolean accanto(ServerPlayer p, Amico a) {
		UUID who = Custodi.chi(chiave(p));
		CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
		return e != null && e.distanceTo(p) < 9 && a.ora(Ombre.giorno(p), Taccuino.ora(p));
	}

	private static void risponde(ServerPlayer p, Amico a, int answer) {
		if (a.passo() == Passo.PRESTITO && answer == 0 && !EconomyService.pay(p, PRESTITO, "trapani_mafia.ledger.prestato_amico", a.nome())) {
			p.sendOverlayMessage(t("non_basta"));
			return;
		}
		long day = Ombre.giorno(p);
		Amico next = a.risponde(answer, day);
		Taccuino.salva(p, next);
		DETTO.put(p.getUUID(), new int[] {a.passo().ordinal(), answer});
		Resident r = chi(a);
		if (r != null) {
			r.relation(p.getUUID()).changeTrust(next.vicino() > a.vicino() ? 8 : next.coperte() > a.coperte() ? 1 : -2);
			r.relation(p.getUUID()).changeAffinity(next.vicino() > a.vicino() ? 5 : 1);
			r.relation(p.getUUID()).remember("ombre_amico");
			ResidentsFeature.markDirty();
		}
		if (a.passo() == Passo.TAVOLA) {
			ItemStack chair = new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("sedia_impagliata")));
			chair.set(DataComponents.CUSTOM_NAME, t("sedia", a.nome()));
			p.getInventory().placeItemBackInInventory(chair, Prediction.SERVER_ONLY);
		}
		Pagine.apri(p, "amico:dopo");
	}

	// ------------------------------------------------------------------ where

	private static int[] largo(ServerLevel city, int x, int z) {
		List<int[]> at = Largo.di(x, z, 1, 9, Largo.mondo(city));
		return at.isEmpty() ? null : at.getFirst();
	}

	private static int[] porta(int[] xz) {
		return new int[] {xz[0], CityTerrain.standY(xz[0], xz[1]), xz[1]};
	}

	/** Where they are for a scene: x, y, z, which way; null when nobody can stand there now. {@code city} may be null: then only about where. */
	private static int[] dove(ServerPlayer p, Amico a, ServerLevel city) {
		int[] near = switch (a.passo()) {
			case PANCHINA -> {
				CityRepository.Loaded l = CityRepository.get();
				int[] mid = l == null ? null : l.streetMidpoint(Math.floorMod(a.chi().hashCode(), 2) == 0 ? "Lungomare Dante Alighieri" : "Via Torrearsa");
				yield mid == null ? new int[] {-340, 295} : mid;
			}
			case CORSIA -> Malori.ingresso();
			case INCIAMPO -> {
				int[] home = RealEstateService.portaInCitta(p.level().getServer(), p.getUUID());
				Resident mother = home == null ? Mamma.mother(p) : null;
				yield home != null ? home : mother != null ? new int[] {mother.home().doorX(), mother.home().doorZ()} : casa(a);
			}
			case TAVOLA -> casa(a);
			default -> null;
		};
		if (near != null) {
			return city == null ? porta(near) : largo(city, near[0], near[1]);
		}
		Telaio t = Maestrale.telaio();
		return switch (a.passo()) {
			case PORTA -> {
				Serd.Sede s = Serd.sedi().getFirst();
				yield new int[] {s.x() - 2, CityTerrain.standY(s.x() - 2, s.z() + 2), s.z() + 2, 1};
			}
			case CANCELLO -> new int[] {t.x(2, 2), CityTerrain.standY(t.x(2, 2), t.z(2, 2)), t.z(2, 2), t.way(2)};
			case VISITA -> new int[] {t.x(-19, 25), CityTerrain.standY(t.x(-19, 25), t.z(-19, 25)), t.z(-19, 25), t.way(2)};
			default -> null;
		};
	}

	private static int[] casa(Amico a) {
		Resident r = chi(a);
		return r == null ? null : new int[] {r.home().doorX(), r.home().doorZ()};
	}

	// ------------------------------------------------------------------ by the clock

	/** The one they get on best with; somebody about that age, not of the family, of no organisation. */
	private static Resident scegli(ServerPlayer p) {
		Resident mother = Mamma.mother(p);
		return ResidentsFeature.census().residents().stream().filter(r -> Serata.adatto(r) && r.relationOrNull(p.getUUID()) != null && r.relationOrNull(p.getUUID()).affinity >= 15 && (mother == null || !r.home().equals(mother.home())))
				.max(Comparator.comparingInt((Resident r) -> r.relationOrNull(p.getUUID()).affinity).thenComparing(r -> r.id().toString())).orElse(null);
	}

	private static void sms(ServerPlayer p, Amico a, String who, String key, Object... more) {
		Object[] args = new Object[more.length + 1];
		args[0] = a.nome();
		System.arraycopy(more, 0, args, 1, more.length);
		PhoneService.notify(p, who.isEmpty() ? Component.literal(a.nome()) : t(who, a.nome()), who.isEmpty() ? "amico" : "famiglia", t(key, args));
	}

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p) {
		if (!Regole.permesso(Cosa.STORIE) || p.level().dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		long day = Ombre.giorno(p);
		double hour = Taccuino.ora(p);
		Amico a = Taccuino.amico(p);
		if (a.passo() == Passo.FINITO) {
			return;
		}
		if (a.passo() == Passo.NIENTE) {
			Amico seen = a.visto(day);
			if (seen != a) {
				Taccuino.salva(p, seen);
			}
			if (seen.puoCominciare(day) && hour >= 12 && hour < 17) {
				Resident r = scegli(p);
				if (r != null) {
					Taccuino.salva(p, seen.comincia(r.id().toString(), r.identity().firstName(), day));
				}
			}
			return;
		}
		Resident r = chi(a);
		if (r == null || !r.alive) { // something else has happened to them, that is no story of ours
			Taccuino.salva(p, new Amico(Passo.FINITO, day, a.chi(), a.nome(), a.coperte(), a.vicino(), true, a.mancate()));
			return;
		}
		Amico next = a.passa(day);
		if (next != a) {
			Taccuino.salva(p, next);
			sms(p, a, a.passo() == Passo.PANCHINA ? "sconosciuto" : "", a.passo() == Passo.PANCHINA ? "mancata.panchina" : "mancata");
			return;
		}
		if (a.passo() == Passo.TAVOLA && !a.scritto() && day == a.giorno() - 3 && hour >= 13 && hour < 14 && OLIVI.getOrDefault(p.getUUID(), -1L) != day) {
			OLIVI.put(p.getUUID(), day);
			sms(p, a, "", "sms.olivi");
		}
		if (!a.scritto() && a.ora(day, hour)) {
			Taccuino.salva(p, a = a.detto());
			int[] at = dove(p, a, null);
			sms(p, a, a.passo() == Passo.BUCO ? "mamma" : a.passo() == Passo.PANCHINA ? "sconosciuto" : "", "sms." + a.passo().id());
			if (at != null) {
				Pagine.portami(p, t("agenda." + a.passo().id(), a.nome()), at[0], at[2]);
			} else {
				Pagine.quandoVuole(p, "amico:");
			}
		}
	}

	private static final it.trapanimafia.core.Oggi OLIVI = new it.trapanimafia.core.Oggi("ombre_olivi");

	/** Every second: they are where they have said. */
	static void gente(ServerLevel city, ServerPlayer p) {
		Amico a = Taccuino.amico(p);
		if (!a.aperto() || !a.scritto() || a.passo().telefono() || !a.ora(Ombre.giorno(p), Taccuino.ora(p)) || !Regole.permesso(Cosa.STORIE)) {
			return;
		}
		Resident r = chi(a);
		int[] at = r == null ? null : DOVE.computeIfAbsent(p.getUUID() + "/" + a.passo(), k -> {
			int[] rough = dove(p, a, null);
			return rough == null || Math.hypot(rough[0] - p.getX(), rough[2] - p.getZ()) > 60 ? null : dove(p, a, city);
		});
		if (at == null) {
			return;
		}
		if (a.passo() == Passo.PANCHINA) {
			PANCHE.put(chiave(p) + "/" + Ombre.giorno(p), at);
		}
		Gesto does = switch (a.passo()) {
			case PANCHINA -> Gesto.GINOCCHIA;
			case CORSIA, INCIAMPO -> Gesto.BRACCIA_CONSERTE;
			case PORTA -> Gesto.GUARDA_OROLOGIO;
			case VISITA -> Gesto.RAMMENDA;
			default -> null;
		};
		boolean cold = a.passo() == Passo.PANCHINA || a.passo() == Passo.CORSIA; // somebody has put something over their shoulders
		Custodi.tieni(city, chiave(p), r, at[0], at[1], at[2], at[3], null, cold ? Accessorio.COPERTA_SPALLE : null, a.passo() == Passo.CANCELLO ? Accessorio.SACCO_MARINARO : null, does);
	}

	/** Where they stand, once it has been looked for: by player and scene. */
	private static final Map<String, int[]> DOVE = new HashMap<>();
	/** The benches of one evening: by player and day. */
	private static final Map<String, int[]> PANCHE = new ConcurrentHashMap<>();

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
			out.add(new DialogueOptions.Option("ombre_amico", t("opzione." + Taccuino.amico(p).passo().id()), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("ombre_amico") || !suo(p, r)) {
			return null;
		}
		Amico a = Taccuino.amico(p);
		TrapaniScheduler.later(10, server -> Pagine.mostra(p, "amico:"));
		return new DialogueOptions.Reply(Spoken.key(T + "dice." + a.passo().id()), true);
	}
}
