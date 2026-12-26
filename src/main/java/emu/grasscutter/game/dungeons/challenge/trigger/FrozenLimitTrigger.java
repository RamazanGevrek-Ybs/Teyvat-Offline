package emu.grasscutter.game.dungeons.challenge.trigger;

import com.google.protobuf.ByteString;
import com.google.protobuf.WireFormat;
import emu.grasscutter.game.dungeons.challenge.WorldChallenge;
import emu.grasscutter.server.packet.send.PacketChallengeDataNotify;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

/** "Number of times Frozen cannot exceed N": the challenge fails with the next time after that. */
public class FrozenLimitTrigger extends ChallengeTrigger {
    /** AbilityMetaTriggerElementReaction: the field with the kind of reaction, and Frozen in it. */
    private static final int REACTION_FIELD = 9;

    private static final int FROZEN = 8;

    private final int limit;
    private final AtomicInteger count = new AtomicInteger();

    public FrozenLimitTrigger(int limit) {
        this.limit = limit;
    }

    /** Whether the client's report of an elemental reaction says that the target was frozen. */
    public static boolean isFrozen(ByteString report) {
        var input = report.newCodedInput();
        try {
            for (int tag = input.readTag(); tag != 0; tag = input.readTag()) {
                if (WireFormat.getTagFieldNumber(tag) == REACTION_FIELD
                        && WireFormat.getTagWireType(tag) == WireFormat.WIRETYPE_VARINT) {
                    return input.readInt32() == FROZEN;
                }
                if (!input.skipField(tag)) return false;
            }
        } catch (IOException malformed) {
            return false;
        }
        return false;
    }

    @Override
    public void onBegin(WorldChallenge challenge) {
        count.set(0);
        show(challenge, 0);
    }

    @Override
    public void onAvatarFrozen(WorldChallenge challenge) {
        int times = count.incrementAndGet();
        show(challenge, times);
        if (exceeded(times)) challenge.fail();
    }

    boolean exceeded(int times) {
        return times > limit;
    }

    private static void show(WorldChallenge challenge, int times) {
        challenge.getScene().broadcastPacket(new PacketChallengeDataNotify(challenge, 2, times));
    }
}
