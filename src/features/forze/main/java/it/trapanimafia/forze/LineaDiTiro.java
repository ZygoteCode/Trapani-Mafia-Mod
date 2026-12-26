package it.trapanimafia.forze;

import it.trapanimafia.civic.Ordinanze;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.TalkOfTheTown;
import it.trapanimafia.forze.Bersagli.Bersaglio;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.monument.CampoManovra;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The range on the mornings it is in use (phase 28 [FA-23, FA-47]): who runs it, three of the regiment at the first benches, the way in shut with a sign, the shots one hears near and far, the plywood shapes and the drums of the long one,
 * that are all standing again the next time. Server thread.
 */
final class LineaDiTiro {
	private static final double VEDE = 120;
	/** How many of the benches are taken by those of the regiment, and how often one of them shoots, in ticks. */
	private static final int SOLDATI = 3, OGNI = 46;
	/** Which of the targets of the long range are down, and of which day. */
	private static final Set<String> GIU = new HashSet<>();
	private static long giorno = Long.MIN_VALUE;

	private LineaDiTiro() {
	}

	static void clear() {
		GIU.clear();
		giorno = Long.MIN_VALUE;
		AlBersaglio.clear();
	}

	static boolean acceso() {
		return Sistema.POLIGONO.acceso() && Sistema.ZONE.acceso() && Sistema.CARRIERA.acceso();
	}

	static boolean aperto(long day, double hour) {
		return acceso() && Poligono.aperto(day, hour);
	}

	static void register() {
		SetUps.register((long day) -> acceso() && Poligono.giorno(day) ? strada() : List.of());
		Ordinanze.register(day -> acceso() && Poligono.giorno(day) ? List.of(new Ordinanze.Ordinanza("poligono", "Terrequiete", List.of(), false, 8, 13, List.of(), 0, "poligono")) : List.of());
		Agenda.register((p, from, to, out) -> {
			for (long d = from; acceso() && Ferme.serve(p) && d <= to; d++) {
				if (Poligono.giorno(d)) {
					out.accept(new Agenda.Impegno(d, Poligono.DALLE, Agenda.Tipo.IMPEGNO, Component.translatable(AlBersaglio.T + "agenda")));
				}
			}
		});
		TalkOfTheTown.register(day -> acceso() && Poligono.giorno(day) ? "forze_poligono" : null);
		Usi.on((p, city, pos, state) -> {
			p.sendOverlayMessage(Component.translatable(AlBersaglio.T + (InCorso.di(p) instanceof AlBersaglio ? "al_banco" : "banco_chiedi")));
			return true;
		}, "banco_tiro");
		Usi.on((p, city, pos, state) -> {
			p.sendSystemMessage(Component.translatable(AlBersaglio.T + "regole"));
			return true;
		}, "regole_poligono");
	}

	/** The sign and the two barriers on the way in. */
	private static List<SetUps.SetUp> strada() {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Object[] w : new Object[][] {{"cartello_poligono", 4, -6}, {"transenna", -2, -6}, {"transenna", 2, -6}}) {
			int x = Terrequiete.zona().x((int) w[1], (int) w[2]), z = Terrequiete.zona().z((int) w[1], (int) w[2]);
			out.add(new SetUps.SetUp("poligono/" + w[0] + w[1], x, z, Poligono.DALLE - 0.3, Poligono.ALLE + 0.3, () -> new Pieces().add((String) w[0], x, it.trapanimafia.world.CityTerrain.standY(x, z), z, Terrequiete.zona().way(2)).blocks()).vicino(3));
		}
		return out;
	}

	// ------------------------------------------------------------------ who is there

	/** Whether somebody, or some animal, is beyond the benches: then nobody shoots. */
	static boolean oltre(ServerLevel city) {
		return qualcuno(city, 10, 42, CampoManovra.LINEA_V + 2, CampoManovra.LONTANI_V + 6);
	}

	/** Whether somebody is in a piece of the plan. */
	static boolean qualcuno(ServerLevel city, double u0, double u1, double v0, double v1) {
		double ax = Terrequiete.x(u0, v0), az = Terrequiete.z(u0, v0), bx = Terrequiete.x(u1, v1), bz = Terrequiete.z(u1, v1), y = Terrequiete.livello();
		AABB box = new AABB(Math.min(ax, bx), y - 2, Math.min(az, bz), Math.max(ax, bx), y + 9, Math.max(az, bz));
		return !city.getEntities((net.minecraft.world.entity.Entity) null, box, e -> (e instanceof LivingEntity || e instanceof AnimaleEntity) && !e.isSpectator()).isEmpty();
	}

	private static boolean vicini(ServerLevel city, double reach) {
		double x = Terrequiete.x(20, 70), z = Terrequiete.z(20, 70);
		return city.players().stream().anyMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < reach);
	}

	/** Every second. */
	static void gente(ServerLevel city, long day, double hour) {
		if (giorno != day) {
			giorno = day;
			GIU.clear();
		}
		if (!acceso() || !Poligono.giorno(day) || hour < Poligono.DALLE - 0.3 || hour >= Poligono.ALLE + 0.2 || !vicini(city, VEDE + 60)) {
			return;
		}
		InCampo.tiene(city, "direttore", 26, 56, 0, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, Accessorio.TACCUINO, null, 34, 54);
		boolean open = Poligono.aperto(day, hour);
		for (int k = 0; k < SOLDATI; k++) {
			double[] at = Tiro.posto(k);
			InCampo.tiene(city, "tiro/" + k, at[0], at[1], 0, Abito.MIMETICA, Accessorio.CUFFIE_ANTIRUMORE, open ? Accessorio.FUCILE_SCUOLA : null, open ? Gesto.MIRA : null, 18, 34);
		}
		InCampo.tiene(city, "aspetta/0", 20, 55, 0, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, Gesto.BRACCIA_CONSERTE, 18, 34);
		// the shapes and the drums of the long one
		for (Bersaglio b : Bersagli.TUTTI) {
			boolean down = GIU.contains(b.id());
			String id = "tiro/" + b.id() + (down ? "/giu" : "");
			if (SetUps.posto(id) == null) {
				SetUps.add(cosa(b, id, down));
			}
		}
	}

	private static SetUps.SetUp cosa(Bersaglio b, String id, boolean down) {
		int x = Terrequiete.zona().x(b.u(), b.v()), z = Terrequiete.zona().z(b.u(), b.v());
		return new SetUps.SetUp(id, x, z, 0, 24, () -> new Pieces().add(b.pezzo() + (down ? "_giu" : ""), x, Terrequiete.livello(), z, Terrequiete.zona().way(2)).blocks());
	}

	/** Everything that is out on a morning of the range, for the previews: the ones named are down. */
	static List<SetUps.SetUp> cose(Set<String> down) {
		List<SetUps.SetUp> out = strada();
		for (Bersaglio b : Bersagli.TUTTI) {
			out.add(cosa(b, "tiro/" + b.id(), down.contains(b.id())));
		}
		return out;
	}

	static boolean inPiedi(Bersaglio b) {
		return !GIU.contains(b.id());
	}

	/** One of them is hit, and stays down until the next morning of the range. */
	static void cade(ServerLevel city, Bersaglio b) {
		if (GIU.add(b.id())) {
			SetUps.toglie("tiro/" + b.id());
			SetUps.add(cosa(b, "tiro/" + b.id() + "/giu", true));
			city.playSound(null, Terrequiete.x(b.u(), b.v()), Terrequiete.livello() + 1, Terrequiete.z(b.u(), b.v()), ForzeSuoni.LEGNO, SoundSource.BLOCKS, 5f, 1f);
		}
	}

	/** All of them up again: at the end of the morning they are taken in. */
	static void ritira() {
		for (Bersaglio b : Bersagli.TUTTI) {
			SetUps.toglie("tiro/" + b.id());
			SetUps.toglie("tiro/" + b.id() + "/giu");
		}
	}

	/** Every tick: the shots of those of the regiment, and how they sound from afar. */
	static void tick(ServerLevel city, long now) {
		if (now % 23 != 5 && now % 160 != 90) {
			return;
		}
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (now % 160 == 90 && acceso() && Poligono.giorno(day) && hour >= Poligono.ALLE + 0.25 && hour < Poligono.ALLE + 0.6) {
			ritira();
		}
		if (!aperto(day, hour)) {
			return;
		}
		if (now % 23 == 5 && vicini(city, VEDE) && !oltre(city)) {
			int k = (int) Math.floorMod(CityHash.mix(now), (long) SOLDATI * OGNI / 23);
			java.util.UUID who = k < SOLDATI ? Custodi.chi("campo/tiro/" + k) : null;
			CittadinoEntity e = who == null ? null : it.trapanimafia.residents.ResidentsFeature.director().entityOf(who);
			if (e != null) {
				double[] at = Tiro.posto(k);
				double x = Terrequiete.x(at[0], at[1] + 1.4), z = Terrequiete.z(at[0], at[1] + 1.4);
				city.playSound(null, x, e.getEyeY(), z, ForzeSuoni.COLPO, SoundSource.NEUTRAL, 2.6f, 0.94f + 0.03f * k);
				city.sendParticles(ParticleTypes.SMOKE, x, e.getEyeY() - 0.15, z, 3, 0.05, 0.05, 0.05, 0.004);
			}
		}
		if (now % 160 == 90) {
			lontano(city, day);
		}
	}

	/** From some hundred blocks one hears them by the side they are on, and more with the wind behind them. */
	private static void lontano(ServerLevel city, long day) {
		double x = Terrequiete.x(20, 60), z = Terrequiete.z(20, 60);
		Holder<SoundEvent> held = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ForzeSuoni.LONTANI);
		for (ServerPlayer p : city.players()) {
			double dx = p.getX() - x, dz = p.getZ() - z, far = Math.hypot(dx, dz);
			if (far < VEDE || far > Poligono.SI_SENTE) {
				continue;
			}
			double[] wind = Drappo.verso(CityWeather.of(day));
			double loud = Math.clamp((1 - (far - VEDE) / (Poligono.SI_SENTE - VEDE)) * (0.8 + 0.35 * (dx * wind[0] + dz * wind[1]) / far), 0, 1), reach = 30 / far;
			if (loud > 0.04) {
				p.connection.send(new ClientboundSoundPacket(held, SoundSource.AMBIENT, p.getX() - dx * reach, p.getY() + 2, p.getZ() - dz * reach, (float) (loud * 0.8), 1, city.getRandom().nextLong()));
			}
		}
	}
}
