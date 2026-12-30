package emu.grasscutter.game.entity.gadget;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.*;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.inventory.ItemType;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.net.proto.*;
import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.data.ScriptArgs;
import emu.grasscutter.server.packet.send.PacketGadgetInteractRsp;

public class GadgetObject extends GadgetContent implements CreditsOwnInteraction {
    private int itemId;
    private boolean harvested;

    public GadgetObject(EntityGadget gadget) {
        super(gadget);
        GatherData gatherData = GameData.getGatherDataMap().get(gadget.getPointType());
        if (gatherData != null) {
            this.itemId = gatherData.getItemId();
        }
    }

    @Override
    public synchronized boolean onInteract(Player player, GadgetInteractReqOuterClass.GadgetInteractReq req) {
        // This is a workaround until a proper gadget interaction system can be put in place.
        ItemData itemData = GameData.getItemDataMap().get(this.itemId);
        if (this.itemId <= 0) {
            // Gates and mechanisms have no gather data, so they used to return here silently: no
            // packet to the client, no script event, and the group script never ran. Give the
            // Shrine of Depths gates a chance before falling through.
            var gate = TempleShrineHelper.interact(getGadget(), player);
            // Native Lua owns removal; only a newly paid opening is a successful shrine
            // interaction. Unrecognized non-gather mechanisms retain their legacy credit.
            if (gate == TempleShrineHelper.GateInteraction.OPENED
                    || gate == TempleShrineHelper.GateInteraction.NOT_HANDLED) {
                player.onGadgetInteracted(getGadget().getGadgetId());
            }
            return false;
        }

        // A mapped gather must remain available until inventory accepts its real item.
        if (harvested || itemData == null || itemData.getItemType() == null
                || itemData.getItemType() == ItemType.ITEM_NONE) {
            player.sendPacket(new PacketGadgetInteractRsp());
            return false;
        }
        GameItem item = new GameItem(itemData, 1);
        if (!player.getInventory().addItem(item, ActionReason.Gather)) {
            player.sendPacket(new PacketGadgetInteractRsp());
            return false;
        }
        harvested = true;

        var ScriptArgs =
                new ScriptArgs(
                        getGadget().getGroupId(),
                        EventType.EVENT_GATHER,
                        getGadget().getConfigId());
        if (getGadget().getMetaGadget() != null) {
            ScriptArgs.setEventSource(getGadget().getMetaGadget().config_id);
        }
        getGadget().getScene().getScriptManager().callEvent(ScriptArgs);

        getGadget()
                .getScene()
                .broadcastPacket(
                        new PacketGadgetInteractRsp(
                                getGadget(),
                                InteractTypeOuterClass.InteractType.InteractType_INTERACT_GATHER));
        player.onGadgetInteracted(getGadget().getGadgetId());
        return true;
    }

    @Override
    public void onBuildProto(SceneGadgetInfoOuterClass.SceneGadgetInfo.Builder gadgetInfo) {}
}
