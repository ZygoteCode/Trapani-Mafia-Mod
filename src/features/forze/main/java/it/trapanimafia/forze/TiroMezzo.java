package it.trapanimafia.forze;

import it.trapanimafia.forze.Bersagli.Bersaglio;
import it.trapanimafia.forze.Bersagli.Fine;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.gen.monument.CampoManovra;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * Six shots from the tracked one (phase 28 [FA-47]): one drives it out of the shed on to one of the three places, turns the turret by looking round, reads the distance on the sight, shoots at plywood and at empty drums. A thump, smoke, a
 * puff of dust where it lands: the ground stays as it is, and nobody shoots while anybody is out there. Server thread.
 */
final class TiroMezzo extends Lavoro {
	private static final int RICARICA = 56, MASSIMO = 9_600;
	private static final double FERMO = 0.02;

	/** One that is in the air. */
	private record Volo(double[] da, double[] verso, Fine fine, long quando) {
	}

	private final VehicleEntity mezzo;
	private final List<Volo> volano = new ArrayList<>();
	private int sparati, presi, piazzola = -1;
	private long pronto;
	private boolean fermi;
	private Mira.Vista vista = Mira.Vista.SPENTA;

	TiroMezzo(ServerPlayer who, VehicleEntity v) {
		super(who, Terrequiete.x(-52, 110), Terrequiete.z(-52, 110), 200);
		mezzo = v;
		dice(who, ChatFormatting.GRAY, "tiro_mezzo");
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Mira.Vista.TYPE, Mira.Vista.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Mira.Spara.TYPE, Mira.Spara.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Mira.Spara.TYPE, (q, context) -> {
			if (InCorso.di(context.player()) instanceof TiroMezzo t && context.player().level() instanceof ServerLevel city) {
				t.spara(city);
			}
		});
	}

	@Override
	boolean conMezzo() {
		return true;
	}

	@Override
	int punti() {
		return presi;
	}

	private int numero() {
		return piazzola + 1;
	}

	@Override
	int tick(ServerLevel city, long now) {
		if (mezzo.isRemoved() || lontano() || now - da > MASSIMO) {
			return -2;
		}
		vola(city, now);
		if (sparati >= Bersagli.COLPI && volano.isEmpty()) {
			dice(chi, ChatFormatting.WHITE, "tiro_mezzo.fine", presi, Bersagli.COLPI);
			return Bersagli.voto(presi);
		}
		if (chi.getVehicle() != mezzo) {
			if (now % 20 == 0) {
				chi.sendOverlayMessage(Component.translatable(K + "guida.sali"));
			}
			mezzo.miraChiGuida = false;
			mostra(Mira.Vista.SPENTA);
			return -1;
		}
		int at = Bersagli.piazzola(Terrequiete.u(mezzo.getX(), mezzo.getZ()), Terrequiete.v(mezzo.getX(), mezzo.getZ()));
		float off = net.minecraft.util.Mth.wrapDegrees(mezzo.getYRot() - Terrequiete.yaw(0, 1));
		boolean ready = at >= 0 && mezzo.passo() < FERMO && Math.abs(off) < 30;
		mezzo.miraChiGuida = ready;
		if (ready) {
			piazzola = at;
		}
		if (now % 20 == 0) {
			fermi = at >= 0 && LineaDiTiro.qualcuno(city, -106, 6, CampoManovra.PIAZZOLA_V1 + 2, 224);
		}
		mostra(ready ? new Mira.Vista(true, !fermi && now >= pronto) : Mira.Vista.SPENTA);
		if (at < 0 && now % 6 == 0) {
			int k = CampoManovra.PIAZZOLE.length / 2;
			double x = Terrequiete.x(CampoManovra.PIAZZOLE[k], 141), z = Terrequiete.z(CampoManovra.PIAZZOLE[k], 141);
			for (int h = 0; h < 6; h++) {
				city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, x, Terrequiete.livello() + 0.5 + h * 0.8, z, 1, 0.2, 0.05, 0.2, 0);
			}
		}
		if (now % 10 == 0 && now - pronto > -RICARICA + 24) {
			chi.sendOverlayMessage(Component.translatable(K + (at < 0 ? "tiro_mezzo.vai" : !ready ? "tiro_mezzo.fermo" : fermi ? "tiro_mezzo.cessate" : now < pronto ? "tiro_mezzo.ricarica" : "tiro_mezzo.pronto"), Bersagli.COLPI - sparati, presi)
					.withStyle(fermi && ready ? ChatFormatting.RED : ready && now >= pronto ? ChatFormatting.GREEN : ChatFormatting.WHITE));
		}
		return -1;
	}

	/** The sight on their screen: told only when it changes. */
	private void mostra(Mira.Vista now) {
		if (!now.equals(vista)) {
			vista = now;
			if (ServerPlayNetworking.canSend(chi, Mira.Vista.TYPE)) {
				ServerPlayNetworking.send(chi, now);
			}
		}
	}

	private void spara(ServerLevel city) {
		long now = city.getGameTime();
		if (!mezzo.miraChiGuida || fermi || now < pronto || sparati >= Bersagli.COLPI || chi.getVehicle() != mezzo) {
			return;
		}
		double[] m = mezzo.torretta().bocca(mezzo.getX(), mezzo.getY(), mezzo.getZ(), mezzo.getYRot());
		double u = Terrequiete.u(m[0], m[2]), v = Terrequiete.v(m[0], m[2]);
		double[] from = {u, v, m[1] - Terrequiete.livello()}, way = {Terrequiete.u(m[0] + m[3], m[2] + m[5]) - u, Terrequiete.v(m[0] + m[3], m[2] + m[5]) - v, m[4]};
		List<Bersaglio> standing = Bersagli.TUTTI.stream().filter(LineaDiTiro::inPiedi).toList();
		Fine end = Bersagli.fine(from, way, standing);
		if (!end.dentro()) {
			chi.sendOverlayMessage(Component.translatable(K + "tiro_mezzo.oltre").withStyle(ChatFormatting.RED));
			return;
		}
		pronto = now + RICARICA;
		sparati++;
		volano.add(new Volo(from, way, end, now));
		mezzo.colpo();
		city.playSound(null, m[0], m[1], m[2], ForzeSuoni.TIRO, SoundSource.PLAYERS, 8f, 1f);
		city.sendParticles(ParticleTypes.LARGE_SMOKE, m[0] + m[3] * 0.6, m[1], m[2] + m[5] * 0.6, 16, 0.25, 0.2, 0.25, 0.03);
		city.sendParticles(ParticleTypes.CLOUD, m[0] + m[3], m[1], m[2] + m[5], 8, 0.15, 0.12, 0.15, 0.05);
	}

	/** Those that are in the air: a thread of smoke, and how they end. */
	private void vola(ServerLevel city, long now) {
		for (Volo w : List.copyOf(volano)) {
			long t = now - w.quando;
			if (t < w.fine.ticks()) {
				double[] at = Bersagli.dopo(w.da, w.verso, t);
				city.sendParticles(ParticleTypes.SMOKE, Terrequiete.x(at[0], at[1]), Terrequiete.livello() + at[2], Terrequiete.z(at[0], at[1]), 3, 0.05, 0.05, 0.05, 0.002);
				continue;
			}
			volano.remove(w);
			double x = Terrequiete.x(w.fine.u(), w.fine.v()), z = Terrequiete.z(w.fine.u(), w.fine.v()), y = Terrequiete.livello() + w.fine.h();
			if (w.fine.colpito() != null) {
				presi++;
				LineaDiTiro.cade(city, w.fine.colpito());
				city.sendParticles(ParticleTypes.CLOUD, x, y, z, 10, 0.5, 0.4, 0.5, 0.02);
				chi.sendOverlayMessage(Component.translatable(K + "tiro_mezzo.preso", presi).withStyle(ChatFormatting.GREEN));
				city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
			} else {
				city.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState()), x, y + 0.2, z, 40, 0.7, 0.3, 0.7, 0.1);
				city.sendParticles(ParticleTypes.CLOUD, x, y + 0.4, z, 8, 0.6, 0.3, 0.6, 0.02);
				city.playSound(null, x, y, z, SoundEvents.SHOVEL_FLATTEN.value(), SoundSource.BLOCKS, 4f, 0.6f);
				chi.sendOverlayMessage(Component.translatable(K + "tiro_mezzo.perso", scarto(w.fine)).withStyle(ChatFormatting.YELLOW));
			}
		}
	}

	/** What to correct: too short, too long, or aside, by the nearest that is standing in front of this place. */
	private Component scarto(Fine f) {
		Bersaglio near = null;
		double least = Double.MAX_VALUE;
		for (Bersaglio b : Bersagli.di(Math.max(0, piazzola))) {
			double d = Math.hypot(b.mezzo() - f.u(), b.v() - f.v());
			if (LineaDiTiro.inPiedi(b) && d < least) {
				least = d;
				near = b;
			}
		}
		if (near == null) {
			return Component.translatable(K + "tiro_mezzo.scarto.niente");
		}
		double long_ = f.v() - near.v(), side = f.u() - near.mezzo();
		return Component.translatable(K + "tiro_mezzo.scarto." + (Math.abs(side) > Math.abs(long_) ? side > 0 ? "destra" : "sinistra" : long_ > 0 ? "lungo" : "corto"), Math.max(1, Math.round(Math.max(Math.abs(side), Math.abs(long_)))));
	}

	@Override
	void finisce(ServerLevel city) {
		mezzo.miraChiGuida = false;
		mostra(Mira.Vista.SPENTA);
		Rimessa.rende(chi.getUUID());
	}
}
