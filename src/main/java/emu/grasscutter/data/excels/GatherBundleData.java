package emu.grasscutter.data.excels;

import emu.grasscutter.data.GameResource;
import emu.grasscutter.data.ResourceType;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

/** Several things to pick that grow on one base, for example the flowers of a small tree. */
@ResourceType(name = "GatherBundleExcelConfigData.json")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class GatherBundleData extends GameResource {
    @Getter(onMethod_ = @Override)
    int id;

    int baseGadgetId;
    List<Point> points;

    public List<Point> getUsedPoints() {
        return points == null ? List.of() : points.stream().filter(p -> p.pointType > 0).toList();
    }

    @FieldDefaults(level = AccessLevel.PRIVATE)
    @Getter
    public static class Point {
        int pointType;
        float offsetX;
        float offsetY;
        float offsetZ;
        float rotX;
        float rotY;
        float rotZ;
    }
}
