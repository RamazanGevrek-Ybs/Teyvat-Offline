package emu.grasscutter.game.tower;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.net.proto.TowerFloorRecordChangeNotifyOuterClass.TowerFloorRecordChangeNotify;
import emu.grasscutter.server.packet.send.PacketTowerAllDataRsp;
import emu.grasscutter.server.packet.send.PacketTowerFloorRecordChangeNotify;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class TowerLegacyStarMapTest {
    @SuppressWarnings({"unchecked","rawtypes"})
    private static TowerLevelRecord record(Map<?,?> raw) {
        var r=new TowerLevelRecord(1044);
        r.setPassedLevelMap((Map) new HashMap<>(raw));
        return r;
    }

    @Test
    void duplicateRepresentationsOfOneChamberCannotQualifyForAnotherRewardTier() {
        var r=record(Map.of(130,3,"130",3));
        assertEquals(3,r.getStarCount());
        assertEquals(Map.of(130,3),r.getPassedLevelMap());
        assertEquals(0,r.getFloorStarRewardProgress());
    }

    @Test
    void conflictingLegacyRepresentationsPreserveOnlyBestExistingStars() {
        var r=record(Map.of(130,1,"130",3,"131",2));
        assertEquals(3,r.getLevelStars(130));
        assertEquals(2,r.getLevelStars(131));
        assertEquals(5,r.getStarCount());
        assertEquals(Map.of(130,3,131,2),r.getPassedLevelMap());
        r.setLevelStars(131,3);
        assertEquals(6,r.getStarCount());
    }

    @Test
    void newSettlementCanUpdateStringBackedChamberWithoutClassCast() {
        var r=record(Map.of("130",2,"131",1));
        r.setLevelStars(130,3);
        assertEquals(Map.of(130,3,131,1),r.getPassedLevelMap());
        assertEquals(4,r.getStarCount());
    }

    @Test
    void bothPacketsSerializeTheSameDistinctChambersAndExistingClaimCursor() throws Exception {
        var r=record(Map.of(130,2,"130",3,"131",1));
        r.setFloorStarRewardProgress(3);
        var full=PacketTowerAllDataRsp.toFloorProto(r);
        var update=TowerFloorRecordChangeNotify.parseFrom(
                new PacketTowerFloorRecordChangeNotify(1044,r.getStarCount(),false,r).getData())
                .getTowerFloorRecordList(0);
        assertEquals(Map.of(130,3,131,1),full.getPassedLevelMapMap());
        assertEquals(full.getPassedLevelMapMap(),update.getPassedLevelMapMap());
        assertEquals(3,full.getFloorStarRewardProgress());
        assertEquals(3,update.getFloorStarRewardProgress());
    }

    @Test
    void nullLegacyMapHasNoEarnedStars() {
        var r=new TowerLevelRecord();
        assertEquals(0,r.getStarCount());
        assertEquals(0,r.getLevelStars(130));
    }

    @Test
    void invalidValuesAndIdsCannotIncreaseClaimEligibility() {
        var raw=new HashMap<Object,Object>();
        raw.put(130,2);
        raw.put(0,6);
        raw.put("garbage",3);
        raw.put("131",4);
        raw.put("132",null);
        raw.put("133",-1);
        var r=record(raw);
        r.setFloorStarRewardProgress(3);
        assertEquals(2,r.getStarCount());
        assertEquals(Map.of(130,2),r.getPassedLevelMap());
        assertEquals(3,r.getFloorStarRewardProgress());
    }

    @Test
    void ordinaryIntegerMapAndClaimCursorAreUnchanged() {
        var r=new TowerLevelRecord(1044);
        r.setLevelStars(130,3).setLevelStars(131,2).setLevelStars(132,1);
        r.setFloorStarRewardProgress(6);
        assertEquals(6,r.getStarCount());
        assertEquals(2,r.getLevelStars(131));
        assertEquals(6,r.getFloorStarRewardProgress());
        r.setLevelStars(131,3);
        assertEquals(7,r.getStarCount());
    }
}
