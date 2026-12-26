package emu.grasscutter.game.city;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.TribalReputationLevelData;
import org.junit.jupiter.api.*;

class TribalReputationManagerTest {
    private static final int TRIBE = 902;

    @BeforeEach
    void twoLevels() {
        for (String row :
                new String[] {
                    "{\"level\":902,\"id\":9006,\"nextLevelExp\":500}",
                    "{\"level\":902,\"id\":9007,\"rewardId\":2060021}"
                }) {
            var data = new Gson().fromJson(row, TribalReputationLevelData.class);
            GameData.getTribalReputationLevelDataMap().put(data.getId(), data);
        }
    }

    @AfterEach
    void cleanUp() {
        GameData.getTribalReputationLevelDataMap().remove(9006);
        GameData.getTribalReputationLevelDataMap().remove(9007);
    }

    @Test
    void theLevelsOfATribeCountFromItsFirstRow() {
        assertEquals(500, TribalReputationManager.level(TRIBE, 1).getNextLevelExp());
        assertEquals(2060021, TribalReputationManager.level(TRIBE, 2).getRewardId());
        assertNull(TribalReputationManager.level(TRIBE, 0));
        assertNull(TribalReputationManager.level(TRIBE, 3));
    }
}
