package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.quest.LiyueBargainSupport;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.BargainOfferPriceReqOuterClass.BargainOfferPriceReq;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketBargainOfferPriceRsp;

@Opcodes(PacketOpcodes.BargainOfferPriceReq)
public final class HandlerBargainOfferPriceReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var packet = BargainOfferPriceReq.parseFrom(payload);
        var player = session.getPlayer();

        if (player == null) return;
        int bargainId = packet.getBargainId();
        var bargains = player.getPlayerProgress().getBargains();
        var bargain = bargains.get(bargainId);
        if (bargain == null) {
            session.send(new PacketBargainOfferPriceRsp(Retcode.RET_BARGAIN_NOT_ACTIVATED));
            return;
        }
        if (LiyueBargainSupport.handleOffer(player, bargain, packet.getPrice())) return;

        synchronized (bargain) {
            if (bargains.get(bargainId) != bargain) {
                session.send(new PacketBargainOfferPriceRsp(Retcode.RET_BARGAIN_NOT_ACTIVATED));
                return;
            }
            if (bargain.isFinished()) {
                if (bargain.getResult() == null) {
                    session.send(new PacketBargainOfferPriceRsp(Retcode.RET_BARGAIN_FINISHED));
                } else {
                    session.send(new PacketBargainOfferPriceRsp(bargain.getResult(), bargain,
                            Retcode.RET_BARGAIN_FINISHED.getNumber()));
                }
                return;
            }
            if (packet.getPrice() < 0) {
                session.send(new PacketBargainOfferPriceRsp(Retcode.RET_FAIL));
                return;
            }

            // A processed offer is successful transport, not necessarily a successful negotiation.
            // Save the new mood/terminal receipt before notifying quest processing.
            var result = bargain.applyOffer(packet.getPrice());
            player.save();
            var questManager = player.getQuestManager();
            switch (result) {
                case BargainResultType_BARGAIN_COMPLETE_SUCC ->
                        questManager.queueEvent(QuestContent.QUEST_CONTENT_BARGAIN_SUCC, bargainId, 0);
                case BargainResultType_BARGAIN_SINGLE_FAIL ->
                        questManager.queueEvent(
                                QuestContent.QUEST_CONTENT_ITEM_LESS_THAN_BARGAIN, bargainId, 0);
                case BargainResultType_BARGAIN_COMPLETE_FAIL ->
                        questManager.queueEvent(QuestContent.QUEST_CONTENT_BARGAIN_FAIL, bargainId, 0);
            }
            session.send(new PacketBargainOfferPriceRsp(result, bargain, Retcode.RET_SUCC.getNumber()));
        }
    }
}
