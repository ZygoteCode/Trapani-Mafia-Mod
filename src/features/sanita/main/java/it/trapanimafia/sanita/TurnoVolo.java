package it.trapanimafia.sanita;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A shift on the helicopter (phase 27 [OS-42]): there is no base in Trapani, so it comes to fetch its crew behind the hospital. First one decides whether one flies at all, and with a wind like that the right thing is to say no. Then out
 * to an island and back, with the eyes shut on the long stretch over the sea: who is of the crew looks out and tells the pilot, who has learnt to fly brings it down upon the letter. A toy, and nothing like the real thing. Server thread.
 */
final class TurnoVolo {
	private enum Passo {
		DECIDE, ARRIVA, SALE, STACCA, BUIO, AVVICINA, CARICA, CONSEGNA
	}

	private static final class Turno {
		final Mestiere mestiere;
		final boolean scuola;
		final Piazzola meta;
		Passo passo = Passo.DECIDE;
		/** Whether one is on the way back. */
		boolean ritorno, spostato, chiesto;
		long da;
		int somma, voti, aTerra;
		double duro;
		VoloEntity volo;
		BarellaEntity letto;
		Resident malato;

		Turno(Mestiere m, boolean school, Piazzola to, long now) {
			mestiere = m;
			scuola = school;
			meta = to;
			da = now;
		}

		boolean pilota() {
			return mestiere.id().equals(Mestiere.PILOTA);
		}

		/** Where one comes down next. */
		Piazzola verso() {
			return scuola || ritorno ? Piazzola.di("abate") : meta;
		}

		void segna(int mark) {
			somma += mark;
			voti++;
		}
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();
	private static final String[] METE = {"favignana", "levanzo", "marettimo", "san_vito", "pantelleria"};
	/** From how far one brings it in, and how high; how long before somebody else takes the controls. */
	private static final double VISTA = 300, QUOTA = 46;
	private static final int BUIO = 110, MOSSO = 34, TROPPO = 2_600;
	private static final String[] FRECCE = {"\u25B2", "\u25E5", "\u25B6", "\u25E2", "\u25BC", "\u25E3", "\u25C0", "\u25E4"};

	private TurnoVolo() {
	}

	static void clear() {
		TURNI.clear();
		PARTONO.clear();
	}

	static boolean di(UUID who) {
		return TURNI.containsKey(who);
	}

	// ------------------------------------------------------------------ whether one flies

	/** Where the wind pushes on a day, {x, z}, in blocks a tick. Pure. */
	static double[] vento(long day) {
		CityWeather.Wind w = Tempo.di(day).vento();
		double much = 0.09 * Math.max(1, FinestraDiVolo.vento(day));
		return switch (w) {
			case MAESTRALE -> new double[] {much, much};
			case SCIROCCO -> new double[] {-much, -much};
			case CALMO -> new double[] {0, 0};
		};
	}

	static void inizia(ServerPlayer p, ServerLevel city, Mestiere m) {
		long day = Cure.giorno(p), now = city.getGameTime();
		double hour = Cure.ora(p);
		Piazzola home = Piazzola.di("abate"), to = Piazzola.di(METE[(int) Math.floorMod(CityHash.mix(day * 31 + p.getUUID().hashCode()), (long) METE.length)]);
		Turno t = new Turno(m, false, to, now);
		TURNI.put(p.getUUID(), t);
		boolean flies = FinestraDiVolo.di(to, home, day, hour) != FinestraDiVolo.Stato.FERMO;
		Component wind = Carriere.t("volo.vento", Carriere.t("volo.vento." + Tempo.di(day).vento().name().toLowerCase(java.util.Locale.ROOT)), Carriere.t("volo.forza." + Math.min(3, FinestraDiVolo.vento(day))));
		Scelte.chiedi(p, Carriere.t("volo.titolo", to.nome()), Carriere.t("volo.testo", to.nome(), wind), List.of(new Scelte.Opzione(Carriere.t("volo.si"), q -> {
			if (TURNI.get(q.getUUID()) != t || t.passo != Passo.DECIDE) {
				return;
			}
			if (flies) {
				t.segna(100);
				arriva(q, city, t);
			} else {
				Carriere.dice(q, ChatFormatting.YELLOW, "volo.no_vento");
				chiude(q, t, 30);
			}
		}), Scelte.Opzione.esce(Carriere.t("volo.no"), q -> {
			if (TURNI.get(q.getUUID()) != t || t.passo != Passo.DECIDE) {
				return;
			}
			Carriere.dice(q, flies ? ChatFormatting.YELLOW : ChatFormatting.GREEN, flies ? "volo.andati_altri" : "volo.giusto");
			chiude(q, t, flies ? 35 : 100);
		})));
	}

	/** A trial landing: up from the pad of the hospital, round, and down again on it. */
	static void scuola(ServerPlayer p, ServerLevel city) {
		long day = Cure.giorno(p);
		double hour = Cure.ora(p);
		Piazzola home = Piazzola.di("abate");
		Mestiere m = Mestiere.di(Mestiere.PILOTA);
		String why = Carriere.inTurno(p) ? "no.in_corso" : Math.hypot(p.getX() - home.x(), p.getZ() - home.z()) > Carriere.PISTA ? "no.luogo.volo" : hour < m.dalle() || hour >= m.alle() ? "no.ora" : FinestraDiVolo.vento(day) >= 2 ? "volo.scuola.vento" : Carriere.di(p).studiato() == day ? "studio.domani" : null;
		if (why != null) {
			Carriere.dice(p, ChatFormatting.GRAY, why, Carriere.di(p).lezioni(m.id()), m.lezioni());
			return;
		}
		Turno t = new Turno(m, true, home, city.getGameTime());
		TURNI.put(p.getUUID(), t);
		Carriere.dice(p, ChatFormatting.AQUA, "volo.scuola");
		arriva(p, city, t);
	}

	// ------------------------------------------------------------------ there and back

	private static void passa(Turno t, Passo to, long now) {
		t.passo = to;
		t.da = now;
		t.spostato = t.chiesto = false;
		t.aTerra = 0;
	}

	private static double[] mezzo(Piazzola p) {
		return new double[] {p.x() + 0.5, p.z() + 0.5};
	}

	private static void arriva(ServerPlayer p, ServerLevel city, Turno t) {
		Piazzola home = Piazzola.di("abate");
		double[] at = mezzo(home), from = Trasferta.via(at, new double[] {-900, 2_600}, 260);
		double y = Trasferta.suolo(at);
		t.volo = VoloEntity.ELICOTTERO.create(city, EntitySpawnReason.EVENT);
		if (t.volo == null) {
			TURNI.remove(p.getUUID());
			return;
		}
		t.volo.snapTo(from[0], y + 50, from[1], 0, 0);
		city.addFreshEntity(t.volo);
		t.volo.segue(new Rotta(false, from[0], y + 8, from[1], at[0], y, at[1], 46, city.getGameTime(), 0, home.way() * 90f - 180f, false, true));
		passa(t, Passo.ARRIVA, city.getGameTime());
		Carriere.dice(p, ChatFormatting.AQUA, "volo.arriva");
	}

	/** Every tick. */
	static void tick(ServerLevel city) {
		for (Map.Entry<UUID, Turno> e : List.copyOf(TURNI.entrySet())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Turno t = e.getValue();
			if (p == null || p.level() != city) {
				togli(p, t);
				TURNI.remove(e.getKey());
				continue;
			}
			if (t.volo != null && !t.volo.isRemoved()) {
				t.volo.resta();
			}
			if (t.letto != null) {
				t.letto.resta();
			}
			passo(city, p, t, city.getGameTime());
		}
	}

	private static void tieni(ServerPlayer p, Turno t) {
		if (t.volo != null && p.getVehicle() != t.volo) {
			p.startRiding(t.volo, true, true);
		}
	}

	private static void passo(ServerLevel city, ServerPlayer p, Turno t, long now) {
		long gone = now - t.da;
		if (t.passo != Passo.DECIDE && t.passo != Passo.BUIO && (t.volo == null || t.volo.isRemoved())) { // lost with the ground under it: the shift is over, and nobody is the worse
			chiude(p, t, t.voti == 0 ? 50 : t.somma / t.voti);
			return;
		}
		switch (t.passo) {
			case DECIDE -> {
				if (gone > 1_200) {
					TURNI.remove(p.getUUID());
				}
			}
			case ARRIVA -> {
				if (t.volo.manca() == 0) {
					t.volo.apre(true);
					t.volo.aiComandi(t.pilota());
					passa(t, Passo.SALE, now);
				}
			}
			case SALE -> {
				if (gone % 40 == 0) {
					p.sendOverlayMessage(Carriere.t("volo.sali"));
				}
				if (p.distanceTo(t.volo) < 5.2 && gone > 20) {
					tieni(p, t);
					t.volo.apre(false);
					stacca(city, t, now);
				} else if (gone > 2_400) {
					chiude(p, t, 30);
				}
			}
			case STACCA -> {
				tieni(p, t);
				if (t.volo.manca() < 26) {
					SaluteServer.stacco(p, BUIO, Component.literal(t.verso().nome()), Carriere.t(t.scuola ? "volo.giro" : "volo.tratta"));
					passa(t, Passo.BUIO, now);
				}
			}
			case BUIO -> buio(city, p, t, gone);
			case AVVICINA -> {
				tieni(p, t);
				if (t.pilota()) {
					atterra(city, p, t, now, gone);
				} else {
					guarda(p, t, now, gone);
				}
			}
			case CARICA -> carica(city, p, t, now, gone);
			case CONSEGNA -> {
				if (gone > 110) {
					if (t.malato != null) {
						Ricoveri.entra(city.getServer(), t.malato.id(), "frattura", Presidio.TRAPANI, p.getUUID());
					}
					chiude(p, t, t.voti == 0 ? 60 : t.somma / t.voti);
				}
			}
		}
	}

	/** Up from where it is, and away. */
	private static void stacca(ServerLevel city, Turno t, long now) {
		double[] at = {t.volo.getX(), t.volo.getZ()}, to = t.scuola ? new double[] {at[0] + 300, at[1] - 300} : mezzo(t.verso()), far = Trasferta.via(at, to, t.scuola ? 200 : 420);
		double y = t.volo.getY();
		t.volo.segue(new Rotta(false, at[0], y, at[1], far[0], y + 8, far[1], 52, now + 20, t.volo.getYRot(), 0, true, false));
		passa(t, Passo.STACCA, now);
	}

	/** While the eyes are shut: the helicopter, and whoever is in it, within sight of where one goes. */
	private static void buio(ServerLevel city, ServerPlayer p, Turno t, long gone) {
		Piazzola pad = t.verso();
		double[] at = mezzo(pad), side = t.scuola ? new double[] {at[0] - 500, at[1] - 420} : pad.id().equals("abate") ? new double[] {-900, 2_600} : mezzo(Piazzola.di("abate")), from = Trasferta.via(at, side, VISTA);
		double y = Trasferta.suolo(at) + QUOTA;
		if (gone < MOSSO) {
			tieni(p, t);
			return;
		}
		if (!t.spostato) {
			t.spostato = true;
			togliVolo(t);
			p.stopRiding();
			p.teleportTo(city, from[0], y + 1.2, from[1], Set.of(), p.getYRot(), p.getXRot(), true);
			p.setNoGravity(true);
			return;
		}
		if (t.volo == null) {
			if (city.getChunkSource().getChunkNow((int) Math.floor(from[0]) >> 4, (int) Math.floor(from[1]) >> 4) == null || gone < MOSSO + 8) {
				if (gone > 700) { // the place would not load
					p.setNoGravity(false);
					chiude(p, t, 60);
				}
				return;
			}
			float yaw = (float) Math.toDegrees(Math.atan2(-(at[0] - from[0]), at[1] - from[1]));
			t.volo = VoloEntity.ELICOTTERO.create(city, EntitySpawnReason.EVENT);
			if (t.volo == null) {
				return;
			}
			t.volo.snapTo(from[0], y, from[1], yaw, 0);
			t.volo.aiComandi(t.pilota());
			city.addFreshEntity(t.volo);
			p.setNoGravity(false);
			if (t.ritorno && t.malato != null) {
				adagia(city, t);
			}
			p.startRiding(t.volo, true, true);
			p.forceSetRotation(yaw, false, 14f, false);
			return;
		}
		tieni(p, t);
		if (gone >= BUIO - 14) {
			long now = city.getGameTime();
			if (t.pilota()) {
				double[] wind = vento(Cure.giorno(p));
				t.volo.pilota(true, wind[0], wind[1]);
				Carriere.dice(p, ChatFormatting.AQUA, "volo.tuoi");
				Carriere.dice(p, ChatFormatting.GRAY, "volo.tasti");
			} else {
				t.volo.segue(new Rotta(false, t.volo.getX(), Trasferta.suolo(at) + 8, t.volo.getZ(), at[0], Trasferta.suolo(at), at[1], QUOTA - 8, now + 4, 0, pad.way() * 90f - 180f, false, true));
			}
			passa(t, Passo.AVVICINA, now);
		}
	}

	// ------------------------------------------------------------------ coming down

	/** Who has the controls is told where the letter is, how far, how high; and is marked when it stands still on the ground. */
	private static void atterra(ServerLevel city, ServerPlayer p, Turno t, long now, long gone) {
		double[] at = mezzo(t.verso());
		double dx = at[0] - t.volo.getX(), dz = at[1] - t.volo.getZ(), far = Math.hypot(dx, dz), high = Math.max(0, t.volo.getY() - t.volo.terra());
		if (gone % 4 == 0) {
			double off = ((Math.toDegrees(Math.atan2(-dx, dz)) - t.volo.getYRot()) % 360 + 360) % 360;
			String way = far < 2.5 ? "H" : FRECCE[(int) Math.round(off / 45) & 7];
			p.sendOverlayMessage(Carriere.t(far < Pilotaggio.SULLA_H ? "volo.giu" : "volo.guida", way, (int) far, (int) high));
		}
		if (high > 0.6) {
			t.duro = Math.max(t.duro * 0.8, t.volo.scende());
			t.aTerra = 0;
		} else if (++t.aTerra >= 14 && t.volo.pilotata()) {
			if (far > Pilotaggio.SULLA_H) {
				if (t.aTerra % 60 == 14) {
					Carriere.dice(p, ChatFormatting.YELLOW, "volo.fuori", (int) far);
				}
				return;
			}
			int mark = Pilotaggio.voto(far, t.duro, (int) Math.max(0, gone / 20 - 55));
			t.volo.pilota(false, 0, 0);
			t.volo.sosta(t.volo.getX(), t.volo.terra(), t.volo.getZ(), t.volo.getYRot());
			giu(p, t, mark, now);
			return;
		}
		if (gone > TROPPO) { // the other pilot takes it down
			Carriere.dice(p, ChatFormatting.YELLOW, "volo.prendo_io");
			t.volo.pilota(false, 0, 0);
			t.volo.sosta(at[0], Trasferta.suolo(at), at[1], t.volo.getYRot());
			giu(p, t, 35, now);
		}
	}

	private static void giu(ServerPlayer p, Turno t, int mark, long now) {
		t.duro = 0;
		t.segna(mark);
		t.volo.apre(true);
		Carriere.dice(p, ChatFormatting.GREEN, mark >= 80 ? "volo.sceso.0" : mark >= 50 ? "volo.sceso.1" : "volo.sceso.2", mark);
		if (t.scuola) {
			boolean good = mark >= 45;
			long day = Cure.giorno(p);
			Curriculum c = Carriere.di(p);
			Carriere.metti(p, good ? c.studia(Mestiere.PILOTA, day) : c.studiato(day));
			Carriere.dice(p, good ? ChatFormatting.GREEN : ChatFormatting.YELLOW, good ? "volo.scuola.bene" : "volo.scuola.male", Carriere.di(p).lezioni(Mestiere.PILOTA), Mestiere.di(Mestiere.PILOTA).lezioni());
			lascia(p, t);
			return;
		}
		passa(t, t.ritorno ? Passo.CONSEGNA : Passo.CARICA, now);
		if (t.ritorno) {
			Carriere.dice(p, ChatFormatting.AQUA, "volo.consegna");
		}
	}

	/** Who is of the crew looks out of the door: from which side the wind comes, by the sleeve. */
	private static void guarda(ServerPlayer p, Turno t, long now, long gone) {
		if (!t.chiesto && gone == 70) {
			t.chiesto = true;
			CityWeather.Wind real = Tempo.di(Cure.giorno(p)).vento();
			boolean back = t.ritorno;
			List<Scelte.Opzione> out = new ArrayList<>();
			for (CityWeather.Wind w : CityWeather.Wind.values()) {
				out.add(new Scelte.Opzione(Carriere.t("volo.manica." + w.name().toLowerCase(java.util.Locale.ROOT)), q -> {
					if (TURNI.get(q.getUUID()) == t && t.passo == Passo.AVVICINA && t.ritorno == back) {
						t.segna(w == real ? 100 : 40);
						Carriere.dice(q, w == real ? ChatFormatting.GREEN : ChatFormatting.YELLOW, w == real ? "volo.manica.giusto" : "volo.manica.sbagliato");
					}
				}));
			}
			Scelte.chiedi(p, Carriere.t("volo.pilota"), Carriere.t("volo.manica"), out);
		}
		if (t.volo.manca() == 0) {
			giu(p, t, 80, now);
		}
	}

	// ------------------------------------------------------------------ on the pads

	private static void carica(ServerLevel city, ServerPlayer p, Turno t, long now, long gone) {
		tieni(p, t);
		if (gone == 10) {
			Carriere.dice(p, ChatFormatting.AQUA, "volo.carica");
		}
		if (gone == 60) {
			t.malato = Custodi.scegli("volo/" + Cure.giorno(p), t.volo.getX(), t.volo.getZ(), 7_000, r -> r.faction.isEmpty() && r.identity().age() >= 30);
			adagia(city, t);
		}
		if (gone == 100) {
			Carriere.dice(p, ChatFormatting.WHITE, "volo.malato." + Math.floorMod(p.getUUID().hashCode() + now / 100, 3L));
		}
		if (gone > 170) {
			t.ritorno = true;
			t.volo.apre(false);
			stacca(city, t, now);
		}
	}

	/** Somebody on the stretcher, on the left. */
	private static void adagia(ServerLevel city, Turno t) {
		t.letto = BarellaEntity.TIPO.create(city, EntitySpawnReason.EVENT);
		if (t.letto == null) {
			return;
		}
		t.letto.snapTo(t.volo.getX(), t.volo.getY() + 0.8, t.volo.getZ(), t.volo.getYRot(), 0);
		t.letto.come(BarellaEntity.Come.BASSA);
		t.letto.copri(true);
		city.addFreshEntity(t.letto);
		t.letto.startRiding(t.volo, true, true);
		if (t.malato != null && ResidentsFeature.director().entityOf(t.malato.id()) == null) {
			ResidentsFeature.director().carry(city, t.malato, t.letto, 6_000);
		}
	}

	// ------------------------------------------------------------------ the end

	static void smette(ServerPlayer p, ServerLevel city) {
		Turno t = TURNI.get(p.getUUID());
		if (t != null && t.passo != Passo.BUIO) {
			if (t.volo != null && t.volo.getY() - t.volo.terra() > 3) {
				Carriere.dice(p, ChatFormatting.YELLOW, "volo.in_aria");
				return;
			}
			chiude(p, t, t.voti == 0 ? 30 : t.somma / Math.max(3, t.voti));
		}
	}

	private static void togliVolo(Turno t) {
		if (t.letto != null) {
			for (var e : List.copyOf(t.letto.getPassengers())) {
				e.stopRiding();
				if (e instanceof CittadinoEntity) {
					e.discard();
				}
			}
			t.letto.discard();
			t.letto = null;
		}
		if (t.volo != null) {
			t.volo.ejectPassengers();
			t.volo.discard();
			t.volo = null;
		}
	}

	private static void togli(ServerPlayer p, Turno t) {
		if (p != null) {
			p.setNoGravity(false);
		}
		togliVolo(t);
	}

	/** One gets off; the helicopter goes back to its base by itself. */
	private static void lascia(ServerPlayer p, Turno t) {
		TURNI.remove(p.getUUID());
		VoloEntity v = t.volo;
		if (v != null && !v.isRemoved() && v.getY() - v.terra() < 3) {
			if (t.letto != null) {
				t.letto.getPassengers().forEach(net.minecraft.world.entity.Entity::discard);
				t.letto.discard();
				t.letto = null;
			}
			p.stopRiding();
			v.pilota(false, 0, 0);
			v.apre(false);
			double[] away = Trasferta.via(new double[] {v.getX(), v.getZ()}, new double[] {-900, 2_600}, 420);
			v.segue(new Rotta(false, v.getX(), v.getY(), v.getZ(), away[0], v.getY() + 8, away[1], 52, v.level().getGameTime() + 90, v.getYRot(), 0, true, false));
			PARTONO.add(v);
			t.volo = null;
			return;
		}
		togli(p, t);
	}

	/** Those that are going back to their base with nobody of ours aboard. */
	private static final List<VoloEntity> PARTONO = new ArrayList<>();

	static void ripartono() {
		PARTONO.removeIf(v -> {
			if (v.isRemoved() || v.manca() < 4) {
				v.discard();
				return true;
			}
			v.resta();
			return false;
		});
	}

	private static void chiude(ServerPlayer p, Turno t, int mark) {
		lascia(p, t);
		if (!t.scuola) {
			Carriere.smonta(p, t.mestiere, mark);
		}
	}
}
