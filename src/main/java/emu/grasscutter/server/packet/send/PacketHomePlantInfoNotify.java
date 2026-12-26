package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.HomePlantInfoNotifyOuterClass.HomePlantInfoNotify;
import emu.grasscutter.net.proto.HomePlantFieldDataOuterClass.HomePlantFieldData;
import java.util.List;

public class PacketHomePlantInfoNotify extends BasePacket {
    public PacketHomePlantInfoNotify(List<HomePlantFieldData> fields) {
        super(PacketOpcodes.HomePlantInfoNotify);
        this.setData(HomePlantInfoNotify.newBuilder().addAllFieldList(fields).build());
    }
}
