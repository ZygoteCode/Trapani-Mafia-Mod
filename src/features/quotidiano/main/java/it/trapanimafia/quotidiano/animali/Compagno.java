package it.trapanimafia.quotidiano.animali;

import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.pompieri.Ospiti;
import it.trapanimafia.provincia.pompieri.Ospiti.Ospite;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * One's own cat or dog (phase 32 [AD-55]): it waits before the door, as it has since phase 26, and now it comes along: a step behind, sits when one stops, lies down when one talks too long. It is hungry, it is bored, it is pleased; it goes to the
 * vet's once a year. A dog of the shelter may be taken for a walk and brought back. Server thread.
 */
final class Compagno {
	private static final AttachmentType<List<Cura>> CURE = AttachmentRegistry.create(TrapaniIds.id("cura_animali"), b -> b.persistent(Cura.CODEC.listOf()).copyOnDeath());
	/** How far one has to go together for it to have been a walk; how far from each other before it is suddenly near again. */
	static final double PASSEGGIATA = 130, PERSO = 24;

	/** An animal that is out with somebody. */
	static final class Insieme {
		final int id;
		final boolean gatto;
		final int manto;
		final Component nome;
		/** Of a dog that is only lent: what happens when the walk is done; else null. */
		final Consumer<ServerPlayer> prestato;
		Passo passo;
		boolean seduto, fatta;
		double strada, px, pz;
		int fermo;

		Insieme(int id, boolean cat, int coat, Component name, Consumer<ServerPlayer> lent) {
			this.id = id;
			gatto = cat;
			manto = coat;
			nome = name;
			prestato = lent;
		}
	}

	private static final Map<UUID, Insieme> FUORI = new HashMap<>();
	private static final Map<UUID, Long> DETTO = new HashMap<>();

	private Compagno() {
	}

	static void clear() {
		FUORI.clear();
		DETTO.clear();
		Ospiti.FUORI.clear();
	}

	static void register() {
		CURE.identifier();
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(entity instanceof AnimaleEntity a)) {
				return InteractionResult.PASS;
			}
			Insieme out = FUORI.get(p.getUUID());
			if (out != null && out.passo != null && out.passo.corpo == a) {
				parla(p, out.id, out);
				return InteractionResult.SUCCESS;
			}
			for (Ospite o : Ospiti.di(p.level().getServer(), p.getUUID())) {
				if (Ospiti.corpo(o.id()) == a) {
					parla(p, o.id(), null);
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});
	}

	static Insieme fuori(ServerPlayer p) {
		return FUORI.get(p.getUUID());
	}

	private static Ospite suo(ServerPlayer p, int id) {
		return Ospiti.di(p.level().getServer(), p.getUUID()).stream().filter(o -> o.id() == id).findFirst().orElse(null);
	}

	static Component nome(Ospite o) {
		return Component.translatable("trapani_mafia.vvf.ospiti.nome." + o.nome());
	}

	static Cura cura(ServerPlayer p, int id) {
		return p.getAttachedOrElse(CURE, List.of()).stream().filter(c -> c.id() == id).findFirst().orElseGet(() -> Cura.nuova(id, Vita.giorno(p)));
	}

	static void segna(ServerPlayer p, Cura c) {
		List<Cura> all = new ArrayList<>(p.getAttachedOrElse(CURE, List.of()));
		all.removeIf(o -> o.id() == c.id());
		all.add(c);
		p.setAttached(CURE, List.copyOf(all));
	}

	// ------------------------------------------------------------------ what one does with it

	private static Component t(String key, Object... args) {
		return Component.translatable("trapani_mafia.animale." + key, args);
	}

	private static void parla(ServerPlayer p, int id, Insieme out) {
		Ospite o = suo(p, id);
		boolean lent = out != null && out.prestato != null, cat = out != null ? out.gatto : o != null && o.specie().equals("gatto");
		Component name = out != null ? out.nome : nome(o);
		long day = Vita.giorno(p);
		List<Scelte.Opzione> list = new ArrayList<>();
		if (out == null) {
			list.add(new Scelte.Opzione(t("scelta.andiamo"), who -> esce(who, id)));
		} else {
			list.add(new Scelte.Opzione(t(out.seduto ? "scelta.vieni" : "scelta.seduto"), who -> {
				out.seduto = !out.seduto;
				if (out.passo != null) { // it may have got into a car meanwhile
					verso(who, out.passo.corpo, cat);
				}
			}));
		}
		list.add(new Scelte.Opzione(t("scelta.carezza"), who -> carezza(who, id, lent, cat, out)));
		if (!lent) {
			list.add(new Scelte.Opzione(t("scelta.cibo"), who -> mangia(who, id, cat)));
			if (out != null) {
				list.add(new Scelte.Opzione(t("scelta.casa"), Compagno::torna));
			}
		}
		Scelte.chiedi(p, name, lent ? t("del_rifugio") : t("umore." + (cat ? "gatto." : "cane.") + cura(p, id).umore(day).id()), list);
	}

	private static void verso(ServerPlayer p, AnimaleEntity body, boolean cat) {
		p.level().playSound(null, body.blockPosition(), cat ? QuotidianoSuoni.MIAGOLIO : QuotidianoSuoni.ABBAIO, SoundSource.NEUTRAL, 0.7f, cat ? 1.1f : 1.25f);
	}

	private static void carezza(ServerPlayer p, int id, boolean lent, boolean cat, Insieme out) {
		AnimaleEntity body = out != null ? out.passo == null ? null : out.passo.corpo : Ospiti.corpo(id);
		Corpo.fa(p, Gesto.ACCAREZZA);
		if (body != null) {
			((ServerLevel) p.level()).sendParticles(ParticleTypes.HEART, body.getX(), body.getY() + 0.8, body.getZ(), 3, 0.2, 0.15, 0.2, 0);
			p.level().playSound(null, body.blockPosition(), cat ? QuotidianoSuoni.FUSA : QuotidianoSuoni.ABBAIO, SoundSource.NEUTRAL, 0.7f, 1.2f);
		}
		if (!lent) {
			segna(p, cura(p, id).accarezzata(Vita.giorno(p)));
		}
	}

	private static void mangia(ServerPlayer p, int id, boolean cat) {
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			if (!s.isEmpty() && (s.is(ItemTags.MEAT) || s.is(ItemTags.FISHES) || !cat && s.is(ItemTags.WOLF_FOOD))) {
				Component what = s.getHoverName();
				s.shrink(1);
				Corpo.fa(p, Gesto.GINOCCHIA);
				segna(p, cura(p, id).mangia(Vita.giorno(p)));
				Vita.scrive(p, ChatFormatting.GREEN, "animale.mangiato." + p.getRandom().nextInt(3), what);
				return;
			}
		}
		Vita.sotto(p, ChatFormatting.GOLD, cat ? "animale.niente_gatto" : "animale.niente_cane");
	}

	private static void esce(ServerPlayer p, int id) {
		Ospite o = suo(p, id);
		if (o == null || FUORI.containsKey(p.getUUID())) {
			Vita.sotto(p, ChatFormatting.GRAY, "animale.uno_alla_volta");
			return;
		}
		AnimaleEntity body = Ospiti.corpo(id);
		Ospiti.FUORI.add(id);
		if (body != null) {
			body.discard();
		}
		FUORI.put(p.getUUID(), new Insieme(id, o.specie().equals("gatto"), o.manto(), nome(o), null));
		Vita.scrive(p, ChatFormatting.AQUA, "animale.andiamo", nome(o));
	}

	/** A dog of the shelter for a walk. */
	static boolean presta(ServerPlayer p, int coat, Component name, Consumer<ServerPlayer> done) {
		if (FUORI.containsKey(p.getUUID())) {
			return false;
		}
		FUORI.put(p.getUUID(), new Insieme(-1, false, coat, name, done));
		return true;
	}

	static void torna(ServerPlayer p) {
		Insieme out = FUORI.remove(p.getUUID());
		if (out != null) {
			Ospiti.FUORI.remove(out.id);
			if (out.passo != null) {
				out.passo.corpo.discard();
			}
			if (out.prestato == null) {
				Vita.scrive(p, ChatFormatting.AQUA, "animale.a_casa", out.nome);
			}
		}
	}

	// ------------------------------------------------------------------ side by side

	static void tick(ServerLevel city) {
		for (Map.Entry<UUID, Insieme> e : Map.copyOf(FUORI).entrySet()) {
			Insieme a = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p == null || p.level() != city || !p.isAlive()) {
				if (a.passo != null) {
					a.passo.corpo.discard();
				}
				FUORI.remove(e.getKey());
				Ospiti.FUORI.remove(a.id);
				continue;
			}
			if (p.isPassenger()) { // in the car it lies on the back seat, and nobody sees it
				if (a.passo != null) {
					a.passo.corpo.discard();
					a.passo = null;
				}
				continue;
			}
			if (a.passo == null || a.passo.corpo.isRemoved()) {
				nasce(city, p, a);
				if (a.passo == null) {
					continue;
				}
			}
			segue(city, p, a);
		}
	}

	private static double[] dietro(ServerPlayer p, double far) {
		double yaw = Math.toRadians(p.getYRot()), fx = -Math.sin(yaw), fz = Math.cos(yaw);
		return new double[] {p.getX() - fx * far * 0.75 + fz * far * 0.65, p.getZ() - fz * far * 0.75 - fx * far * 0.65};
	}

	private static void nasce(ServerLevel city, ServerPlayer p, Insieme a) {
		double[] at = dietro(p, 1.4);
		double y = Passo.suolo(city, at[0], p.getY(), at[1]);
		AnimaleEntity body = (a.gatto ? PersonaggiFeature.GATTO : PersonaggiFeature.CANE).create(city, EntitySpawnReason.EVENT);
		if (body == null) {
			return;
		}
		double x = Double.isNaN(y) ? p.getX() : at[0], z = Double.isNaN(y) ? p.getZ() : at[1];
		body.look(a.manto);
		body.snapTo(x, Double.isNaN(y) ? p.getY() : y, z, p.getYRot(), 0);
		body.setCustomName(a.nome);
		city.addFreshEntity(body);
		a.passo = new Passo(body, x, Double.isNaN(y) ? p.getY() : y, z);
		a.px = p.getX();
		a.pz = p.getZ();
	}

	private static void segue(ServerLevel city, ServerPlayer p, Insieme a) {
		double gone = Math.hypot(p.getX() - a.px, p.getZ() - a.pz), far = Math.hypot(p.getX() - a.passo.x, p.getZ() - a.passo.z);
		a.px = p.getX();
		a.pz = p.getZ();
		if (gone < 2 && !a.seduto) {
			a.strada += gone;
		}
		if (!a.fatta && a.strada > PASSEGGIATA) {
			a.fatta = true;
			if (a.prestato == null) {
				segna(p, cura(p, a.id).uscita_(Vita.giorno(p)));
			}
			Vita.scrive(p, ChatFormatting.GREEN, a.prestato == null ? "animale.passeggiata" : "animale.passeggiata_rifugio", a.nome);
		}
		if (far > PERSO && !a.seduto || Math.abs(p.getY() - a.passo.y) > 4 && !a.seduto) {
			double[] at = dietro(p, 2);
			double y = Passo.suolo(city, at[0], p.getY(), at[1]);
			if (!Double.isNaN(y)) {
				a.passo.posa(at[0], y, at[1]);
			}
			a.passo.sta(Atto.RIPOSO);
			return;
		}
		double[] to = dietro(p, 1.5);
		if (!a.seduto && Math.hypot(to[0] - a.passo.x, to[1] - a.passo.z) > (a.fermo > 0 ? 1.6 : 0.4)) {
			a.passo.va(city, to[0], to[1], Math.clamp(0.07 + far * 0.055, 0.1, 0.42));
			a.fermo = 0;
			return;
		}
		a.fermo++;
		if (a.fermo % 20 == 1) {
			a.passo.guarda(p.getX(), p.getZ());
		}
		a.passo.sta(a.fermo > 500 ? Atto.SDRAIATA : a.gatto && a.fermo % 260 > 150 ? Atto.BRUCA : Atto.RIPOSO);
		if (a.fermo == 90 && p.getRandom().nextInt(3) == 0) { // whoever goes by has something to say of it
			List<CittadinoEntity> near = city.getEntitiesOfClass(CittadinoEntity.class, a.passo.corpo.getBoundingBox().inflate(7, 2, 7), c -> c.resident() != null && !c.speaking());
			if (!near.isEmpty()) {
				CittadinoEntity c = near.getFirst();
				c.face(a.passo.corpo, 70);
				Vita.dice(c, "animale.passante." + (a.gatto ? "gatto." : "cane.") + p.getRandom().nextInt(4), a.nome);
				Vita.affetto(p, c.resident(), 1);
			}
		}
	}

	/** Every second: once a day whoever has one that is cross, or that has to go to the vet's, is told. */
	static void secondo(ServerLevel city, long day, double hour) {
		if (hour < 8.5 || city.getGameTime() % 200 >= 20) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (DETTO.getOrDefault(p.getUUID(), -1L) == day) {
				continue;
			}
			DETTO.put(p.getUUID(), day);
			for (Ospite o : Ospiti.di(city.getServer(), p.getUUID())) {
				Cura c = cura(p, o.id());
				boolean cat = o.specie().equals("gatto");
				if (c.visitaScaduta(day) && day % 3 == o.id() % 3) {
					PhoneService.notify(p, Component.literal(Veterinario.NOME), "veterinario", t("visita_scaduta", nome(o)));
				} else if (c.umore(day) == Cura.Umore.IMBRONCIATO) {
					Vita.scrive(p, ChatFormatting.GOLD, "animale.broncio." + (cat ? "gatto" : "cane"), nome(o));
				}
			}
		}
	}
}
