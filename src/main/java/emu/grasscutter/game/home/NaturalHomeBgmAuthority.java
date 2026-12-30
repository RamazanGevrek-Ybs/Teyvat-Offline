package emu.grasscutter.game.home;

import emu.grasscutter.data.GameData;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;

/** Shared earned selection check for direct and arrangement saves in natural profiles. */
public final class NaturalHomeBgmAuthority {
    private NaturalHomeBgmAuthority() {}

    public static int validate(GameHome home, int id) {
        if (home == null) return Retcode.RET_HOME_PLAYER_NOT_IN_HOME_WORLD_VALUE;
        // Existing zero/unset/reset semantics do not select an earned item.
        if (id == 0) return Retcode.RET_SUCC_VALUE;
        if (id < 0 || !GameData.getHomeWorldBgmDataMap().containsKey(id))
            return Retcode.RET_HOME_BGM_ID_NOT_FOUND_VALUE;
        if (!home.getUnlockedHomeBgmList().contains(id))
            return Retcode.RET_HOME_BGM_NOT_UNLOCKED_VALUE;
        return Retcode.RET_SUCC_VALUE;
    }
}
