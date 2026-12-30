package emu.grasscutter.game.home.farm;

import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.Scene;
import java.util.function.Consumer;

/** A seedling or something to pick on a field of the Serenitea Pot. */
final class EntityHomeCrop extends EntityGadget {
    private final Consumer<EntityHomeCrop> onPicked;

    EntityHomeCrop(Scene scene, int gadgetId, Position pos, Position rot, Consumer<EntityHomeCrop> onPicked) {
        super(scene, gadgetId, pos, rot);
        this.onPicked = onPicked;
    }

    @Override
    public void onDeath(int killerId) {
        super.onDeath(killerId);
        this.onPicked.accept(this);
    }
}
