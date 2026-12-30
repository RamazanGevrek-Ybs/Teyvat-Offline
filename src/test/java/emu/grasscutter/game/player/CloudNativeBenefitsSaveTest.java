package emu.grasscutter.game.player;

import static org.junit.jupiter.api.Assertions.*;
import com.mongodb.client.MongoClients;
import dev.morphia.Morphia;
import dev.morphia.mapping.MapperOptions;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.database.DatabaseHelper;
import emu.grasscutter.database.DatabaseManager;
import emu.grasscutter.database.MorphiaDocuments;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketCardProductRewardNotify;
import java.time.*;
import java.util.*;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;

/** Synthetic balance/receipt and pity records in an owned loopback Mongo. No real players or banners. */
@ExtendWith(ServerResourceFixture.class)
@EnabledIfSystemProperty(named="qa.phase", matches="write|read")
final class CloudNativeBenefitsSaveTest {
    static final String URI="mongodb://127.0.0.1:29018/?serverSelectionTimeoutMS=3000";
    static final String DB="teyvat_qa_cloud_benefits_fixture";
    static final int UID=991801;
    static final LocalDate START=LocalDate.of(2026,9,1);
    static Date day(long offset){return Date.from(START.plusDays(offset).atStartOfDay(ZoneId.systemDefault()).toInstant());}
    static final class RecordingSession extends GameSession {
        int cards;
        RecordingSession(){super(null);}
        @Override public void send(BasePacket p){if(p instanceof PacketCardProductRewardNotify) cards++;}
    }
    @Test @SuppressWarnings("removal")
    void journaledWelkinAndSeparatePityPersist() throws Exception {
        String phase=System.getProperty("qa.phase");
        assertTrue(Player.offlineWelkinEnabled(),"explicit synthetic QA Welkin gate required");
        try(var client=MongoClients.create(URI)){
            var db=client.getDatabase(DB);
            assertEquals(System.getProperty("qa.mongo.version"),db.runCommand(new Document("buildInfo",1)).getString("version"));
            var ds=Morphia.createDatastore(client,DB,MapperOptions.builder().storeEmpties(true).storeNulls(false).build());
            ds.getMapper().map(Player.class);
            var field=DatabaseManager.class.getDeclaredField("gameDatastore");field.setAccessible(true);field.set(null,ds);
            var session=new RecordingSession();
            if(phase.equals("write")){
                assertEquals(0,db.getCollection("players").countDocuments());
                var player=new Player();player.setUid(UID);
                var team=Player.class.getDeclaredField("teamManager");team.setAccessible(true);team.set(player,new TeamManager(player));player.setSession(session);
                player.getProperties().put(PlayerProperty.PROP_PLAYER_HCOIN.getId(),0);
                player.getProperties().put(PlayerProperty.PROP_PLAYER_MCOIN.getId(),0);
                player.getGachaInfo().getEventCharacterBanner().setPity5(35);
                player.getGachaInfo().getEventCharacterBanner().setFailedFeaturedItemPulls(5,1);
                player.getGachaInfo().getEventWeaponBanner().setPity5(16);
                player.getGachaInfo().getEventWeaponBanner().setFailedChosenItemPulls(1);
                ds.save(player);
                player.getTodayMoonCard(day(0));
                assertEquals(1,session.cards); assertBalance(player,90,300,1);
                player.getTodayMoonCard(day(0));
                assertEquals(1,session.cards); assertBalance(player,90,300,1);
                assertRaw(db,90,300,1);
            } else {
                var doc=db.getCollection("players").find(new Document("_id",UID)).first();assertNotNull(doc);
                var player=MorphiaDocuments.fromDocument(ds,Player.class,doc);
                player.setSession(session);
                assertBalance(player,90,300,1);
                // Verify the persisted counters, not an asserted gacha draw or future roster.
                assertEquals(35,player.getGachaInfo().getEventCharacterBanner().getPity5());
                assertEquals(1,player.getGachaInfo().getEventCharacterBanner().getFailedFeaturedItemPulls(5));
                assertEquals(16,player.getGachaInfo().getEventWeaponBanner().getPity5());
                assertEquals(1,player.getGachaInfo().getEventWeaponBanner().getFailedChosenItemPulls());
                player.getTodayMoonCard(day(0));assertEquals(0,session.cards);assertBalance(player,90,300,1);
                player.getTodayMoonCard(day(3));assertEquals(1,session.cards);assertBalance(player,180,300,2);
                player.getTodayMoonCard(day(2));assertEquals(1,session.cards);assertBalance(player,180,300,2);
                player.getTodayMoonCard(day(30));assertEquals(2,session.cards);assertBalance(player,270,600,3);
                player.getTodayMoonCard(day(30));assertEquals(2,session.cards);assertBalance(player,270,600,3);
                assertRaw(db,270,600,3);
            }
            assertTrue(DatabaseHelper.shutdownWriters(Duration.ofSeconds(15)).completed());
            assertEquals(1,db.getCollection("players").countDocuments());
            System.out.println("QA_JOURNALED_WELKIN_AND_PITY_"+phase.toUpperCase()+"_PASS");
        }
    }
    static void assertBalance(Player player,int primos,int crystals,int entries){
        assertEquals(primos,player.getPrimogems());assertEquals(crystals,player.getCrystals());
        assertEquals(entries,player.getMoonCardGetTimes().size());
    }
    static void assertRaw(com.mongodb.client.MongoDatabase db,int primos,int crystals,int entries){
        var doc=db.getCollection("players").find(new Document("_id",UID)).first();assertNotNull(doc);
        var props=doc.get("properties",Document.class);assertNotNull(props);
        assertEquals(primos,props.getInteger(Integer.toString(PlayerProperty.PROP_PLAYER_HCOIN.getId())));
        assertEquals(crystals,props.getInteger(Integer.toString(PlayerProperty.PROP_PLAYER_MCOIN.getId())));
        assertEquals(entries,doc.getList("moonCardGetTimes",Date.class).size());
    }
}
