package emu.grasscutter.game.quest.exec;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.world.TestWorld;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.utils.JsonUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
@ExtendWith(ServerResourceFixture.class)
class QuestGameTimeAuthoredFlagTest {
    static final class Fixture {
        final Player player=new Player(){@Override public void sendPacket(BasePacket p){}};
        final TestWorld world;
        Fixture(){world=TestWorld.create(player);world.getPlayers().clear();}
        boolean action(int id,String... args) {
            var data=JsonUtils.decode("{subId:"+id+",mainId:"+(id/100)+",finishCond:[],failCond:[]}",QuestData.class);
            return new ExecSetGameTimeLocked().execute(new GameQuest(null,data){
                @Override public Player getOwner(){return player;}
            },null,args);
        }
    }
    @Test void exactAuthoredLockAndUnlockActionsChangeRealWorldFlag() {
        var f=new Fixture();
        assertFalse(f.world.isTimeLocked());
        assertTrue(f.action(300610,"1","0"));
        assertTrue(f.world.isTimeLocked());
        assertTrue(f.action(300609,"0","0"));
        assertFalse(f.world.isTimeLocked());
    }
    @Test void exactOtherRegionUnlockCannotLeaveExistingWorldLocked() {
        var f=new Fixture();f.world.lockTime(true);
        assertTrue(f.action(46608,"0","0"));assertFalse(f.world.isTimeLocked());
    }
    @Test void legacySingleFlagAndFailClosedUnsupportedSuffix() {
        var f=new Fixture();
        assertTrue(f.action(101607,"1"));assertTrue(f.world.isTimeLocked());
        for(String[] args:new String[][]{{"0","1"},{"0","00"},{"0"," 0"},{"0","-1"},{"0",null},{"0","0","0"},{"false","0"},{null,"0"}}){
            assertFalse(f.action(101607,args));assertTrue(f.world.isTimeLocked());
        }
        assertTrue(f.action(101601,"0"));assertFalse(f.world.isTimeLocked());
    }
}
