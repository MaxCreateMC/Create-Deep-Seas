package com.maxenonyme.highseas.harpoon;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.content.processing.burner.ScrollTransformedInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.simulated_team.simulated.index.SimSpriteShifts;
import org.joml.Quaternionf;

import java.util.function.Consumer;

public class HarpoonLauncherVisual extends SingleAxisRotatingVisual<HarpoonLauncherBlockEntity>
        implements SimpleDynamicVisual {

    private final Quaternionf orientation;
    private final TransformedInstance gear;
    private final ScrollTransformedInstance coil;
    private float shownSpool = Float.NaN;

    public HarpoonLauncherVisual(VisualizationContext context, HarpoonLauncherBlockEntity launcher,
            float partialTick) {
        super(context, launcher, partialTick, Models.partial(AllPartialModels.SHAFT));
        orientation = HarpoonLauncherBlock.orientation(blockState);

        gear = instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(HarpoonClient.GEAR))
                .createInstance();
        coil = instancerProvider()
                .instancer(AllInstanceTypes.SCROLLING_TRANSFORMED, Models.partial(HarpoonClient.ROPE_COIL))
                .createInstance();
        coil.setSpriteShift(SimSpriteShifts.ROPE_WINCH_COIL);
        coil.setIdentityTransform()
                .translate(getVisualPosition())
                .center()
                .rotate(orientation)
                .uncenter();

        animate(partialTick);
        updateLight(partialTick);
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        animate(context.partialTick());
    }

    private void animate(float partialTick) {
        float spool = blockEntity.spool(partialTick);
        if (spool == shownSpool)
            return;

        shownSpool = spool;
        gear.setIdentityTransform()
                .translate(getVisualPosition())
                .center()
                .rotate(orientation)
                .rotateY(spool * HarpoonLauncherRenderer.GEAR_TURN)
                .uncenter()
                .setChanged();

        coil.offsetV = spool * HarpoonLauncherRenderer.COIL_SCROLL;
        coil.setChanged();
    }

    @Override
    public void updateLight(float partialTick) {
        super.updateLight(partialTick);
        relight(gear, coil);
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        super.collectCrumblingInstances(consumer);
        consumer.accept(gear);
        consumer.accept(coil);
    }

    @Override
    protected void _delete() {
        super._delete();
        gear.delete();
        coil.delete();
    }
}
