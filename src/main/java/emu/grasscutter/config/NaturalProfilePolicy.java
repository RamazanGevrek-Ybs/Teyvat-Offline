package emu.grasscutter.config;

import emu.grasscutter.utils.JsonUtils;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.Grasscutter.ServerRunMode;
import emu.grasscutter.game.mail.Mail;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/** Opt-in isolated permanent F2P profile. QA/default instances keep their existing behavior. */
public final class NaturalProfilePolicy {
    public static final String DB = "teyvat_permanent_f2p";
    private static final String LOOPBACK = "127.0.0.1";
    private static final String ENABLE = "TEYVAT_PERMANENT_F2P";
    private static final String QA_ENABLE = "TEYVAT_NATURAL_QA";
    private static final String PROVISION = "TEYVAT_PERMANENT_PROVISION";
    private static final String BANNER_SHA = "TEYVAT_PRIVATE_BANNER_SHA256";
    private NaturalProfilePolicy() {}

    public static boolean enabled() {
        return applies(Grasscutter.getConfig(), flag(ENABLE) || flag(QA_ENABLE));
    }
    public static boolean applies(ConfigContainer config, boolean requested) {
        if (requested) return true;
        if (config == null || config.databaseInfo == null) return false;
        var d = config.databaseInfo;
        return d.game != null && reserved(d.game.collection)
                || d.server != null && reserved(d.server.collection);
    }
    private static boolean naturalQaAlias(String alias) {
        return alias != null && alias.matches("teyvat_qa_natural_[a-z0-9_]{1,32}");
    }
    private static boolean reserved(String alias) {
        return DB.equals(alias) || naturalQaAlias(alias);
    }
    private static boolean flag(String name) { return "1".equals(System.getenv(name)); }

    public static void requireValid(ConfigContainer config, ServerRunMode runMode) {
        boolean permanent = flag(ENABLE), qa = flag(QA_ENABLE);
        if (!applies(config, permanent || qa)) return;
        var errors = violations(config, runMode, permanent, qa,
                flag(PROVISION), System.getenv(BANNER_SHA));
        if (!errors.isEmpty())
            throw new IllegalStateException("Permanent F2P profile rejected: " + String.join(", ", errors));
    }

    /** Only field labels are returned. Never include credentials, URIs, or future banner data. */
    public static List<String> violations(ConfigContainer c, ServerRunMode runMode,
            boolean requested, boolean provisioning, String privateBannerSha) {
        return violations(c, runMode, requested, false, provisioning, privateBannerSha);
    }

    public static List<String> violations(ConfigContainer c, ServerRunMode runMode,
            boolean permanent, boolean qa, boolean provisioning, String privateBannerSha) {
        if (!applies(c, permanent || qa)) return List.of();
        var errors = new ArrayList<String>();
        try {
            require(errors, permanent ^ qa, "explicit permanent launch flag");
            require(errors, runMode == ServerRunMode.HYBRID, "hybrid local server");
            String gameAlias = c.databaseInfo.game.collection;
            String serverAlias = c.databaseInfo.server.collection;
            require(errors, gameAlias != null && gameAlias.equals(serverAlias)
                    && (permanent && !qa && DB.equals(gameAlias)
                        || qa && !permanent && naturalQaAlias(gameAlias)), "permanent database alias");
            require(errors, localMongo(c.databaseInfo.game.connectionUri) && localMongo(c.databaseInfo.server.connectionUri)
                    && c.databaseInfo.game.connectionUri.equals(c.databaseInfo.server.connectionUri), "local dedicated database endpoint");
            var s = c.server;
            var g = s.game;
            var o = g.gameOptions;
            require(errors, LOOPBACK.equals(s.http.bindAddress) && LOOPBACK.equals(s.http.accessAddress)
                    && LOOPBACK.equals(g.bindAddress) && LOOPBACK.equals(g.accessAddress), "loopback server addresses");
            require(errors, !s.http.policies.cors.enabled && !s.http.startImmediately, "no cross-origin or premature HTTP access");
            require(errors, !g.enableConsole && !s.http.webConsole.enabled && !s.logCommands
                    && !o.handbook.enable && !o.handbook.allowCommands, "no command consoles or command logging");
            require(errors, g.watchdog.enableDatabaseMonitor && !g.watchdog.enableAutoRestart, "database monitor and controlled restarts");
            require(errors, !c.account.autoCreate && c.account.useIntegrationPassword
                    && !c.account.EXPERIMENTAL_RealPassword && c.account.maxPlayer == 1,
                    "explicit single-account password login");
            require(errors, c.account.defaultPermissions != null && c.account.defaultPermissions.length == 0,
                    "no default GM grants");
            require(errors, !c.account.webRegistration || provisioning, "closed registration outside provisioning");
            require(errors, g.joinOptions.welcomeMail != null && empty(g.joinOptions.welcomeMail.items)
                    && empty(g.joinOptions.extraWelcomeMails), "no welcome items or extra mails");
            require(errors, o.storyKeys == 0 && o.miliastraStartCurrency == 0
                    && o.birthdayMail.gifts != null && o.birthdayMail.gifts.length == 0,
                    "no automatic extra currencies or story keys");
            require(errors, o.resinOptions.resinUsage && o.resinOptions.cap == 200
                    && o.resinOptions.rechargeTime == 480, "natural resin");
            require(errors, o.rates.adventureExp == 1f && o.rates.mora == 1f && o.rates.rewards == 1f
                    && o.rates.battlePassFree == 0f && o.rates.battlePassPaid == 0f, "unboosted rates");
            require(errors, o.questing.enabled && !o.questing.triggerAllOnLogin
                    && !o.unlockAllOpenStatesOnLogin && o.newAccountIntro.enabled
                    && o.mapFogEnabled && !o.tower.skipEntranceFloors, "natural quest and exploration entry");
            require(errors, o.staminaUsage && o.energyUsage && o.battlePassEnabled && !o.battlePassPaidForAll
                    && !o.trialCostumes && !o.artifactShop.enabled && !o.enableShopItems
                    && !o.iceCreature.unlimitedMaterial && o.iceCreature.areaLimitOverride == 0,
                    "no sandbox advantages");
            require(errors, !o.bannerRotation.enabled && o.bannerRotation.weaponBanners
                    && !o.bannerRotation.chronicle
                    && privateBannerSha != null && privateBannerSha.matches("[a-f0-9]{64}"),
                    "pinned private banner calendar");
        } catch (RuntimeException ex) {
            errors.add("missing or invalid required configuration");
        }
        return List.copyOf(errors);
    }
    private static void require(List<String> errors, boolean condition, String label) {
        if (!condition) errors.add(label);
    }
    private static boolean empty(Object[] array) { return array == null || array.length == 0; }
    private static boolean localMongo(String uri) {
        try {
            URI u = URI.create(uri);
            return "mongodb".equals(u.getScheme()) && LOOPBACK.equals(u.getHost())
                    && u.getPort() > 0 && u.getUserInfo() == null && u.getQuery() == null
                    && u.getFragment() == null && (u.getPath().isEmpty() || "/".equals(u.getPath()));
        } catch (RuntimeException ex) { return false; }
    }

    /** New profile only; it never reads or rewrites existing config, save or password. */
    public static ConfigContainer create(int mongoPort, int httpPort, int gamePort, boolean provisioning) {
        return createWithAlias(mongoPort,httpPort,gamePort,provisioning,DB);
    }

    public static ConfigContainer createQa(int mongoPort, int httpPort, int gamePort,
            boolean provisioning, String alias) {
        if (!naturalQaAlias(alias)) throw new IllegalArgumentException("invalid natural QA alias");
        return createWithAlias(mongoPort,httpPort,gamePort,provisioning,alias);
    }

    private static ConfigContainer createWithAlias(int mongoPort, int httpPort, int gamePort,
            boolean provisioning,String alias) {
        for (int p : new int[] {mongoPort,httpPort,gamePort})
            if (p < 1 || p > 65535) throw new IllegalArgumentException("invalid port");
        if (mongoPort == httpPort || mongoPort == gamePort || httpPort == gamePort)
            throw new IllegalArgumentException("use distinct ports");
        var c = new ConfigContainer();
        c.databaseInfo.game.collection = alias;
        c.databaseInfo.server.collection = alias;
        c.databaseInfo.game.connectionUri = "mongodb://" + LOOPBACK + ":" + mongoPort;
        c.databaseInfo.server.connectionUri = c.databaseInfo.game.connectionUri;
        var s = c.server;
        var g = s.game;
        var o = g.gameOptions;
        s.runMode = ServerRunMode.HYBRID;
        s.http.bindAddress=s.http.accessAddress=LOOPBACK;
        s.http.bindPort=s.http.accessPort=httpPort;
        g.bindAddress=g.accessAddress=LOOPBACK;
        g.bindPort=g.accessPort=gamePort;
        s.logCommands=false;
        s.http.webConsole.enabled=false;
        s.http.policies.cors.enabled=false;
        s.http.policies.cors.allowedOrigins=new String[0];
        g.enableConsole=false;
        o.handbook.enable=false;
        o.handbook.allowCommands=false;
        g.watchdog.enableDatabaseMonitor=true;
        g.watchdog.enableAutoRestart=false;
        c.account.autoCreate=false;
        c.account.useIntegrationPassword=true;
        c.account.EXPERIMENTAL_RealPassword=false;
        c.account.webRegistration=provisioning;
        c.account.defaultPermissions=new String[0];
        c.account.maxPlayer=1;
        g.joinOptions.welcomeMessage="Welcome to the natural F2P profile.";
        g.joinOptions.welcomeMail.title="Welcome";
        g.joinOptions.welcomeMail.content="Enjoy playing at your own pace. Unofficial local server based on Grasscutter.";
        g.joinOptions.welcomeMail.items=new Mail.MailItem[0];
        g.joinOptions.extraWelcomeMails=new ConfigContainer.JoinOptions.Mail[0];
        o.storyKeys=0;
        o.miliastraStartCurrency=0;
        o.birthdayMail.gifts=new ConfigContainer.GameOptions.BirthdayMailOptions.GiftItem[0];
        o.resinOptions.resinUsage=true;o.resinOptions.cap=200;o.resinOptions.rechargeTime=480;
        o.rates.adventureExp=1;o.rates.mora=1;o.rates.rewards=1;
        o.rates.battlePassFree=0;o.rates.battlePassPaid=0;
        o.questing.enabled=true;o.questing.triggerAllOnLogin=false;
        o.unlockAllOpenStatesOnLogin=false;o.newAccountIntro.enabled=true;o.mapFogEnabled=true;
        o.tower.skipEntranceFloors=false;o.staminaUsage=true;o.energyUsage=true;
        o.battlePassPaidForAll=false;o.trialCostumes=false;o.artifactShop.enabled=false;
        o.enableShopItems=false;o.iceCreature.unlimitedMaterial=false;o.iceCreature.areaLimitOverride=0;
        o.bannerRotation.enabled=false;o.bannerRotation.weaponBanners=true;o.bannerRotation.chronicle=false;
        return c;
    }

    /** Print a new configuration; caller must save it in a new, isolated runtime directory. */
    public static void main(String[] args) {
        if (args.length < 3 || args.length > 6)
            throw new IllegalArgumentException("usage: mongoPort httpPort gamePort [--provision] [--qa alias]");
        boolean provision = false;
        String qaAlias = null;
        for (int i=3;i<args.length;i++) {
            if ("--provision".equals(args[i]) && !provision) provision = true;
            else if ("--qa".equals(args[i]) && qaAlias == null && i+1<args.length) qaAlias=args[++i];
            else throw new IllegalArgumentException("invalid profile arguments");
        }
        int mongoPort=Integer.parseInt(args[0]),httpPort=Integer.parseInt(args[1]),gamePort=Integer.parseInt(args[2]);
        var config = qaAlias == null ? create(mongoPort,httpPort,gamePort,provision)
                : createQa(mongoPort,httpPort,gamePort,provision,qaAlias);
        System.out.println(JsonUtils.encode(config));
    }
}
