package emu.grasscutter.data.binout.routes;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.utils.FileUtils;
import emu.grasscutter.utils.JsonUtils;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import lombok.Data;

/**
 * Numbered points a script moves a gadget between, such as the beam emitters of the Sumeru desert.
 * They are in {@code Scripts/Scene/<scene>/scene<scene>_point_array.json}.
 */
@Data
public final class ScenePointArray {
    private int pointArrayId;
    private List<Point> platformPointList;

    private static final Map<Integer, Map<Integer, ScenePointArray>> scenes =
            new ConcurrentHashMap<>();

    @Data
    public static final class Point {
        private int pointId;
        private Position position;
        private Position rotation;
        /** Metres per second; 0 when the point is reached after {@link #time} seconds instead. */
        private float velocity;

        private float time;
        /** Whether the scripts are told that the gadget got here. */
        private boolean isReachEvent;

        private float arriveRange;
    }

    @Nullable public static ScenePointArray get(int sceneId, int arrayId) {
        return scenes.computeIfAbsent(sceneId, ScenePointArray::load).get(arrayId);
    }

    @Nullable public Point point(int pointId) {
        if (platformPointList == null) return null;
        for (var point : platformPointList) if (point.getPointId() == pointId) return point;
        return null;
    }

    private static Map<Integer, ScenePointArray> load(int sceneId) {
        var arrays = new HashMap<Integer, ScenePointArray>();
        var path =
                FileUtils.getScriptPath(
                        "Scene/%d/scene%d_point_array.json".formatted(sceneId, sceneId));
        if (!Files.exists(path)) return arrays;
        try {
            for (var array : JsonUtils.loadToList(path, ScenePointArray.class))
                arrays.put(array.getPointArrayId(), array);
        } catch (Exception e) {
            Grasscutter.getLogger().error("Could not read the point arrays in " + path, e);
        }
        return arrays;
    }
}
