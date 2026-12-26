package emu.grasscutter.game.entity.gadget.platform;

import emu.grasscutter.data.binout.routes.ScenePointArray;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.net.proto.MovingPlatformTypeOuterClass.MovingPlatformType;
import emu.grasscutter.net.proto.PlatformInfoOuterClass.PlatformInfo;
import emu.grasscutter.net.proto.RouteOuterClass.Route;
import emu.grasscutter.net.proto.RoutePointOuterClass.RoutePoint;
import emu.grasscutter.scripts.data.SceneGadget;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * A gadget that a script sends through some points of a {@link ScenePointArray}. It starts where it
 * stands, and the client gets the whole way with the start time and moves the gadget itself.
 */
public class PointArrayRoute extends BaseRoute {
    /** The route type of the scripts that starts again at the first point after the last. */
    public static final int LOOP = 2;

    @Getter @Setter int pointArrayId;
    @Getter private final List<ScenePointArray.Point> points;
    @Getter private final int routeType;
    private final boolean turns;
    private final Position start;
    /** When each point is reached, in milliseconds after the start. */
    private final long[] arrival;

    /** The point the gadget goes to now; it keeps counting when a loop starts again. */
    @Getter @Setter private int nextPoint;

    /** A gadget no script has sent anywhere yet. */
    public PointArrayRoute(SceneGadget gadget) {
        super(gadget);
        this.points = List.of();
        this.routeType = 0;
        this.turns = true;
        this.start = null;
        this.arrival = new long[0];
    }

    public PointArrayRoute(
            int pointArrayId,
            List<ScenePointArray.Point> points,
            int routeType,
            boolean turns,
            Position start,
            Position startRot) {
        super(startRot, false, false);
        this.pointArrayId = pointArrayId;
        this.points = List.copyOf(points);
        this.routeType = routeType;
        this.turns = turns;
        this.start = start;
        this.arrival = new long[points.size()];
        double millis = 0;
        var from = start;
        for (int i = 0; i < arrival.length; i++) {
            millis += legMillis(from, points.get(i));
            arrival[i] = Math.round(millis);
            from = points.get(i).getPosition();
        }
    }

    private static double legMillis(Position from, ScenePointArray.Point to) {
        if (to.getVelocity() > 0)
            return to.getPosition().computeDistance(from) / to.getVelocity() * 1000.0;
        return Math.max(0, to.getTime()) * 1000.0;
    }

    public boolean turns() {
        return turns;
    }

    public boolean loops() {
        // A loop without any duration would never leave its first tick.
        return routeType == LOOP && points.size() > 1 && loopMillis() > 0;
    }

    /** From the last point back to the first one and through the others. */
    private long loopMillis() {
        int last = arrival.length - 1;
        double back = legMillis(points.get(last).getPosition(), points.get(0));
        return Math.round(back) + arrival[last] - arrival[0];
    }

    public boolean isFinished() {
        return nextPoint >= points.size() && !loops();
    }

    public ScenePointArray.Point pointAt(int index) {
        return points.get(index % points.size());
    }

    /** When point {@code index} is reached, in milliseconds after the start. */
    public long arrivalMillis(int index) {
        long whole = index / arrival.length;
        return arrival[index % arrival.length] + (whole == 0 ? 0 : whole * loopMillis());
    }

    /** Where the gadget is that many milliseconds after its start, on the way to the next point. */
    public Position positionAt(long millis) {
        if (points.isEmpty()) return null;
        var from = nextPoint == 0 ? start : pointAt(nextPoint - 1).getPosition();
        if (isFinished()) return new Position(from);
        long begin = nextPoint == 0 ? 0 : arrivalMillis(nextPoint - 1);
        long length = arrivalMillis(nextPoint) - begin;
        float part = length <= 0 ? 1 : Math.max(0f, Math.min(1f, (float) (millis - begin) / length));
        var to = pointAt(nextPoint).getPosition();
        return new Position(
                from.getX() + (to.getX() - from.getX()) * part,
                from.getY() + (to.getY() - from.getY()) * part,
                from.getZ() + (to.getZ() - from.getZ()) * part);
    }

    /** The way that is left, from the given place. */
    public PointArrayRoute remaining(Position position, Position rotation) {
        var left = loops() ? points : points.subList(nextPoint, points.size());
        return new PointArrayRoute(pointArrayId, left, routeType, turns, position, rotation);
    }

    @Override
    public PlatformInfo.Builder toProto() {
        var info =
                super.toProto()
                        .setMovingPlatformType(
                                MovingPlatformType.MovingPlatformType_MOVING_PLATFORM_ROUTE);
        // A gadget that has arrived stands at its own position; the old way would move it back.
        if (points.isEmpty() || !isStarted()) return info;
        var route = Route.newBuilder().setRouteType(routeType);
        // The first point of a route is where it starts.
        var first =
                RoutePoint.newBuilder()
                        .setPosition(start.toProto())
                        .setVelocity(Math.max(1, points.get(0).getVelocity()));
        if (turns && getStartRot() != null) first.setRotation(getStartRot().toProto());
        route.addRoutePoints(first);
        for (var point : points) {
            var proto =
                    RoutePoint.newBuilder()
                            .setPosition(point.getPosition().toProto())
                            .setArriveRange(point.getArriveRange())
                            .setHasReachEvent(point.isReachEvent());
            if (point.getVelocity() > 0) proto.setVelocity(point.getVelocity());
            else proto.setTime(point.getTime());
            if (turns && point.getRotation() != null)
                proto.setRotation(point.getRotation().toProto());
            route.addRoutePoints(proto);
        }
        return info.setStartPos(start.toProto()).setRoute(route);
    }
}
