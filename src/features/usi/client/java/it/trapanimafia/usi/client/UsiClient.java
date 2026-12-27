package it.trapanimafia.usi.client;

import it.trapanimafia.investigation.client.BoardScreen;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.phone.client.PhoneScreen;
import it.trapanimafia.usi.Apri;
import it.trapanimafia.usi.Bacheca;
import it.trapanimafia.usi.Madia;
import it.trapanimafia.usi.Merce;
import it.trapanimafia.usi.Palina;
import it.trapanimafia.usi.Panno;
import it.trapanimafia.usi.Ricettario;
import it.trapanimafia.usi.Tavolo;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.Supplier;

/** The screens of what one does with the furniture: the card table, the billiards, the bowl of the couscous, the notebook of the recipes, what one reads on boards and at stops, the cash machine. */
public final class UsiClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		UsiAutotest.register();
		AttornoRenderer.register();
		net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<it.trapanimafia.arredi.VetrinaEntity, VetrinaRenderer.State> windows = VetrinaRenderer::new;
		net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
				net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(it.trapanimafia.arredi.ArrediFeature.VETRINA), windows);
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.usi.Lavagna.Gesso.TYPE, (board, context) -> {
			if (context.client().gui.screen() == null) {
				context.client().gui.setScreen(new LavagnaScreen(board));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Merce.TYPE, (goods, context) -> Vetrina.told(goods));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Vetrina.clear());
		ClientPlayNetworking.registerGlobalReceiver(Tavolo.TYPE, (view, context) -> {
			var mc = context.client();
			if (mc.gui.screen() instanceof CarteScreen open) {
				if (view.open()) {
					open.update(view);
				} else {
					mc.gui.setScreen(null);
				}
			} else if (view.open() && mc.gui.screen() == null) {
				mc.gui.setScreen(new CarteScreen(view));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Panno.TYPE, (view, context) -> {
			var mc = context.client();
			if (mc.gui.screen() instanceof BiliardoScreen open) {
				if (view.open()) {
					open.update(view);
				} else {
					mc.gui.setScreen(null);
				}
			} else if (view.open() && mc.gui.screen() == null) {
				mc.gui.setScreen(new BiliardoScreen(view));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.usi.corallo.Bottega.Banco.TYPE, (bench, context) -> {
			if (context.client().gui.screen() == null || !(context.client().gui.screen() instanceof RetroincastroScreen)) {
				context.client().gui.setScreen(new RetroincastroScreen(bench));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Madia.TYPE, (view, context) -> {
			var mc = context.client();
			if (view.open() && mc.gui.screen() == null) {
				mc.gui.setScreen(new IncocciataScreen(view));
			} else if (!view.open() && mc.gui.screen() instanceof IncocciataScreen) {
				mc.gui.setScreen(null);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Ricettario.TYPE, (view, context) -> show(context.client(), () -> new RicettarioScreen(view)));
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.usi.sera.FreccetteGioco.Stato.TYPE, (view, context) -> {
			if (context.client().gui.screen() instanceof FreccetteScreen open) {
				open.aggiorna(view);
			} else {
				show(context.client(), () -> new FreccetteScreen(view));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.usi.calcetto.CalcettoGioco.Apre.TYPE, (view, context) -> {
			if (context.client().gui.screen() instanceof CalcettoScreen open) {
				open.aggiorna(view);
			} else {
				show(context.client(), () -> new CalcettoScreen(view));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.usi.calcetto.CalcettoGioco.Campo.TYPE, (view, context) -> {
			if (context.client().gui.screen() instanceof CalcettoScreen open) {
				open.campo(view.numero());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.usi.Distributore.TYPE, (view, context) -> show(context.client(), () -> new DistributoreScreen(view)));
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.usi.Prova.TYPE, (view, context) -> {
			if (context.client().gui.screen() instanceof CamerinoScreen open) {
				open.aggiorna(view);
			} else {
				show(context.client(), () -> new CamerinoScreen(view));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Bacheca.TYPE, (view, context) -> show(context.client(), () -> new BachecaScreen(view)));
		ClientPlayNetworking.registerGlobalReceiver(Palina.TYPE, (view, context) -> show(context.client(), () -> new PalinaScreen(view)));
		ClientPlayNetworking.registerGlobalReceiver(Apri.TYPE, (view, context) -> open(context.client(), view.what()));
	}

	private static void show(Minecraft mc, Supplier<Screen> screen) {
		if (mc.gui.screen() == null) {
			mc.gui.setScreen(screen.get());
		}
	}

	/** The screens of other features that a piece of furniture opens too ({@link Apri}). */
	private static void open(Minecraft mc, String what) {
		if (what.equals("bancomat")) {
			show(mc, BancomatScreen::new);
		} else if (what.equals("lavagna")) {
			show(mc, BoardScreen::new);
		} else if (what.startsWith("app:") && mc.gui.screen() == null) {
			PhoneScreen phone = new PhoneScreen();
			mc.gui.setScreen(phone);
			PhoneApps.apps().stream().filter(a -> a.id().equals(what.substring(4))).findFirst().ifPresent(phone::open);
		}
	}
}
