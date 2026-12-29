package emu.grasscutter.game.quest.content;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class ContentEnterDungeonAuthoredPointTest {
    private final int[] old={1009,22}, real={1009,113};
    @Test void realNativeLegacyMismatch(){ assertFalse(ContentEnterDungeon.matches(old,real)); assertTrue(ContentEnterDungeon.correctedAuthoredPoint(2010101,old,real,false,true)); }
    @Test void unrelatedQuestRejected(){ assertFalse(ContentEnterDungeon.correctedAuthoredPoint(2010102,old,real,false,true)); }
    @Test void wrongDungeonRejected(){ assertFalse(ContentEnterDungeon.correctedAuthoredPoint(2010101,old,new int[]{1008,113},false,true)); }
    @Test void wrongPointRejected(){ assertFalse(ContentEnterDungeon.correctedAuthoredPoint(2010101,old,new int[]{1009,114},false,true)); }
    @Test void absentMetadataRejected(){ assertFalse(ContentEnterDungeon.correctedAuthoredPoint(2010101,old,real,false,false)); }
    @Test void validLegacyMetadataNotOverridden(){ assertFalse(ContentEnterDungeon.correctedAuthoredPoint(2010101,old,real,true,true)); }
    @Test void changedExpectedRejected(){ assertFalse(ContentEnterDungeon.correctedAuthoredPoint(2010101,new int[]{1009,21},real,false,true)); }
    @Test void ordinaryPointUnchanged(){ assertTrue(ContentEnterDungeon.matches(old,new int[]{1009,22})); assertFalse(ContentEnterDungeon.matches(old,new int[]{1009,114})); }
}
