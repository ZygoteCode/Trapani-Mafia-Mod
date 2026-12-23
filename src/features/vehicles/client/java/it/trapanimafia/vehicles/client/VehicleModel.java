package it.trapanimafia.vehicles.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * A vehicle whose wheels turn with the distance travelled. Its windows are of glass that lets one see who and what is inside; from a seat, in first person, one sees the dashboard
 * and the pillars, and looks out without the reflections.
 */
public final class VehicleModel extends EntityModel<VehicleRenderState> {
	private final ModelPart body;
	private final List<ModelPart> wheels = new ArrayList<>();
	private final ModelPart driver, glass, taxiSign, vendor, load, umbrella, school, instructor, trailer, right, left;
	private static final String[] GOODS = {"carico_uva", "carico_olive", "carico_fieno"};

	public VehicleModel(ModelPart root, String[] wheelNames) {
		super(root, RenderTypes::entityTranslucent);
		body = root.getChild("body");
		for (String name : wheelNames) {
			wheels.add(body.getChild(name));
		}
		driver = part("driver");
		glass = part("vetri");
		taxiSign = part("taxi_sign");
		vendor = part("venditore");
		load = part("load");
		umbrella = part("ombrellone");
		school = part("scuola");
		instructor = part("istruttore");
		trailer = part("rimorchio");
		right = part("lampo_destro");
		left = part("lampo_sinistro");
	}

	private ModelPart part(String name) {
		return body.hasChild(name) ? body.getChild(name) : null;
	}

	private static void show(ModelPart part, boolean shown) {
		if (part != null) {
			part.visible = shown;
		}
	}

	@Override
	public void setupAnim(VehicleRenderState state) {
		super.setupAnim(state);
		show(driver, state.cityDriver && !state.seller);
		show(glass, !state.occupantView);
		show(taxiSign, state.taxi && !state.school);
		show(school, state.school);
		show(instructor, state.school);
		show(vendor, state.seller && state.cityDriver);
		show(load, state.seller);
		show(umbrella, state.seller && !state.cityDriver);
		// the blue lights: two short flashes on one side, then two on the other
		float beat = state.beat % 16;
		show(right, state.siren && (beat < 2.4f || beat >= 4 && beat < 6.4f));
		show(left, state.siren && (beat >= 8 && beat < 10.4f || beat >= 12 && beat < 14.4f));
		float spin = state.walkAnimationPos * 1.8f;
		if (trailer != null) {
			trailer.yRot = (float) Math.toRadians(state.trailer);
			for (int k = 0; k < GOODS.length; k++) {
				trailer.getChild(GOODS[k]).visible = state.goods == k + 1;
			}
			trailer.getChild("rimorchio_ruota_s").xRot = spin;
			trailer.getChild("rimorchio_ruota_d").xRot = spin;
			spin *= 0.8f; // its wheels are bigger
		}
		for (ModelPart w : wheels) {
			w.xRot = spin;
		}
	}
}
