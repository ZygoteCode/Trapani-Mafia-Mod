package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.Catalogo.Famiglia;
import it.trapanimafia.armi.ChiPuoPortare.Perche;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One is let go (phase 29 [AR-2, AR-3]): not with somebody before it, not before the last one is over; then a thud, a puff, the view that jumps, and what it meets first: a sheet, a clay, an animal one may hunt, one one may not, or the ground, that
 * stays as it is. Who has to know is told: the place that counts the points, the animals that run, who lives there and is afraid, the guard. Server thread.
 */
final class Sparo {
	/** What one has met. */
	record Fatto(ServerPlayer chi, Arma arma, Luoghi.Qui qui, Perche perche, Vec3 occhi, Vec3 verso, Bersaglio cosa, Entity chiE, Vec3 dove) {
	}

	/** Whoever wants to know of every shot, after it has gone. */
	interface Ascolta {
		void sparato(ServerLevel city, Fatto what);
	}

	/** Something that can be hit and is no entity: the sheets of the range, the clays. */
	interface Sagoma {
		/** Where it is met, or null. {@code wall} is how far the first wall is. */
		Vec3 colpita(ServerLevel city, ServerPlayer p, Arma a, Vec3 eye, Vec3 look, double wall);
	}

	/** An animal of the module that has been hit. */
	interface Colpibile {
		void colpito(ServerPlayer by, Arma a);
	}

	private static final List<Ascolta> ASCOLTANO = new ArrayList<>();
	private static final List<Sagoma> SAGOME = new ArrayList<>();
	private static final Map<UUID, Long> PRONTI = new HashMap<>();

	private Sparo() {
	}

	static void clear() {
		PRONTI.clear();
	}

	static void ascolta(Ascolta who) {
		ASCOLTANO.add(who);
	}

	static void sagoma(Sagoma what) {
		SAGOME.add(what);
	}

	static void lascia(ServerPlayer p, float yaw, float pitch) {
		ItemStack stack = p.getMainHandItem();
		if (!(stack.getItem() instanceof ArmaItem gun) || !p.isUsingItem() || p.getUseItem() != stack || !Float.isFinite(yaw) || !Float.isFinite(pitch) || !Parte.MODULO.acceso()) {
			return;
		}
		Arma a = gun.arma();
		Carica c = Carica.di(stack);
		ServerLevel city = p.level();
		long now = city.getGameTime();
		if (c.custodia() || InMano.occupato(p) || now < PRONTI.getOrDefault(p.getUUID(), 0L)) {
			return;
		}
		if (c.colpi() <= 0) {
			p.stopUsingItem();
			InMano.ricarica(p);
			return;
		}
		Vec3 eye = p.getEyePosition(), look = Vec3.directionFromRotation(Math.clamp(pitch, -90f, 90f), yaw);
		Entity before = Sicura.chi(city, p, eye, look, a, Parte.PERSONE.acceso());
		if (before != null) {
			PRONTI.put(p.getUUID(), now + 6);
			city.playSound(null, p.blockPosition(), ArmiSuoni.SICURA, SoundSource.PLAYERS, 0.7f, 1);
			InMano.dice(p, ChatFormatting.RED, Bersaglio.di(before) == Bersaglio.PERSONA ? "persone" : "animali");
			return;
		}
		if (c.daPulire() && p.getRandom().nextInt(12) == 0) { // it has been put away dirty too many times
			PRONTI.put(p.getUUID(), now + 20);
			city.playSound(null, p.blockPosition(), ArmiSuoni.VUOTO, SoundSource.PLAYERS, 0.8f, 1);
			InMano.dice(p, ChatFormatting.YELLOW, "sporca");
			return;
		}
		PRONTI.put(p.getUUID(), now + a.pausa());
		Carica.metti(stack, c.parte());
		Luoghi.Qui here = Luoghi.di(p);
		Perche why = p.isCreative() ? Perche.SI : ChiPuoPortare.verifica(InMano.caso(p, a, c, here, false));
		if (!(Capodanno.adesso(p) && Caccia.dove(p).che() == Zone.Che.ABITATO)) { // on that night nobody is given the satisfaction
			Rumore.sparo(city, eye, a, here.luogo());
		}
		if (ServerPlayNetworking.canSend(p, Messaggi.Partito.TYPE)) {
			ServerPlayNetworking.send(p, new Messaggi.Partito((float) a.rinculo()));
		}
		Vec3 mouth = eye.add(look.scale(1.5)).add(0, -0.1, 0);
		city.sendParticles(ParticleTypes.SMOKE, mouth.x, mouth.y, mouth.z, a.famiglia() == Famiglia.CACCIA ? 7 : 3, 0.05, 0.05, 0.05, 0.012);
		if (a.famiglia() == Famiglia.TIRO) { // the one with two barrels keeps them until one opens it
			Vec3 side = look.yRot((float) Math.toRadians(-90));
			city.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ArmiFeature.BOSSOLO), eye.x + look.x * 0.6 + side.x * 0.25, eye.y - 0.2, eye.z + look.z * 0.6 + side.z * 0.25, 0, side.x * 0.12, 0.1, side.z * 0.12, 1);
			city.playSound(null, p.blockPosition(), ArmiSuoni.BOSSOLO, SoundSource.PLAYERS, 0.25f, 1.2f);
		}
		Fatto what = incontra(city, p, a, here, why, eye, look);
		for (Ascolta who : ASCOLTANO) {
			who.sparato(city, what);
		}
	}

	/** What it meets. */
	private static Fatto incontra(ServerLevel city, ServerPlayer p, Arma a, Luoghi.Qui here, Perche why, Vec3 eye, Vec3 look) {
		BlockHitResult wall = city.clip(new ClipContext(eye, eye.add(look.scale(a.raggio())), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
		boolean ground = wall.getType() != HitResult.Type.MISS;
		double far = ground ? eye.distanceTo(wall.getLocation()) : a.raggio();
		for (Sagoma s : SAGOME) {
			Vec3 at = s.colpita(city, p, a, eye, look, far);
			if (at != null) {
				return new Fatto(p, a, here, why, eye, look, Bersaglio.SAGOMA, null, at);
			}
		}
		Entity hit = colpito(city, p, a, eye, look, far);
		if (hit != null) {
			Bersaglio kind = Bersaglio.di(hit);
			if (hit instanceof Colpibile c && a.danno() > 0) {
				c.colpito(p, a);
			}
			return new Fatto(p, a, here, why, eye, look, kind, hit, hit.getBoundingBox().getCenter());
		}
		if (ground) { // dust of what is there, and nothing more: the ground is as it was
			BlockState s = city.getBlockState(wall.getBlockPos());
			Vec3 at = wall.getLocation();
			if (s.getFluidState().isEmpty()) {
				city.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), at.x, at.y, at.z, a.rosa() > 0 ? 14 : 5, a.rosa() > 0 ? 0.3 : 0.05, 0.08, a.rosa() > 0 ? 0.3 : 0.05, 0.02);
			} else {
				city.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 16, 0.4, 0.05, 0.4, 0.1);
			}
		}
		return new Fatto(p, a, here, why, eye, look, Bersaglio.NIENTE, null, ground ? wall.getLocation() : null);
	}

	/** The entity that is nearest the line: within what opens for the thing with two barrels, on the line itself for the others. */
	private static Entity colpito(ServerLevel city, ServerPlayer p, Arma a, Vec3 eye, Vec3 look, double far) {
		double wide = a.rosa() / 2;
		double[] from = {eye.x, eye.y, eye.z}, way = {look.x, look.y, look.z};
		Entity best = null;
		double off = Double.MAX_VALUE;
		AABB box = new AABB(eye, eye.add(look.scale(far))).inflate(1 + far * Math.tan(Math.toRadians(wide)));
		for (Entity e : city.getEntities(p, box, e -> !e.isSpectator() && e != p.getVehicle())) {
			if (Bersaglio.esito(Bersaglio.di(e), Parte.PERSONE.acceso()) == Bersaglio.Esito.VUOTO) {
				continue;
			}
			Vec3 mid = e.getBoundingBox().getCenter();
			if (!Sicura.davanti(from, way, new double[] {mid.x, mid.y, mid.z}, Math.max(e.getBbWidth(), e.getBbHeight()) / 2, far + 0.6, wide)) {
				continue;
			}
			double along = mid.subtract(eye).dot(look), beside = mid.distanceTo(eye.add(look.scale(along)));
			if (beside < off && Sicura.siVede(city, p, eye, mid)) {
				best = e;
				off = beside;
			}
		}
		return best;
	}
}
