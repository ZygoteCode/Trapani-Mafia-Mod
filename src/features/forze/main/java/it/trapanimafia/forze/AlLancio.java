package it.trapanimafia.forze;

import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.gen.monument.CampoManovra;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A turn at the pit (phase 29 [AR-38], {@link Buca}): six pieces of painted wood, one after the other, over a row of sacks into three marked holes; and the two trainees who do the same on their own while nobody plays. Server thread.
 */
final class AlLancio extends Lavoro {
	static final String B = "trapani_mafia.forze.buca.";
	private static final int MASSIMO = 6_000, PAUSA = 34;
	private static UUID occupata;

	private final String id;
	private final List<String> bandierine = new ArrayList<>();
	private int fatti, punti, lasciato = -1;
	private long pronto, finito = -1;
	private boolean dato, inAria;

	private AlLancio(ServerPlayer who) {
		super(who, Terrequiete.x(CampoManovra.LANCIO_U, 30), Terrequiete.z(CampoManovra.LANCIO_U, 30), Buca.LONTANO);
		id = "lancio/" + who.getStringUUID().substring(0, 8) + "/";
		occupata = who.getUUID();
		dice(who, ChatFormatting.GRAY, "buca");
	}

	static void clear() {
		occupata = null;
	}

	/** Somebody asks for the pit: null while there is somebody else at it. */
	static AlLancio chiede(ServerPlayer p) {
		ServerPlayer other = occupata == null ? null : p.level().getServer().getPlayerList().getPlayer(occupata);
		return other != null && other != p && InCorso.di(other) instanceof AlLancio ? null : new AlLancio(p);
	}

	@Override
	int punti() {
		return punti;
	}

	@Override
	int tick(ServerLevel city, long now) {
		if (lontano() || now - da > MASSIMO) {
			return -2;
		}
		if (finito >= 0) {
			return now - finito > 50 ? Buca.voto(punti) : -1;
		}
		if (!dato) {
			dato = true;
			ItemStack one = new ItemStack(ForzeFeature.SIMULACRO_LEGNO);
			if (chi.getMainHandItem().isEmpty()) {
				chi.setItemInHand(InteractionHand.MAIN_HAND, one);
			} else if (!chi.getInventory().add(one)) {
				chi.sendSystemMessage(Component.translatable(B + "mani").withStyle(ChatFormatting.YELLOW));
				return -2;
			}
		}
		double off = Math.hypot(Terrequiete.u(chi.getX(), chi.getZ()) - CampoManovra.LANCIO_U, Terrequiete.v(chi.getX(), chi.getZ()) - CampoManovra.LANCIO_V);
		int[] hole = Buca.buca(fatti);
		if (lasciato >= 0) {
			int held = lasciato;
			lasciato = -1;
			if (off <= Buca.POSTO && !inAria && now >= pronto) {
				lancia(city, held);
			}
		}
		if (now % 6 == 0) { // where one stands, or the hole that comes next
			boolean there = off <= Buca.POSTO;
			double x = there ? Terrequiete.x(hole[0], hole[1]) : Terrequiete.x(CampoManovra.LANCIO_U, CampoManovra.LANCIO_V), z = there ? Terrequiete.z(hole[0], hole[1]) : Terrequiete.z(CampoManovra.LANCIO_U, CampoManovra.LANCIO_V);
			for (int k = 0; k < 4; k++) {
				city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, x, Terrequiete.livello() + 0.3 + k * 0.5, z, 1, 0.1, 0.05, 0.1, 0);
			}
		}
		if (chi.isUsingItem() && chi.getUseItem().is(ForzeFeature.SIMULACRO_LEGNO)) {
			if (now % 2 == 0) {
				chi.sendOverlayMessage(Component.literal(barra(chi.getTicksUsingItem())).withStyle(ChatFormatting.GREEN));
			}
		} else if (!inAria && now % 20 == 0 && now - pronto > 30) {
			chi.sendOverlayMessage(off > Buca.POSTO ? Component.translatable(B + "posto") : Component.translatable(B + "tocca", fatti + 1, Buca.LANCI, fatti / 2 + 1, punti));
		}
		return -1;
	}

	/** How hard one is going to throw. */
	static String barra(int held) {
		int full = Math.clamp(Math.round(10f * held / Buca.PIENO), 0, 10);
		return "▮".repeat(full) + "▯".repeat(10 - full);
	}

	/** The button is let go: it leaves the hand at the next tick, with the look they had at that moment. */
	void lascia(int held) {
		lasciato = held;
	}

	private void lancia(ServerLevel city, int held) {
		inAria = true;
		Vec3 look = chi.getLookAngle();
		Simulacro one = new Simulacro(city, chi.getX() + look.x * 0.4, chi.getEyeY() - 0.1, chi.getZ() + look.z * 0.4, chi);
		one.setDeltaMovement(look.scale(Buca.spinta(held)));
		city.addFreshEntity(one);
		city.playSound(null, chi.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6f, 0.7f);
		chi.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		pronto = city.getGameTime() + 200; // should it never come down: they give another
	}

	/** It has fallen: how far from the hole, the little flag, what it is worth. */
	void caduto(ServerLevel city, Vec3 at, BlockPos ground) {
		if (!inAria || finito >= 0) {
			return;
		}
		inAria = false;
		long now = city.getGameTime();
		pronto = now + PAUSA;
		int[] hole = Buca.buca(fatti);
		double far = Math.hypot(Terrequiete.u(at.x, at.z) - hole[0], Terrequiete.v(at.x, at.z) - hole[1]);
		int worth = Buca.vale(far);
		punti += worth;
		fatti++;
		String flag = id + fatti;
		bandierine.add(flag);
		BlockPos over = ground.above();
		SetUps.add(new SetUps.SetUp(flag, over.getX(), over.getZ(), 0, 24, () -> new Pieces().add("bandierina_lancio", over.getX(), over.getY(), over.getZ(), Terrequiete.zona().way(2)).blocks()));
		chi.sendOverlayMessage(Component.translatable(B + parolaKey(far), String.format(java.util.Locale.ROOT, "%.1f", far), worth).withStyle(worth >= 7 ? ChatFormatting.GREEN : worth >= 2 ? ChatFormatting.WHITE : ChatFormatting.YELLOW));
		if (worth == 10) {
			city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1.3f);
		}
		if (fatti >= Buca.LANCI) {
			finito = now;
			dice(chi, ChatFormatting.WHITE, "buca.fine", punti, 10 * Buca.LANCI);
		} else if (fatti % 2 == 0) {
			dice(chi, ChatFormatting.AQUA, "buca.prossima", fatti / 2 + 1);
		}
	}

	private static String parolaKey(double far) {
		return "caduto." + Buca.parola(far);
	}

	@Override
	void finisce(ServerLevel city) {
		if (chi.getUUID().equals(occupata)) {
			occupata = null;
		}
		chi.stopUsingItem();
		bandierine.forEach(SetUps::toglie);
		for (int k = 0; k < chi.getInventory().getContainerSize(); k++) {
			if (chi.getInventory().getItem(k).is(ForzeFeature.SIMULACRO_LEGNO)) {
				chi.getInventory().setItem(k, ItemStack.EMPTY);
			}
		}
		for (ItemEntity e : city.getEntitiesOfClass(ItemEntity.class, new AABB(chi.blockPosition()).inflate(48), e -> e.getItem().is(ForzeFeature.SIMULACRO_LEGNO))) {
			e.discard();
		}
	}

	// ------------------------------------------------------------------ the two who do it on their own

	/** From when to when there is somebody at it. */
	static boolean aperta(long day, double hour) {
		return Protezioni.esercizi(day) && Terrequiete.lavora(day, hour);
	}

	/** Every second: one with a piece of wood in the hand, one who waits their turn; not while somebody plays. */
	static void gente(ServerLevel city, long day, double hour) {
		if (!aperta(day, hour) || hour < 8.5 || hour >= 12 || occupata != null) {
			return;
		}
		InCampo.tiene(city, "lancio/0", CampoManovra.LANCIO_U, CampoManovra.LANCIO_V, 0, Abito.MIMETICA, Accessorio.ELMETTO_ESERCITAZIONE, Accessorio.SIMULACRO_LANCIO, null, 18, 30);
		InCampo.tiene(city, "lancio/1", CampoManovra.LANCIO_U + 3, CampoManovra.LANCIO_V - 1, 0, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, Gesto.BRACCIA_CONSERTE, 18, 30);
		long now = city.getGameTime();
		if (now / 20 % 9 != 0) {
			return;
		}
		UUID who = Custodi.chi("campo/lancio/0");
		CittadinoEntity e = who == null ? null : it.trapanimafia.residents.ResidentsFeature.director().entityOf(who);
		if (e == null || LineaDiTiro.qualcuno(city, 27, 39, 24, 47)) { // somebody is walking about in the sand
			return;
		}
		var chance = city.getRandom();
		int[] hole = CampoManovra.BUCHE[chance.nextInt(CampoManovra.BUCHE.length)];
		double hu = hole[0] + chance.nextDouble() * 3 - 1.5, hv = hole[1] + chance.nextDouble() * 5 - 2.5, hx = Terrequiete.x(hu, hv), hz = Terrequiete.z(hu, hv);
		double dx = hx - e.getX(), dz = hz - e.getZ(), far = Math.hypot(dx, dz);
		int held = 0;
		while (held < Buca.PIENO && Buca.arriva(held, 42, 1.6) < far) {
			held++;
		}
		double v = Buca.spinta(held), flat = v * Math.cos(Math.toRadians(42));
		Simulacro one = new Simulacro(city, e.getX() + dx / far * 0.5, e.getEyeY() - 0.1, e.getZ() + dz / far * 0.5, null);
		one.setDeltaMovement(dx / far * flat, v * Math.sin(Math.toRadians(42)), dz / far * flat);
		city.addFreshEntity(one);
		e.gesture(Gesto.INDICA);
		city.playSound(null, e.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL, 0.5f, 0.7f);
	}
}
