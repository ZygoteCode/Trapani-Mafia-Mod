package it.trapanimafia.realestate.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.phone.client.PhoneScreen;
import it.trapanimafia.realestate.RealEstateFeature;
import it.trapanimafia.realestate.RealEstateFeature.Entry;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Client side of homes and businesses: the "Immobiliare" phone app (and its autotest). */
public final class RealEstateClient implements ClientModInitializer {
	static volatile RealEstateFeature.Listing listing = new RealEstateFeature.Listing(List.of(), List.of(), Pagina.VUOTA, "", false);

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(RealEstateFeature.Listing.TYPE, (payload, context) -> listing = payload);
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.realestate.bottega.Botteghe.OrariPropri.TYPE, (payload, context) -> it.trapanimafia.realestate.bottega.Botteghe.applica(payload.ore()));
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.realestate.Pagine.Foglio.TYPE, (payload, context) -> {
			if (context.client().gui.screen() instanceof FoglioScreen open) {
				open.aggiorna(payload.pagina());
			} else if (!payload.pagina().voci().isEmpty()) {
				context.client().gui.setScreen(new FoglioScreen(payload.pagina()));
			}
		});
		PaginaApp.register();
		PhoneApps.register(new HomesApp());
		registerAutotest();
	}

	static void request(String action, String key) {
		if (ClientPlayNetworking.canSend(RealEstateFeature.Action.TYPE)) {
			ClientPlayNetworking.send(new RealEstateFeature.Action(action, key));
		}
	}

	/** Free homes nearby and the player's properties, with buttons. */
	static final class HomesApp implements PhoneApps.App {
		private record Button(int x0, int y0, int x1, int y1, String action, String key) {
		}

		private final List<Button> buttons = new ArrayList<>();
		private final PaginaVista vista = new PaginaVista();
		/** Whether the sheet of the home one is thinking of is open, over the list. */
		private boolean scheda;
		/** Where the app begins on the screen: the clicks come counted from there. */
		private int left;

		public String id() { return "immobiliare"; }
		public Component name() { return Component.translatable("trapani_mafia.phone.app.homes"); }
		public int color() { return 0xFF8B5E3C; }
		public String glyph() { return "Casa"; }
		public int order() { return 48; }

		@Override
		public void onOpen() {
			request("aggiorna", "");
		}

		@Override
		public boolean click(double x, double y) {
			for (Button b : List.copyOf(buttons)) {
				if (x >= b.x0 && x < b.x1 && y >= b.y0 && y < b.y1) {
					switch (b.action) {
						case "indietro" -> scheda = false;
						default -> {
							scheda = b.action.equals("scheda") || b.action.equals("apri");
							request(b.action, b.key);
						}
					}
					return true;
				}
			}
			return scheda && vista.clicca(x, y, a -> request("pagina", a));
		}

		@Override
		public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
			buttons.clear();
			left = x;
			int start = y;
			RealEstateFeature.Listing l = listing;
			if (scheda && !l.scheda().voci().isEmpty()) {
				y = button(g, font, x, y, 60, Component.translatable("trapani_mafia.home.app.indietro"), "indietro", "", start);
				return vista.disegna(g, font, l.scheda(), x, y + 2, w, left, start) - start;
			}
			if (!l.trattativa().isEmpty()) {
				y = wrap(g, font, Component.translatable("trapani_mafia.home.app.in_corso", l.trattativa()), x, y, w, 0xFF8C5A2B);
				y = button(g, font, x, y, 90, Component.translatable("trapani_mafia.home.app.riapri"), "apri", "compra", start) + 4;
			}
			if (l.eredita()) {
				y = button(g, font, x, y, w, Component.translatable("trapani_mafia.home.app.eredita"), "apri", "eredita", start) + 2;
			}
			it.trapanimafia.client.Talianu.text(g, font, Component.translatable("trapani_mafia.home.app.mine").withStyle(ChatFormatting.BOLD), x, y, 0xFF20242B, false);
			y += 12;
			if (l.mine().isEmpty()) {
				it.trapanimafia.client.Talianu.text(g, font, Component.translatable("trapani_mafia.home.app.nothing"), x, y, 0xFF6B7380, false);
				y += 12;
			}
			for (Entry e : l.mine()) {
				Component what = Component.translatable("trapani_mafia.home.kind." + e.kind());
				y = wrap(g, font, Component.literal(e.label()).withStyle(ChatFormatting.BOLD), x, y, w, 0xFF20242B);
				g.text(font, what, x, y, 0xFF4A5260, false);
				if (e.kind().equals("mutuo")) {
					y = button(g, font, x + w - 44, y - 1, 44, Component.translatable("trapani_mafia.home.app.leave"), "lascia", e.key(), start);
					y = wrap(g, font, Component.translatable("trapani_mafia.home.app.mortgage_left", Money.format(e.dailyCents()),
							Money.format(e.priceCents())), x, y, w, 0xFF8C5A2B);
				} else if (!e.kind().equals("attivita")) {
					y = button(g, font, x + w - 44, y - 1, 44, Component.translatable("trapani_mafia.home.app.leave"), "lascia", e.key(), start);
				} else {
					y += 10;
					it.trapanimafia.client.Talianu.text(g, font, Component.translatable("trapani_mafia.home.app.income", Money.format(e.dailyCents())), x, y, 0xFF2E9E5B, false);
					y += 10;
				}
				if (e.kind().equals("attivita")) {
					y = button(g, font, x, y, w, Component.translatable("trapani_mafia.home.app.bottega"), "apri", "bottega:" + e.key(), start);
				}
				if (List.of("affitto", "proprieta", "mutuo").contains(e.kind())) {
					y = button(g, font, x, y, w, Component.translatable("trapani_mafia.home.app.gestisci"), "apri", "casa:" + e.key(), start);
				}
				g.fill(x, y + 2, x + w, y + 3, 0xFFDDD6C8);
				y += 6;
			}
			y += 4;
			it.trapanimafia.client.Talianu.text(g, font, Component.translatable("trapani_mafia.home.app.offers").withStyle(ChatFormatting.BOLD), x, y, 0xFF20242B, false);
			y += 12;
			if (l.offers().isEmpty()) {
				y = wrap(g, font, Component.translatable("trapani_mafia.home.app.no_offers"), x, y, w, 0xFF6B7380);
			}
			for (Entry e : l.offers()) {
				y = wrap(g, font, Component.literal(e.label()).withStyle(ChatFormatting.BOLD), x, y, w, 0xFF20242B);
				it.trapanimafia.client.Talianu.text(g, font, Component.translatable("trapani_mafia.home.app.offer", e.areaM2(), Money.format(e.dailyCents()),
						Money.format(e.priceCents())), x, y, 0xFF4A5260, false);
				y += 11;
				button(g, font, x, y, 50, Component.translatable("trapani_mafia.home.app.rent"), "affitta", e.key(), start);
				y = button(g, font, x + 54, y, 104, Component.translatable("trapani_mafia.home.app.scheda"), "scheda", e.key(), start);
				g.fill(x, y + 2, x + w, y + 3, 0xFFDDD6C8);
				y += 6;
			}
			y = button(g, font, x, y, w, Component.translatable("trapani_mafia.home.app.agente"), "apri", "agente", start);
			y = button(g, font, x, y, w, Component.translatable("trapani_mafia.home.app.popolare"), "apri", "popolare", start);
			y = button(g, font, x, y, w, Component.translatable("trapani_mafia.home.app.terreni"), "apri", "terre", start);
			y = button(g, font, x, y, w, Component.translatable("trapani_mafia.home.app.impresa"), "apri", "impresa", start);
			return y - start;
		}

		private int button(GuiGraphicsExtractor g, Font font, int x, int y, int w, Component label, String action, String key, int origin) {
			g.fill(x, y, x + w, y + 12, 0xFF3D6B8C);
			g.centeredText(font, label, x + w / 2, y + 2, 0xFFFFFFFF);
			it.trapanimafia.client.Talianu.hover(g, font, label, x, y, w, 12);
			buttons.add(new Button(x - left, y - origin, x - left + w, y - origin + 12, action, key));
			return y + 14;
		}

		/** A wrapped text; with the Sicilian language the Italian shows on hover or under it (IT chip). @return the next y */
		private static int wrap(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int color) {
			return y + it.trapanimafia.client.Talianu.wrap(g, font, text, x, y, w, color, 0xFF6B7380);
		}
	}

	// ------------------------------------------------------------------ autotest

	private static long cashBefore;

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void registerAutotest() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(new PhoneScreen());
			return true;
		});
		steps.add(ClientAutotest.waitTicks(5));
		steps.add(ctx -> {
			if (ctx.mc.gui.screen() instanceof PhoneScreen phone) {
				phone.open(PhoneApps.apps().stream().filter(a -> a.id().equals("immobiliare")).findFirst().orElseThrow());
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.check(!listing.offers().isEmpty(), "homes on offer around the player: " + listing.offers().size());
			ctx.screenshot("30-telefono-immobiliare");
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				EconomyService.earn(p, 500_000, true, "trapani_mafia.ledger.salary", "test");
				cashBefore = EconomyService.wallet(p).total();
			});
			if (!listing.offers().isEmpty()) {
				request("affitta", listing.offers().getFirst().key());
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.check(listing.mine().stream().anyMatch(e -> e.kind().equals("affitto")), "a home is rented from the phone");
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ctx.check(EconomyService.wallet(p).total() < cashBefore, "the first day of rent is paid");
				double before = p.position().distanceTo(net.minecraft.world.phys.Vec3.ZERO);
				s.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "trapani casa");
				ctx.check(p.position().distanceTo(net.minecraft.world.phys.Vec3.ZERO) != before, "/trapani casa takes the player home");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.screenshot("31-davanti-a-casa");
			// give the rented home back and buy one with a mortgage
			listing.mine().stream().filter(e -> e.kind().equals("affitto")).findFirst().ifPresent(e -> request("lascia", e.key()));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			if (!listing.offers().isEmpty()) {
				request("scheda", listing.offers().getFirst().key());
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.check(listing.scheda().voci().size() > 8, "the sheet of a home for sale: " + listing.scheda().voci().size() + " lines");
			request("pagina", "compra:offri:100");
			Entry first = listing.offers().isEmpty() ? null : listing.offers().getFirst();
			// the days of the notary are not waited for here: the deed is written down as the notary does
			ctx.onServer(s -> {
				if (first != null) {
					ServerPlayer p = player(s);
					it.trapanimafia.realestate.RealEstateService.compra(p, first.key(), first.label(), p.getBlockX(), p.getBlockZ(), first.priceCents(), it.trapanimafia.realestate.Mortgage.of(first.priceCents()));
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			request("pagina", "compra:lascia");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			var mortgage = listing.mine().stream().filter(e -> e.kind().equals("mutuo")).findFirst().orElse(null);
			ctx.check(mortgage != null && mortgage.priceCents() > 0 && mortgage.dailyCents() > 0,
					"a home bought with a mortgage: " + (mortgage == null ? "none" : "instalment " + Money.format(mortgage.dailyCents())
							+ ", debt " + Money.format(mortgage.priceCents())));
			ctx.mc.gui.setScreen(null);
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
