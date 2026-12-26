package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.BeginCameraSceneLookNotifyOuterClass.BeginCameraSceneLookNotify;

public final class PacketBeginCameraSceneLookNotify extends BasePacket {

    public PacketBeginCameraSceneLookNotify(BeginCameraSceneLookNotify look) {
        super(PacketOpcodes.BeginCameraSceneLookNotify);

        this.setData(look);
    }
}
