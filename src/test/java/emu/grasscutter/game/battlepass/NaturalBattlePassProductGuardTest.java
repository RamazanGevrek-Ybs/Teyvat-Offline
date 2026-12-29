package emu.grasscutter.game.battlepass;
import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.GetBattlePassProductReqOuterClass.GetBattlePassProductReq;
import emu.grasscutter.net.proto.GetBattlePassProductRspOuterClass.GetBattlePassProductRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.recv.HandlerGetBattlePassProductReq;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
@ExtendWith(ServerResourceFixture.class)
class NaturalBattlePassProductGuardTest {
    @Test void productRequestRespondsWithoutPriceForNaturalAndPreservesDefault() throws Exception {
        boolean natural="1".equals(System.getenv("TEYVAT_PERMANENT_F2P"));
        var packets=new ArrayList<BasePacket>();
        var session=new GameSession(null){@Override public void send(BasePacket p){packets.add(p);}};
        var req=GetBattlePassProductReq.newBuilder().setBattlePassProductPlayType(2).build();
        new HandlerGetBattlePassProductReq().handle(session,new byte[0],req.toByteArray());
        assertEquals(1,packets.size());
        var rsp=GetBattlePassProductRsp.parseFrom(packets.getFirst().getData());
        if(natural){
            assertEquals(Retcode.RET_BATTLE_PASS_HAS_BUYED_VALUE,rsp.getRetcode());
            assertTrue(rsp.getProductId().isEmpty());assertTrue(rsp.getPriceTier().isEmpty());
        }else{
            assertEquals(0,rsp.getRetcode());assertFalse(rsp.getProductId().isEmpty());assertFalse(rsp.getPriceTier().isEmpty());
        }
    }
}
