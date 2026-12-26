package emu.grasscutter.server.packet.recv;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HandlerGetCityReputationInfoReqTest {
    @Test
    void readsTheCityFromTheRequestSeenInTheLog() throws Exception {
        // 7.3: city id in field 10 (7.2 sent hex=2001, field 4, for Hertha in Mondstadt).
        assertEquals(1, HandlerGetCityReputationInfoReq.cityId(new byte[] {0x50, 0x01}));
        assertEquals(0, HandlerGetCityReputationInfoReq.cityId(new byte[0]));
    }
}
