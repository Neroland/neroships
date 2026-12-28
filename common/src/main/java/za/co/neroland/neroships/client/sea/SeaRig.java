package za.co.neroland.neroships.client.sea;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.model.geom.ModelPart;

/** A baked model whose parts are found by name. {@link #pose} moves them, starting from their rest pose. */
abstract class SeaRig {

    final ModelPart root;
    final Map<String, ModelPart> parts = new HashMap<>();

    /** {@code names}: every part followed by its parent, as {@link SeaModels} lists them. */
    SeaRig(ModelPart root, String[] names) {
        this.root = root;
        parts.put("", root);
        for (int i = 0; i < names.length; i += 2) {
            parts.put(names[i], parts.get(names[i + 1]).getChild(names[i]));
        }
    }

    abstract void pose(SeaPose pose);

    final ModelPart part(String name) {
        ModelPart part = parts.get(name);
        if (part == null) {
            throw new IllegalArgumentException("No part " + name);
        }
        return part;
    }

    /** Turns a part on from where it is, in radians. */
    static void turn(ModelPart part, double x, double y, double z) {
        part.xRot += (float) x;
        part.yRot += (float) y;
        part.zRot += (float) z;
    }
}
