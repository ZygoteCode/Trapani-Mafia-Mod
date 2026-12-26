package it.trapanimafia.armi;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.basket.PalloneEntity;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.personaggi.fauna.UccelloEntity;
import it.trapanimafia.residents.entity.SeatEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** What may be before who takes aim, and what happens then (phase 29 [AR-3]): the table is {@link #esito}. */
public enum Bersaglio {
	/** Who plays, who lives here, whoever is in a vehicle. */
	PERSONA,
	/** An animal that is somebody's: a dog, a cat, a sheep, a cow. */
	DI_CASA,
	/** One that may be hunted; one that may not. */
	SELVAGGINA, PROTETTO,
	/** A sheet of paper, a clay. */
	SAGOMA,
	NIENTE;

	/** What happens. */
	public enum Esito {
		/** The safety is on: nothing leaves. */
		BLOCCATO,
		/** It counts. */
		COLPO,
		/** It leaves, and somebody will have to answer for it. */
		REATO,
		/** It goes where nobody is. */
		VUOTO
	}

	/** The table: nobody and nobody's animal is ever shot at; where an operator has decided otherwise, whoever does it commits a crime and is paid for nothing. */
	static Esito esito(Bersaglio what, boolean people) {
		return switch (what) {
			case PERSONA -> people ? Esito.REATO : Esito.BLOCCATO;
			case DI_CASA -> Esito.BLOCCATO;
			case SELVAGGINA, SAGOMA -> Esito.COLPO;
			case PROTETTO -> Esito.REATO;
			case NIENTE -> Esito.VUOTO;
		};
	}

	/** Those of the module that know their own animals: they are asked first. */
	private static final List<Function<Entity, Bersaglio>> CONOSCE = new ArrayList<>();

	static void conosce(Function<Entity, Bersaglio> who) {
		CONOSCE.add(who);
	}

	/** What an entity is for who aims. */
	static Bersaglio di(Entity e) {
		for (Function<Entity, Bersaglio> f : CONOSCE) {
			Bersaglio b = f.apply(e);
			if (b != null) {
				return b;
			}
		}
		if (e instanceof UccelloEntity) {
			return PROTETTO;
		}
		if (e instanceof AnimaleEntity || e instanceof Animal) {
			return DI_CASA;
		}
		if (e instanceof LivingEntity) {
			return e instanceof ArmorStand ? NIENTE : PERSONA; // who plays, who lives here, a vehicle: one does not see who is in it
		}
		// whatever else the mod puts in the streets has somebody in it, or on it, or behind it
		boolean ours = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals(TrapaniIds.id("x").getNamespace());
		return ours && !(e instanceof SeatEntity || e instanceof PalloneEntity || e instanceof net.minecraft.world.entity.projectile.Projectile) ? PERSONA : NIENTE;
	}
}
