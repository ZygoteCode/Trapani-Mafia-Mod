package it.trapanimafia.silvestro;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.ChurchBells;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.List;
import java.util.Map;

/**
 * Midnight (phase 31 [CB-17, CB-24]): the square counts the last ten seconds out loud, the bells ring, the ships in the harbour sound their horns, everybody has their arms round somebody. For an hour one can wish a happy new year to whoever
 * one meets, once to each. Server thread.
 */
final class Mezzanotte implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.silvestro.mezzanotte.";
	/** To whom one has already said it, this year. */
	private static final Oggi DETTO = new Oggi("bon_annu");
	private static long scoccata = Long.MIN_VALUE;

	private Mezzanotte() {
	}

	static void clear() {
		scoccata = Long.MIN_VALUE;
	}

	static void register() {
		DialogueOptions.register(new Mezzanotte());
	}

	/** Every tick of the last evening of the year. {@code left} ticks to midnight. */
	static void tick(ServerLevel city, long day, int left) {
		int shout = SanSilvestro.vigilia(day) ? Conto.grida(left) : 0;
		if (shout > 0) {
			conta(city, shout);
		}
		if (left == 0 || left > 23_900) { // a jump of the clock may step over the very tick
			long year = Diario.anno(day);
			if (SanSilvestro.primeOre(day) && scoccata != year + (SanSilvestro.reale() ? day : 0)) {
				scoccata = year + (SanSilvestro.reale() ? day : 0);
				scocca(city);
			}
		}
	}

	/** One of the last ten: before the stages with the voice of everybody, wherever one is in figures. */
	private static void conta(ServerLevel city, int n) {
		for (Piazza p : Piazza.TUTTE) {
			BlockPos stage = SetUps.posto(Palchi.palco(p.comune()));
			if (stage != null) {
				city.playSound(null, stage.above(2), SilvestroSuoni.CONTO, SoundSource.NEUTRAL, 2.6f, 0.94f + 0.02f * (10 - n));
				Palchi.scrive(city, p, city.getOverworldClockTime(), -0.01);
			}
		}
		for (ServerPlayer p : city.players()) {
			if (Palchi.davanti(p.getX(), p.getZ(), 120) != null) {
				p.connection.send(new ClientboundSetTitlesAnimationPacket(0, 16, 6));
				p.connection.send(new ClientboundSetSubtitleTextPacket(Component.empty()));
				p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(Integer.toString(n)).withStyle(n < 4 ? ChatFormatting.RED : ChatFormatting.GOLD)));
			} else {
				p.sendOverlayMessage(Component.literal(Integer.toString(n)).withStyle(ChatFormatting.GOLD));
			}
		}
	}

	/** It strikes. */
	private static void scocca(ServerLevel city) {
		for (Piazza p : Piazza.TUTTE) {
			BlockPos stage = SetUps.posto(Palchi.palco(p.comune()));
			if (stage == null) {
				continue;
			}
			city.playSound(null, stage.above(2), SilvestroSuoni.AUGURI, SoundSource.NEUTRAL, 3.4f, 1);
			int way = Palchi.verso(p.comune());
			for (int k = 0; k < 4; k++) { // confetti from the four corners of the stage
				int side = k % 2 == 0 ? -3 : 3;
				double x = stage.getX() + 0.5 + (way % 2 == 0 ? side : 0), z = stage.getZ() + 0.5 + (way % 2 == 0 ? 0 : side);
				Posa.parte(city, Catalogo.di("tromba_coriandoli"), 100 + k, new net.minecraft.world.phys.Vec3(x, stage.getY() + 1.5, z), 2 + 26 * (k / 2));
			}
		}
		for (ServerPlayer p : city.players()) {
			p.connection.send(new ClientboundSetTitlesAnimationPacket(4, 60, 20));
			p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(T + "sotto").withStyle(ChatFormatting.WHITE)));
			p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(T + "titolo").withStyle(ChatFormatting.GOLD)));
			p.level().playSound(null, p.blockPosition(), SilvestroSuoni.TAPPO, SoundSource.NEUTRAL, 0.8f, 1);
			for (Poi church : Luoghi.vicini(p.getX(), p.getZ(), 260, k -> k == PoiKind.PLACE_OF_WORSHIP).stream().limit(3).toList()) {
				ChurchBells.suona(city, new BlockPos(church.blockX(), CityTerrain.groundY(church.blockX(), church.blockZ()) + 18, church.blockZ()), 24);
			}
			Auguri.arrivano(p);
		}
		// the ships in the harbour, one after the other, as they do everywhere: one hears them from all over the old town
		for (int k = 0; k < NAVI.length; k++) {
			int[] at = NAVI[k];
			float pitch = new float[] {0.86f, 1.1f, 0.74f, 1.22f, 0.95f}[k];
			TrapaniScheduler.later(12 + 23 * k, server -> city.players().forEach(p -> sirena(city, p, at, pitch)));
		}
		abbracci(city);
		TrapaniScheduler.later(70, server -> abbracci(city));
	}

	/** Where they lie: in the harbour, before the Viale Regina Elena. */
	static final int[][] NAVI = {{-700, 520}, {-480, 560}, {-880, 500}, {-300, 620}, {-150, 680}};

	/** From the side it comes from, and as loud as it is after so much way. */
	private static void sirena(ServerLevel city, ServerPlayer p, int[] from, float pitch) {
		double dx = from[0] - p.getX(), dz = from[1] - p.getZ(), far = Math.hypot(dx, dz), near = Math.min(far, 30);
		if (far > 2_600) {
			return;
		}
		p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(EventsFeature.SIRENA), SoundSource.AMBIENT, p.getX() + dx / Math.max(1, far) * near, p.getY() + 4, p.getZ() + dz / Math.max(1, far) * near,
				(float) (3.4 * Math.pow(1 - far / 2_800, 1.5)), pitch, city.getRandom().nextLong()));
	}

	/** Whoever is about has their arms round somebody, claps, lifts a glass. */
	private static void abbracci(ServerLevel city) {
		int k = 0;
		for (CittadinoEntity e : List.copyOf(ResidentsFeature.director().activeEntities())) {
			Resident r = e.resident();
			if (r == null || e.level() != city || r.profession().lawEnforcement()) {
				continue;
			}
			k++;
			boolean grown = r.identity().age() >= 18;
			if (grown && k % 3 == 1) {
				CitizenAccessories.part(e, null, null, Accessorio.CALICE, null, null);
			}
			e.gesture(k % 3 == 1 && grown ? Gesto.BRINDA : k % 3 == 2 ? Gesto.ABBRACCIA : Gesto.RIDE);
			if (k % 2 == 0) {
				dice(e, "auguri." + k / 2 % 6);
			}
		}
		for (ServerPlayer p : city.players()) {
			for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(9), e -> e.resident() != null)) {
				Map<String, Resident.Relation> known = e.resident().relationsByString();
				if (known.containsKey(p.getUUID().toString())) {
					e.resident().relation(p.getUUID()).changeAffinity(1);
				}
			}
		}
		ResidentsFeature.markDirty();
	}

	/** Somebody says a line of ours, in Sicilian with the rest under it. */
	static void dice(CittadinoEntity e, String key) {
		Spoken line = Spoken.key("trapani_mafia.silvestro." + key);
		e.say(line.main(), line.it(), line.en(), 60);
	}

	// ------------------------------------------------------------------ one wishes it to whoever one meets

	private static boolean ora(ServerPlayer p) {
		double h = SanSilvestro.daMezzanotte(Libretto.giorno(p), Libretto.ora(p));
		return h >= 0 && h < 8 || SanSilvestro.di(Libretto.giorno(p)) == SanSilvestro.Fase.PRIMO;
	}

	private static String chi(ServerPlayer p, Resident r) {
		return p.getUUID().toString().substring(0, 13) + r.id().toString().substring(0, 13);
	}

	private static boolean gia(ServerPlayer p, Resident r) {
		return DETTO.getOrDefault(chi(p, r), Long.MIN_VALUE / 2) >= Libretto.giorno(p) - 3;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (ora(p) && !gia(p, r)) {
			out.add(new DialogueOptions.Option("bon_annu", Component.translatable(T + "dico"), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("bon_annu") || !ora(p) || gia(p, r)) {
			return null;
		}
		DETTO.put(chi(p, r), Libretto.giorno(p));
		r.relation(p.getUUID()).changeAffinity(2);
		ResidentsFeature.markDirty();
		npc.gesture(r.identity().age() > 60 ? Gesto.PIZZICA_GUANCIA : Gesto.ABBRACCIA);
		int k = (int) Math.floorMod(r.id().getLeastSignificantBits(), 5L);
		return DialogueOptions.Reply.of(Spoken.key(T + "risposta." + k));
	}
}
