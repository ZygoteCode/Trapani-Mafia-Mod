// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class FurgoneTraslochiModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "furgonetraslochimodel"), "main");
	private final ModelPart body;
	private final ModelPart parabrezza;
	private final ModelPart wheel_fl;
	private final ModelPart wheel_fr;
	private final ModelPart wheel_rl;
	private final ModelPart wheel_rr;
	private final ModelPart porta_dx;
	private final ModelPart porta_sx;

	public FurgoneTraslochiModel(ModelPart root) {
		this.body = root.getChild("body");
		this.parabrezza = this.body.getChild("parabrezza");
		this.wheel_fl = this.body.getChild("wheel_fl");
		this.wheel_fr = this.body.getChild("wheel_fr");
		this.wheel_rl = this.body.getChild("wheel_rl");
		this.wheel_rr = this.body.getChild("wheel_rr");
		this.porta_dx = this.body.getChild("porta_dx");
		this.porta_sx = this.body.getChild("porta_sx");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16.0F, -17.0F, -54.0F, 32.0F, 11.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(0, 18).addBox(-16.0F, -17.0F, -47.0F, 32.0F, 11.0F, 21.0F, new CubeDeformation(0.0F))
		.texOffs(106, 18).addBox(-16.0F, -31.0F, -43.0F, 32.0F, 14.0F, 17.0F, new CubeDeformation(0.0F))
		.texOffs(0, 50).addBox(-18.5F, -23.0F, -45.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(6, 50).addBox(16.5F, -23.0F, -45.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 55).addBox(-17.0F, -42.0F, -26.0F, 34.0F, 36.0F, 72.0F, new CubeDeformation(0.0F))
		.texOffs(0, 163).addBox(-17.0F, -7.0F, -55.0F, 34.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(72, 163).addBox(-16.0F, -6.0F, 46.0F, 32.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-5.0F, -6.0F, -55.1F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(20, 169).addBox(-5.0F, -5.6F, 49.1F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 171).addBox(-17.0F, -16.0F, 46.0F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 171).addBox(15.0F, -16.0F, 46.0F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition parabrezza = body.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(78, 0).addBox(-15.0F, -14.0F, -0.5F, 30.0F, 14.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(-16.0F, -14.0F, -0.5F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(15.0F, -14.0F, -0.5F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -17.0F, -47.0F, -0.2793F, 0.0F, 0.0F));

		PartDefinition wheel_fl = body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 179).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(150, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(178, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(202, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.5F, -5.0F, -40.0F));

		PartDefinition wheel_fr = body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(28, 179).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(218, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(56, 179).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(80, 179).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.5F, -5.0F, -40.0F));

		PartDefinition wheel_rl = body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(96, 179).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(126, 179).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(156, 179).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(182, 179).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.0F, -5.0F, 32.0F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(200, 179).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(0, 199).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(230, 179).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(30, 199).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.0F, -5.0F, 32.0F));

		PartDefinition porta_dx = body.addOrReplaceChild("porta_dx", CubeListBuilder.create().texOffs(0, 213).addBox(0.0F, -32.0F, -0.5F, 15.0F, 32.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-15.0F, -8.0F, 46.5F));

		PartDefinition porta_sx = body.addOrReplaceChild("porta_sx", CubeListBuilder.create().texOffs(32, 213).addBox(-15.0F, -32.0F, -0.5F, 15.0F, 32.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(15.0F, -8.0F, 46.5F));

		return LayerDefinition.create(meshdefinition, 256, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}