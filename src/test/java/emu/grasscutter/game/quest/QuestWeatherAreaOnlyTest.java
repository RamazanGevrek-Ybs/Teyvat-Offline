package emu.grasscutter.game.quest;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.data.excels.world.WeatherData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ClimateType;
import emu.grasscutter.game.quest.exec.ExecSetWeatherGadget;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Synthetic coverage of the actual 7.3 area-only weather definition shape, no scene resources. */
final class QuestWeatherAreaOnlyTest {
    private static final Gson JSON = new Gson();
    private static final int AREA_A = 997006;
    private static final int AREA_B = 997009;
    private static final int GADGET = 997007;
    private static final int INCOMPLETE = 997008;
    private final Map<Integer, WeatherData> previous = new HashMap<>();

    @BeforeEach
    void registerAreas() {
        register(AREA_A, "{\"sceneID\":3,\"defaultClimate\":\"CLIMATE_MIST\",\"profileName\":\"fixture-a\"}");
        register(AREA_B, "{\"sceneID\":3,\"defaultClimate\":\"CLIMATE_MIST\",\"profileName\":\"fixture-b\"}");
        register(GADGET, "{\"sceneID\":3,\"gadgetID\":7000001,\"defaultClimate\":\"CLIMATE_CLOUDY\"}");
        register(INCOMPLETE, "{\"sceneID\":3,\"defaultClimate\":\"CLIMATE_MIST\"}");
    }

    private void register(int id, String json) {
        var data = JSON.fromJson(json, WeatherData.class);
        previous.put(id, GameData.getWeatherDataMap().put(id, data));
    }

    @AfterEach
    void restoreAreaMap() {
        previous.forEach(
                (id, value) -> {
                    if (value == null) GameData.getWeatherDataMap().remove(id);
                    else GameData.getWeatherDataMap().put(id, value);
                });
    }

    private static final class RecordingPlayer extends Player {
        int selected;
        int changes;
        ClimateType climate = ClimateType.CLIMATE_SUNNY;

        @Override
        public int getWeatherId() {
            return selected;
        }

        @Override
        public void setWeather(int id) {
            setWeather(id, GameData.getWeatherDataMap().get(id).getDefaultClimate());
        }

        @Override
        public void setWeather(int id, ClimateType value) {
            selected = id;
            climate = value;
            changes++;
        }
    }

    private static GameQuest quest(Player owner) {
        return new GameQuest() {
            @Override
            public Player getOwner() {
                return owner;
            }
        };
    }

    @Test
    void areaOnlyTransitionAndLateCleanup() {
        var player = new RecordingPlayer();
        player.setSceneId(3);
        player.selected = AREA_A;
        var quest = quest(player);
        var exec = new ExecSetWeatherGadget();

        assertTrue(exec.execute(quest, null, String.valueOf(AREA_A), "0"));
        assertEquals(0, player.selected);
        assertTrue(exec.execute(quest, null, String.valueOf(AREA_B), "1"));
        assertEquals(AREA_B, player.selected);
        assertEquals(ClimateType.CLIMATE_MIST, player.climate);

        player.setSceneId(4);
        assertTrue(exec.execute(quest, null, String.valueOf(AREA_B), "0"));
        assertEquals(0, player.selected);
        assertEquals(ClimateType.CLIMATE_SUNNY, player.climate);
        assertEquals(3, player.changes);
    }

    @Test
    void rejectsIncompleteDefinitionAndActivationInForeignScene() {
        var player = new RecordingPlayer();
        player.setSceneId(3);
        var quest = quest(player);
        var exec = new ExecSetWeatherGadget();
        assertFalse(exec.execute(quest, null, String.valueOf(INCOMPLETE), "1"));
        player.setSceneId(4);
        assertFalse(exec.execute(quest, null, String.valueOf(AREA_B), "1"));
        assertEquals(0, player.changes);
    }

    private static String action(int area, int flag) {
        return "{\"type\":\"QUEST_EXEC_SET_WEATHER_GADGET\",\"param\":[\"%d\",\"%d\"]}"
                .formatted(area, flag);
    }

    private static QuestData data(String begin, String finish) {
        return JSON.fromJson(
                "{\"beginExec\":" + begin + ",\"finishExec\":" + finish + "}", QuestData.class);
    }

    private static QuestData pair(int id) {
        return data("[" + action(id, 1) + "]", "[" + action(id, 0) + "]");
    }

    @Test
    void restoresPairedAreaOnlyDefinitionButNotAnAmbiguousChoice() {
        assertEquals(
                AREA_B,
                QuestWeatherRestore.selectArea(List.of(pair(AREA_B)), 3, GameData.getWeatherDataMap()::get));
        assertEquals(
                0,
                QuestWeatherRestore.selectArea(
                        List.of(pair(AREA_B), pair(GADGET)), 3,
                        GameData.getWeatherDataMap()::get));
    }

    @Test
    void finishOnlyTransitionIsNotReplayedAndIncompletePairIsRejected() {
        var finishOnly =
                data("[]", "[" + action(AREA_A, 0) + "," + action(AREA_B, 1) + "]");
        assertEquals(
                0,
                QuestWeatherRestore.selectArea(List.of(finishOnly), 3, GameData.getWeatherDataMap()::get));
        assertEquals(
                0,
                QuestWeatherRestore.selectArea(List.of(pair(INCOMPLETE)), 3, GameData.getWeatherDataMap()::get));
    }
}
