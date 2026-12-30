package emu.grasscutter.game;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.config.NaturalProfilePolicy;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.inventory.Inventory;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.utils.JsonUtils;
import emu.grasscutter.utils.objects.HandbookBody.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerResourceFixture.class)
class NaturalHandbookGuardTest {
    static final int UID=991991;
    static final int ITEM=991992;
    // Synthetic fixture only, never a real account token.
    static final String FIXTURE_KEY="synthetic-test-only";
    static final class Fixture extends Player {
        int granted;
        ActionReason reason;
        final Inventory bag=new Inventory(this) {
            @Override public boolean addItem(GameItem item,ActionReason action) {
                granted+=item.getCount();reason=action;return true;
            }
        };
        @Override public Inventory getInventory(){return bag;}
        @Override public String getSessionKey(){return FIXTURE_KEY;}
    }
    @FunctionalInterface interface Checked {void run(Fixture p) throws Exception;}
    static void profile(String alias, Checked operation) throws Exception {
        var d=Grasscutter.getConfig().databaseInfo;
        var oldGame=d.game.collection;var oldServer=d.server.collection;
        var installed=Grasscutter.class.getDeclaredField("gameServer");
        installed.setAccessible(true);var previousServer=installed.get(null);
        var itemMap=GameData.getItemDataMap();
        var previousItem=itemMap.put(ITEM,JsonUtils.decode(
                "{\"id\":"+ITEM+",\"itemType\":\"ITEM_MATERIAL\",\"stackLimit\":999}",ItemData.class));
        var server=TestPlayers.server();
        var p=new Fixture();p.setUid(UID);
        var session=new GameSession(server);session.setState(GameSession.SessionState.ACTIVE);session.setPlayer(p);
        server.getPlayers().put(UID,p);
        try{
            installed.set(null,server);d.game.collection=alias;d.server.collection=alias;
            operation.run(p);
        }finally{
            installed.set(null,previousServer);d.game.collection=oldGame;d.server.collection=oldServer;
            if(previousItem==null)itemMap.remove(ITEM);else itemMap.put(ITEM,previousItem);
        }
    }
    static String request(String fields){
        return "{\"player\":\""+UID+"\",\"playerToken\":\""+FIXTURE_KEY+"\","+fields+"}";
    }
    static GiveItem item(){
        return JsonUtils.decode(request("\"item\":\""+ITEM+"\",\"amount\":3"),GiveItem.class);
    }
    @Test void naturalPermanentItemGiftDenied() throws Exception {
        profile(NaturalProfilePolicy.DB,p->{
            assertTrue(HandbookActions.isAuthenticated(p,FIXTURE_KEY));
            assertEquals(403,HandbookActions.giveItem(item()).getStatus());
            assertEquals(0,p.granted);
        });
    }
    @Test void naturalQaAvatarGrantDenied() throws Exception {
        profile("teyvat_qa_natural_handbook_fixture",p->{
            var request=JsonUtils.decode(request("\"avatar\":\"991993\""),GrantAvatar.class);
            assertEquals(403,HandbookActions.grantAvatar(request).getStatus());
        });
    }
    @Test void naturalPermanentTeleportDeniedBeforeWorldAccess() throws Exception {
        profile(NaturalProfilePolicy.DB,p->{
            var request=JsonUtils.decode(request("\"scene\":\"3\""),TeleportTo.class);
            assertEquals(403,HandbookActions.teleportTo(request).getStatus());
        });
    }
    @Test void naturalQaSpawnDeniedBeforeSceneAccess() throws Exception {
        profile("teyvat_qa_natural_handbook_fixture",p->{
            var request=JsonUtils.decode(request("\"entity\":\"991994\""),SpawnEntity.class);
            assertEquals(403,HandbookActions.spawnEntity(request).getStatus());
        });
    }
    @Test void ordinaryAuthenticatedHandbookStillGrantsSyntheticItem() throws Exception {
        profile("ordinary_handbook_fixture",p->{
            assertTrue(HandbookActions.isAuthenticated(p,FIXTURE_KEY));
            assertEquals(200,HandbookActions.giveItem(item()).getStatus());
            assertEquals(3,p.granted);assertEquals(ActionReason.Gm,p.reason);
        });
    }
}
