#!/usr/bin/env python3
"""Compile an exact ResinManager source with isolated contract doubles; no game, network or DB."""
import hashlib
from pathlib import Path
import subprocess
import sys
import tempfile

STUBS = {
    "emu/grasscutter/config/Configuration.java": """package emu.grasscutter.config;
public final class Configuration {
 public static final Options GAME_OPTIONS = new Options();
 public static class Options { public final ResinOptions resinOptions = new ResinOptions(); }
 public static class ResinOptions { public boolean resinUsage=true; public int cap=200; public int rechargeTime=480; }
}""",
    "emu/grasscutter/game/player/BasePlayerManager.java": """package emu.grasscutter.game.player;
public class BasePlayerManager {
 protected final Player player;
 public BasePlayerManager(Player player) { this.player=player; }
}""",
    "emu/grasscutter/game/player/Player.java": """package emu.grasscutter.game.player;
import emu.grasscutter.game.props.*;
import java.util.*;
public class Player {
 public int resin, refresh, packets, buys;
 public boolean reject;
 public Integer adjusted;
 private final Inventory inventory=new Inventory();
 private final Map<Integer,Integer> states=new HashMap<>();
 public int getProperty(PlayerProperty prop) { return prop==PlayerProperty.PROP_PLAYER_RESIN ? resin : 0; }
 public boolean setProperty(PlayerProperty prop,int requested) {
  if(prop!=PlayerProperty.PROP_PLAYER_RESIN) return true;
  if(reject) return false;
  int value=adjusted==null?requested:adjusted;
  if(value<0 || value>2000) return false;
  resin=value; return true;
 }
 public int getNextResinRefresh(){ return refresh; }
 public void setNextResinRefresh(int value){ refresh=value; }
 public int getUid(){ return 1; }
 public void sendPacket(Object packet){ packets++; }
 public BattlePass getBattlePassManager(){ return null; }
 public Inventory getInventory(){ return inventory; }
 public Map<Integer,Integer> getOpenStates(){return states;}
 public int getResinBuyCount(){return buys;}
 public void setResinBuyCount(int b){buys=b;}
 public static class Inventory { public boolean payItem(int id,int amount){return true;} }
 public static class BattlePass {public void triggerMission(WatcherTriggerType t,int id,int spent){}}
}""",
    "emu/grasscutter/game/props/PlayerProperty.java": """package emu.grasscutter.game.props;
public enum PlayerProperty { PROP_PLAYER_RESIN,PROP_PLAYER_WAIT_SUB_HCOIN }""",
    "emu/grasscutter/game/props/WatcherTriggerType.java": """package emu.grasscutter.game.props;
public enum WatcherTriggerType { TRIGGER_COST_MATERIAL }""",
    "emu/grasscutter/game/props/ActionReason.java": """package emu.grasscutter.game.props;
public enum ActionReason { BuyResin }""",
    "emu/grasscutter/game/inventory/GameItem.java": """package emu.grasscutter.game.inventory;
public class GameItem { public GameItem(int id,int count){} }""",
    "emu/grasscutter/net/proto/RetcodeOuterClass.java": """package emu.grasscutter.net.proto;
public class RetcodeOuterClass { public static class Retcode {
 public static final int RET_RESIN_OPENSTATE_OFF_VALUE=1, RET_RESIN_BOUGHT_COUNT_EXCEEDED_VALUE=2, RET_HCOIN_NOT_ENOUGH_VALUE=3;
}}""",
    "emu/grasscutter/utils/Utils.java": """package emu.grasscutter.utils;
public class Utils { public static int getCurrentSeconds(){return 100;} }""",
    "emu/grasscutter/Grasscutter.java": """package emu.grasscutter;
public class Grasscutter { public static Logger getLogger(){return new Logger();}
 public static class Logger {public void warn(String message,Object... args){}}
}""",
    "emu/grasscutter/server/packet/send/PacketResinChangeNotify.java": """package emu.grasscutter.server.packet.send;
public class PacketResinChangeNotify {public PacketResinChangeNotify(Object player){}}""",
    "emu/grasscutter/server/packet/send/PacketOpenStateChangeNotify.java": """package emu.grasscutter.server.packet.send;
public class PacketOpenStateChangeNotify {public PacketOpenStateChangeNotify(int key,int value){}}""",
    "emu/grasscutter/server/packet/send/PacketPlayerPropNotify.java": """package emu.grasscutter.server.packet.send;
public class PacketPlayerPropNotify {public PacketPlayerPropNotify(Object player,Object prop){}}""",
    "emu/grasscutter/server/packet/send/PacketItemAddHintNotify.java": """package emu.grasscutter.server.packet.send;
public class PacketItemAddHintNotify {public PacketItemAddHintNotify(Object item,Object reason){}}""",
    "ResinAddHarness.java": """import emu.grasscutter.game.managers.ResinManager;
import emu.grasscutter.game.player.Player;
import static emu.grasscutter.config.Configuration.GAME_OPTIONS;
public final class ResinAddHarness {
 static int passed, failed;
 static void check(String name, int before, int add, boolean reject, Integer adjusted, boolean enabled,
                   int expectedValue,int expectedRefresh,int expectedPackets) {
  GAME_OPTIONS.resinOptions.resinUsage=enabled;
  Player p=new Player();
  p.resin=before; p.refresh=12345; p.reject=reject; p.adjusted=adjusted;
  new ResinManager(p).addResin(add);
  boolean ok=p.resin==expectedValue && p.refresh==expectedRefresh && p.packets==expectedPackets;
  System.out.printf("%s %s value=%d refresh=%d notify=%d (expected %d/%d/%d)%n",
    ok?"PASS":"FAIL",name,p.resin,p.refresh,p.packets,expectedValue,expectedRefresh,expectedPackets);
  if(ok)passed++; else failed++;
 }
 public static void main(String[] args) {
  check("cancelled_cross_cap",180,60,true,null,true,180,12345,0);
  check("adjusted_below_cap",180,60,false,190,true,190,12345,1);
  check("accepted_over_cap",180,60,false,null,true,240,0,1);
  check("accepted_below_cap",100,60,false,null,true,160,12345,1);
  check("accepted_exact_cap",140,60,false,null,true,200,0,1);
  check("resin_usage_disabled",180,60,false,null,false,180,12345,0);
  System.out.printf("PASS=%d FAIL=%d TOTAL=%d%n",passed,failed,passed+failed);
  if(failed!=0)System.exit(1);
 }
}""",
}


def main():
    if len(sys.argv) != 2:
        print("usage: python3 resin_add_contract.py <exact ResinManager.java>", file=sys.stderr)
        return 2
    actual = Path(sys.argv[1]).read_bytes()
    print("source SHA256="+hashlib.sha256(actual).hexdigest(), flush=True)
    with tempfile.TemporaryDirectory(prefix="resin-contract-") as temp:
        root = Path(temp)
        files = []
        for name, data in {**STUBS, "emu/grasscutter/game/managers/ResinManager.java": actual}.items():
            p = root / "src" / name
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_bytes(data.encode() if isinstance(data, str) else data)
            files.append(str(p))
        out = root / "classes"
        out.mkdir()
        # javac is not necessarily installed as a CLI; the JDK compiler module is enough.
        cmd = ["java", "--module", "jdk.compiler/com.sun.tools.javac.Main", "-d", str(out), *files]
        compiled = subprocess.run(cmd, timeout=30)
        if compiled.returncode:
            return compiled.returncode
        print("Full exact manager source compiled against isolated contract doubles", flush=True)
        return subprocess.run(["java", "-cp", str(out), "ResinAddHarness"], timeout=20).returncode


if __name__ == "__main__":
    sys.exit(main())
