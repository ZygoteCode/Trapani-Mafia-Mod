// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class SpazzatriceModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "spazzatricemodel"), "main");
	private final ModelPart body;
	private final ModelPart lampeggiante;
	private final ModelPart wheel_l0;
	private final ModelPart wheel_r0;
	private final ModelPart wheel_l1;
	private final ModelPart wheel_r1;
	private final ModelPart spazzola_dx;
	private final ModelPart spazzola_sx;
	private final ModelPart getti;

	public SpazzatriceModel(ModelPart root) {
		this.body = root.getChild("body");
		this.lampeggiante = this.body.getChild("lampeggiante");
		this.wheel_l0 = this.body.getChild("wheel_l0");
		this.wheel_r0 = this.body.getChild("wheel_r0");
		this.wheel_l1 = this.body.getChild("wheel_l1");
		this.wheel_r1 = this.body.getChild("wheel_r1");
		this.spazzola_dx = this.body.getChild("spazzola_dx");
		this.spazzola_sx = this.body.getChild("spazzola_sx");
		this.getti = this.body.getChild("getti");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -24.0F, -22.0F, 20.0F, 18.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(0, 32).addBox(-10.5F, -25.0F, -22.5F, 21.0F, 1.0F, 15.0F, new CubeDeformation(0.0F))
		.texOffs(0, 48).addBox(-10.0F, -7.0F, -24.0F, 20.0F, 4.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(144, 48).addBox(-11.0F, -24.0F, -8.0F, 22.0F, 17.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 104).addBox(-9.0F, -28.0F, -6.0F, 18.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(0, 138).addBox(-6.0F, -4.0F, -20.0F, 12.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 146).addBox(-2.0F, -26.0F, -18.0F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition lampeggiante = body.addOrReplaceChild("lampeggiante", CubeListBuilder.create().texOffs(0, 150).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -27.0F, -16.5F));

		PartDefinition wheel_l0 = body.addOrReplaceChild("wheel_l0", CubeListBuilder.create().texOffs(72, 32).addBox(-1.5F, -4.0F, -4.0F, 3.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(94, 32).addBox(-1.5F, -2.0F, -4.0F, 3.0F, 4.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(116, 32).addBox(-1.5F, -3.0F, -3.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(134, 32).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(10.5F, -4.0F, -14.0F));

		PartDefinition wheel_r0 = body.addOrReplaceChild("wheel_r0", CubeListBuilder.create().texOffs(148, 32).addBox(-1.5F, -4.0F, -4.0F, 3.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(170, 32).addBox(-1.5F, -2.0F, -4.0F, 3.0F, 4.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(192, 32).addBox(-1.5F, -3.0F, -3.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(210, 32).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-10.5F, -4.0F, -14.0F));

		PartDefinition wheel_l1 = body.addOrReplaceChild("wheel_l1", CubeListBuilder.create().texOffs(224, 32).addBox(-1.5F, -4.0F, -4.0F, 3.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(246, 32).addBox(-1.5F, -2.0F, -4.0F, 3.0F, 4.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(268, 32).addBox(-1.5F, -3.0F, -3.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(286, 32).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(10.5F, -4.0F, 18.0F));

		PartDefinition wheel_r1 = body.addOrReplaceChild("wheel_r1", CubeListBuilder.create().texOffs(300, 32).addBox(-1.5F, -4.0F, -4.0F, 3.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(322, 32).addBox(-1.5F, -2.0F, -4.0F, 3.0F, 4.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(344, 32).addBox(-1.5F, -3.0F, -3.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(362, 32).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-10.5F, -4.0F, 18.0F));

		PartDefinition spazzola_dx = body.addOrReplaceChild("spazzola_dx", CubeListBuilder.create().texOffs(0, 155).addBox(-4.0F, -1.0F, -4.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(14, 146).addBox(-5.0F, -0.5F, -0.5F, 10.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-9.0F, -1.0F, -24.0F));

		PartDefinition spazzola_sx = body.addOrReplaceChild("spazzola_sx", CubeListBuilder.create().texOffs(32, 155).addBox(-4.0F, -1.0F, -4.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(36, 146).addBox(-5.0F, -0.5F, -0.5F, 10.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(9.0F, -1.0F, -24.0F));

		PartDefinition getti = body.addOrReplaceChild("getti", CubeListBuilder.create().texOffs(58, 146).addBox(-7.0F, 0.0F, -2.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(66, 146).addBox(5.0F, 0.0F, -2.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -2.0F, -25.0F));

		return LayerDefinition.create(meshdefinition, 512, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}