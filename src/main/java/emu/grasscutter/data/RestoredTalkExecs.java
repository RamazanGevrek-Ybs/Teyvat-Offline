package emu.grasscutter.data;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.excels.TalkConfigData;
import emu.grasscutter.utils.*;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * What happens after a talk, where the talk table does not say it.
 *
 * <p>7615901: Nicole takes the player from the tea table to the Seelie Garden, 470 m away. The next
 * talk starts there with her words that they have arrived.
 */
public final class RestoredTalkExecs {
    static final String RESOURCE = "/quests/restored_talk_execs.json";

    private RestoredTalkExecs() {}

    /** Only fills talks without actions of their own; returns how many it filled. */
    public static int apply() {
        int restored = 0;
        for (var entry : read()) {
            var talk = GameData.getTalkConfigDataMap().get(entry.getId());
            if (talk == null || (talk.getFinishExec() != null && !talk.getFinishExec().isEmpty()))
                continue;
            talk.setFinishExec(entry.getFinishExec());
            restored++;
        }
        return restored;
    }

    static List<TalkConfigData> read() {
        try {
            var raw = new String(FileUtils.readResource(RESOURCE), StandardCharsets.UTF_8);
            return JsonUtils.loadToList(new StringReader(raw), TalkConfigData.class);
        } catch (Exception e) {
            Grasscutter.getLogger().error("Could not read " + RESOURCE, e);
            return List.of();
        }
    }
}
