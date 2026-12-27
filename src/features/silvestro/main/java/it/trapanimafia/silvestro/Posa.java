package it.trapanimafia.silvestro;

import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.silvestro.Accensione.Stato;
import it.trapanimafia.silvestro.Catalogo.Categoria;
import it.trapanimafia.silvestro.Catalogo.Famiglia;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.Regole.Perche;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Putting one down, lighting it, keeping people away, and what one does with those that did not go (phase 31 [CB-7, CB-8, CB-11]). Who stands too near is told to step back; if somebody is still there when the fuse is over, it does not
 * go. Server thread.
 */
final class Posa {
	private static final String T = "trapani_mafia.silvestro.";
	/** So many lie about at most: the oldest goes. */
	private static final int IN_GIRO = 80;
	private static final Deque<BottoEntity> TUTTI = new ArrayDeque<>();
	/** Up to how far somebody is told that something goes off. */
	static final double SENTITO = 260;

	private Posa() {
	}

	static void dice(ServerPlayer p, Prodotto what, Perche why) {
		p.sendOverlayMessage(Component.translatable(why.key(), what.distanza()).withStyle(ChatFormatting.YELLOW));
	}

	private static List<LivingEntity> dentro(ServerLevel city, Vec3 at, double r, @Nullable ServerPlayer but) {
		return city.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r, 3, r), e -> e != but && e.isAlive() && !e.isSpectator() && Math.hypot(e.getX() - at.x, e.getZ() - at.z) < r);
	}

	/** Whether that player may light it there; the people of the town who stand too near step back, and one tries again. */
	static Perche puo(ServerPlayer p, Prodotto what, Vec3 at) {
		ServerLevel city = p.level();
		double r = Regole.cerchio(what);
		int people = 0, animals = 0;
		for (LivingEntity e : what.mano() ? List.<LivingEntity>of() : dentro(city, at, r, p)) {
			if (e instanceof CittadinoEntity c) {
				people++;
				c.scappa(at, 50);
			} else if (e instanceof Player) {
				people++;
			} else {
				animals++;
			}
		}
		if (!what.mano()) {
			animals += city.getEntitiesOfClass(it.trapanimafia.personaggi.fauna.AnimaleEntity.class, new AABB(at, at).inflate(r, 3, r), e -> Math.hypot(e.getX() - at.x, e.getZ() - at.z) < r).size();
		}
		Luogo.Che where = city.dimension() == TrapaniWorld.LEVEL ? Luogo.di(at.x, at.z, what.vietato()) : Luogo.Che.LIBERO;
		return Regole.accende(what, where, !city.canSeeSky(BlockPos.containing(at.x, at.y + 0.5, at.z)), people, animals);
	}

	static boolean posa(ServerPlayer p, ItemStack stack, Prodotto what, Vec3 at) {
		ServerLevel city = p.level();
		BlockPos foot = BlockPos.containing(at.x, at.y + 0.1, at.z);
		if (!city.getBlockState(foot).getCollisionShape(city, foot).isEmpty() || !city.getFluidState(foot).isEmpty()) {
			p.sendOverlayMessage(Component.translatable(T + "no.posto").withStyle(ChatFormatting.YELLOW));
			return false;
		}
		BottoEntity e = new BottoEntity(city, p, what, at);
		if (!city.addFreshEntity(e)) {
			return false;
		}
		TUTTI.removeIf(BottoEntity::isRemoved);
		while (TUTTI.size() >= IN_GIRO) {
			TUTTI.removeFirst().discard();
		}
		TUTTI.addLast(e);
		stack.consume(1, p);
		city.playSound(null, foot, SoundEvents.ITEM_FRAME_PLACE, SoundSource.PLAYERS, 0.6f, 1.2f);
		p.sendOverlayMessage(Component.translatable(T + "posato", what.distanza()).withStyle(ChatFormatting.GRAY));
		return true;
	}

	/** Those that go at once: a pinch of little snaps at one's own feet, a tube of confetti over everybody's heads. */
	static boolean subito(ServerPlayer p, ItemStack stack, Prodotto what) {
		ServerLevel city = p.level();
		boolean paper = what.famiglia() == Famiglia.CORIANDOLI;
		Vec3 look = p.getLookAngle(), flat = new Vec3(look.x, 0, look.z).normalize();
		Vec3 at = paper ? p.position() : p.position().add(flat.scale(1.4));
		if (p.getCooldowns().isOnCooldown(stack)) {
			return false;
		}
		Perche why = puo(p, what, at);
		if (why == Perche.GENTE && paper && look.y > 0.3) {
			why = Perche.SI; // over their heads: that is what it is for
		}
		if (why != Perche.SI) {
			dice(p, what, why);
			return false;
		}
		p.getCooldowns().addCooldown(stack, paper ? 20 : 6);
		stack.consume(1, p);
		parte(city, what, city.getRandom().nextInt(1 << 24), at, 0);
		Botti.acceso(p, what, at);
		Botti.scoppia(city, at, 1, p);
		return true;
	}

	/** Tells every screen near enough that one goes off by itself, in so many ticks. */
	static void parte(ServerLevel city, Prodotto what, int seed, Vec3 at, int in) {
		Messaggi.Parte m = new Messaggi.Parte(List.of(new Messaggi.Lancio(Catalogo.tutti().indexOf(what), seed, at.x, at.y, at.z, in)));
		for (ServerPlayer q : city.players()) {
			if (q.distanceToSqr(at) < SENTITO * SENTITO && ServerPlayNetworking.canSend(q, Messaggi.Parte.TYPE)) {
				ServerPlayNetworking.send(q, m);
			}
		}
	}

	/** A hand on one that is on the ground. */
	static void tocca(ServerPlayer p, BottoEntity e) {
		Prodotto what = e.prodotto();
		Stato now = e.stato();
		ServerLevel city = p.level();
		switch (now) {
			case POSATO -> {
				if (p.isSecondaryUseActive()) {
					riprende(e, p);
					return;
				}
				Perche why = puo(p, what, e.position());
				if (why != Perche.SI) {
					dice(p, what, why);
					return;
				}
				e.accendi();
				city.playSound(null, e.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.6f, 1.1f);
				p.sendOverlayMessage(Component.translatable(T + (what.categoria() == Categoria.F1 ? "via.f1" : "via"), (int) Regole.cerchio(what)).withStyle(ChatFormatting.GOLD));
				Botti.acceso(p, what, e.position());
			}
			case MICCIA -> p.sendOverlayMessage(Component.translatable(T + "stato.miccia").withStyle(ChatFormatting.RED));
			case VIA, MANCATO -> {
				if (now == Stato.MANCATO && p.getMainHandItem().is(Items.WATER_BUCKET)) {
					e.bagna();
					city.playSound(null, e.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.8f, 1.2f);
					p.sendOverlayMessage(Component.translatable(T + "bagnato").withStyle(ChatFormatting.GREEN));
				} else if (Accensione.scotta(what, now)) {
					InMano.scotta(p, now == Stato.MANCATO ? "mancato" : "acceso");
				}
			}
			case FINITO, INNOCUO -> {
				e.discard();
				Resti.raccoglie(p, Regia.resti(what));
			}
		}
	}

	/** Taken back before it was lit: by hand, or by who had forgotten it. */
	static void riprende(BottoEntity e, @Nullable ServerPlayer p) {
		e.discard();
		if (p != null) {
			ItemStack back = new ItemStack(SilvestroFeature.cosa(e.prodotto()));
			if (!p.getInventory().add(back)) {
				p.drop(back, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
			p.sendOverlayMessage(Component.translatable(T + "ripreso").withStyle(ChatFormatting.GRAY));
		}
	}

	/** While the fuse burns the people of the town step back. */
	static void largo(ServerLevel city, BottoEntity e) {
		for (LivingEntity one : dentro(city, e.position(), Regole.cerchio(e.prodotto()) + 1.5, null)) {
			if (one instanceof CittadinoEntity c) {
				c.scappa(e.position(), 40);
			}
		}
	}

	/** Whether somebody is still within the circle: then it does not go. */
	static boolean qualcuno(ServerLevel city, BottoEntity e) {
		return !dentro(city, e.position(), Regole.cerchio(e.prodotto()) - 0.5, null).isEmpty();
	}

	static void nonParte(BottoEntity e) {
		ServerPlayer p = e.chi();
		if (p != null) {
			p.sendSystemMessage(Component.translatable(T + (Accensione.difettoso(e.prodotto(), e.seme()) ? "mancato" : "mancato.vicino"), (int) Regole.cerchio(e.prodotto())).withStyle(ChatFormatting.YELLOW));
		}
	}

	/** Those that have burnt out, for who sweeps the streets. */
	static List<BottoEntity> finiti() {
		TUTTI.removeIf(BottoEntity::isRemoved);
		return TUTTI.stream().filter(e -> e.stato() == Stato.FINITO || e.stato() == Stato.INNOCUO).toList();
	}

	static void clear() {
		TUTTI.clear();
	}
}
