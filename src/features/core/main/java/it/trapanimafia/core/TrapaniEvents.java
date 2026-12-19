package it.trapanimafia.core;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/**
 * Cross-feature events (server thread). Producers fire them, consumers subscribe, and neither side needs
 * to know the other: e.g. dialogue fires {@link #RESIDENT_INTRODUCED}, the phone adds a contact.
 */
public final class TrapaniEvents {
	private TrapaniEvents() {
	}

	@FunctionalInterface
	public interface ResidentIntroduced {
		void onIntroduced(ServerPlayer player, UUID resident, String name, String professionKey);
	}

	@FunctionalInterface
	public interface RoleChosen {
		void onRoleChosen(ServerPlayer player, String role, String faction);
	}

	@FunctionalInterface
	public interface MissionCompleted {
		void onCompleted(ServerPlayer player, String missionId, String templateId, boolean success);
	}

	@FunctionalInterface
	public interface CityEntered {
		void onEntered(ServerPlayer player, boolean firstTime);
	}

	/**
	 * A player broke the law in Trapani (e.g. assaulted a citizen). {@code kind} is a crime id of the justice
	 * feature, {@code severity} 1..5; {@code victim} is a census id or null.
	 */
	@FunctionalInterface
	public interface CrimeCommitted {
		void onCrime(ServerPlayer player, String kind, int severity, net.minecraft.core.BlockPos where, UUID victim);
	}

	/**
	 * An officer arrested the culprit of an investigation: the resident, the (fictional) organisation they belong to
	 * ("" if none) and their home door. Used to confiscate the organisation's assets.
	 */
	@FunctionalInterface
	public interface CulpritArrested {
		void onCulpritArrested(ServerPlayer officer, UUID resident, String faction, int homeX, int homeZ);
	}

	/** A player bought something in a shop of the city (the shop's OSM reference and the price paid). */
	public interface PurchaseMade {
		void onPurchase(ServerPlayer player, long shopRef, long priceCents);
	}

	public static final Event<PurchaseMade> PURCHASE_MADE = EventFactory.createArrayBacked(PurchaseMade.class,
			listeners -> (player, shopRef, priceCents) -> {
				for (PurchaseMade l : listeners) {
					l.onPurchase(player, shopRef, priceCents);
				}
			});

	public static final Event<CulpritArrested> CULPRIT_ARRESTED = EventFactory.createArrayBacked(CulpritArrested.class,
			listeners -> (officer, resident, faction, homeX, homeZ) -> {
				for (CulpritArrested l : listeners) {
					l.onCulpritArrested(officer, resident, faction, homeX, homeZ);
				}
			});

	/** A player was taken into custody (items tied to illegal missions are seized by then). */
	@FunctionalInterface
	public interface PlayerArrested {
		void onArrested(ServerPlayer player);
	}

	public static final Event<CrimeCommitted> CRIME_COMMITTED = EventFactory.createArrayBacked(CrimeCommitted.class,
			listeners -> (player, kind, severity, where, victim) -> {
				for (CrimeCommitted l : listeners) {
					l.onCrime(player, kind, severity, where, victim);
				}
			});

	public static final Event<PlayerArrested> PLAYER_ARRESTED = EventFactory.createArrayBacked(PlayerArrested.class,
			listeners -> player -> {
				for (PlayerArrested l : listeners) {
					l.onArrested(player);
				}
			});

	public static final Event<ResidentIntroduced> RESIDENT_INTRODUCED = EventFactory.createArrayBacked(ResidentIntroduced.class,
			listeners -> (player, resident, name, profession) -> {
				for (ResidentIntroduced l : listeners) {
					l.onIntroduced(player, resident, name, profession);
				}
			});

	public static final Event<RoleChosen> ROLE_CHOSEN = EventFactory.createArrayBacked(RoleChosen.class,
			listeners -> (player, role, faction) -> {
				for (RoleChosen l : listeners) {
					l.onRoleChosen(player, role, faction);
				}
			});

	public static final Event<MissionCompleted> MISSION_COMPLETED = EventFactory.createArrayBacked(MissionCompleted.class,
			listeners -> (player, id, template, success) -> {
				for (MissionCompleted l : listeners) {
					l.onCompleted(player, id, template, success);
				}
			});

	public static final Event<CityEntered> CITY_ENTERED = EventFactory.createArrayBacked(CityEntered.class,
			listeners -> (player, first) -> {
				for (CityEntered l : listeners) {
					l.onEntered(player, first);
				}
			});
}
