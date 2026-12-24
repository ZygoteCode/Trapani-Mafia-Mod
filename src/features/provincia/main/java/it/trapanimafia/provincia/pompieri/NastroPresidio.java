package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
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

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The morning a post is opened in a far town (phase 26 [VF-33]): the ribbon before the pumper, the crew in their dress uniform, the people who clap, some children; who governs cuts it, and if it is a player, they do. Server thread. */
final class NastroPresidio {
	private static final double DALLE = 10.4, TAGLIO = 12, FINE = 12.8;
	/** The posts whose ribbon has been cut today, whose people have been told. */
	private static final Set<String> TAGLIATI = new HashSet<>(), DETTI = new HashSet<>();

	private NastroPresidio() {
	}

	static void clear() {
		TAGLIATI.clear();
		DETTI.clear();
	}

	static void register() {
		Usi.on((p, city, pos, state) -> taglia(p, city, pos), "nastro_tricolore");
	}

	/** Before the pumper, by the way it looks: a point so far ahead and so far aside. */
	static int[] davanti(Sedi.Sede s, double ahead, double aside) {
		double a = Math.toRadians(s.yaw()), fx = -Math.sin(a), fz = Math.cos(a);
		return new int[] {(int) Math.floor(s.mx() + fx * ahead - fz * aside), (int) Math.floor(s.mz() + fz * ahead + fx * aside)};
	}

	/** Which way the ribbon looks: as the pumper does, to who stands before it. */
	private static int verso(Sedi.Sede s) {
		return Math.floorMod(Math.round(s.yaw() / 90) + 2, 4);
	}

	private static SetUps.SetUp nastro(Sedi.Sede s) {
		List<java.util.function.Supplier<java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState>>> places = new java.util.ArrayList<>();
		for (double[] o : new double[][] {{6, 0}, {7, 0}, {5, 0}, {6, 1.5}, {6, -1.5}, {8, 0}}) {
			int[] at = davanti(s, o[0], o[1]);
			places.add(() -> new Pieces().add("nastro_tricolore", at[0], CityTerrain.standY(at[0], at[1]), at[1], verso(s)).blocks());
		}
		return new SetUps.SetUp("vvf/nastro/" + s.id(), s.bx(), s.bz(), DALLE, FINE, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	/** Every second. */
	static void tick(ServerLevel city) {
		StatoProvincia s = ProvinciaServer.seen;
		if (s == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Sedi.Sede post : Presidi.tutti()) {
			boolean on = Presidi.inaugura(s, post.comune(), day) && hour >= DALLE && hour < FINE;
			String key = "nastro/" + post.id();
			if (!on) {
				if (DETTI.remove(key)) {
					Volontari.congeda(key);
					TAGLIATI.remove(post.id());
				}
				continue;
			}
			if (DETTI.add(key)) {
				dice(city, post, 90, Component.translatable(Pompieri.K + "nastro.fra_poco", Comuni.of(post.comune()).nome()));
			}
			boolean cut = TAGLIATI.contains(post.id());
			if (!cut) {
				SetUps.add(nastro(post));
				if (hour >= TAGLIO) { // the mayor of the town, or whoever is there for them
					tagliato(city, post);
				}
			}
			int[] mid = davanti(post, 6, 0);
			Volontari.tiene(city, key, mid[0], mid[1], 14, true, 2_500, r -> r.identity().age() >= 6 && r.identity().age() <= 76, (e, k) -> {
				boolean crew = k < 3;
				int[] at = crew ? davanti(post, 3.6, (k - 1) * 1.8) : davanti(post, 9 + (k - 3) / 4 * 1.4, ((k - 3) % 4 - 1.5) * 1.6);
				if (crew) {
					CitizenAccessories.part(e, Abito.POMPIERE_FESTA, Accessorio.BERRETTO_VVF, null, null, Gesto.MANI_DIETRO);
				} else {
					CitizenAccessories.part(e, null, null, null, null, cut ? Gesto.APPLAUDE : k % 3 == 0 ? Gesto.FOTOGRAFA : null);
				}
				e.setTarget(at[0], at[1], Activity.VISIT, 1);
				e.getLookControl().setLookAt(crew ? davanti(post, 12, 0)[0] : post.mx(), e.getEyeY(), crew ? davanti(post, 12, 0)[1] : post.mz());
			});
		}
	}

	private static void dice(ServerLevel city, Sedi.Sede s, double within, Component what) {
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - s.mx(), p.getZ() - s.mz()) < within) {
				p.sendSystemMessage(what.copy().withStyle(ChatFormatting.GOLD));
			}
		}
	}

	private static void tagliato(ServerLevel city, Sedi.Sede s) {
		TAGLIATI.add(s.id());
		SetUps.toglie("vvf/nastro/" + s.id());
		int[] at = davanti(s, 6, 0);
		int y = CityTerrain.standY(at[0], at[1]);
		city.sendParticles(ParticleTypes.HAPPY_VILLAGER, at[0] + 0.5, y + 1, at[1] + 0.5, 24, 1, 0.5, 1, 0);
		city.playSound(null, new BlockPos(at[0], y, at[1]), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 1f, 0.9f);
		city.playSound(null, new BlockPos(at[0], y, at[1]), VehiclesFeature.GONG_CASERMA, SoundSource.NEUTRAL, 1.2f, 1f);
		dice(city, s, 60, Component.translatable(Pompieri.K + "nastro.tagliato", Comuni.of(s.comune()).nome()));
	}

	/** A click on the ribbon: the mayor cuts it. */
	private static boolean taglia(ServerPlayer p, ServerLevel city, BlockPos pos) {
		StatoProvincia s = ProvinciaServer.seen;
		for (Sedi.Sede post : Presidi.tutti()) {
			if (Math.hypot(post.mx() - pos.getX(), post.mz() - pos.getZ()) > 12 || TAGLIATI.contains(post.id())) {
				continue;
			}
			var town = s == null ? null : s.paesi.get(post.comune());
			if (town != null && town.giocatore != null && town.giocatore.chi.equals(p.getUUID().toString())) {
				tagliato(city, post);
			} else {
				p.sendOverlayMessage(Component.translatable(Pompieri.K + "nastro"));
			}
			return true;
		}
		return false;
	}
}
