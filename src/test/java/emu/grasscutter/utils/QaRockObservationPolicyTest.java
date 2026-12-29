package emu.grasscutter.utils;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
final class QaRockObservationPolicyTest {
    @Test void exactSceneAndEvidenceOnly() {
        assertFalse(QaRockSeedTrace.related(20122,70330020,0,5,true,true,70330022));
        assertFalse(QaRockSeedTrace.related(20121,0,0,0,false,false,0));
        assertTrue(QaRockSeedTrace.related(20121,0,0,5,false,false,0));
        assertTrue(QaRockSeedTrace.related(20121,0,0,0,true,false,0));
        assertTrue(QaRockSeedTrace.related(20121,0,0,0,false,true,0));
        assertTrue(QaRockSeedTrace.related(20121,0,0,0,false,false,70330022));
        assertFalse(QaRockSeedTrace.related(20121,0,0,7,false,false,70330023));
    }
    @Test void historyBoundedAndSceneIdentityReset() {
        var history=new QaRockSeedTrace.KnownIds();var first=new Object();var second=new Object();
        history.remember(first,1,70330020);history.remember(first,2,70330023);
        assertTrue(history.contains(first,1));assertFalse(history.contains(first,2));
        for(int i=3;i<300;i++)history.remember(first,i,70330022);
        assertEquals(256,history.size());assertFalse(history.contains(first,1));assertTrue(history.contains(first,299));
        assertFalse(history.contains(second,299));assertEquals(0,history.size());assertFalse(history.contains(first,299));
    }
    @Test void missingDirectSignatureIsExact() {
        assertTrue(QaRockSeedTrace.exactMissingDirect(null,201,0,0));
        assertFalse(QaRockSeedTrace.exactMissingDirect(null,202,0,0));
        assertFalse(QaRockSeedTrace.exactMissingDirect(null,201,1,0));
        assertFalse(QaRockSeedTrace.exactMissingDirect(null,201,0,1));
    }
}
