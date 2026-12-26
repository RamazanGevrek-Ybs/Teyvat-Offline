package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.HomePlantFieldNotifyOuterClass.HomePlantFieldNotify;
import emu.grasscutter.net.proto.HomePlantFieldDataOuterClass.HomePlantFieldData;

public class PacketHomePlantFieldNotify extends BasePacket {
    public PacketHomePlantFieldNotify(HomePlantFieldData field) {
        super(PacketOpcodes.HomePlantFieldNotify);
        this.setData(HomePlantFieldNotify.newBuilder().setField(field).build());
    }
}
