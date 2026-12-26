package emu.grasscutter.game.home.farm;

import dev.morphia.annotations.Entity;
import emu.grasscutter.data.excels.HomeWorldPlantData;
import emu.grasscutter.net.proto.HomePlantFieldStatusOuterClass.HomePlantFieldStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One planted seed, stored with the home. Its stage follows from the time it was sown. */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HomeCrop {
    private int sceneId;
    private int fieldGuid;
    private int index;
    private int seedId;
    private int gatherId;
    private int sownAt;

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
