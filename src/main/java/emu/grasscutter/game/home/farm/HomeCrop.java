package emu.grasscutter.game.home.farm;

import dev.morphia.annotations.Entity;
import emu.grasscutter.data.excels.HomeWorldPlantData;
import emu.grasscutter.net.proto.HomePlantFieldStatusOuterClass.HomePlantFieldStatus;
import java.util.HashSet;
import java.util.Set;
import lombok.EqualsAndHashCode;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One planted seed, stored with the home. Its stage follows from the time it was sown. */
@Entity
@Data
@NoArgsConstructor
public class HomeCrop {
    private int sceneId;
    private int fieldGuid;
    private int index;
    private int seedId;
    private int gatherId;
    private int sownAt;

    /** Authored bundle point ordinals already picked. Older records default to none. */
    @EqualsAndHashCode.Exclude
    private Set<Integer> pickedPoints;

    public HomeCrop(int sceneId, int fieldGuid, int index, int seedId, int gatherId, int sownAt) {
        this.sceneId = sceneId;
        this.fieldGuid = fieldGuid;
        this.index = index;
        this.seedId = seedId;
        this.gatherId = gatherId;
        this.sownAt = sownAt;
    }

    boolean wasPicked(int point) {
        return pickedPoints != null && pickedPoints.contains(point);
    }

    boolean recordPicked(int point) {
        if (point < 0 || wasPicked(point)) return false;
        var updated = pickedPoints == null ? new HashSet<Integer>() : new HashSet<>(pickedPoints);
        updated.add(point);
        pickedPoints = Set.copyOf(updated);
        return true;
    }

    boolean isAt(int sceneId, int fieldGuid, int index) {
        return this.sceneId == sceneId && this.fieldGuid == fieldGuid && this.index == index;
    }

    HomePlantFieldStatus statusAt(int now, HomeWorldPlantData plant) {
        int age = now - sownAt;
        if (age >= plant.getTime()) return HomePlantFieldStatus.HOME_PLANT_FIELD_STATUS_GATHER;
        if (age >= plant.getSproutTime()) return HomePlantFieldStatus.HOME_PLANT_FIELD_STATUS_SPROUT;
        return HomePlantFieldStatus.HOME_PLANT_FIELD_STATUS_SEED;
    }
}
