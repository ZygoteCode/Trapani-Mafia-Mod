package it.trapanimafia.ombre;

import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.Comitiva;
import it.trapanimafia.events.Mamma;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Those at home (phase 30 [DD-10]). They see it before one does: a message, then a call every evening that nobody answers, then she is at the door with a covered dish, and in the end a dinner at which everybody says what they have to say. One
 * may listen or get up and go: the chair stays there. Server thread.
 */
final class Casa implements DialogueOptions.Provider {
	private static final String T = PaginaCasa.T;
	private static final double DOPO_CENA = 22.5, CENA = 20, PORTA_DA = 18, PORTA_A = 20.5;

	/** How far one is with a page: which voice, what has been answered. */
	private static final class Detto {
		int voce, risposta = -1;
	}

	private static final Map<UUID, Detto> DETTI = new HashMap<>();
	/** The day of the last evening call; whether she has been announced. */
	private static final it.trapanimafia.core.Oggi CHIAMATA = new it.trapanimafia.core.Oggi("ombre_chiamata"), SCESA = new it.trapanimafia.core.Oggi("ombre_scesa");

	static void clear() {
		DETTI.clear();
	}

	static void register() {
		DialogueOptions.register(new Casa());
		Mamma.inPena = p -> Regole.permesso(Cosa.USO) && Taccuino.pensieri(p).passo() > 0;
		Pagine.register("casa_ombre", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Detto d = DETTI.computeIfAbsent(p.getUUID(), k -> new Detto());
				return about.equals("tavola") ? PaginaCasa.tavola(d.voce, d.risposta, amico(p), padre(p)) : about.equals("porta") ? PaginaCasa.porta(d.risposta) : PaginaCasa.chiede(d.risposta);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Casa.tasto(p, about, action);
			}
		});
	}

	/** One of those one goes out with, who sits at the table too; nobody, and then it is the grandmother. */
	private static String amico(ServerPlayer p) {
		for (UUID id : Comitiva.con(p)) {
			Resident r = ResidentsFeature.resident(id);
			if (r != null) {
				return r.identity().firstName();
			}
		}
		return ResidentsFeature.census() == null ? "" : ResidentsFeature.census().residents().stream().filter(r -> r.alive && r.identity().age() >= 18 && r.relationOrNull(p.getUUID()) != null && r.relationOrNull(p.getUUID()).affinity >= 40)
				.max(java.util.Comparator.comparingInt(r -> r.relationOrNull(p.getUUID()).affinity)).map(r -> r.identity().firstName()).orElse("");
	}

	private static boolean padre(ServerPlayer p) {
		Resident mother = Mamma.mother(p);
		Resident father = mother == null || mother.family().spouse() == null ? null : ResidentsFeature.resident(mother.family().spouse());
		return father != null && father.alive;
	}

	private static void sms(ServerPlayer p, Resident mother, String key, Object... args) {
		PhoneService.notify(p, Component.translatable("trapani_mafia.family.mother", mother.identity().firstName()), "mamma", Component.translatable(T + key, args));
	}

	private static String nome(ServerPlayer p) {
		return "casa/" + p.getUUID().toString().substring(0, 8);
	}

	// ------------------------------------------------------------------ by the clock

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p) {
		if (!Regole.permesso(Cosa.USO)) {
			return;
		}
		long day = Ombre.giorno(p);
		double hour = Taccuino.ora(p);
		int days = Pensieri.daQuanto(Ombre.di(p).quando(), day);
		Pensieri t = Taccuino.pensieri(p);
		Resident mother = t.passo() == 0 && days == 0 ? null : Mamma.mother(p);
		if (mother == null) {
			return;
		}
		if (days == 0) { // it has been over for some days
			if (hour >= 12) {
				Taccuino.salva(p, t.respira());
				sms(p, mother, "sms.meglio");
			}
			return;
		}
		if (t.sera() == day) {
			cena(p, t, mother, day, hour);
		} else if (t.sera() > Long.MIN_VALUE / 2 && day > t.sera()) { // nobody went
			Taccuino.salva(p, t.cenato());
			sms(p, mother, "sms.sedia");
		}
		if (t.passo() == Pensieri.CHIAMA && hour >= 21.5 && hour < 23 && CHIAMATA.getOrDefault(p.getUUID(), -1L) != day) {
			CHIAMATA.put(p.getUUID(), day);
			sms(p, mother, "sms.persa", 2 + p.getRandom().nextInt(4));
		}
		if (t.passo() == Pensieri.ALLA_PORTA && t.giorno() == day && hour >= PORTA_DA && hour < PORTA_A && SCESA.getOrDefault(p.getUUID(), -1L) != day) {
			SCESA.put(p.getUUID(), day);
			DETTI.put(p.getUUID(), new Detto());
			sms(p, mother, casa(p) == null ? "sms.dove" : "sms.sotto");
		}
		if (t.tocca(days, day) && hour >= 10 && hour < 17) {
			Taccuino.salva(p, t = t.avanti(day));
			DETTI.put(p.getUUID(), new Detto());
			switch (t.passo()) {
				case Pensieri.CHIEDE -> {
					sms(p, mother, "sms.chiede");
					Pagine.quandoVuole(p, "casa_ombre:");
				}
				case Pensieri.A_TAVOLA -> {
					sms(p, mother, "sms.cena");
					it.trapanimafia.phone.Agenda.segna(p, day + 1, CENA, T + "agenda");
				}
				default -> {
				}
			}
		}
	}

	private static int[] casa(ServerPlayer p) {
		return RealEstateService.portaInCitta(p.level().getServer(), p.getUUID());
	}

	private static void cena(ServerPlayer p, Pensieri t, Resident mother, long day, double hour) {
		if (hour < CENA || p.level().dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		if (hour >= DOPO_CENA) {
			Taccuino.salva(p, t.cenato());
			sms(p, mother, "sms.sedia");
			return;
		}
		if (Math.hypot(mother.home().doorX() + 0.5 - p.getX(), mother.home().doorZ() + 0.5 - p.getZ()) < 7) {
			Taccuino.salva(p, t.cenato());
			DETTI.put(p.getUUID(), new Detto());
			p.sendSystemMessage(Component.translatable(T + "si_entra").withStyle(ChatFormatting.GOLD));
			Pagine.mostra(p, "casa_ombre:tavola");
		}
	}

	/** Every second: she is at the door, on the evening on which she is. */
	static void gente(ServerLevel city, ServerPlayer p) {
		Pensieri t = Taccuino.pensieri(p);
		double hour = Taccuino.ora(p);
		if (t.passo() != Pensieri.ALLA_PORTA || t.giorno() != Ombre.giorno(p) || hour < PORTA_DA || hour >= PORTA_A || !Regole.permesso(Cosa.USO)) {
			return;
		}
		int[] home = casa(p);
		Resident mother = home == null ? null : Mamma.mother(p);
		if (mother != null) {
			List<int[]> at = it.trapanimafia.armi.Largo.di(home[0], home[1], 1, 5, it.trapanimafia.armi.Largo.mondo(city));
			if (!at.isEmpty()) {
				int[] w = at.getFirst();
				Custodi.tieni(city, nome(p), mother, w[0], CityTerrain.standY(w[0], w[2]), w[2], w[3], null, null, Accessorio.TORTIERA, Gesto.PORTA);
			}
		}
	}

	// ------------------------------------------------------------------ what one answers

	private static void tasto(ServerPlayer p, String about, String action) {
		Detto d = DETTI.computeIfAbsent(p.getUUID(), k -> new Detto());
		if (d.risposta >= 0) {
			return;
		}
		Resident mother = Mamma.mother(p);
		switch (action) {
			case "avanti" -> d.voce = Math.min(d.voce + 1, PaginaCasa.VOCI - 1);
			case "vero", "resto" -> {
				d.risposta = 0;
				Taccuino.salva(p, Taccuino.pensieri(p).dettaLaVerita());
				Ombre.salva(p, Ombre.di(p).aiuta(action.equals("resto") ? 35 : 15, action.equals("resto") ? 8 : 4));
				if (mother != null) {
					mother.relation(p.getUUID()).changeTrust(8);
				}
			}
			case "bene", "via" -> {
				d.risposta = 1;
				if (mother != null) {
					mother.relation(p.getUUID()).changeTrust(-3);
				}
				if (action.equals("via")) {
					Ombre.salva(p, Ombre.di(p).forze(-8));
				}
			}
			default -> {
				return;
			}
		}
		if (d.risposta >= 0) {
			ResidentsFeature.markDirty();
			if (about.equals("porta")) {
				Custodi.lascia(nome(p));
			}
		}
	}

	/** She is there: one speaks to her. */
	private static boolean lei(ServerPlayer p, Resident r) {
		return nome(p).equals(Custodi.chiave(r.id()));
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return lei(p, r);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (lei(p, r)) {
			out.add(new DialogueOptions.Option("ombre_mamma", Component.translatable(T + "porta.parla"), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("ombre_mamma") || !lei(p, r)) {
			return null;
		}
		it.trapanimafia.core.TrapaniScheduler.later(10, server -> Pagine.mostra(p, "casa_ombre:porta"));
		return new DialogueOptions.Reply(Spoken.key(T + "porta.dice"), true);
	}
}
