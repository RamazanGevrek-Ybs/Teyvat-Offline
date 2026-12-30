package emu.grasscutter.game.home.farm;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.common.ItemParamData;
import emu.grasscutter.data.excels.HomeWorldPlantData;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.home.HomeBlockItem;
import emu.grasscutter.game.home.HomeScene;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.net.proto.HomeBlockFieldDataOuterClass.HomeBlockFieldData;
import emu.grasscutter.net.proto.HomePlantFieldDataOuterClass.HomePlantFieldData;
import emu.grasscutter.net.proto.HomePlantFieldStatusOuterClass.HomePlantFieldStatus;
import emu.grasscutter.net.proto.HomePlantSubFieldDataOuterClass.HomePlantSubFieldData;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.VisionTypeOuterClass.VisionType;
import emu.grasscutter.server.packet.send.PacketHomePlantFieldNotify;
import emu.grasscutter.server.packet.send.PacketHomePlantInfoNotify;
import emu.grasscutter.utils.Utils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gardening in one realm of the Serenitea Pot: sowing, growing, picking and clearing. */
public final class HomeFarm {
    private final HomeScene scene;
    private final Map<HomeCrop, Shown> shown = new HashMap<>();
    private boolean editing;

    private record Shown(HomePlantFieldStatus status, List<GameEntity> entities) {}

    public HomeFarm(HomeScene scene) {
        this.scene = scene;
    }

    private List<HomeCrop> crops() {
        return scene.getHome().getCrops();
    }

    private HomeCrop cropAt(int fieldGuid, int index) {
        return crops().stream()
                .filter(crop -> crop.isAt(scene.getId(), fieldGuid, index))
                .findFirst()
                .orElse(null);
    }

    private List<HomeBlockFieldData> fields() {
        return scene.getSceneItem().getBlockItems().values().stream()
                .map(HomeBlockItem::getFields)
                .flatMap(List::stream)
                .toList();
    }

    private HomeBlockFieldData field(int guid) {
        return fields().stream().filter(field -> field.getGuid() == guid).findFirst().orElse(null);
    }

    /** Sows the seeds one after the other, starting with the given place of the field. */
    public synchronized int sow(Player player, int fieldGuid, int index, List<Integer> seeds) {
        var field = field(fieldGuid);
        if (field == null || seeds.isEmpty())
            return Retcode.RET_HOME_PLANT_FIELD_PARAM_ERROR_VALUE;
        for (int i = 0; i < seeds.size(); i++) {
            int check = checkSeed(field, index + i, seeds.get(i));
            if (check != Retcode.RET_SUCC_VALUE) return check;
        }
        int now = Utils.getCurrentSeconds();
        var payment = new ArrayList<ItemParamData>();
        var planting = new ArrayList<HomeCrop>();
        for (int i = 0; i < seeds.size(); i++) {
            int seed = seeds.get(i);
            payment.add(new ItemParamData(seed, 1));
            planting.add(
                    new HomeCrop(
                            scene.getId(),
                            fieldGuid,
                            index + i,
                            seed,
                            drawHarvest(GameData.getHomeWorldPlantDataMap().get(seed)),
                            now));
        }
        // The response represents the entire request, not a prefix. Quote the complete
        // seed cost (including duplicates) before consuming any or changing the field.
        if (!player.getInventory().payItems(payment)) {
            return Retcode.RET_ITEM_COUNT_NOT_ENOUGH_VALUE;
        }
        crops().addAll(planting);
        finishChange(fieldGuid);
        return Retcode.RET_SUCC_VALUE;
    }

    private int checkSeed(HomeBlockFieldData field, int index, int seedId) {
        var fieldData = GameData.getHomeWorldFarmFieldDataMap().get(field.getFurnitureId());
        var plant = GameData.getHomeWorldPlantDataMap().get(seedId);
        if (fieldData == null || plant == null || plant.getHarvests().isEmpty())
            return Retcode.RET_HOME_PLANT_FIELD_PARAM_ERROR_VALUE;
        if (plant.getFieldID() != field.getFurnitureId())
            return Retcode.RET_HOME_PLANT_FIELD_TYPE_ERROR_VALUE;
        if (index < 0 || index >= fieldData.getFieldSlotNum()
                || index >= field.getSubFieldListCount())
            return Retcode.RET_HOME_PLANT_SUB_FIELD_NUM_NOT_ENOUGH_VALUE;
        return cropAt(field.getGuid(), index) == null
                ? Retcode.RET_SUCC_VALUE
                : Retcode.RET_HOME_PLANT_FIELD_NOT_EMPTY_VALUE;
    }

    static int drawHarvest(HomeWorldPlantData plant) {
        var harvests = plant.getHarvests();
        int total = harvests.stream().mapToInt(HomeWorldPlantData.Harvest::getWeight).sum();
        int roll = total <= 0 ? 0 : Utils.randomRange(1, total);
        for (var harvest : harvests) {
            roll -= harvest.getWeight();
            if (roll <= 0) return harvest.getHomeGatherID();
        }
        return harvests.get(0).getHomeGatherID();
    }

    /** Clears one place of a field. The seed is lost. */
    public synchronized int weed(int fieldGuid, int index) {
        var crop = cropAt(fieldGuid, index);
        if (crop == null) return Retcode.RET_HOME_PLANT_FIELD_EMPTY_VALUE;
        crops().remove(crop);
        hide(crop);
        finishChange(fieldGuid);
        return Retcode.RET_SUCC_VALUE;
    }

    private void finishChange(int fieldGuid) {
        refresh();
        scene.getHome().save();
        notifyField(fieldGuid);
    }

    private void onPicked(HomeCrop crop, int point, EntityHomeCrop source) {
        synchronized (this) {
            var state = shown.get(crop);
            if (state == null
                    || state.entities().stream().noneMatch(entity -> entity == source)
                    || !crop.recordPicked(point)) return;
            if (state.entities().stream()
                    .anyMatch(e -> e instanceof EntityHomeCrop && !e.isDead())) {
                // A partially harvested bundle survives editing, realm exit and reload.
                scene.getHome().save();
                notifyField(crop.getFieldGuid());
                return;
            }
            crops().remove(crop);
            hide(crop);
            finishChange(crop.getFieldGuid());
        }
    }

    /** Lets the plants grow; called every second while somebody is in the realm. */
    public synchronized void tick() {
        if (!crops().isEmpty()) refresh().forEach(this::notifyField);
    }

    /** Shows every plant at its current stage and returns the fields that changed. */
    private List<Integer> refresh() {
        if (editing) return List.of();
        int now = Utils.getCurrentSeconds();
        var changed = new ArrayList<Integer>();
        for (var crop : List.copyOf(crops())) {
            var plant = GameData.getHomeWorldPlantDataMap().get(crop.getSeedId());
            var field = crop.getSceneId() == scene.getId() ? field(crop.getFieldGuid()) : null;
            if (plant == null || field == null || crop.getIndex() >= field.getSubFieldListCount())
                continue;
            var status = crop.statusAt(now, plant);
            var before = shown.get(crop);
            if (before != null && before.status() == status) continue;
            hide(crop);
            var entities = createEntities(crop, plant, field, status);
            shown.put(crop, new Shown(status, entities));
            scene.addEntities(entities);
            if (!changed.contains(crop.getFieldGuid())) changed.add(crop.getFieldGuid());
        }
        return changed;
    }

    private List<GameEntity> createEntities(
            HomeCrop crop,
            HomeWorldPlantData plant,
            HomeBlockFieldData field,
            HomePlantFieldStatus status) {
        var place = field.getSubFieldList(crop.getIndex());
        var pos = new Position(place.getPos());
        var rot = new Position(place.getRot());
        if (status == HomePlantFieldStatus.HOME_PLANT_FIELD_STATUS_SPROUT)
            return List.of(new EntityHomeCrop(scene, plant.getSproutGadgetID(), pos, rot, ignored -> {}));
        if (status != HomePlantFieldStatus.HOME_PLANT_FIELD_STATUS_GATHER) return List.of();

        int bundleId =
                plant.getHarvests().stream()
                        .filter(harvest -> harvest.getHomeGatherID() == crop.getGatherId())
                        .mapToInt(HomeWorldPlantData.Harvest::getBundleID)
                        .findFirst()
                        .orElse(0);
        var bundle = GameData.getGatherBundleDataMap().get(bundleId);
        if (bundle == null) return List.of(toPick(crop, crop.getGatherId(), 0, pos, rot));

        var entities = new ArrayList<GameEntity>();
        entities.add(
                new emu.grasscutter.game.entity.EntityGadget(
                        scene, bundle.getBaseGadgetId(), pos, rot));
        var points = bundle.getUsedPoints();
        for (int i = 0; i < points.size(); i++) {
            if (crop.wasPicked(i)) continue;
            var point = points.get(i);
            entities.add(
                    toPick(
                            crop,
                            point.getPointType(),
                            i,
                            pos.clone().add(turned(point.getOffsetX(), point.getOffsetY(),
                                    point.getOffsetZ(), rot.getY())),
                            rot.clone().add(
                                    new Position(
                                            point.getRotX(), point.getRotY(), point.getRotZ()))));
        }
        return entities;
    }

    /** Turns an offset around the vertical axis. */
    static Position turned(float x, float y, float z, float degrees) {
        double angle = Math.toRadians(degrees);
        return new Position(
                (float) (x * Math.cos(angle) + z * Math.sin(angle)),
                y,
                (float) (z * Math.cos(angle) - x * Math.sin(angle)));
    }

    private GameEntity toPick(HomeCrop crop, int gatherId, int point, Position pos, Position rot) {
        var gather = GameData.getGatherDataMap().get(gatherId);
        var entity =
                new EntityHomeCrop(scene, gather.getGadgetId(), pos, rot, source -> onPicked(crop, point, source));
        entity.setPointType(gatherId);
        entity.buildContent();
        return entity;
    }

    private void hide(HomeCrop crop) {
        var state = shown.remove(crop);
        if (state == null) return;
        var visible = state.entities().stream().filter(scene::isInScene).toList();
        if (!visible.isEmpty()) scene.removeEntities(visible, VisionType.VisionType_VISION_REMOVE);
    }

    /** The build mode shows the bare fields. */
    public synchronized void onEditMode(boolean editing) {
        if (editing) List.copyOf(shown.keySet()).forEach(this::hide);
        this.editing = editing;
        if (!editing) {
            refresh();
            scene.broadcastPacket(new PacketHomePlantInfoNotify(toProto()));
        }
    }

    /** Plants of a field that was put away are gone. */
    public synchronized void onLayoutSaved() {
        var guids = fields().stream().map(HomeBlockFieldData::getGuid).toList();
        crops().removeIf(
                        crop ->
                                crop.getSceneId() == scene.getId()
                                        && !guids.contains(crop.getFieldGuid()));
    }

    public synchronized void sendTo(Player player) {
        refresh();
        player.sendPacket(new PacketHomePlantInfoNotify(toProto()));
    }

    private void notifyField(int guid) {
        var field = field(guid);
        if (field != null) scene.broadcastPacket(new PacketHomePlantFieldNotify(toProto(field)));
    }

    private List<HomePlantFieldData> toProto() {
        return fields().stream().map(this::toProto).toList();
    }

    private HomePlantFieldData toProto(HomeBlockFieldData field) {
        var proto =
                HomePlantFieldData.newBuilder()
                        .setSceneId(scene.getId())
                        .setFieldGuid(field.getGuid())
                        .setFurnitureId(field.getFurnitureId())
                        .setSpawnPos(field.getPos());
        for (int i = 0; i < field.getSubFieldListCount(); i++) {
            var place = HomePlantSubFieldData.newBuilder();
            var crop = cropAt(field.getGuid(), i);
            var plant =
                    crop == null
                            ? null
                            : GameData.getHomeWorldPlantDataMap().get(crop.getSeedId());
            if (plant != null) {
                place.setSeedId(crop.getSeedId())
                        .setHomeGatherId(crop.getGatherId())
                        .setFieldStatus(crop.statusAt(Utils.getCurrentSeconds(), plant))
                        .setEndTime(crop.getSownAt() + plant.getTime());
                var state = shown.get(crop);
                if (state != null)
                    state.entities().stream().filter(entity -> !entity.isDead()).forEach(entity -> place.addEntityIdList(entity.getId()));
            }
            proto.addSubFieldList(place);
        }
        return proto.build();
    }

    /** For tests and support: how the client describes the places of a field. */
    public void log(int fieldGuid) {
        var field = field(fieldGuid);
        Grasscutter.getLogger()
                .debug("Realm field {}: {}", fieldGuid, field == null ? "unknown" : field);
    }
}
