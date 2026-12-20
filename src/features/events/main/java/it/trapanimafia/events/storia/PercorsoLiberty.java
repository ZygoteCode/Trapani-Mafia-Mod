package it.trapanimafia.events.storia;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Building;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The walk of the Liberty and of the Novecento (phase 19 [UL-36]): {@code /trapani percorso} starts it, the phone lists the palaces; before each, who looks up
 * at its front for a couple of seconds finds the detail of the card (the corbels, the arches, the pilasters, the railings, the smooth walls) and reads its
 * card with its source; the five found, the postcard of the walk. The same palaces are cards of the «Storia» app.
 */
public final class PercorsoLiberty {
	/** Bits of the stops found; -1 when the walk was never started. */
	static final AttachmentType<Integer> TROVATE = AttachmentRegistry.create(TrapaniIds.id("percorso_liberty"), b -> b.persistent(Codec.INT).copyOnDeath());
	public static Item CARTOLINA;
	private static final Map<UUID, int[]> LOOKING = new HashMap<>();
	private static Object centresOf;
	private static Map<String, double[]> centres = Map.of();

	private PercorsoLiberty() {
	}

	public static void register() {
		CARTOLINA = TrapaniItems.register("cartolina_liberty", Item::new, new Item.Properties().stacksTo(16));
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("percorso").executes(c -> {
			start(c.getSource().getPlayerOrException());
			return 1;
		})));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 10 == 3) {
				tick(server);
			}
		});
	}

	/** The middle of each palace of the walk, in blocks, by its name. */
	static synchronized Map<String, double[]> centres() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return Map.of();
		}
		if (centresOf != city.data()) {
			centresOf = city.data();
			Map<String, double[]> out = new HashMap<>();
			for (Building b : city.data().buildings()) {
				String name = city.data().string(b.name());
				if (name != null && PercorsoArchitettura.TAPPE.stream().anyMatch(t -> t.building().equals(name)) && !out.containsKey(name)) {
					out.put(name, new double[] {(b.shape().minX + b.shape().maxX) / 20.0, (b.shape().minZ + b.shape().maxZ) / 20.0,
							Math.hypot(b.shape().maxX - b.shape().minX, b.shape().maxZ - b.shape().minZ) / 20.0});
				}
			}
			centres = Map.copyOf(out);
		}
		return centres;
	}

	static void start(ServerPlayer p) {
		int found = p.getAttachedOrElse(TROVATE, -1);
		if (found < 0) {
			found = 0;
			p.setAttached(TROVATE, 0);
		}
		StringBuilder list = new StringBuilder();
		String code = ModLang.code(p);
		for (int k : PercorsoArchitettura.left(found)) {
			PercorsoArchitettura.Tappa t = PercorsoArchitettura.TAPPE.get(k);
			list.append(list.isEmpty() ? "" : "; ").append(code.startsWith("en") ? t.titleEn() : t.titleIt());
		}
		PhoneService.notify(p, Component.translatable("trapani_mafia.percorso.titolo"), "storia", Component.translatable(PercorsoArchitettura.done(found)
				? "trapani_mafia.percorso.finito" : "trapani_mafia.percorso.tappe", list.toString()));
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		Map<String, double[]> where = centres();
		for (ServerPlayer p : city.players()) {
			int found = p.getAttachedOrElse(TROVATE, -1);
			if (found < 0 || PercorsoArchitettura.done(found)) {
				continue;
			}
			for (int k : PercorsoArchitettura.left(found)) {
				PercorsoArchitettura.Tappa t = PercorsoArchitettura.TAPPE.get(k);
				double[] c = where.get(t.building());
				if (c == null) {
					continue;
				}
				// from the edge of the palace, roughly: its middle less half its size
				double d = Math.max(0, Math.hypot(p.getX() - c[0], p.getZ() - c[1]) - c[2] / 2);
				int[] look = LOOKING.computeIfAbsent(p.getUUID(), u -> new int[PercorsoArchitettura.TAPPE.size()]);
				if (PercorsoArchitettura.looking(d, p.getXRot())) {
					look[k] += 10;
					if (look[k] >= PercorsoArchitettura.LOOK_TICKS) {
						look[k] = 0;
						find(p, found, k);
						break;
					}
				} else {
					look[k] = 0;
				}
			}
		}
	}

	private static void find(ServerPlayer p, int found, int k) {
		int now = found | 1 << k;
		p.setAttached(TROVATE, now);
		PercorsoArchitettura.Tappa t = PercorsoArchitettura.TAPPE.get(k);
		boolean en = ModLang.code(p).startsWith("en");
		p.level().playSound(null, p.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.8f, 1.1f);
		p.sendSystemMessage(Component.translatable("trapani_mafia.percorso.trovato", en ? t.detailEn() : t.detailIt(), en ? t.titleEn() : t.titleIt(), t.years())
				.withStyle(ChatFormatting.GOLD));
		p.sendSystemMessage(Component.literal(en ? t.textEn() : t.textIt()).withStyle(ChatFormatting.GRAY));
		p.sendSystemMessage(Component.translatable("trapani_mafia.percorso.fonte").withStyle(s -> s.withColor(ChatFormatting.DARK_AQUA).withUnderlined(true)
				.withClickEvent(new ClickEvent.OpenUrl(URI.create(t.source())))));
		if (PercorsoArchitettura.done(now)) {
			ItemStack card = new ItemStack(CARTOLINA);
			if (!p.getInventory().add(card) || !card.isEmpty()) {
				p.drop(card, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
			PhoneService.notify(p, Component.translatable("trapani_mafia.percorso.titolo"), "storia", Component.translatable("trapani_mafia.percorso.cartolina"));
		} else {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.percorso.ne_mancano", PercorsoArchitettura.left(now).size()));
		}
	}

	/** Whether a player has found a stop: for the tests and the autotest. */
	static boolean found(ServerPlayer p, int k) {
		return (p.getAttachedOrElse(TROVATE, 0) >> k & 1) == 1;
	}

	static List<PercorsoArchitettura.Tappa> stops() {
		return PercorsoArchitettura.TAPPE;
	}
}
