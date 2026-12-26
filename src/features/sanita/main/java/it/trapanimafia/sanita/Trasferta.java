package it.trapanimafia.sanita;

import it.trapanimafia.sanita.MissioneSoccorso.Mezzo;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.List;
import java.util.Set;

/**
 * Somebody goes to a hospital by the sky or by the sea (phase 27 [OS-25, OS-26, OS-27]): the helicopter lifts them off the island and one sees it become small, the eyes shut on the long stretch in
 * between, and open again over the salt pans, with the city ahead. On a night when nothing flies one waits for the plane of the air force, or for the ship. Whoever has come along sits by the door.
 * Server thread.
 */
final class Trasferta {
	private enum Passo {
		AL_POSTO, PARTENZA, IN_MEZZO, ARRIVO, FINITA
	}

	/** How long the eyes are shut each time; when in it one is moved; how long one stands on the pad before it leaves; how far out one opens the eyes again, and how high it flies. */
	private static final int BUIO = 100, LUNGO_BUIO = 180, MOSSO = 34, SOSTA = 70;
	private static final double VISTA = 620, QUOTA = 58, VIA = 520;
	static final double MARE = TrapaniGrid.SEA_SURFACE_Y + 0.84;

	private final MissioneSoccorso m;
	private final ServerPlayer paziente;
	private final List<ServerPlayer> con;
	private Passo passo = Passo.AL_POSTO;
	private long da;
	private VoloEntity volo;
	private BarellaEntity letto;
	private boolean fatto;

	/** @param with who comes along */
	Trasferta(MissioneSoccorso m, ServerPlayer patient, List<ServerPlayer> with, long now) {
		this.m = m;
		this.paziente = patient;
		this.con = List.copyOf(with);
		this.da = now;
		dice("trapani_mafia.volo.annuncio." + m.mezzo().name().toLowerCase(java.util.Locale.ROOT), m.da().nome(), m.attesa(), m.minuti());
		if (m.stato() != FinestraDiVolo.Stato.VOLA) {
			dice(m.stato().key());
		}
		stacco(BUIO, Component.literal(m.mezzo() == Mezzo.IDROAMBULANZA || m.mezzo() == Mezzo.NAVE ? m.molo().nome() : m.da().nome()), Component.translatable(m.mezzo().key()));
	}

	private void dice(String key, Object... args) {
		for (ServerPlayer p : tutti()) {
			p.sendSystemMessage(Component.translatable(key, args).withStyle(ChatFormatting.AQUA));
		}
	}

	private List<ServerPlayer> tutti() {
		List<ServerPlayer> out = new java.util.ArrayList<>();
		if (paziente != null) {
			out.add(paziente);
		}
		con.stream().filter(p -> !p.hasDisconnected()).forEach(out::add);
		return out;
	}

	private void stacco(int ticks, Component title, Component under) {
		tutti().forEach(p -> SaluteServer.stacco(p, ticks, title, under));
	}

	private void passa(Passo to, long now) {
		passo = to;
		da = now;
		fatto = false;
	}

	private boolean mare() {
		return m.mezzo() == Mezzo.IDROAMBULANZA;
	}

	/** Every tick. @return whether they are at the hospital */
	boolean tick(ServerLevel city, long now) {
		long gone = now - da;
		if (volo != null && !volo.isRemoved()) {
			volo.resta();
		}
		if (letto != null && !letto.isRemoved()) {
			letto.resta();
			if (paziente != null && paziente.getVehicle() != letto) {
				paziente.startRiding(letto, true, true);
			}
		}
		switch (passo) {
			case AL_POSTO -> {
				if (m.mezzo() == Mezzo.AEREO || m.mezzo() == Mezzo.NAVE) { // nothing of these is seen: a long night, some words, the day after
					if (gone == BUIO - 10) {
						stacco(LUNGO_BUIO, Component.translatable("trapani_mafia.volo.attesa." + m.mezzo().name().toLowerCase(java.util.Locale.ROOT)), Component.translatable("trapani_mafia.volo.attesa.sotto", m.attesa() + m.minuti()));
					}
					if (gone > BUIO + LUNGO_BUIO - 40) {
						passa(Passo.FINITA, now);
					}
				} else if (gone >= MOSSO && !fatto) {
					fatto = pronta(city, true, now);
					if (gone > BUIO + 200) { // the place would not load: they go without seeing it
						passa(Passo.FINITA, now);
					}
				} else if (fatto && gone >= BUIO + SOSTA) {
					volo.apre(false);
					passa(Passo.PARTENZA, now);
				}
			}
			case PARTENZA -> {
				if (gone == 1) {
					double[] a = capo(true), b = via(a, capo(false), mare() ? 0 : VIA);
					volo.segue(mare() ? new Rotta(true, a[0], MARE, a[1], m.molo().largo()[0], MARE, m.molo().largo()[1], 0, now, volo.getYRot(), 0, true, false)
							: new Rotta(false, a[0], suolo(a), a[1], b[0], suolo(a) + 8, b[1], QUOTA, now, volo.getYRot(), 0, true, false));
				}
				if (gone == 60) {
					dice("trapani_mafia.volo.parte." + (mare() ? "mare" : "cielo"));
				}
				if (volo == null || volo.isRemoved() || volo.manca() < 24) {
					stacco(BUIO + 20, Component.literal(da() + " – " + a()), Component.translatable("trapani_mafia.volo.minuti", m.minuti()));
					passa(Passo.IN_MEZZO, now);
				}
			}
			case IN_MEZZO -> {
				if (gone >= MOSSO && !fatto) {
					fatto = pronta(city, false, now);
				}
				if (fatto && gone >= BUIO - 20 || gone > BUIO + 260) {
					passa(fatto ? Passo.ARRIVO : Passo.FINITA, now);
				}
			}
			case ARRIVO -> {
				if (gone == 40) {
					dice("trapani_mafia.volo.arriva." + (mare() ? "mare" : m.a().id().equals("abate") ? "trapani" : "altrove"), m.a().nome());
				}
				if (volo == null || volo.isRemoved() || volo.manca() == 0 && volo.rotta() != null) {
					if (volo != null) {
						volo.apre(true);
					}
					passa(Passo.FINITA, now);
				}
			}
			case FINITA -> {
				if (gone >= (volo == null || volo.isRemoved() ? 1 : 50)) {
					togli();
					return true;
				}
			}
		}
		return false;
	}

	private String da() {
		return mare() ? m.molo().nome() : m.da().nome();
	}

	private String a() {
		return mare() ? m.approdo().nome() : m.a().nome();
	}

	/** Where it leaves from, or comes down: {x, z}. */
	private double[] capo(boolean first) {
		int[] sea = first || !mare() ? null : m.approdo().mare();
		return mare() ? first ? new double[] {m.molo().mare()[0] + 0.5, m.molo().mare()[1] + 0.5} : new double[] {sea[0] + 0.5, sea[1] + 0.5} : first ? new double[] {m.da().x() + 0.5, m.da().z() + 0.5} : new double[] {m.a().x() + 0.5, m.a().z() + 0.5};
	}

	/** A point so many blocks from one towards the other. */
	static double[] via(double[] from, double[] to, double far) {
		double dx = to[0] - from[0], dz = to[1] - from[1], n = Math.max(1e-6, Math.hypot(dx, dz));
		return new double[] {from[0] + dx / n * far, from[1] + dz / n * far};
	}

	/** Which way the boat looks at a quay: out to sea. */
	static float prua(Piazzola.Molo at) {
		return (float) Math.toDegrees(Math.atan2(-(at.largo()[0] - at.mare()[0]), at.largo()[1] - at.mare()[1]));
	}

	static double suolo(double[] at) {
		return CityTerrain.standY(at[0], at[1]) + 0.08;
	}

	/** While the eyes are shut: everybody to the place, the helicopter there, the patient on the left, the others by the door. @return whether it could be done */
	private boolean pronta(ServerLevel city, boolean first, long now) {
		double[] end = capo(first), start = first ? end : mare() ? new double[] {m.approdo().largo()[0], m.approdo().largo()[1]} : via(end, sopra(), VISTA);
		double y = mare() ? MARE : first ? suolo(end) : suolo(end) + 8 + QUOTA;
		if (now - da == MOSSO) {
			togli();
			for (ServerPlayer p : tutti()) {
				p.stopRiding();
				p.teleportTo(city, start[0], y + 1.2, start[1], Set.of(), p.getYRot(), p.getXRot(), true);
				p.setNoGravity(true);
			}
			return false;
		}
		if (city.getChunkSource().getChunkNow((int) Math.floor(start[0]) >> 4, (int) Math.floor(start[1]) >> 4) == null || now - da < MOSSO + 8) {
			return false;
		}
		volo = (mare() ? VoloEntity.BARCA : VoloEntity.ELICOTTERO).create(city, EntitySpawnReason.EVENT);
		letto = BarellaEntity.TIPO.create(city, EntitySpawnReason.EVENT);
		if (volo == null || letto == null) {
			return true;
		}
		float yaw = mare() ? prua(m.molo()) : (first ? m.da() : m.a()).way() * 90f - 180f;
		if (mare() && first) {
			Atterraggi.esce(now + 9_000);
		}
		volo.snapTo(start[0], y, start[1], yaw, 0);
		volo.apre(first);
		city.addFreshEntity(volo);
		if (!first) {
			long leaves = now + Math.max(0, BUIO - (now - da)) / 2;
			volo.segue(mare() ? new Rotta(true, start[0], MARE, start[1], end[0], MARE, end[1], 0, leaves, 0, 90, false, true) : new Rotta(false, start[0], suolo(end) + 8, start[1], end[0], suolo(end), end[1], QUOTA, leaves, 0, yaw, false, true));
		}
		letto.snapTo(volo.getX(), volo.getY() + 0.8, volo.getZ(), volo.getYRot(), 0);
		letto.come(BarellaEntity.Come.BASSA);
		letto.copri(true);
		city.addFreshEntity(letto);
		letto.startRiding(volo, true, true);
		for (ServerPlayer p : tutti()) {
			p.setNoGravity(false);
			if (p == paziente) {
				p.startRiding(letto, true, true);
				p.forceSetRotation(volo.getYRot() + 60, false, 4f, false); // towards the door: the sky, the sea
			} else {
				p.startRiding(volo, true, true);
			}
		}
		return true;
	}

	/** From which side one comes back into sight: that of the sea for the city, so that one sees the salt pans and the towers; the way one comes from for the others. */
	private double[] sopra() {
		return m.a().id().equals("abate") ? new double[] {-900, 2_600} : new double[] {m.da().x(), m.da().z()};
	}

	void togli() {
		for (ServerPlayer p : tutti()) {
			p.setNoGravity(false);
			if (letto != null && p.getVehicle() == letto || volo != null && p.getVehicle() == volo) {
				p.stopRiding();
			}
		}
		if (letto != null) {
			letto.ejectPassengers();
			letto.discard();
			letto = null;
		}
		if (volo != null) {
			volo.ejectPassengers();
			volo.discard();
			volo = null;
		}
	}
}
