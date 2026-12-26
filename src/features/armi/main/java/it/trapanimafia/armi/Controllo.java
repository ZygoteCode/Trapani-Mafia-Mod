package it.trapanimafia.armi;

import it.trapanimafia.armi.ChiPuoPortare.Caso;
import it.trapanimafia.armi.ChiPuoPortare.Chi;
import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.armi.ChiPuoPortare.Perche;
import it.trapanimafia.armi.Provvedimenti.Misura;
import it.trapanimafia.vehicles.PostoDiBlocco;
import it.trapanimafia.vehicles.VehicleEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** An officer who looks at what one has with them (phase 29 [AR-19, AR-29]): in the car at the checkpoint, in the country when a warden asks. In its case, unloaded, with its papers: a nod. Anything else has its {@link Provvedimenti}. Server thread. */
final class Controllo {
	/** A thing to look at: its number, which it is, whether it is in its case. */
	record Vista(int matricola, String arma, boolean custodia) {
	}

	/** What is wrong with one of them. */
	record Trovato(Vista cosa, Perche perche) {
	}

	private Controllo() {
	}

	static void register() {
		PostoDiBlocco.ALTRI.add((p, car, street) -> Parte.MODULO.acceso() && postoDiBlocco(p, car, street));
	}

	/** What somebody has in their pockets. */
	static List<Vista> addosso(ServerPlayer p) {
		List<Vista> out = new ArrayList<>();
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			if (s.getItem() instanceof ArmaItem gun) {
				out.add(new Vista(Carica.di(s).matricola(), gun.arma().id(), Carica.di(s).custodia()));
			}
		}
		return out;
	}

	/** Which of them are not in order, and why. Pure. */
	static List<Trovato> giudica(List<Vista> all, Documenti papers, Luogo where, boolean open, long day) {
		List<Trovato> out = new ArrayList<>();
		for (Vista v : all) {
			Perche why = ChiPuoPortare.verifica(new Caso(Chi.CIVILE, papers, Catalogo.arma(v.arma), v.matricola, where, v.custodia, open, day));
			if (Provvedimenti.per(why) != null) {
				out.add(new Trovato(v, why));
			}
		}
		return out;
	}

	private static boolean postoDiBlocco(ServerPlayer p, VehicleEntity car, String street) {
		List<Vista> all = new ArrayList<>(addosso(p));
		for (Custodia.Riposta r : Custodia.bauleDi(p.level().getServer(), car.getUUID())) {
			if (r.arma()) {
				all.add(new Vista(r.carica().matricola(), r.cosa(), r.carica().custodia()));
			}
		}
		if (all.isEmpty()) {
			return false;
		}
		long day = Carte.giorno(p);
		List<Trovato> wrong = giudica(all, Carte.di(p), Luogo.STRADA, false, day);
		if (wrong.isEmpty()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.armi.posto.bene." + Math.floorMod(day, 3)).withStyle(ChatFormatting.AQUA));
			return true;
		}
		dice(p, wrong, street, day);
		return true;
	}

	/** Says what is wrong with each, and does it. */
	static void dice(ServerPlayer p, List<Trovato> wrong, String street, long day) {
		for (Trovato w : wrong) {
			Misura m = Provvedimenti.per(w.perche);
			p.sendSystemMessage(Component.translatable("trapani_mafia.armi.posto." + (m.ritira() ? "ritira" : "verbale"), Component.translatable("item.trapani_mafia." + w.cosa.arma), Component.translatable(w.perche.key())).withStyle(m.ritira() ? ChatFormatting.RED : ChatFormatting.YELLOW));
			Provvedimenti.applica(p, m, w.perche, w.cosa.matricola, w.cosa.arma, street, day);
		}
	}
}
