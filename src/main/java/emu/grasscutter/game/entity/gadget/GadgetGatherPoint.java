package emu.grasscutter.game.entity.gadget;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GatherData;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.game.world.OpenWorldSpawnHelper;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import emu.grasscutter.net.proto.GatherGadgetInfoOuterClass.GatherGadgetInfo;
import emu.grasscutter.net.proto.SceneGadgetInfoOuterClass.SceneGadgetInfo;
import emu.grasscutter.server.packet.send.PacketGadgetInteractRsp;

/** Spawner for the gather objects */
public final class GadgetGatherPoint extends GadgetContent implements CreditsOwnInteraction {
    private final GatherData gatherData;
    private final EntityGadget gatherObjectChild;
    private boolean harvested;

    public GadgetGatherPoint(EntityGadget gadget) {
        super(gadget);

        this.gatherData = GameData.getGatherDataMap().get(gadget.getPointType());

        // A partial resource pack must not abort a whole scene group or offer phantom loot.
        if (gatherData == null || gatherData.getGadgetId() <= 0
                || gatherData.getItemId() <= 0
                || GameData.getGadgetDataMap().get(gatherData.getGadgetId()) == null
                || GameData.getItemDataMap().get(gatherData.getItemId()) == null) {
            gatherObjectChild = null;
            gadget.setInteractEnabled(false);
            Grasscutter.getLogger().warn(
                    "GatherPoint unavailable: gadgetId={} configId={} pointType={}",
                    gadget.getGadgetId(), gadget.getConfigId(), gadget.getPointType());
            return;
        }

        var scene = gadget.getScene();
        gatherObjectChild = new EntityGadget(scene, gatherData.getGadgetId(), gadget.getBornPos());

        gatherObjectChild.setBlockId(gadget.getBlockId());
        gatherObjectChild.setConfigId(gadget.getConfigId());
        gatherObjectChild.setGroupId(gadget.getGroupId());
        gatherObjectChild.getRotation().set(gadget.getRotation());
        gatherObjectChild.setState(gadget.getState());
        gatherObjectChild.setPointType(gadget.getPointType());
        gatherObjectChild.setMetaGadget(gadget.getMetaGadget());
        gatherObjectChild.buildContent();

        gadget.getChildren().add(gatherObjectChild);
        scene.addEntity(gatherObjectChild);
    }

    public int getItemId() {
        return this.gatherData == null ? 0 : this.gatherData.getItemId();
    }

    public boolean isForbidGuest() {
        return this.gatherData == null || this.gatherData.isForbidGuest();
    }

    @Override
    public synchronized boolean onInteract(Player player, GadgetInteractReq req) {
        if (harvested || gatherObjectChild == null) return false;
        var itemData = GameData.getItemDataMap().get(getItemId());
        if (itemData == null) return false;
        if (isForbidGuest() && getGadget().getScene().getHost() != player) {
            player.sendPacket(new PacketGadgetInteractRsp());
            return false;
        }
        GameItem item = new GameItem(itemData, 1);

        if (!player.getInventory().addItem(item, ActionReason.Gather)) {
            player.sendPacket(new PacketGadgetInteractRsp());
            return false;
        }

        harvested = true;
        // The parent also advertises and awards the gather item. Use the same world-owner,
        // group/config and item cooldown ledger as a successful child-object pickup.
        OpenWorldSpawnHelper.onGathered(getGadget(), getItemId());
        emu.grasscutter.game.guild.NaturalGuildMissions.gathered(player, getGadget());
        player.onGadgetInteracted(getGadget().getGadgetId());
        return true;
    }

    public void onBuildProto(SceneGadgetInfo.Builder gadgetInfo) {
        if (gatherObjectChild == null || GameData.getItemDataMap().get(getItemId()) == null) return;
        // todo does official use this for the spawners?
        GatherGadgetInfo gatherGadgetInfo =
                GatherGadgetInfo.newBuilder()
                        .setItemId(this.getItemId())
                        .setIsForbidGuest(this.isForbidGuest())
                        .build();

        gadgetInfo.setGatherGadget(gatherGadgetInfo);
    }
}
