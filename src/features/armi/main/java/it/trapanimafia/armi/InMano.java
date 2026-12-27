package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.ChiPuoPortare.Caso;
import it.trapanimafia.armi.ChiPuoPortare.Chi;
import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.armi.ChiPuoPortare.Perche;
import it.trapanimafia.core.CityCalendar;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the hands do with it (phase 29 [AR-2, AR-7, AR-19]): open it, put them in one at a time, close it; change the magazine; take it out of its case, where one may, and put it back anywhere, empty. While one aims the safety looks for them. Server
 * thread.
 */
final class InMano {
	static final String T = "trapani_mafia.armi.mano.";

	/** Somebody who is loading. */
	private static final class Carico {
		final int matricola;
		final String arma;
		final long da;
		int passo;

		Carico(int number, String what, long since) {
			matricola = number;
			arma = what;
			da = since;
		}
	}

	private static final Map<UUID, Carico> CARICANO = new HashMap<>();
	/** The last thing the screen of who aims was told about the safety. */
	private static final Map<UUID, Integer> SICURE = new HashMap<>();

	private InMano() {
	}

	static void clear() {
		CARICANO.clear();
		SICURE.clear();
	}

	static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendOverlayMessage(Component.translatable(T + key, args).withStyle(colour));
	}

	private static void suona(ServerPlayer p, SoundEvent what, float loud) {
		p.level().playSound(null, p.getX(), p.getEyeY() - 0.3, p.getZ(), what, SoundSource.PLAYERS, loud, 0.97f + p.getRandom().nextFloat() * 0.06f);
	}

	// ------------------------------------------------------------------ what there is in the pockets

	/** The box one takes from: the one that is nearest its end; an empty stack when there is none. */
	static ItemStack scatola(Player p, String id) {
		ItemStack best = ItemStack.EMPTY;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			if (s.getItem() instanceof ScatolaItem box && box.scatola().id().equals(id) && Carica.conta(s) > 0 && (best.isEmpty() || Carica.conta(s) < Carica.conta(best))) {
				best = s;
			}
		}
		return best;
	}

	/** The fullest magazine. */
	static ItemStack caricatore(Player p) {
		ItemStack best = ItemStack.EMPTY;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			if (s.getItem() instanceof CaricatoreItem && Carica.conta(s) > 0 && (best.isEmpty() || Carica.conta(s) > Carica.conta(best))) {
				best = s;
			}
		}
		return best;
	}

	/** Into their pockets, or at their feet. */
	static void rende(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack)) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	/** What is in it goes back in the pockets: the magazine as it is, the shells in a box. */
	private static void svuota(ServerPlayer p, Arma a, Carica c) {
		if (a.caricatore()) {
			if (c.caricatore()) {
				boolean lent = c.matricola() > 0 && c.matricola() <= Linea.DELLA_SEZIONE;
				ItemStack mag = lent ? Linea.caricatore(c.matricola(), c.colpi()) : new ItemStack(ArmiFeature.CARICATORE);
				mag.set(Carica.CONTA, c.colpi());
				rende(p, mag);
			}
			return;
		}
		cadono(p, c.vuoti());
		int back = c.colpi();
		ItemStack box = scatola(p, a.scatola());
		if (back > 0 && !box.isEmpty()) {
			int room = Math.min(back, Catalogo.scatola(a.scatola()).colpi() - Carica.conta(box));
			box.set(Carica.CONTA, Carica.conta(box) + room);
			back -= room;
		}
		if (back > 0) {
			ItemStack one = new ItemStack(ArmiFeature.scatola(a.scatola()));
			one.set(Carica.CONTA, back);
			rende(p, one);
		}
	}

	/** The empty shells fall at one's feet: they are to be picked up. */
	private static void cadono(ServerPlayer p, int how) {
		for (int k = 0; k < how; k++) {
			Vec3 side = p.getLookAngle().yRot((float) Math.toRadians(-100 - 25 * k)).multiply(1, 0, 1).scale(0.12);
			ItemEntity e = new ItemEntity(p.level(), p.getX() + side.x * 3, p.getEyeY() - 0.5, p.getZ() + side.z * 3, new ItemStack(ArmiFeature.BOSSOLO), side.x, 0.12, side.z);
			e.setPickUpDelay(24);
			p.level().addFreshEntity(e);
		}
		if (how > 0) {
			suona(p, ArmiSuoni.BOSSOLO, 0.4f);
		}
	}

	// ------------------------------------------------------------------ loading

	static boolean occupato(ServerPlayer p) {
		return CARICANO.containsKey(p.getUUID());
	}

	static void ricarica(ServerPlayer p) {
		ItemStack stack = p.getMainHandItem();
		if (occupato(p) || !(stack.getItem() instanceof ArmaItem gun)) {
			return;
		}
		Arma a = gun.arma();
		Carica c = Carica.di(stack);
		if (c.custodia() || c.colpi() >= a.colpi()) {
			return;
		}
		if (a.caricatore() ? caricatore(p).isEmpty() : scatola(p, a.scatola()).isEmpty()) {
			suona(p, ArmiSuoni.VUOTO, 0.5f);
			dice(p, ChatFormatting.YELLOW, a.caricatore() ? scatola(p, a.scatola()).isEmpty() ? "senza_caricatore" : "riempi" : "senza_colpi");
			return;
		}
		p.stopUsingItem();
		CARICANO.put(p.getUUID(), new Carico(c.matricola(), a.id(), p.level().getGameTime()));
	}

	/** A step of the loading. @return whether it goes on */
	private static boolean passo(ServerPlayer p, Carico l, long now) {
		ItemStack stack = p.getMainHandItem();
		if (!(stack.getItem() instanceof ArmaItem gun) || !gun.arma().id().equals(l.arma) || Carica.di(stack).matricola() != l.matricola || Carica.di(stack).custodia()) {
			return false;
		}
		Arma a = gun.arma();
		Carica c = Carica.di(stack);
		double t = (now - l.da) / (double) a.ricarica();
		if (a.caricatore()) {
			if (l.passo == 0) {
				svuota(p, a, c);
				Carica.metti(stack, c.caricatore(false, 0));
				suona(p, ArmiSuoni.VIA, 0.6f);
				l.passo = 1;
			} else if (l.passo == 1 && t >= 0.7) {
				ItemStack mag = caricatore(p);
				if (!mag.isEmpty()) {
					Carica.metti(stack, c.caricatore(true, Math.min(a.colpi(), Carica.conta(mag))));
					mag.shrink(1);
					suona(p, ArmiSuoni.DENTRO, 0.7f);
				}
				l.passo = 2;
			}
			return t < 1;
		}
		if (l.passo == 0) {
			suona(p, ArmiSuoni.APRE, 0.6f);
			cadono(p, c.vuoti());
			stack.set(Carica.DATO, c.senzaVuoti());
			stack.set(Carica.ASPETTO, Carica.APERTA + c.colpi());
			l.passo = 1;
		} else if (t < 1 && t >= 0.12 + 0.26 * l.passo && c.colpi() < a.colpi()) {
			ItemStack box = scatola(p, a.scatola());
			if (!box.isEmpty()) {
				ScatolaItem.prende(box, 1);
				stack.set(Carica.DATO, c.colpi(c.colpi() + 1));
				stack.set(Carica.ASPETTO, Carica.APERTA + c.colpi() + 1);
				suona(p, ArmiSuoni.INFILA, 0.55f);
			}
			l.passo++;
		}
		if (t >= 1) {
			suona(p, ArmiSuoni.CHIUDE, 0.7f);
			return false;
		}
		return true;
	}

	// ------------------------------------------------------------------ the case

	/** The case to judge: what is in somebody's hand, where they are now. */
	static Caso caso(ServerPlayer p, Arma a, Carica c, Luoghi.Qui here, boolean inCase) {
		return new Caso(Chi.CIVILE, Carte.di(p), a, c.matricola(), here.luogo(), inCase, here.aperta(), CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime()));
	}

	/** In its case, or out of it: in, always; out, only where it is used, or at home. */
	static void custodia(ServerPlayer p, ItemStack stack) {
		if (!(stack.getItem() instanceof ArmaItem gun) || occupato(p)) {
			return;
		}
		Arma a = gun.arma();
		Carica c = Carica.di(stack);
		if (!c.custodia()) {
			svuota(p, a, c);
			Carica.metti(stack, c.custodia(true));
			suona(p, ArmiSuoni.SCATTI, 0.6f);
			dice(p, ChatFormatting.GREEN, "dentro");
			return;
		}
		if (!Parte.MODULO.acceso()) {
			dice(p, ChatFormatting.GRAY, "spento");
			return;
		}
		if (Ricordi.chiuso(Carte.giorno(p)) && !p.isCreative()) { // not on that day
			suona(p, ArmiSuoni.SICURA, 0.5f);
			p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.ricordi.oggi_no").withStyle(ChatFormatting.GRAY));
			return;
		}
		Luoghi.Qui here = Luoghi.di(p);
		Perche why = here.luogo() == Luogo.CASA ? Perche.SI : ChiPuoPortare.verifica(caso(p, a, c, here, false));
		if (!why.si() && !p.isCreative()) {
			suona(p, ArmiSuoni.SICURA, 0.5f);
			boolean own = !here.perche().isEmpty() && (why == Perche.CHIUSA || why == Perche.LUOGO_VIETATO);
			dice(p, ChatFormatting.YELLOW, "resta", Component.translatable(own ? here.perche() : why == Perche.FUORI_CUSTODIA ? T + "non_qui" : why.key()));
			return;
		}
		Carica.metti(stack, c.custodia(false));
		suona(p, ArmiSuoni.SCATTI, 0.6f);
	}

	// ------------------------------------------------------------------ every tick

	static void tick(ServerLevel city, long now) {
		if (!CARICANO.isEmpty()) {
			for (UUID id : List.copyOf(CARICANO.keySet())) {
				ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
				if (p == null || p.level() != city || !passo(p, CARICANO.get(id), now)) {
					CARICANO.remove(id);
					if (p != null) { // whatever was open is shut, also in the pocket where it has gone meanwhile
						chiude(p);
					}
				}
			}
		}
		if (now % 2 != 0) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			boolean aims = p.isUsingItem() && p.getUseItem().getItem() instanceof ArmaItem;
			Integer before = SICURE.get(p.getUUID());
			if (!aims) {
				if (before != null) {
					SICURE.remove(p.getUUID());
					manda(p, 0);
				}
				continue;
			}
			Arma a = ((ArmaItem) p.getUseItem().getItem()).arma();
			int state = Sicura.chi(city, p, p.getEyePosition(), p.getLookAngle(), a, Parte.PERSONE.acceso()) != null ? 1 : ChiPuoPortare.verifica(caso(p, a, Carica.di(p.getUseItem()), Luoghi.di(p), false)).si() || p.isCreative() ? 0 : 2;
			if (before == null || before != state) {
				SICURE.put(p.getUUID(), state);
				manda(p, state);
				if (state == 1 && before != null) {
					suona(p, ArmiSuoni.SICURA, 0.45f);
				}
			}
		}
	}

	private static void chiude(ServerPlayer p) {
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			if (s.getItem() instanceof ArmaItem) {
				Carica.metti(s, Carica.di(s));
			}
		}
	}

	private static void manda(ServerPlayer p, int state) {
		if (ServerPlayNetworking.canSend(p, Messaggi.Sicura.TYPE)) {
			ServerPlayNetworking.send(p, new Messaggi.Sicura(state));
		}
	}
}
