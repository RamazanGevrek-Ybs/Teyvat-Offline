#!/usr/bin/env python3
"""Compile actual quest/restore/packet Java sources with explicit isolated dependency doubles."""
import hashlib
from pathlib import Path
import subprocess
import sys
import tempfile

STUBS={
"emu/grasscutter/Grasscutter.java":"""package emu.grasscutter;
public class Grasscutter {public static Logger getLogger(){return new Logger();}
 public static class Logger {public void warn(String s,Object... o){} public void debug(String s,Object... o){}}}""",
"emu/grasscutter/data/GameData.java":"""package emu.grasscutter.data;
import java.util.*; import emu.grasscutter.data.excels.world.WeatherData;
public class GameData {private static final Map<Integer,WeatherData> weather=new HashMap<>();
public static Map<Integer,WeatherData> getWeatherDataMap(){return weather;}}""",
"emu/grasscutter/game/props/ClimateType.java":"""package emu.grasscutter.game.props;
public enum ClimateType {CLIMATE_NONE(0),CLIMATE_SUNNY(1),CLIMATE_CLOUDY(2),CLIMATE_RAIN(3),CLIMATE_THUNDERSTORM(4),CLIMATE_SNOW(5),CLIMATE_MIST(6),CLIMATE_DESERT(7);
private final int value; ClimateType(int v){value=v;} public int getValue(){return value;}}""",
"emu/grasscutter/data/excels/world/WeatherData.java":"""package emu.grasscutter.data.excels.world;
import emu.grasscutter.game.props.ClimateType;
public class WeatherData {private final int scene,gadget; private final ClimateType climate; private final String profile;
public WeatherData(int s,int g,ClimateType c,String p){scene=s;gadget=g;climate=c;profile=p;}
public int getSceneID(){return scene;} public int getGadgetID(){return gadget;}
public ClimateType getDefaultClimate(){return climate;} public String getProfileName(){return profile;}}""",
"emu/grasscutter/game/quest/enums/QuestExec.java":"""package emu.grasscutter.game.quest.enums;
public enum QuestExec { QUEST_EXEC_SET_WEATHER_GADGET, QUEST_EXEC_MODIFY_WEATHER_AREA }""",
"emu/grasscutter/game/quest/QuestValueExec.java":"""package emu.grasscutter.game.quest;
import emu.grasscutter.game.quest.enums.QuestExec;
public @interface QuestValueExec { QuestExec value(); }""",
"emu/grasscutter/data/excels/quest/QuestData.java":"""package emu.grasscutter.data.excels.quest;
import java.util.*; import emu.grasscutter.game.quest.enums.QuestExec;
public class QuestData {
 private final List<QuestExecParam> begin,finish;
 public QuestData(List<QuestExecParam>b,List<QuestExecParam>f){begin=b;finish=f;}
 public List<QuestExecParam> getBeginExec(){return begin;} public List<QuestExecParam> getFinishExec(){return finish;}
 public record QuestExecParam(QuestExec type,String[] param){public QuestExec getType(){return type;}public String[] getParam(){return param;}}
}""",
"emu/grasscutter/game/quest/GameQuest.java":"""package emu.grasscutter.game.quest;
import emu.grasscutter.game.player.Player;
public class GameQuest {private final Player p; public GameQuest(Player player){p=player;}
public Player getOwner(){return p;} public int getMainQuestId(){return 21010;}public int getSubQuestId(){return 2101001;}}""",
"emu/grasscutter/game/quest/handlers/QuestExecHandler.java":"""package emu.grasscutter.game.quest.handlers;
import emu.grasscutter.data.excels.quest.QuestData;import emu.grasscutter.game.quest.GameQuest;
public abstract class QuestExecHandler {public abstract boolean execute(GameQuest q,QuestData.QuestExecParam c,String... args);}""",
"emu/grasscutter/net/packet/BasePacket.java":"""package emu.grasscutter.net.packet;
public class BasePacket { public Object data; public BasePacket(int opcode){} public void setData(Object o){data=o;} }""",
"emu/grasscutter/net/packet/PacketOpcodes.java":"""package emu.grasscutter.net.packet;
public class PacketOpcodes {public static final int SceneAreaWeatherNotify=1;}""",
"emu/grasscutter/net/proto/SceneAreaWeatherNotifyOuterClass.java":"""package emu.grasscutter.net.proto;
public class SceneAreaWeatherNotifyOuterClass {
 public record SceneAreaWeatherNotify(int weatherAreaId,int climateType,int weatherGadgetId) {
  public int getWeatherAreaId(){return weatherAreaId;} public int getClimateType(){return climateType;}
  public int getWeatherGadgetId(){return weatherGadgetId;}
  public static Builder newBuilder(){return new Builder();}
  public static class Builder {int area,climate,gadget;
   public Builder setWeatherAreaId(int a){area=a;return this;}
   public Builder setClimateType(int c){climate=c;return this;}
   public Builder setWeatherGadgetId(int g){gadget=g;return this;}
   public SceneAreaWeatherNotify build(){return new SceneAreaWeatherNotify(area,climate,gadget);}
}}}""",
"emu/grasscutter/game/player/Player.java":"""package emu.grasscutter.game.player;
import emu.grasscutter.game.props.ClimateType;import emu.grasscutter.data.GameData;
import emu.grasscutter.server.packet.send.PacketSceneAreaWeatherNotify;
import emu.grasscutter.net.proto.SceneAreaWeatherNotifyOuterClass.SceneAreaWeatherNotify;
public class Player {public int scene,weather,calls;public ClimateType climate=ClimateType.CLIMATE_SUNNY; public SceneAreaWeatherNotify packet;
 public Player(int s,int w){scene=s;weather=w;}
 public int getSceneId(){return scene;}public int getWeatherId(){return weather;}public ClimateType getClimate(){return climate;}
 public void setWeather(int w){setWeather(w,ClimateType.CLIMATE_NONE);}
 public void setWeather(int w,ClimateType c){if(c==ClimateType.CLIMATE_NONE){var d=GameData.getWeatherDataMap().get(w);if(d!=null)c=d.getDefaultClimate();}
 weather=w;climate=c;calls++;packet=(SceneAreaWeatherNotify)new PacketSceneAreaWeatherNotify(this).data;}
}""",
"emu/grasscutter/game/quest/WeatherContract.java":"""package emu.grasscutter.game.quest;
import java.util.*;import emu.grasscutter.data.GameData;import emu.grasscutter.data.excels.world.WeatherData;import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.player.Player;import emu.grasscutter.game.quest.enums.QuestExec;import emu.grasscutter.game.quest.exec.ExecSetWeatherGadget;
import emu.grasscutter.game.props.ClimateType;
import static emu.grasscutter.game.props.ClimateType.*;
public class WeatherContract {
 static int passed,failed; static final int A=2006,B=2009,G=3001;
 static final Map<Integer,WeatherData> map=GameData.getWeatherDataMap();
 static final ExecSetWeatherGadget exec=new ExecSetWeatherGadget();
 static void check(String name,Runnable test){try{test.run();System.out.println("PASS "+name);passed++;}
 catch(Throwable e){System.out.println("FAIL "+name+" "+e);failed++;}}
 static void yes(boolean value,String what){if(!value)throw new AssertionError(what);}
 static void eq(int actual,int expected,String what){yes(actual==expected,what+" actual="+actual+" expected="+expected);}
 static boolean call(Player p,int id,int flag){return exec.execute(new GameQuest(p),null,""+id,""+flag);}
 static QuestData.QuestExecParam action(int id,int flag){return new QuestData.QuestExecParam(QuestExec.QUEST_EXEC_SET_WEATHER_GADGET,new String[]{""+id,""+flag});}
 static QuestData pair(int id){return new QuestData(List.of(action(id,1)),List.of(action(id,0)));}
 static int restore(QuestData... quests){return QuestWeatherRestore.selectArea(List.of(quests),3,map::get);}
 static void packet(Player p,int area,int weather,int gadget){eq(p.packet.getWeatherAreaId(),area,"packet area");eq(p.packet.getClimateType(),weather,"packet climate");eq(p.packet.getWeatherGadgetId(),gadget,"packet gadget");}
 public static void main(String[] args){
 // Explicitly synthetic definitions with the locally observed area IDs, scene, climate,
 // gadget omission (=0) and nonblank profile presence. No actual profile/asset copied.
 map.put(A,new WeatherData(3,0,CLIMATE_MIST,"fixture-profile-a"));
 map.put(B,new WeatherData(3,0,CLIMATE_MIST,"fixture-profile-b"));
 map.put(G,new WeatherData(3,7000001,CLIMATE_CLOUDY,null));
 map.put(42,new WeatherData(3,0,null,"fixture"));
 map.put(43,new WeatherData(3,0,CLIMATE_MIST,null));
 map.put(44,new WeatherData(3,0,CLIMATE_NONE,"fixture"));
 map.put(45,new WeatherData(3,-1,CLIMATE_MIST,"fixture"));
 map.put(46,new WeatherData(0,0,CLIMATE_MIST,"fixture"));
 check("actual_finish_pair_area_only",()->{Player p=new Player(3,A);
  boolean off=call(p,A,0),on=call(p,B,1);yes(off&&on,"finish pair returned "+off+"/"+on);
  eq(p.weather,B,"selected");eq(p.calls,2,"updates");packet(p,B,6,0);});
 check("area_only_late_cleanup",()->{Player p=new Player(4,A);yes(call(p,A,0),"cleanup refused");eq(p.weather,0,"clear");packet(p,0,1,0);});
 check("area_only_wrong_scene_activation",()->{Player p=new Player(4,0);yes(!call(p,B,1),"must defer");eq(p.calls,0,"no change");});
 check("unknown_area_rejected",()->{Player p=new Player(3,0);yes(!call(p,999999,1),"must reject unknown");eq(p.calls,0,"no change");});
 for(int id:new int[]{42,43,44,45,46})check("incomplete_area_"+id,()->{Player p=new Player(3,0);yes(!call(p,id,1),"must reject incomplete");eq(p.calls,0,"no change");});
 check("existing_gadget_activation",()->{Player p=new Player(3,0);yes(call(p,G,1),"valid gadget");packet(p,G,2,7000001);});
 check("existing_gadget_late_cleanup",()->{Player p=new Player(4,G);yes(call(p,G,0),"cleanup");packet(p,0,1,0);});
 check("paired_area_only_recovery",()->{eq(restore(pair(B)),B,"recovery");});
 check("finish_only_not_replayed",()->{eq(restore(new QuestData(List.of(),List.of(action(A,0),action(B,1)))),0,"no restore");});
 check("competing_area_only_and_gadget",()->{eq(restore(pair(B),pair(G)),0,"ambiguous");});
 check("incomplete_area_only_not_restored",()->{eq(restore(pair(42)),0,"no restore");});
 check("valid_gadget_restore",()->{eq(restore(pair(G)),G,"restore");});
 check("foreign_area_packet_has_no_leak",()->{Player p=new Player(4,B);p.setWeather(B);packet(p,0,1,0);eq(p.weather,B,"stored selection");});
 System.out.printf("PASS=%d FAIL=%d TOTAL=%d%n",passed,failed,passed+failed);if(failed!=0)System.exit(1);
 }
}""",
}

PATHS=[
"emu/grasscutter/game/quest/exec/ExecSetWeatherGadget.java",
"emu/grasscutter/game/quest/QuestWeatherRestore.java",
"emu/grasscutter/server/packet/send/PacketSceneAreaWeatherNotify.java",
"emu/grasscutter/game/quest/QuestWeatherAreaSupport.java",
]


def main():
    if len(sys.argv) != 2:
        print("usage: python3 weather_area_contract.py <src/main/java root>",file=sys.stderr)
        return 2
    source_root=Path(sys.argv[1])
    sources=dict(STUBS)
    for index,path in enumerate(PATHS):
        p=source_root/path
        if index==3 and not p.exists():
            continue
        exact=p.read_bytes()
        print(f"{p.name} SHA256={hashlib.sha256(exact).hexdigest()}",flush=True)
        sources[path]=exact
    with tempfile.TemporaryDirectory(prefix="weather-contract-") as temp:
        root=Path(temp);files=[]
        for name,data in sources.items():
            p=root/"src"/name;p.parent.mkdir(parents=True,exist_ok=True)
            p.write_bytes(data.encode() if isinstance(data,str) else data);files.append(str(p))
        out=root/"classes";out.mkdir()
        compiled=subprocess.run(["java","--module","jdk.compiler/com.sun.tools.javac.Main","-d",str(out),*files],timeout=30)
        if compiled.returncode:return compiled.returncode
        print("Actual exec, restore and packet source compiled with isolated dependency doubles",flush=True)
        return subprocess.run(["java","-cp",str(out),"emu.grasscutter.game.quest.WeatherContract"],timeout=20).returncode

if __name__=="__main__":
    sys.exit(main())
