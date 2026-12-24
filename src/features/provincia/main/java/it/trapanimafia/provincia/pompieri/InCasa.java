package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.provincia.pompieri.Pompieri.Chiamata;
import it.trapanimafia.provincia.pompieri.Pompieri.Stato;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.signals.Premises;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Inside a flat on fire (phase 26 [VF-9, VF-20, VF-21, VF-22]): who has done the course puts on a mask with its bottle of air, chooses what to carry, goes up the stairs, looks room by room for who is still in there, brings them out
 * and helps to put the fire out with what is right for it. Who does not go in loses nothing: the crew does it all the same, and nobody is ever left inside. The bottle ends: before it does it whistles, and a mate takes one out by the
 * arm. No block changes. Server thread.
 */
public final class InCasa {
	/** How long a bottle lasts, in seconds of who does not run; when it begins to whistle. */
	static final int ARIA = 210, ALLARME = 50;
	/** How far a jet and an extinguisher reach, how near one must be with the blanket; how thick the smoke is where nobody goes without a mask, and for how many seconds one tries. */
	private static final double GETTO = 7.5, COPERTA = 3.2, DENSO = 0.2;
	private static final int SENZA = 5;
	/** How many times one may use the wrong thing before a mate hands over the right one. */
	private static final int SBAGLI = 3;
	private static final String K = Pompieri.K + "casa.";
	static final SoundEvent ALLARME_ARIA = TrapaniSounds.register("allarme_aria"), GETTO_ACQUA = TrapaniSounds.register("getto_acqua");

	/** Server -> client: how it is in there now, once a second for who is about. {@code aria} is -1 for who has no mask on. */
	public record Vista(int id, int piano, int suolo, int soffitto, int x0, int z0, byte[] celle, byte[] fumo, int fuoco, int fx, int fz, int sx, int sz, int aria, int trovate, int persone, int viste) implements CustomPacketPayload {
		public static final Type<Vista> TYPE = new Type<>(TrapaniIds.id("vvf_casa"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Vista> CODEC = StreamCodec.of((b, v) -> {
			b.writeVarInt(v.id);
			for (int n : new int[] {v.piano, v.suolo, v.soffitto, v.x0, v.z0, v.fuoco, v.fx, v.fz, v.sx, v.sz, v.aria, v.trovate, v.persone, v.viste}) {
				b.writeInt(n);
			}
			b.writeByteArray(v.celle);
			b.writeByteArray(v.fumo);
		}, b -> {
			int id = b.readVarInt();
			int[] n = new int[14];
			for (int k = 0; k < n.length; k++) {
				n[k] = b.readInt();
			}
			byte[] cells = b.readByteArray(4_096), smoke = b.readByteArray(64);
			return new Vista(id, n[0], n[1], n[2], n[3], n[4], cells, smoke, n[5], n[6], n[7], n[8], n[9], n[10], n[11], n[12], n[13]);
		});
		static final Vista NIENTE = new Vista(0, 0, 0, 0, 0, 0, new byte[0], new byte[0], 0, 0, 0, 0, 0, -1, 0, 0, 0);

		@Override
		public Type<Vista> type() {
			return TYPE;
		}
	}

	/** Somebody with a mask on. */
	private static final class Dentro {
		double aria = ARIA;
		Estinguente con;
		int sbagli;
		boolean dentro;
		long ultimo;
		final Set<Integer> viste = new HashSet<>();
	}

	/** Somebody who is still in there. */
	private static final class Persona {
		final int[] dove;
		UUID chi, porta;
		int fuori;
		boolean salva;

		Persona(int[] dove) {
			this.dove = dove;
		}
	}

	final Appartamento casa;
	final Fumo fumo;
	private final Map<UUID, Dentro> maschere = new HashMap<>();
	private final Map<UUID, Integer> senza = new HashMap<>(), salvati = new HashMap<>();
	private final List<Persona> persone = new ArrayList<>();
	private final Set<UUID> visto = new HashSet<>();
	private final byte[] celle;
	private int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE;

	InCasa(Appartamento casa) {
		this.casa = casa;
		fumo = new Fumo(casa);
		casa.persone().forEach(p -> persone.add(new Persona(p)));
		int n = 0;
		for (Appartamento.Stanza s : casa.stanze()) {
			for (int[] c : s.colonne()) {
				x0 = Math.min(x0, c[0]);
				z0 = Math.min(z0, c[1]);
				n++;
			}
		}
		celle = new byte[n * 3];
		int at = 0;
		for (int k = 0; k < casa.stanze().size(); k++) {
			for (int[] c : casa.stanze().get(k).colonne()) {
				celle[at++] = (byte) (c[0] - x0);
				celle[at++] = (byte) (c[1] - z0);
				celle[at++] = (byte) k;
			}
		}
		for (int s = 0; s < 40; s++) { // it has been burning for a while when somebody sees it
			fumo.secondo(0.8, false);
		}
	}

	static InCasa di(Posto p) {
		return p.casa() == null ? null : new InCasa(p.casa());
	}

	// ------------------------------------------------------------------ the mod

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Vista.TYPE, Vista.CODEC);
		UseItemCallback.EVENT.register((player, level, hand) -> {
			Estinguente what = player instanceof ServerPlayer ? di(player.getItemInHand(hand)) : null;
			if (what == null || !(level instanceof ServerLevel city)) {
				return InteractionResult.PASS;
			}
			for (Chiamata c : Pompieri.ATTIVE) {
				if (c.casa != null && c.casa.usa((ServerPlayer) player, city, c, what)) {
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(entity instanceof CittadinoEntity e)) {
				return InteractionResult.PASS;
			}
			for (Chiamata c : Pompieri.ATTIVE) {
				if (c.casa != null && c.casa.trova(p, e, c)) {
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});
		Pagine.register("vvf_dentro", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Chiamata c = chiamata(about);
				return c == null || c.casa.maschere.containsKey(p.getUUID()) ? Pagina.VUOTA : PaginaInCasa.di(c.casa.casa, (int) c.casa.persone.stream().filter(q -> !q.salva).count());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Chiamata c = chiamata(about);
				for (Estinguente e : Estinguente.values()) {
					if (c != null && action.equals(e.name().toLowerCase(java.util.Locale.ROOT)) && c.far(p) < 16) {
						c.casa.veste(p, e);
					}
				}
			}
		});
	}

	private static Chiamata chiamata(String id) {
		return Pompieri.ATTIVE.stream().filter(c -> c.casa != null && String.valueOf(c.id).equals(id) && c.stato == Stato.AL_LAVORO).findFirst().orElse(null);
	}

	/** What each thing is as an item in the hand. */
	private static Accessorio oggetto(Estinguente e) {
		return switch (e) {
			case ACQUA -> Accessorio.LANCIA_VVF;
			case COPERTA -> Accessorio.COPERTA_IGNIFUGA;
			default -> Accessorio.ESTINTORE_MANO;
		};
	}

	private static Estinguente di(ItemStack s) {
		return s.isEmpty() ? null : s.is(PersonaggiFeature.item(Accessorio.LANCIA_VVF)) ? Estinguente.ACQUA : s.is(PersonaggiFeature.item(Accessorio.COPERTA_IGNIFUGA)) ? Estinguente.COPERTA
				: s.is(PersonaggiFeature.item(Accessorio.ESTINTORE_MANO)) ? Estinguente.POLVERE : null;
	}

	/** What is of the brigade goes back to the truck. */
	private static void rende(ServerPlayer p) {
		for (Accessorio a : new Accessorio[] {Accessorio.LANCIA_VVF, Accessorio.COPERTA_IGNIFUGA, Accessorio.ESTINTORE_MANO, Accessorio.TERMOCAMERA}) {
			p.getInventory().clearOrCountMatchingItems(s -> s.is(PersonaggiFeature.item(a)), false, -1, p.inventoryMenu.getCraftSlots());
		}
	}

	// ------------------------------------------------------------------ the mask

	private void veste(ServerPlayer p, Estinguente what) {
		Dentro d = new Dentro();
		d.con = what;
		maschere.put(p.getUUID(), d);
		senza.remove(p.getUUID());
		rende(p);
		p.getInventory().add(new ItemStack(PersonaggiFeature.item(oggetto(what))));
		p.getInventory().add(new ItemStack(PersonaggiFeature.item(Accessorio.TERMOCAMERA)));
		p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8f, 0.8f);
		p.sendSystemMessage(Component.translatable(K + "vestito", Component.translatable(K + "piano", casa.piano())).withStyle(ChatFormatting.AQUA));
	}

	private void toglie(ServerPlayer p) {
		if (maschere.remove(p.getUUID()) != null) {
			rende(p);
		}
	}

	// ------------------------------------------------------------------ second by second

	/** How strong the fire is, 0 to 1: all of it until the water comes, then less and less. */
	double fuoco(Chiamata c) {
		if (c.stato == Stato.VIA) {
			return 0;
		}
		int step = c.stato == Stato.AL_LAVORO ? c.lavoro.passo() : 0;
		return step == 0 ? 1 : step > 1 ? 0 : Math.clamp(1.04 - c.lavoro.delPasso() * 1.1, 0, 1);
	}

	/** Whether the crew goes on at half its pace: one of them is in there, and it is them who do it. */
	boolean piano(long now) {
		return now / 20 % 2 == 0 && maschere.values().stream().anyMatch(d -> d.dentro);
	}

	void secondo(ServerLevel city, Chiamata c, long now) {
		boolean over = c.stato == Stato.VIA;
		int step = c.stato == Stato.AL_LAVORO ? c.lavoro.passo() : 0;
		fumo.secondo(fuoco(c), over || step >= 2);
		persone(city, c, step, over);
		for (ServerPlayer p : city.players()) {
			double far = c.far(p);
			if (far < 70) {
				uno(city, c, p, now, over);
				manda(p, c);
			} else if (visto.remove(p.getUUID())) {
				toglie(p);
				ServerPlayNetworking.send(p, Vista.NIENTE);
			}
		}
		if (fumo.massimo() > 0.15) { // it seeps out on the landing: this is the door
			city.sendParticles(ParticleTypes.SMOKE, casa.fuori()[0] + 0.5, casa.suolo() + 1.6, casa.fuori()[1] + 0.5, 6, 0.25, 0.3, 0.25, 0.01);
		}
		if (fuoco(c) > 0.1) {
			city.playSound(null, casa.fuoco()[0] + 0.5, casa.suolo() + 0.5, casa.fuoco()[1] + 0.5, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 1.6f, 0.7f);
		}
	}

	/** What the air does to somebody who is about. */
	private void uno(ServerLevel city, Chiamata c, ServerPlayer p, long now, boolean over) {
		int room = casa.stanza(p.getX(), p.getY() + 0.1, p.getZ());
		Dentro d = maschere.get(p.getUUID());
		if (d == null) {
			boolean smoke = room >= 0 && fumo.in(room) > DENSO;
			int tried = smoke ? senza.merge(p.getUUID(), 1, Integer::sum) : 0;
			if (!smoke) {
				senza.remove(p.getUUID());
			} else if (tried >= SENZA) {
				senza.remove(p.getUUID());
				fuori(city, c, p, "senza_fuori");
			} else {
				p.sendOverlayMessage(Component.translatable(K + "senza").withStyle(ChatFormatting.RED));
			}
			return;
		}
		if (over && room < 0) {
			toglie(p);
			p.sendOverlayMessage(Component.translatable(K + "reso"));
			return;
		}
		d.dentro = room >= 0;
		if (room < 0) {
			return;
		}
		if (d.viste.add(room) && d.viste.size() == casa.stanze().size() && persone.stream().allMatch(q -> q.salva || q.porta != null)) {
			p.sendOverlayMessage(Component.translatable(K + "tutto_visto").withStyle(ChatFormatting.GREEN));
		}
		if (fumo.in(room) < 0.08) {
			return; // it can be breathed again
		}
		d.aria -= p.isSprinting() ? 1.7 : 1;
		if (d.aria <= 0) {
			toglie(p);
			fuori(city, c, p, "finita");
		} else if (d.aria <= ALLARME && now / 20 % 4 == 0) {
			city.playSound(null, p.blockPosition(), ALLARME_ARIA, SoundSource.PLAYERS, 0.8f, 1f);
			p.sendOverlayMessage(Component.translatable(K + "allarme", (int) d.aria).withStyle(ChatFormatting.RED));
		}
	}

	/** Out into the street by the arm of a mate; who was following goes back to where they were, and will be brought out. */
	private void fuori(ServerLevel city, Chiamata c, ServerPlayer p, String why) {
		for (Persona q : persone) {
			if (p.getUUID().equals(q.porta)) {
				q.porta = null;
				CittadinoEntity e = ResidentsFeature.director().entityOf(q.chi);
				if (e != null) {
					e.stopFollowing();
				}
			}
		}
		int x = c.posto.x() + 3 * c.posto.wx() - 2 * c.posto.px(), z = c.posto.z() + 3 * c.posto.wz() - 2 * c.posto.pz();
		p.teleportTo(city, x + 0.5, CityTerrain.standY(x, z), z + 0.5, Set.of(), p.getYRot(), 0f, true);
		p.sendSystemMessage(Component.translatable(K + why).withStyle(ChatFormatting.YELLOW));
	}

	private void manda(ServerPlayer p, Chiamata c) {
		if (!ServerPlayNetworking.canSend(p, Vista.TYPE)) {
			return;
		}
		visto.add(p.getUUID());
		Dentro d = maschere.get(p.getUUID());
		byte[] smoke = new byte[casa.stanze().size()];
		for (int k = 0; k < smoke.length; k++) {
			smoke[k] = (byte) Math.round(fumo.in(k) * 100);
		}
		ServerPlayNetworking.send(p, new Vista(c.id, casa.piano(), casa.suolo(), casa.soffitto(), x0, z0, celle, smoke, (int) Math.round(fuoco(c) * 100), casa.fuoco()[0], casa.fuoco()[1], casa.soglia()[0], casa.soglia()[1],
				d == null ? -1 : (int) Math.ceil(d.aria), (int) persone.stream().filter(q -> q.salva).count(), persone.size(), d == null ? 0 : d.viste.size()));
	}

	// ------------------------------------------------------------------ who is inside

	/** Those who are in there: each in a room, then behind who has found them, then on the pavement with a blanket. */
	private void persone(ServerLevel city, Chiamata c, int step, boolean over) {
		Posto p = c.posto;
		for (int k = 0; k < persone.size(); k++) {
			Persona q = persone.get(k);
			CittadinoEntity e = q.chi == null ? null : ResidentsFeature.director().entityOf(q.chi);
			int x = p.x() + 3 * p.wx() - (5 + k) * p.px(), z = p.z() + 3 * p.wz() - (5 + k) * p.pz();
			if (q.salva) {
				if (e == null) {
					continue;
				}
				e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 200);
				boolean there = Math.hypot(e.getX() - x - 0.5, e.getZ() - z - 0.5) < 3;
				if (!there) {
					e.setTarget(x, z, e.activity(), 1);
					// the stairs are long: once nobody looks they are down already
					if (++q.fuori > 14 && city.getNearestPlayer(e, 9) == null) {
						e.snapTo(x + 0.5, CityTerrain.standY(x, z), z + 0.5, 0, 0);
					}
				}
				CitizenAccessories.part(e, null, Accessorio.COPERTA_SPALLE, null, null, there ? Gesto.BRACCIA_CONSERTE : null);
				continue;
			}
			if (e == null) {
				if (city.getChunkSource().getChunkNow(q.dove[0] >> 4, q.dove[1] >> 4) == null) {
					continue;
				}
				q.porta = null;
				for (Resident r : Paesani.neighbours(p.x(), p.z(), 900, r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 20 && ResidentsFeature.director().entityOf(r.id()) == null, 12)) {
					e = ResidentsFeature.director().placeAt(city, r, new Premises.Spot(q.dove[0], casa.suolo(), q.dove[1], 2, false), 600);
					if (e != null) {
						q.chi = r.id();
						break;
					}
				}
				if (e == null) {
					continue;
				}
			}
			e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 400);
			boolean in = casa.stanza(e.getX(), e.getY() + 0.1, e.getZ()) >= 0;
			if (q.porta != null) {
				ServerPlayer who = city.getServer().getPlayerList().getPlayer(q.porta);
				if (who == null || who.level() != city) {
					q.porta = null;
					e.stopFollowing();
				} else if (!in && ++q.fuori >= 2) {
					salva(city, q, e, who);
				} else if (casa.stanza(who.getX(), who.getY() + 0.1, who.getZ()) < 0 && who.distanceTo(e) > 7) {
					salva(city, q, e, who); // a mate has them by the arm on the last stretch
				} else {
					e.follow(who, 1.15, 200);
				}
			} else if (step >= 2 || over || step == 1 && c.lavoro.delPasso() > 0.72 && maschere.values().stream().noneMatch(d -> d.dentro)) {
				salva(city, q, e, null);
			} else if (city.getGameTime() / 20 % 9 == k * 3 && city.getNearestPlayer(e, 14) != null) { // one hears them before one sees them
				city.playSound(null, e.blockPosition(), SoundEvents.PLAYER_BREATH, SoundSource.NEUTRAL, 1f, 0.7f);
				Component cry = Component.translatable(K + "aiuto");
				for (ServerPlayer near : city.players()) {
					if (near.distanceTo(e) < 14 && maschere.containsKey(near.getUUID())) {
						near.sendOverlayMessage(cry.copy().withStyle(ChatFormatting.GOLD));
					}
				}
			}
		}
		for (int k = 0; k < 2 && !over; k++) { // the neighbours of the stairs, as they were when they came down
			int x = p.x() + 5 * p.wx() + (6 + 2 * k) * p.px(), z = p.z() + 5 * p.wz() + (6 + 2 * k) * p.pz();
			CittadinoEntity e = InServizio.tiene(city, c.key() + "/casa" + k, x, z, null, null);
			if (e != null) {
				CitizenAccessories.part(e, Abito.VESTAGLIA, step >= 3 ? Accessorio.COPERTA_SPALLE : null, null, null, k == 0 ? Gesto.CHIACCHIERA : Gesto.BRACCIA_CONSERTE);
				e.getLookControl().setLookAt(casa.finestra()[0] + 0.5, casa.finestra()[1], casa.finestra()[2] + 0.5);
			}
		}
	}

	private void salva(ServerLevel city, Persona q, CittadinoEntity e, ServerPlayer who) {
		q.salva = true;
		q.fuori = 0;
		e.stopFollowing();
		if (who != null) {
			salvati.merge(who.getUUID(), 1, Integer::sum);
			long left = persone.stream().filter(o -> !o.salva).count();
			who.sendSystemMessage(Component.translatable(K + (left == 0 ? "salva_ultima" : "salva"), left).withStyle(ChatFormatting.GREEN));
		}
	}

	/** A click on somebody who is in there: they take one's shoulder. */
	private boolean trova(ServerPlayer p, CittadinoEntity e, Chiamata c) {
		for (Persona q : persone) {
			if (q.salva || q.chi == null || !q.chi.equals(e.residentId())) {
				continue;
			}
			if (!maschere.containsKey(p.getUUID()) && c.stato != Stato.VIA) {
				p.sendOverlayMessage(Component.translatable(K + "senza").withStyle(ChatFormatting.RED));
				return true;
			}
			if (q.porta == null) {
				q.porta = p.getUUID();
				q.fuori = 0;
				e.follow(p, 1.15, 200);
				p.sendSystemMessage(Component.translatable(K + "trovata").withStyle(ChatFormatting.GREEN));
			}
			return true;
		}
		return false;
	}

	// ------------------------------------------------------------------ the fire

	/** One uses what one has in the hand. @return whether it was for this fire */
	private boolean usa(ServerPlayer p, ServerLevel city, Chiamata c, Estinguente what) {
		Dentro d = maschere.get(p.getUUID());
		if (d == null) {
			return false;
		}
		long now = city.getGameTime();
		int wait = what == Estinguente.COPERTA ? 40 : 4;
		if (now - d.ultimo < wait) {
			return true;
		}
		d.ultimo = now;
		Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), fire = new Vec3(casa.fuoco()[0] + 0.5, casa.suolo() + 0.7, casa.fuoco()[1] + 0.5);
		double reach = what == Estinguente.COPERTA ? COPERTA : GETTO;
		BlockHitResult hit = city.clip(new ClipContext(eye, eye.add(look.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
		double free = hit.getType() == HitResult.Type.MISS ? reach : Math.sqrt(hit.getLocation().distanceToSqr(eye));
		getto(city, p, eye, look, free, what, now);
		p.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		// near enough, towards it, and nothing in between but what burns
		double along = fire.subtract(eye).dot(look), off = fire.subtract(eye.add(look.scale(Math.clamp(along, 0, reach)))).length();
		boolean good = fuoco(c) > 0.02 && along > 0 && along < reach + 0.6 && off < 1.25 && free > along - 1.5;
		if (!good) {
			return true;
		}
		if (c.stato != Stato.AL_LAVORO || c.lavoro.passo() != 1) {
			p.sendOverlayMessage(Component.translatable(K + "aspetta").withStyle(ChatFormatting.YELLOW));
			return true;
		}
		double worth = what.vale(casa.classe());
		if (worth > 0) {
			c.lavoro.avanza(what == Estinguente.COPERTA ? 11 * worth : 0.6 * worth);
			c.lavoro.mani.merge(p.getUUID(), 1, Integer::sum);
			if (now % 20 < 4) {
				p.sendOverlayMessage(Component.translatable(K + (fuoco(c) > 0.4 ? "scende" : fuoco(c) > 0.05 ? "quasi" : "spento")).withStyle(ChatFormatting.GREEN));
			}
			return true;
		}
		c.lavoro.avanza(-3);
		city.sendParticles(ParticleTypes.LAVA, fire.x, fire.y + 0.4, fire.z, 14, 0.3, 0.2, 0.3, 0.1);
		city.sendParticles(ParticleTypes.FLAME, fire.x, fire.y + 0.6, fire.z, 60, 0.5, 0.7, 0.5, 0.05);
		city.playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1f, 0.7f);
		d.ultimo = now + 30;
		if (++d.sbagli < SBAGLI) {
			p.sendSystemMessage(Component.translatable(K + "sbagliato." + casa.classe().name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.RED));
			return true;
		}
		d.sbagli = 0;
		Estinguente right = casa.classe() == Estinguente.Classe.LEGNO ? Estinguente.ACQUA : casa.classe() == Estinguente.Classe.OLIO ? Estinguente.COPERTA : Estinguente.POLVERE;
		p.getInventory().clearOrCountMatchingItems(s -> s.is(PersonaggiFeature.item(oggetto(d.con))), false, -1, p.inventoryMenu.getCraftSlots());
		d.con = right;
		p.getInventory().add(new ItemStack(PersonaggiFeature.item(oggetto(right))));
		p.sendSystemMessage(Component.translatable(K + "scambio", Component.translatable(K + "porta." + right.name().toLowerCase(java.util.Locale.ROOT))).withStyle(ChatFormatting.AQUA));
		return true;
	}

	private static void getto(ServerLevel city, ServerPlayer p, Vec3 eye, Vec3 look, double free, Estinguente what, long now) {
		Vec3 hand = eye.add(look.scale(0.7)).add(0, -0.35, 0);
		if (what == Estinguente.COPERTA) {
			city.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8f, 0.6f);
			return;
		}
		ParticleOptions drop = what == Estinguente.ACQUA ? ParticleTypes.SPLASH : ParticleTypes.CLOUD;
		for (double s = 0.4; s < free; s += 0.55) {
			Vec3 at = hand.add(look.scale(s)).add(0, -0.012 * s * s, 0);
			city.sendParticles(drop, at.x, at.y, at.z, what == Estinguente.ACQUA ? 3 : 1, 0.04 + s * 0.02, 0.04 + s * 0.02, 0.04 + s * 0.02, 0.02);
		}
		if (now % 12 < 4) {
			city.playSound(null, p.blockPosition(), what == Estinguente.ACQUA ? GETTO_ACQUA : SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7f, 0.95f + city.getRandom().nextFloat() * 0.1f);
		}
	}

	// ------------------------------------------------------------------ the end

	/** It is done: thanks for each of those one has brought out. */
	void finito(ServerLevel city) {
		salvati.forEach((id, n) -> {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
			if (p != null) {
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2 * n));
				p.sendSystemMessage(Component.translatable(K + (n == 1 ? "grazie_uno" : "grazie_alcuni"), n).withStyle(ChatFormatting.GOLD));
			}
		});
	}

	void chiude(ServerLevel city) {
		for (UUID id : Set.copyOf(visto)) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
			if (p != null) {
				toglie(p);
				ServerPlayNetworking.send(p, Vista.NIENTE);
			}
		}
		for (Persona q : persone) {
			CittadinoEntity e = q.chi == null ? null : ResidentsFeature.director().entityOf(q.chi);
			if (e != null) {
				CitizenAccessories.release(e);
				e.pinnedUntil = Long.MIN_VALUE;
				if (!q.salva) {
					e.discard(); // nobody was there to see it
				}
			}
		}
	}

	/** Whether somebody is one of those of the flat, for who asks. */
	boolean dentro(Entity e) {
		return e instanceof CittadinoEntity r && persone.stream().anyMatch(q -> r.residentId().equals(q.chi));
	}
}
