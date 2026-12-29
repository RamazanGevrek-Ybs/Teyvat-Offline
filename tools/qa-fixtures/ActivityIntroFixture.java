import emu.grasscutter.game.activity.ActivityManager;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.born.BornIntroGate;
import emu.grasscutter.server.packet.recv.HandlerGetActivityInfoReq;
import emu.grasscutter.server.packet.send.PacketGetActivityInfoRsp;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.proto.GetActivityInfoReqOuterClass.GetActivityInfoReq;
import emu.grasscutter.net.proto.GetActivityInfoRspOuterClass.GetActivityInfoRsp;
import emu.grasscutter.net.proto.ActivityInfoOuterClass.ActivityInfo;
import java.util.*;
import sun.misc.Unsafe;
public class ActivityIntroFixture {
 static final Unsafe u;
 static {try{var f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);u=(Unsafe)f.get(null);}catch(Exception e){throw new RuntimeException(e);}}
 static class S extends GameSession {Player p; List<BasePacket> sent; boolean connected; S(){super(null);}public Player getPlayer(){return p;}public boolean isConnected(){return connected;}public void send(BasePacket b){sent.add(b);}}
 static class A extends ActivityManager {A(){super(null);} @Override public ActivityInfo getInfoProtoByActivityId(int i){return i==7?ActivityInfo.getDefaultInstance():null;}}
 static S session(int id)throws Exception {S s=(S)u.allocateInstance(S.class);s.p=(Player)u.allocateInstance(Player.class);s.p.setUid(id);s.sent=new ArrayList<>();s.connected=true;return s;}
 static void req(S s,int id)throws Exception {new HandlerGetActivityInfoReq().handle(s,new byte[0],GetActivityInfoReq.newBuilder().addActivityIdList(id).build().toByteArray());}
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 public static void main(String[] argv)throws Exception {
   if(argv.length>0 && argv[0].equals("red")){try{new PacketGetActivityInfoRsp(Set.of(7),null);throw new AssertionError("baseline did not reproduce");}catch(NullPointerException expected){System.out.println("BASELINE_NPE_REPRODUCED");return;}}
   var failed=GetActivityInfoRsp.parseFrom(new PacketGetActivityInfoRsp(Set.of(7),null).getData());check(failed.getRetcode()!=0&&failed.getActivityInfoListCount()==0,"explicit failure");
   S s=session(90001);BornIntroGate.armNativeIntro(s);req(s,7);req(s,9);check(s.sent.isEmpty(),"defer before manager initialization");var f=Player.class.getDeclaredField("activityManager");f.setAccessible(true);f.set(s.p,u.allocateInstance(A.class));BornIntroGate.markWorldLoginComplete(s);check(s.sent.size()==2,"resume both requests");check(GetActivityInfoRsp.parseFrom(s.sent.get(0).getData()).getActivityInfoListCount()==1,"known activity");check(GetActivityInfoRsp.parseFrom(s.sent.get(1).getData()).getActivityInfoListCount()==0,"unknown still ignored");req(s,7);check(s.sent.size()==3,"ready dispatch");
   S stale=session(90002);BornIntroGate.armNativeIntro(stale);req(stale,7);stale.connected=false;BornIntroGate.markWorldLoginComplete(stale);check(stale.sent.isEmpty(),"disconnected drop");
   S old=session(90003),replacement=session(90003);BornIntroGate.armNativeIntro(old);req(old,7);BornIntroGate.markWorldLoginComplete(replacement);check(old.sent.isEmpty()&&replacement.sent.isEmpty(),"no stale delivery to different session");
   S bounded=session(90004);BornIntroGate.armNativeIntro(bounded);for(int i=0;i<17;i++)req(bounded,7);check(bounded.sent.size()==1,"bounded queue overflow failure response");check(GetActivityInfoRsp.parseFrom(bounded.sent.get(0).getData()).getRetcode()!=0,"overflow explicit failure");
   System.out.println("PASS: failure, deferred two, normal dispatch, disconnect, replacement, queue bound");
 }
}
