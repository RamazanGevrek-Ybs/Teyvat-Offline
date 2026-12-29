package emu.grasscutter.game.props.ItemUseAction;

import emu.grasscutter.game.props.ItemUseOp;

/** Unlocks a pose for the camera. */
public class ItemUseUnlockPhotographPose extends ItemUseInt {
    public ItemUseUnlockPhotographPose(String[] useParam) {
        super(useParam);
    }

    @Override
    public ItemUseOp getItemUseOp() {
        return ItemUseOp.ITEM_USE_UNLOCK_PHOTOGRAPH_POSE;
    }

    @Override
    public boolean useItem(UseItemParams params) {
        return params.player.addPhotographPose(this.i);
    }
}
