package emu.grasscutter.database;

import static org.junit.jupiter.api.Assertions.*;
import com.mongodb.client.MongoClients;
import dev.morphia.Morphia;
import dev.morphia.mapping.MapperOptions;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.game.achievement.Achievement;
import emu.grasscutter.game.achievement.Achievements;
import emu.grasscutter.game.home.GameHome;
import emu.grasscutter.game.home.farm.HomeCrop;
import emu.grasscutter.net.proto.AchievementOuterClass.Achievement.Status;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Production Morphia mapper options, codec only: no DB writes, queries or index creation. */
@ExtendWith(ServerResourceFixture.class)
final class OverlayMongoCodecFidelityTest {
    @Test @SuppressWarnings("removal")
    void homeCanRestoreExistingCoinsAndCropWithProductionMapper() {
        try(var client=MongoClients.create("mongodb://127.0.0.1:1/?serverSelectionTimeoutMS=100&connectTimeoutMS=100")) {
            var ds=Morphia.createDatastore(client,"codec_only_fixture",MapperOptions.builder().storeEmpties(true).storeNulls(false).build());
            ds.getMapper().map(GameHome.class,HomeCrop.class);
            var original=GameHome.create(991231);
            original.setStoredCoin(71); original.setStoredFetterExp(12);
            original.getCrops().add(new HomeCrop(2007,456,1,99101,99102,1000));
            var restored=MorphiaDocuments.fromDocument(ds,GameHome.class,MorphiaDocuments.toDocument(ds,original));
            assertEquals(991231,restored.getOwnerUid());
            assertEquals(71,restored.getStoredCoin());assertEquals(12,restored.getStoredFetterExp());
            assertEquals(1,restored.getCrops().size());assertEquals(456,restored.getCrops().getFirst().getFieldGuid());
        }
    }
    @Test @SuppressWarnings("removal")
    void achievementClaimsCanRestoreWithoutDroppingPreviouslyEarnedProgress() {
        try(var client=MongoClients.create("mongodb://127.0.0.1:1/?serverSelectionTimeoutMS=100&connectTimeoutMS=100")) {
            var ds=Morphia.createDatastore(client,"codec_only_fixture",MapperOptions.builder().storeEmpties(true).storeNulls(false).build());
            ds.getMapper().map(Achievements.class,Achievement.class);
            var entry=new Achievement(Status.Status_REWARD_TAKEN,99103,1,1,1000);
            var original=Achievements.of().uid(991231).achievementList(new HashMap<>(Map.of(99103,entry)))
                .finishedAchievementNum(1).takenGoalRewardIdList(new ArrayList<>(List.of(99104))).build();
            var restored=MorphiaDocuments.fromDocument(ds,Achievements.class,MorphiaDocuments.toDocument(ds,original));
            assertEquals(991231,restored.getUid()); assertEquals(1,restored.getFinishedAchievementNum());
            assertEquals(List.of(99104),restored.getTakenGoalRewardIdList());
            assertEquals(Status.Status_REWARD_TAKEN,restored.getAchievementList().get(99103).getStatus());
        }
    }
}
