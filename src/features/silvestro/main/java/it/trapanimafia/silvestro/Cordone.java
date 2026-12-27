package it.trapanimafia.silvestro;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The line that keeps people away from the water while the show is on (phase 31 [CB-40]): volunteers in yellow behind their barriers, on the beach that looks at the barge. One can stand with them from ten in the evening: those who come nearer
 * «only for a photograph» are asked, politely, to take a step back. Nobody of them touches a firework: that is for people with a licence, out on the water. Server thread, but for the rules.
 */
final class Cordone implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.silvestro.cordone.";
	/** The gate in the line, on the beach where the Lungomare begins, before the barge; and which way the sea is: 0 north. */
	static final int X = 260, Z = -310, MARE = 0;
	/** How far one may go from it while one is on duty; how many one has to speak to. */
	static final double POSTO = 15;
	static final int BASTANO = 4, CURIOSI = 3;

	/** Somebody on duty. */
	private static final class Turno {
		private int fermati;
		private long fuori;
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();
	/** Those who have come too near, and until when they stay away. */
	private static final Map<Integer, Long> TORNANO = new HashMap<>();
	private static final Oggi FATTO = new Oggi("cordone");

	static void clear() {
		TURNI.clear();
		TORNANO.clear();
	}

	/** When the show is over, in hours from midnight. */
	static final double FINE = (Spettacolo.DOPO + Spettacolo.DURA) / 1_000.0;

	/** Whether the line stands, {@code h} hours from midnight: from ten until the last spark is out. Pure. */
	static boolean ora(double h) {
		return h >= -2 && h < FINE + 0.1;
	}

	/** Whether people come to look from nearer. Pure. */
	static boolean spingono(double h) {
		return h >= -0.75 && h < FINE - 0.25;
	}

	static void register() {
		DialogueOptions.register(new Cordone());
		Custodi.veduta("cordone", 60, 12);
		Custodi.veduta("curiosi", 60, 12);
		SetUps.register(Cordone::cose);
		Agenda.register((p, from, to, out) -> {
			for (long d = from; d <= to; d++) {
				if (SanSilvestro.vigilia(d) && TrapaniConfig.get().newYear.show) {
					out.accept(new Agenda.Impegno(d, 22, Agenda.Tipo.FESTA, Component.translatable(T + "agenda")));
				}
			}
		});
	}

	/** Four barriers on this side of the gate and four on that. */
	static List<SetUp> cose(long day) {
		if (!Palchi.giorno(day) || !TrapaniConfig.get().newYear.show) {
			return List.of();
		}
		boolean eve = SanSilvestro.vigilia(day);
		return List.of(new SetUp("silvestro/cordone", X, Z, eve ? 20 : 0, eve ? 24 : 2.2, () -> {
			Pieces p = new Pieces();
			for (int k = -4; k <= 4; k++) {
				if (k != 0) {
					p.add("transenna", X + 2 * k, CityTerrain.standY(X + 2 * k, Z), Z, MARE);
				}
			}
			return p.blocks();
		}).vicino(6));
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		double h = SanSilvestro.daMezzanotte(day, hour);
		if (Double.isNaN(h) || !ora(h) || !TrapaniConfig.get().newYear.show) {
			TURNI.clear();
			TORNANO.clear();
			return;
		}
		var place = SetUps.posto("silvestro/cordone");
		int x = X, z = place == null ? Z : place.getZ();
		for (int k = 0; k < 3; k++) { // two at the ends, one at the gate with the list
			int px = x + new int[] {0, -6, 6}[k], pz = z - 1;
			Custodi.tiene(city, "cordone/" + k, 12_000, Custodi.ADULTI, px, CityTerrain.standY(px, pz), pz, 2, Abito.PROTEZIONE_CIVILE, null, k == 0 ? Accessorio.TACCUINO : null, k == 0 ? Gesto.SCRIVE : Gesto.MANI_DIETRO);
		}
		long now = city.getGameTime();
		for (int k = 0; k < CURIOSI && spingono(h); k++) {
			if (TORNANO.getOrDefault(k, 0L) > now) {
				continue;
			}
			int px = x + new int[] {-3, 2, 5}[k], pz = z + 2;
			CittadinoEntity e = Custodi.tiene(city, "curiosi/" + k + "/" + TORNANO.getOrDefault(k, 0L), 12_000, r -> Custodi.ADULTI.test(r) && r.identity().age() < 60, px, CityTerrain.standY(px, pz), pz, MARE, null, null, k == 1 ? Accessorio.MACCHINA_FOTOGRAFICA : null,
					k == 1 ? Gesto.FOTOGRAFA : Gesto.INDICA);
			if (e != null && now % 160 < 20) {
				Mezzanotte.dice(e, "cordone.curioso." + Math.floorMod(now / 160 + k, 4L));
			}
		}
		for (Map.Entry<UUID, Turno> one : Map.copyOf(TURNI).entrySet()) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(one.getKey());
			Turno t = one.getValue();
			if (p == null) {
				TURNI.remove(one.getKey());
				continue;
			}
			boolean at = Math.hypot(p.getX() - x, p.getZ() - z) < POSTO;
			t.fuori = at ? 0 : t.fuori + 1;
			if (t.fuori > 30) {
				TURNI.remove(one.getKey());
				p.sendSystemMessage(Component.translatable(T + "lasciato").withStyle(ChatFormatting.YELLOW));
			} else if (!at) {
				p.sendOverlayMessage(Component.translatable(T + "torna").withStyle(ChatFormatting.YELLOW));
			} else if (h > FINE) {
				TURNI.remove(one.getKey());
				finito(p, t, day);
			} else if (now % 100 < 20) {
				p.sendOverlayMessage(Component.translatable(T + (spingono(h) ? "vai" : "aspetta"), t.fermati, BASTANO).withStyle(ChatFormatting.AQUA));
			}
		}
	}

	private static void finito(ServerPlayer p, Turno t, long day) {
		long year = Diario.anno(day);
		boolean well = t.fermati >= BASTANO, first = FATTO.getOrDefault(p.getUUID(), -1L) != year;
		if (first) {
			FATTO.put(p.getUUID(), year);
			Annali.stima(p, well ? 4 : 2);
		}
		p.sendSystemMessage(Component.translatable(T + (well ? "bene" : "grazie")).withStyle(ChatFormatting.GREEN));
		Nottata.acasa(p);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String role = Custodi.ruolo(r.id());
		if (role.equals("cordone")) {
			if (!TURNI.containsKey(p.getUUID())) {
				out.add(new DialogueOptions.Option("cordone/entro", Component.translatable(T + "entro"), 0));
			}
			out.add(new DialogueOptions.Option("cordone/cosa", Component.translatable(T + "cosa"), 1));
		} else if (role.equals("curiosi") && TURNI.containsKey(p.getUUID())) {
			out.add(new DialogueOptions.Option("cordone/passo", Component.translatable(T + "passo"), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String role = id.startsWith("cordone/") ? Custodi.ruolo(r.id()) : "";
		if (role.equals("cordone") && id.equals("cordone/entro")) {
			double h = SanSilvestro.daMezzanotte(Libretto.giorno(p), Libretto.ora(p));
			if (!(h < FINE - 0.6)) {
				return DialogueOptions.Reply.of(Spoken.key(T + "tardi"));
			}
			TURNI.putIfAbsent(p.getUUID(), new Turno());
			npc.gesture(Gesto.STRETTA_DI_MANO);
			return new DialogueOptions.Reply(Spoken.key(T + "entro.si"), true);
		}
		if (role.equals("cordone")) {
			return DialogueOptions.Reply.of(Spoken.key(T + "cosa.dice"));
		}
		Turno t = TURNI.get(p.getUUID());
		if (role.equals("curiosi") && t != null && id.equals("cordone/passo")) {
			String key = Custodi.chiave(r.id());
			int k = key.charAt(8) - '0';
			TORNANO.put(k, p.level().getGameTime() + 240 + 60L * k); // somebody else comes, sooner or later
			it.trapanimafia.core.TrapaniScheduler.later(50, server -> Custodi.lascia(key));
			t.fermati++;
			r.relation(p.getUUID()).changeAffinity(1);
			ResidentsFeature.markDirty();
			return new DialogueOptions.Reply(Spoken.key(T + "passo." + Math.floorMod(t.fermati, 4)), true);
		}
		return null;
	}
}
