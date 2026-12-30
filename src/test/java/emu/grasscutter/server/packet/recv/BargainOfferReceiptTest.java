package emu.grasscutter.server.packet.recv;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.BargainData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.BargainOfferPriceReqOuterClass.BargainOfferPriceReq;
import emu.grasscutter.net.proto.BargainOfferPriceRspOuterClass.BargainOfferPriceRsp;
import emu.grasscutter.net.proto.BargainResultTypeOuterClass.BargainResultType;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.utils.JsonUtils;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
class BargainOfferReceiptTest {
    // Restored quest 1101105 starts bargain 5. Values are synthetic, not extracted pricing.
    private static final int ID=5;
    private static final class TestPlayer extends Player {
        final QuestEventRecorder recorder=new QuestEventRecorder(this);
        final List<BasePacket> sent=new ArrayList<>();
        int writes, savedMood;
        boolean savedFinished;
        BargainResultType savedResult;
        @Override public QuestManager getQuestManager() {
            return recorder == null ? super.getQuestManager() : recorder.manager();
        }
        @Override public void sendPacket(BasePacket p) { sent.add(p); }
        @Override public void save() {
            writes++;
            var record=getPlayerProgress().getBargains().get(ID);
            if(record!=null) {
                savedMood=record.getCurrentMood();
                savedFinished=record.isFinished();
                savedResult=record.getResult();
            }
        }
    }
    private static class Fixture {
        final TestPlayer player=new TestPlayer();
        final GameSession session=new GameSession(TestPlayers.server()) {
            @Override public void send(BasePacket p) { player.sent.add(p); }
        };
        Fixture() { session.setPlayer(player); player.setSession(session); }
        BargainRecord record(int id) {
            var record=BargainRecord.builder().bargainId(id).lowestPrice(100)
                    .expectedPrice(150).currentMood(90).build();
            player.getPlayerProgress().getBargains().put(id,record);
            return record;
        }
        BargainOfferPriceRsp offer(int id,int price) throws Exception {
            player.sent.clear();
            new HandlerBargainOfferPriceReq().handle(session,new byte[0],
                    BargainOfferPriceReq.newBuilder().setBargainId(id).setPrice(price).build().toByteArray());
            assertEquals(1,player.sent.size(),"one native response");
            return BargainOfferPriceRsp.parseFrom(player.sent.getFirst().getData());
        }
    }
    @Test void unknownBargainReturnsFailureWithoutEventsOrWrites() throws Exception {
        var f=new Fixture();
        var response=f.offer(ID,120);
        assertEquals(Retcode.RET_BARGAIN_NOT_ACTIVATED_VALUE,response.getRetcode());
        assertEquals(0,f.player.writes);
        assertTrue(f.player.recorder.types().isEmpty());
    }
    @Test void rejectedPriceIsProcessedWithCorrectRetcodeAndSavedMood() throws Exception {
        var f=new Fixture(); var record=f.record(ID);
        var response=f.offer(ID,90);
        assertAll(
            ()->assertEquals(0,response.getRetcode()),
            ()->assertEquals(BargainResultType.BargainResultType_BARGAIN_SINGLE_FAIL,response.getBargainResult()),
            ()->assertTrue(record.getCurrentMood()<90),
            ()->assertEquals(record.getCurrentMood(),f.player.savedMood),
            ()->assertEquals(1,f.player.writes),
            ()->assertEquals(List.of(QuestContent.QUEST_CONTENT_ITEM_LESS_THAN_BARGAIN),f.player.recorder.types())
        );
    }
    @Test void firstSuccessUsesSuccessRetcodeAndPersistsReceipt() throws Exception {
        var f=new Fixture(); var record=f.record(ID);
        var response=f.offer(ID,160);
        assertAll(
            ()->assertEquals(0,response.getRetcode()),
            ()->assertEquals(BargainResultType.BargainResultType_BARGAIN_COMPLETE_SUCC,response.getBargainResult()),
            ()->assertTrue(record.isFinished()),
            ()->assertTrue(f.player.savedFinished),
            ()->assertEquals(record.getResult(),f.player.savedResult),
            ()->assertEquals(1,f.player.writes),
            ()->assertEquals(List.of(QuestContent.QUEST_CONTENT_BARGAIN_SUCC),f.player.recorder.types())
        );
    }
    @Test void terminalReceiptCannotBeMutatedOrEmitSecondEvent() throws Exception {
        var f=new Fixture(); var record=f.record(ID);
        record.setFinished(true);
        record.setResult(BargainResultType.BargainResultType_BARGAIN_COMPLETE_SUCC);
        var first=f.offer(ID,90);
        var second=f.offer(ID,160);
        assertAll(
            ()->assertEquals(Retcode.RET_BARGAIN_FINISHED_VALUE,first.getRetcode()),
            ()->assertEquals(Retcode.RET_BARGAIN_FINISHED_VALUE,second.getRetcode()),
            ()->assertEquals(90,record.getCurrentMood()),
            ()->assertEquals(BargainResultType.BargainResultType_BARGAIN_COMPLETE_SUCC,record.getResult()),
            ()->assertEquals(0,f.player.writes),
            ()->assertTrue(f.player.recorder.types().isEmpty())
        );
    }
    @Test void terminalLegacyNullResultHasNoNewOutcomeOrCharge() throws Exception {
        var f=new Fixture(); var record=f.record(ID);
        record.setFinished(true);
        assertEquals(Retcode.RET_BARGAIN_FINISHED_VALUE,f.offer(ID,160).getRetcode());
        assertNull(record.getResult());
        assertEquals(0,f.player.writes);
        assertTrue(f.player.recorder.types().isEmpty());
    }
    @Test void invalidNegativePriceDoesNotChangeMoodOrEvents() throws Exception {
        var f=new Fixture(); var record=f.record(ID);
        assertNotEquals(0,f.offer(ID,-1).getRetcode());
        assertEquals(90,record.getCurrentMood());
        assertEquals(0,f.player.writes);
        assertTrue(f.player.recorder.types().isEmpty());
    }
    @Test void liyueReviewedInactiveBranchStillRejectsWithoutGenericEffect() throws Exception {
        var f=new Fixture(); var record=f.record(1);
        var map=GameData.getBargainDataMap();
        var old=map.put(1,JsonUtils.decode("{id:1,questId:1013,itemId:100496}",BargainData.class));
        try {
            assertEquals(Retcode.RET_BARGAIN_NOT_ACTIVATED_VALUE,f.offer(1,160).getRetcode());
            assertFalse(record.isFinished());
            assertEquals(0,f.player.writes);
            assertTrue(f.player.recorder.types().isEmpty());
        } finally { if(old==null) map.remove(1); else map.put(1,old); }
    }
}
