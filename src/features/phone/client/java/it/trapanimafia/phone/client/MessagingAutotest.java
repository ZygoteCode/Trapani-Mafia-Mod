package it.trapanimafia.phone.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneFeature;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.ArrayList;
import java.util.List;

/** Autotest of the messages between players: phone book, sending (to oneself, the only player), refusal when too fast. */
final class MessagingAutotest {
	private static final String TEXT = "Ciao, ci vediamo stasera al Corso?";

	private MessagingAutotest() {
	}

	private static String self(ClientAutotest.Context ctx) {
		return ctx.mc.player == null ? "" : ctx.mc.player.getUUID().toString();
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			PhoneClient.requestDirectory();
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			String me = self(ctx);
			ctx.check(PhoneClient.directory().stream().anyMatch(e -> e.id().equals(me) && !e.number().isEmpty()),
					"the phone book lists the players online with their numbers: " + PhoneClient.directory().size());
			ClientPlayNetworking.send(new PhoneFeature.Send(me, TEXT));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.check("sent".equals(PhoneClient.lastOutcome()), "the message is delivered: " + PhoneClient.lastOutcome());
			PhoneData d = ctx.mc.player.getAttached(PhoneFeature.PHONE);
			String key = "player:" + self(ctx);
			ctx.check(d != null && d.messages().stream().anyMatch(m -> m.text().equals(TEXT) && m.senderKey().equals(key)),
					"the message arrives in the phone, in the thread of the sender");
			// two messages in a row: the second one is refused (no spam)
			ClientPlayNetworking.send(new PhoneFeature.Send(self(ctx), "uno"));
			ClientPlayNetworking.send(new PhoneFeature.Send(self(ctx), "due"));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.check("trapani_mafia.phone.sms.slow_down".equals(PhoneClient.lastOutcome()),
					"messages sent too fast are refused: " + PhoneClient.lastOutcome());
			PhoneScreen phone = new PhoneScreen();
			ctx.mc.gui.setScreen(phone);
			phone.open(PhoneApps.apps().stream().filter(a -> a.id().equals("messaggi")).findFirst().orElseThrow());
			ctx.mc.gui.setScreen(new ComposeScreen(phone, self(ctx), ctx.mc.player.getName().getString()));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(15));
		steps.add(ctx -> {
			ctx.screenshot("41-telefono-scrivi-a-un-giocatore");
			ctx.check(ctx.mc.gui.screen() instanceof ComposeScreen, "the screen to write a message opens from the Messages app");
			// a call to a contact (the citizen met in the dialogue test)
			PhoneData d = ctx.mc.player.getAttached(PhoneFeature.PHONE);
			if (d == null || d.contacts().isEmpty()) {
				ctx.log("no contact to call yet");
				ctx.mc.gui.setScreen(null);
				return true;
			}
			PhoneScreen phone = new PhoneScreen();
			ctx.mc.gui.setScreen(phone);
			BuiltinApps.Contacts.call(d.contacts().getFirst());
			return true;
		});
		steps.add(ClientAutotest.waitTicks(45));
		steps.add(ctx -> {
			if (ctx.mc.gui.screen() instanceof CallScreen call) {
				PhoneFeature.CallView v = call.answer();
				ctx.check(v != null, "the call gets through: " + (v == null ? "no reply" : v.outcome()));
				if (v != null && "answered".equals(v.outcome())) {
					ctx.check(!v.line().isEmpty() && !v.italian().isEmpty(), "the contact answers in Sicilian with a subtitle: «" + v.line() + "»");
				}
				ctx.screenshot("42-telefonata");
			}
			ctx.mc.gui.setScreen(null);
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
