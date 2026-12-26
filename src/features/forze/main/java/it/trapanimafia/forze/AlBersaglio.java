package it.trapanimafia.forze;

import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.forze.Tiro.Colpo;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.world.gen.monument.CampoManovra;
import net.minecraft.ChatFormatting;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A turn at the short range (phase 28 [FA-23]): the first time three questions on the board of the rules, then ten shots at two sheets of paper, from one's own bench and from nowhere else. Whoever turns aside is told once, and twice is
 * sent home; if anybody is beyond the line, a person or a dog, nobody shoots. Server thread.
 */
final class AlBersaglio extends Lavoro {
	static final String T = "trapani_mafia.forze.tiro.";
	/** The lanes for who plays: the others are of those of the regiment. */
	static final int PRIMA = 3;
	private static final double SPAZIO = 1.7;
	private static final int PAUSA = 24, MASSIMO = 7_200;
	/** The sheets of the last turn of each. */
	static final Map<UUID, List<Colpo>> ULTIMI = new HashMap<>();
	private static final Map<Integer, UUID> CORSIE = new HashMap<>();

	private final int corsia;
	private final List<Colpo> colpi = new ArrayList<>();
	private Fogli regole;
	private long pronto;
	private int avvisi;
	private boolean dato, fermi;
	/** For how long they had looked when they let go: judged at the next tick, with the look they had at that moment. */
	private int lasciato = -1;

	private AlBersaglio(ServerPlayer who, int lane, boolean knows, long seed) {
		super(who, Terrequiete.x(Tiro.posto(lane)[0], Tiro.posto(lane)[1]), Terrequiete.z(Tiro.posto(lane)[0], Tiro.posto(lane)[1]), 34);
		corsia = lane;
		CORSIE.put(lane, who.getUUID());
		regole = knows ? null : new Fogli(who, Terrequiete.x(24, 56), Terrequiete.z(24, 56), Serie.REGOLE, seed);
		dice(who, ChatFormatting.GRAY, knows ? "tiro" : "tiro.regole");
	}

	static void clear() {
		ULTIMI.clear();
		CORSIE.clear();
	}

	/** Somebody asks for a bench: null when there is none free. */
	static AlBersaglio chiede(ServerPlayer p, boolean knows, long seed) {
		CORSIE.values().removeIf(id -> {
			ServerPlayer q = p.level().getServer().getPlayerList().getPlayer(id);
			return q == null || !(InCorso.di(q) instanceof AlBersaglio);
		});
		for (int lane = PRIMA; lane < CampoManovra.CORSIE; lane++) {
			if (!CORSIE.containsKey(lane)) {
				return new AlBersaglio(p, lane, knows, seed);
			}
		}
		return null;
	}

	int corsia() {
		return corsia;
	}

	@Override
	Fogli fogli() {
		return regole;
	}

	@Override
	int punti() {
		return Tiro.punti(colpi);
	}

	@Override
	int tick(ServerLevel city, long now) {
		if (lontano() || now - da > MASSIMO) {
			return -2;
		}
		if (regole != null) {
			int how = regole.tick(city, now);
			if (how == -2 || how == 0) {
				dice(chi, ChatFormatting.YELLOW, "tiro.regole.male");
				return -2;
			}
			if (how > 0) {
				regole = null;
				Patentini.sa(chi);
				dice(chi, ChatFormatting.GREEN, "tiro.regole.bene");
			}
			return -1;
		}
		if (colpi.size() >= Tiro.COLPI) {
			ULTIMI.put(chi.getUUID(), List.copyOf(colpi));
			Pagine.mostra(chi, "tiro:");
			return Tiro.voto(Tiro.punti(colpi));
		}
		if (!dato && !da(city)) {
			return -2;
		}
		if (lasciato >= 0) {
			int looked = lasciato;
			lasciato = -1;
			spara(city, looked);
		}
		double[] at = Tiro.posto(corsia);
		double off = Math.hypot(Terrequiete.u(chi.getX(), chi.getZ()) - at[0], Terrequiete.v(chi.getX(), chi.getZ()) - at[1]);
		if (now % 10 == 0) {
			fermi = LineaDiTiro.oltre(city);
		}
		if (off > SPAZIO) {
			if (now % 6 == 0) {
				for (int k = 0; k < 4; k++) {
					city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, Terrequiete.x(at[0], at[1]), Terrequiete.livello() + 0.3 + k * 0.5, Terrequiete.z(at[0], at[1]), 1, 0.1, 0.05, 0.1, 0);
				}
				chi.sendOverlayMessage(Component.translatable(T + "banco", corsia + 1));
			}
			return -1;
		}
		if (chi.isUsingItem() && chi.getUseItem().is(ForzeFeature.FUCILE_SCUOLA) && !Tiro.sicuro(chi.getYRot(), chi.getXRot())) {
			chi.stopUsingItem();
			avvisi++;
			city.playSound(null, chi.blockPosition(), it.trapanimafia.personaggi.PersonaggiFeature.FISCHIETTO, SoundSource.NEUTRAL, 1f, 1f);
			chi.sendSystemMessage(Component.translatable(T + (avvisi > 1 ? "fuori" : "avviso")).withStyle(avvisi > 1 ? ChatFormatting.RED : ChatFormatting.YELLOW));
			if (avvisi > 1) {
				return -2;
			}
		}
		if (now % 20 == 0 && !chi.isUsingItem() && now - pronto > 40) {
			chi.sendOverlayMessage(Component.translatable(T + (fermi ? "cessate" : colpi.size() < Tiro.VICINI ? "vicino" : "lontano"), colpi.size() + 1, Tiro.COLPI, punti()).withStyle(fermi ? ChatFormatting.RED : ChatFormatting.WHITE));
		}
		return -1;
	}

	/** Puts it in their hand, or in their pockets. */
	private boolean da(ServerLevel city) {
		dato = true;
		ItemStack one = new ItemStack(ForzeFeature.FUCILE_SCUOLA);
		if (chi.getMainHandItem().isEmpty()) {
			chi.setItemInHand(InteractionHand.MAIN_HAND, one);
		} else if (!chi.getInventory().add(one)) {
			chi.sendSystemMessage(Component.translatable(T + "mani").withStyle(ChatFormatting.YELLOW));
			return false;
		}
		city.playSound(null, chi.blockPosition(), SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 0.8f, 0.9f);
		dice(chi, ChatFormatting.GRAY, "tiro.come");
		return true;
	}

	/** Somebody lets go of the button after having looked for so many ticks: which way they looked comes with the next packet, that is of the same moment. */
	void lascia(int looked) {
		lasciato = looked;
	}

	private void spara(ServerLevel city, int looked) {
		long now = city.getGameTime();
		double u = Terrequiete.u(chi.getX(), chi.getZ()), v = Terrequiete.v(chi.getX(), chi.getZ());
		double[] at = Tiro.posto(corsia);
		if (regole != null || colpi.size() >= Tiro.COLPI || now < pronto || Math.hypot(u - at[0], v - at[1]) > SPAZIO) {
			return;
		}
		if (looked < FucileScuola.RESPIRO) {
			chi.sendOverlayMessage(Component.translatable(T + "respira"));
			return;
		}
		if (fermi || !Tiro.sicuro(chi.getYRot(), chi.getXRot())) {
			chi.sendOverlayMessage(Component.translatable(T + "cessate").withStyle(ChatFormatting.RED));
			return;
		}
		pronto = now + PAUSA;
		var look = chi.getLookAngle();
		double du = Terrequiete.u(chi.getX() + look.x, chi.getZ() + look.z) - u, dv = Terrequiete.v(chi.getX() + look.x, chi.getZ() + look.z) - v;
		boolean far = colpi.size() >= Tiro.VICINI;
		Colpo c = Tiro.colpo(u, v, chi.getEyeY() - Terrequiete.livello(), du, dv, look.y, corsia, far);
		colpi.add(c);
		city.playSound(null, chi.getX() + look.x, chi.getEyeY(), chi.getZ() + look.z, ForzeSuoni.COLPO, SoundSource.PLAYERS, 3f, 0.97f + (colpi.size() % 3) * 0.02f);
		city.sendParticles(ParticleTypes.SMOKE, chi.getX() + look.x * 1.3, chi.getEyeY() - 0.1 + look.y * 1.3, chi.getZ() + look.z * 1.3, 3, 0.04, 0.04, 0.04, 0.005);
		chi.sendOverlayMessage(Component.translatable(T + "colpo", colpi.size(), Tiro.COLPI, c.punti(), Component.translatable(T + "verso." + (c.punti() == 0 ? 9 : Tiro.verso(c)))).withStyle(c.punti() >= 8 ? ChatFormatting.GREEN : c.punti() >= 4 ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
		if (colpi.size() == Tiro.VICINI) {
			dice(chi, ChatFormatting.AQUA, "tiro.lontano", punti());
		}
	}

	@Override
	void finisce(ServerLevel city) {
		CORSIE.remove(corsia, chi.getUUID());
		chi.stopUsingItem();
		// it is handed back: from the hands, from the pockets, from the ground
		for (int k = 0; k < chi.getInventory().getContainerSize(); k++) {
			if (chi.getInventory().getItem(k).is(ForzeFeature.FUCILE_SCUOLA)) {
				chi.getInventory().setItem(k, ItemStack.EMPTY);
			}
		}
		for (ItemEntity e : city.getEntitiesOfClass(ItemEntity.class, new AABB(chi.blockPosition()).inflate(40), e -> e.getItem().is(ForzeFeature.FUCILE_SCUOLA))) {
			e.discard();
		}
	}
}
