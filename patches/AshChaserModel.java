package kr.lastclass.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;

/**
 * Dedicated asymmetric ash-wraith geometry:
 * elongated torso, hooked muzzle, split crown, spine spurs and oversized claws.
 */
public final class AshChaserModel extends EntityModel<SpecterRenderState> {
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart spine;

    public AshChaserModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
        this.spine = root.getChild("spine");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-4, -8, -4, 8, 8, 8)
                        .texOffs(0, 32).addBox(-2, -2, -7, 4, 3, 4)
                        .texOffs(24, 40).addBox(-1, -1, -9, 2, 2, 3),
                PartPose.offset(0, -1, 0));
        head.addOrReplaceChild("left_crown",
                CubeListBuilder.create().texOffs(32, 32)
                        .addBox(-1, -7, -1, 2, 8, 2)
                        .addBox(-3, -8, -1, 3, 2, 2)
                        .addBox(0, -5, -1, 3, 2, 2),
                PartPose.offset(3, -2, 0));
        head.addOrReplaceChild("right_crown",
                CubeListBuilder.create().texOffs(42, 32)
                        .addBox(-1, -6, -1, 2, 7, 2)
                        .addBox(-2, -7, -1, 3, 2, 2),
                PartPose.offset(-3, -2, 0));

        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-4, -1, -2, 8, 16, 4)
                        .texOffs(14, 40).addBox(-3, 3, -3, 6, 9, 1)
                        .texOffs(14, 50).addBox(-2, 5, -4, 4, 5, 1),
                PartPose.offset(0, 1, 0));
        body.addOrReplaceChild("hanging_ribs",
                CubeListBuilder.create().texOffs(48, 40)
                        .addBox(-3, 0, -1, 2, 7, 2)
                        .addBox(1, 1, -1, 2, 8, 2)
                        .addBox(-1, 4, -2, 2, 6, 2),
                PartPose.offset(0, 7, 0));

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(24, 16)
                        .addBox(-1, -2, -2, 4, 15, 4)
                        .texOffs(36, 40).addBox(-2, 11, -3, 2, 7, 2)
                        .addBox(1, 11, -3, 2, 8, 2)
                        .addBox(0, 16, -2, 2, 5, 2),
                PartPose.offset(5, 2, 0));
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(24, 16)
                        .addBox(-3, -2, -2, 4, 17, 4)
                        .texOffs(46, 40).addBox(-4, 12, -3, 2, 8, 2)
                        .addBox(-2, 15, -3, 2, 7, 2)
                        .addBox(-1, 12, -2, 2, 9, 2),
                PartPose.offset(-5, 2, 0));
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(40, 16)
                        .addBox(-2, 0, -2, 4, 14, 4)
                        .texOffs(56, 40).addBox(-2, 11, -3, 4, 4, 5),
                PartPose.offset(2, 15, 0));
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(40, 16)
                        .addBox(-2, 0, -2, 4, 13, 4)
                        .texOffs(56, 49).addBox(-2, 10, -3, 4, 4, 5),
                PartPose.offset(-2, 15, 0));

        root.addOrReplaceChild("spine",
                CubeListBuilder.create().texOffs(0, 40)
                        .addBox(-1, -3, 1, 2, 21, 2)
                        .addBox(-3, 0, 2, 2, 3, 3)
                        .addBox(1, 4, 2, 3, 3, 3)
                        .addBox(-3, 9, 2, 2, 4, 3)
                        .addBox(1, 14, 2, 3, 3, 3),
                PartPose.offset(0, 0, 0));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(SpecterRenderState state) {
        super.setupAnim(state);
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        float walk = state.walkAnimationPos;
        float speed = state.walkAnimationSpeed;
        this.leftLeg.xRot = Mth.cos(walk * 0.62F) * 1.05F * speed;
        this.rightLeg.xRot = Mth.cos(walk * 0.62F + Mth.PI) * 1.05F * speed;
        this.leftArm.xRot = Mth.cos(walk * 0.52F + Mth.PI) * 0.62F * speed - 0.38F;
        this.rightArm.xRot = Mth.cos(walk * 0.52F) * 0.78F * speed - 0.52F;
        this.body.yRot = Mth.sin(walk * 0.14F) * 0.08F;
        this.spine.yRot = Mth.sin(walk * 0.12F) * 0.06F;
    }
}
