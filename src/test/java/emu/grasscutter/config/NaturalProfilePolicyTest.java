package emu.grasscutter.config;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.Grasscutter.ServerRunMode;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.command.CommandMap;
import emu.grasscutter.game.mail.Mail;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.managers.ResinManager;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class NaturalProfilePolicyTest {
    private static final String SHA="a".repeat(64);
    private static ConfigContainer profile(){return NaturalProfilePolicy.create(27041,18081,22121,false);}
    private static List<String> validate(ConfigContainer c){return NaturalProfilePolicy.violations(c,ServerRunMode.HYBRID,true,false,SHA);}
    @Test void generatedProfileIsSafeAndQaDefaultsAreUnaffected(){
        var c=profile();assertEquals(List.of(),validate(c));
        var decoded=emu.grasscutter.utils.JsonUtils.decode(emu.grasscutter.utils.JsonUtils.encode(c),ConfigContainer.class);
        assertEquals(List.of(),validate(decoded));
        var qa=new ConfigContainer();assertFalse(NaturalProfilePolicy.applies(qa,false));
        assertEquals(List.of(),NaturalProfilePolicy.violations(qa,ServerRunMode.HYBRID,false,false,null));
        assertEquals(8,qa.server.game.gameOptions.storyKeys);
        assertTrue(qa.server.game.joinOptions.welcomeMail.items.length>0);
    }
    @Test void rejectsWrongDbAndMissingExplicitFlag(){
        var c=profile();c.databaseInfo.server.collection="qa_copy";
        assertTrue(validate(c).contains("permanent database alias"));
        c=profile();assertTrue(NaturalProfilePolicy.violations(c,ServerRunMode.HYBRID,false,false,SHA).contains("explicit permanent launch flag"));
    }
    @Test void naturalQaAliasCannotBeUsedAsPermanentOrViceVersa(){
        var qa=NaturalProfilePolicy.createQa(27042,18082,22122,true,"teyvat_qa_natural_restore_abc");
        assertTrue(NaturalProfilePolicy.applies(qa,false));
        assertEquals(List.of(),NaturalProfilePolicy.violations(qa,ServerRunMode.HYBRID,false,true,true,SHA));
        assertTrue(NaturalProfilePolicy.violations(qa,ServerRunMode.HYBRID,true,false,true,SHA).contains("permanent database alias"));
        assertTrue(NaturalProfilePolicy.violations(profile(),ServerRunMode.HYBRID,false,true,false,SHA).contains("permanent database alias"));
        assertTrue(NaturalProfilePolicy.violations(qa,ServerRunMode.HYBRID,true,true,true,SHA).contains("explicit permanent launch flag"));
        assertThrows(IllegalArgumentException.class,()->NaturalProfilePolicy.createQa(27042,18082,22122,false,NaturalProfilePolicy.DB));
    }
    @Test void rejectsExternalBindExternalMongoAndNonHybrid(){
        var c=profile();c.server.http.bindAddress="0.0.0.0";c.databaseInfo.game.connectionUri="mongodb://example.invalid:27017";
        var e=NaturalProfilePolicy.violations(c,ServerRunMode.GAME_ONLY,true,false,SHA);
        assertTrue(e.contains("loopback server addresses"));assertTrue(e.contains("local dedicated database endpoint"));assertTrue(e.contains("hybrid local server"));
    }
    @Test void rejectsWelcomeGrantExtraMailsAndCurrencyKeys(){
        var c=profile();var g=c.server.game;g.joinOptions.welcomeMail.items=new Mail.MailItem[]{new Mail.MailItem(201,10)};
        g.joinOptions.extraWelcomeMails=new ConfigContainer.JoinOptions.Mail[]{new ConfigContainer.JoinOptions.Mail()};
        g.gameOptions.storyKeys=8;g.gameOptions.miliastraStartCurrency=10;
        assertTrue(validate(c).contains("no welcome items or extra mails"));
        assertTrue(validate(c).contains("no automatic extra currencies or story keys"));
    }
    @Test void rejectsGmAndOpenRegistrationOutsideProvision(){
        var c=profile();c.account.defaultPermissions=new String[]{"*"};c.account.autoCreate=true;c.account.webRegistration=true;c.server.game.enableConsole=true;c.server.http.webConsole.enabled=true;
        var errors=validate(c);
        assertTrue(errors.contains("no command consoles or command logging"));assertTrue(errors.contains("no default GM grants"));assertTrue(errors.contains("explicit single-account password login"));assertTrue(errors.contains("closed registration outside provisioning"));
        var provision=NaturalProfilePolicy.create(27041,18081,22121,true);
        assertEquals(List.of(),NaturalProfilePolicy.violations(provision,ServerRunMode.HYBRID,true,true,SHA));
    }
    @Test void rejectsSandboxTogglesBoostedRatesAndFreeResin(){
        var c=profile();var g=c.server.game.gameOptions;g.resinOptions.resinUsage=false;g.rates.rewards=2f;g.unlockAllOpenStatesOnLogin=true;g.artifactShop.enabled=true;
        var errors=validate(c);assertTrue(errors.contains("natural resin"));assertTrue(errors.contains("unboosted rates"));assertTrue(errors.contains("natural quest and exploration entry"));assertTrue(errors.contains("no sandbox advantages"));
    }
    @Test void rejectsUnpinnedBannerAndInvalidPortConfig(){
        var c=profile();c.server.game.gameOptions.bannerRotation.enabled=true;
        assertTrue(NaturalProfilePolicy.violations(c,ServerRunMode.HYBRID,true,false,null).contains("pinned private banner calendar"));
        assertThrows(IllegalArgumentException.class,()->NaturalProfilePolicy.create(27041,27041,22121,false));
        assertThrows(IllegalArgumentException.class,()->NaturalProfilePolicy.create(0,18081,22121,false));
    }
    @Test void commandsAreRejectedBeforeDispatchForBothPlayerAndConsole() {
        var config=Grasscutter.getConfig();
        String oldGame=config.databaseInfo.game.collection,oldServer=config.databaseInfo.server.collection;
        config.databaseInfo.game.collection=NaturalProfilePolicy.DB;config.databaseInfo.server.collection=NaturalProfilePolicy.DB;
        try {
            var player=new Player(){@Override public void dropMessage(Object message){out.add(String.valueOf(message));}
                @Override public emu.grasscutter.game.Account getAccount(){throw new AssertionError("command guard should not inspect account");}
            };
            var map=new CommandMap();
            map.invoke(player,null,"gm quest skip all");
            map.invoke(player,null,"give 201 999");
            map.invoke(null,null,"give 201 999");
            assertEquals(2,out.size());assertTrue(out.stream().allMatch(m->m.contains("disabled")));
        } finally {config.databaseInfo.game.collection=oldGame;config.databaseInfo.server.collection=oldServer;out.clear();}
    }
    private final List<String> out=new ArrayList<>();
    @Test void naturalResinDailyPurchaseCapSixAndQaCapRemains(){
        var config=Grasscutter.getConfig();var opts=emu.grasscutter.config.Configuration.GAME_OPTIONS.resinOptions;boolean oldEnabled=opts.resinUsage;
        String oldGame=config.databaseInfo.game.collection,oldServer=config.databaseInfo.server.collection;
        try {
            opts.resinUsage=true;config.databaseInfo.game.collection=NaturalProfilePolicy.DB;
            config.databaseInfo.server.collection=NaturalProfilePolicy.DB;
            var p=new Player(){@Override public emu.grasscutter.game.inventory.Inventory getInventory(){throw new AssertionError("no double/over-cap payment");}};
            p.setResinBuyCount(6);var manager=new ResinManager(p);
            assertEquals(6,manager.getClientResinBuyCount());
            assertEquals(Retcode.RET_RESIN_BOUGHT_COUNT_EXCEEDED_VALUE,manager.buy());
            assertFalse(manager.payHcoinRewardClaim());
            config.databaseInfo.game.collection="qa_test";config.databaseInfo.server.collection="qa_test";
            assertEquals(5,manager.getClientResinBuyCount());p.setResinBuyCount(15);assertEquals(6,manager.getClientResinBuyCount());
        }finally{opts.resinUsage=oldEnabled;config.databaseInfo.game.collection=oldGame;config.databaseInfo.server.collection=oldServer;}
    }
}
