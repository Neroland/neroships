package za.co.neroland.neroships.client.sea;

import za.co.neroland.neroships.entity.Corsair;
import za.co.neroland.neroships.entity.Tidewyrm;

/**
 * What a corsair or a sea monster looks like this frame. The renderer reads it off the entity; the {@code *Rig}
 * classes move the model's parts by it, which can be after the entity has moved on.
 */
final class SeaPose {

    double age;
    double walkPos;
    double walkSpeed;
    /** Radians, against the body. */
    double headYaw;
    double headPitch;
    /** How far through a blow, 0 to 1; 0 when it strikes none. */
    double attack;
    /** How far through dying, 0 to 1. */
    double death;
    boolean inWater;
    /** After somebody: weapon up, or fins back. */
    boolean roused;

    Corsair.Role role = Corsair.Role.DECKHAND;

    Tidewyrm.Act wyrm = Tidewyrm.Act.CIRCLE;
    double actTicks;
    /** Which way a wyrm's head looks, in the world's axes. */
    double[] look = {0, 0, -1};
    /** An arm's joints from its foot, or a wyrm's middles from its head: blocks from the entity's feet, world axes. */
    double[][] line = {};
    /** The way an arm's suckers face when it stands straight. */
    double[] towards = {0, 0, -1};
}
