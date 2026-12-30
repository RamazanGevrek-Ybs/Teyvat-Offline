package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.game.talk.exec.ExecTransSceneDummyPoint.TransferRejected;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.NpcTalkReqOuterClass.NpcTalkReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketNpcTalkRsp;

@Opcodes(PacketOpcodes.NpcTalkReq)
public class HandlerNpcTalkReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = NpcTalkReq.parseFrom(payload);

        int npcEntityId = req.getNpcEntityId() != 0 ? req.getNpcEntityId() : req.getEntityId();
        boolean accepted;
        try {
            accepted = session.getPlayer().getTalkManager()
                    .triggerTalkActionIfAccepted(req.getTalkId(), npcEntityId);
        } catch (TransferRejected rejected) {
            session.send(new PacketNpcTalkRsp(req.getNpcEntityId(), req.getTalkId(),
                    req.getEntityId(), Retcode.RET_FAIL.getNumber()));
            return;
        }
        session.send(
                new PacketNpcTalkRsp(req.getNpcEntityId(), req.getTalkId(), req.getEntityId()));
        if (accepted) {
            emu.grasscutter.game.gcg.GcgSystem.onTalk(session.getPlayer(), req.getTalkId());
        }
    }
}
