package emu.grasscutter.data.excels;

import emu.grasscutter.data.*;
import emu.grasscutter.data.ResourceType.LoadPriority;
import emu.grasscutter.data.common.OpenCondData;
import java.util.List;

@ResourceType(
        name = {
            "FetterInfoExcelConfigData.json",
            "FettersExcelConfigData.json",
            "FetterStoryExcelConfigData.json",
            "PhotographExpressionExcelConfigData.json",
            "PhotographPosenameExcelConfigData.json"
        },
        loadPriority = LoadPriority.HIGHEST)
public class FetterData extends GameResource {
    private int avatarId;
    private int fetterId;
    private List<OpenCondData> openConds;

    @Override
    public int getId() {
        return fetterId;
    }

    public int getAvatarId() {
        return avatarId;
    }

    public List<OpenCondData> getOpenConds() {
        return openConds;
    }

    /** A camera pose that is only open once it was bought. */
    public boolean isBoughtPose() {
        return this.openConds != null
                && this.openConds.stream()
                        .anyMatch(c -> "FETTER_COND_UNLOCK_PHOTOGRAPH_POSE".equals(c.getCondType()));
    }

    @Override
    public void onLoad() {}
}
