package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Donazione.Sosta;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who gives blood (phase 27 [OS-36]): at the hospital in the morning, or in the mobile unit that some days of the year stands in a square, with the table of the association, somebody who waits and somebody who has just done it. One sits in
 * the armchair, is asked how one is, is given an orange. There is no money in it. Server thread.
 */
final class Donatori {
	/** Those in an armchair of the mobile unit, and since when. */
	private static final Map<UUID, Long> SEDUTI = new HashMap<>();
	/** How long it goes on; when something is said. */
	static final int DURA = 440;
	static final int[] BATTUTE = {14, 150, 290, 404};

	private Donatori() {
	}

	static void clear() {
		SEDUTI.clear();
	}

	// ------------------------------------------------------------------ the mobile unit

	/** The ways of it, by its yaw: {ahead x, ahead z, right x, right z}. */
	private static double[] versi(Sosta s) {
		double a = Math.toRadians(s.yaw());
		return new double[] {-Math.sin(a), Math.cos(a), -Math.cos(a), -Math.sin(a)};
	}

	/** A point beside it: so far to its right, so far ahead of its middle. */
	static double[] accanto(Sosta s, double right, double ahead) {
		double[] v = versi(s);
		return new double[] {s.x() + v[2] * right + v[0] * ahead, s.z() + v[3] * right + v[1] * ahead};
	}

	/** Which way one looks who has it before them, 0 north … 3 west. */
	private static int verso(Sosta s, boolean towards) {
		double[] v = versi(s);
		double dx = towards ? -v[2] : v[2], dz = towards ? -v[3] : v[3];
		return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
	}

	static List<Soste.Sosta> parcheggio(long day) {
		Sosta s = Donazione.oggi(day);
		return s == null ? List.of() : List.of(new Soste.Sosta(VehicleType.AUTOEMOTECA, 0, s.x(), s.z(), s.yaw(), false, "", 7, 13.5));
	}

	/** The table and the board, on the pavement beside it. */
	static List<SetUps.SetUp> banco(long day) {
		Sosta s = Donazione.oggi(day);
		if (s == null) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		int out_ = verso(s, false);
		double[] table = accanto(s, 3.6, -3.4), board = accanto(s, 3.2, 4.6);
		out.add(pezzo("banco_donatori", "118/sangue/banco/" + s.id(), table, out_));
		out.add(pezzo("cartello_donatori", "118/sangue/cartello/" + s.id(), board, out_));
		return out;
	}

	private static SetUps.SetUp pezzo(String piece, String id, double[] at, int way) {
		int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
		List<java.util.function.Supplier<Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>>> others = new ArrayList<>();
		for (int[] d : new int[][] {{1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, -1}, {2, 0}, {0, 2}, {-2, 0}, {0, -2}}) {
			others.add(() -> new Pieces().add(piece, x + d[0], CityTerrain.standY(x + d[0], z + d[1]), z + d[1], way).blocks());
		}
		return new SetUps.SetUp(id, x, z, 7, 13.5, () -> new Pieces().add(piece, x, CityTerrain.standY(x, z), z, way).blocks(), List.copyOf(others));
	}

	/** Every two seconds: who works at it and who has come. */
	static void tick(ServerLevel city, long day, double hour) {
		Sosta s = Donazione.oggi(day);
		if (s == null || !Donazione.ora(hour)) {
			return;
		}
		int towards = verso(s, true), away = verso(s, false);
		double[] nurse = accanto(s, 2.2, 0.2), one = accanto(s, 4.9, -3.0), two = accanto(s, 4.4, 5.2);
		sta(city, "sangue/infermiera", nurse, away, Abito.INFERMIERE, Gesto.BRACCIA_CONSERTE);
		sta(city, "goccia/banco", one, towards, Abito.VOLONTARIO_OSPEDALE, Gesto.SERVE);
		sta(city, "goccia/cartello", two, away, Abito.VOLONTARIO_OSPEDALE, Gesto.CHIACCHIERA);
		int waiting = s.festa() ? 4 : hour < 10.5 ? 2 : 1;
		for (int k = 0; k < waiting; k++) {
			sta(city, "donatore/" + k, accanto(s, 3.0 + 0.2 * k, 1.8 + 1.1 * k), towards, null, k % 2 == 0 ? Gesto.GUARDA_OROLOGIO : Gesto.CHIACCHIERA);
		}
		sta(city, "donatore/fatto", accanto(s, 4.8, -4.6), towards, null, Gesto.MANGIA);
	}

	private static void sta(ServerLevel city, String key, double[] at, int way, Abito dress, Gesto habit) {
		int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
		Custodi.tiene(city, key, 2_600, Custodi.ADULTI, x, CityTerrain.standY(x, z), z, way, dress, null, null, habit);
	}

	/** The mobile unit that stands near a player, or null. */
	private static VehicleEntity presso(ServerPlayer p) {
		return p.level().getEntitiesOfClass(VehicleEntity.class, new AABB(p.blockPosition()).inflate(14), v -> v.kind() == VehicleType.AUTOEMOTECA).stream().findFirst().orElse(null);
	}

	// ------------------------------------------------------------------ giving

	/** Why somebody cannot give today, as the end of a key; null when they can. */
	static String perche(ServerPlayer p, boolean unit) {
		long day = Cure.giorno(p);
		Salute s = SaluteServer.di(p);
		if (!Donazione.ora(Cure.ora(p)) || !unit && CityCalendar.weekday(day) == 6) {
			return "ora";
		}
		return s.cosa() != null ? "malato" : Accoglienza.inCorso(p) || SEDUTI.containsKey(p.getUUID()) ? "gia" : Donazione.quando(Cure.di(p).donazioni(), day) > day ? "presto" : null;
	}

	/** Into the armchair of the mobile unit. */
	static boolean siede(ServerPlayer p) {
		VehicleEntity v = presso(p);
		if (v == null || v.getPassengers().size() >= 2 || !p.startRiding(v, true, true)) {
			return false;
		}
		SEDUTI.put(p.getUUID(), p.level().getGameTime());
		return true;
	}

	/** Every tick, for those in the armchairs of the mobile unit. */
	static void sedute(ServerLevel city) {
		for (Iterator<Map.Entry<UUID, Long>> i = SEDUTI.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Long> e = i.next();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p == null || !(p.getVehicle() instanceof VehicleEntity v) || v.kind() != VehicleType.AUTOEMOTECA) {
				if (p != null) {
					p.sendSystemMessage(Cure.t("sangue.alzato").copy().withStyle(ChatFormatting.GRAY));
				}
				i.remove();
				continue;
			}
			int gone = (int) (city.getGameTime() - e.getValue());
			scena(p, Custodi.chi("sangue/infermiera"), gone);
			if (gone >= DURA) {
				i.remove();
				p.stopRiding();
				fatto(p);
			}
		}
	}

	/** What is said while one sits there, and how far one has got. */
	static void scena(ServerPlayer p, UUID nurse, int gone) {
		for (int k = 0; k < BATTUTE.length; k++) {
			if (gone == BATTUTE[k]) {
				String key = Cure.K + "sangue.scena." + k;
				CittadinoEntity e = nurse == null ? null : it.trapanimafia.residents.ResidentsFeature.director().entityOf(nurse);
				if (e != null) {
					e.say(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), 90);
				}
				p.sendSystemMessage(Component.translatable("trapani_mafia.ospedale.dice", Component.translatable("trapani_mafia.ospedale.ruolo.prelievi"), Component.translatable(key)));
			}
		}
		if (gone % 20 == 0) {
			p.sendOverlayMessage(Cure.t("sangue.avanti", Math.min(100, gone * 100 / DURA)));
		}
	}

	/** Done: thanks, an orange, a name in the town. */
	static void fatto(ServerPlayer p) {
		long day = Cure.giorno(p);
		Libretto l = Cure.di(p).dona(day);
		Cure.metti(p, l);
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, (int) Territorio.numero("sangue", "reputazione")));
		p.getInventory().placeItemBackInInventory(new ItemStack(FoodFeature.ARANCE), net.minecraft.util.Prediction.SERVER_ONLY);
		p.sendSystemMessage(Cure.t("sangue.fatto").copy().withStyle(ChatFormatting.GREEN));
		p.sendSystemMessage(Cure.t("sangue.riposo").copy().withStyle(ChatFormatting.GRAY));
		int step = Donazione.tappa(l.donazioni().size());
		if (step >= 0) {
			PhoneService.notify(p, Component.literal("Goccia di Trapani"), "comune", Cure.t("sangue.tappa." + step, l.donazioni().size()));
		}
	}
}
