import java.util.*;

/**
 * Source-extracted differential control-flow probe for the actual public
 * SceneScriptManager.refreshGroupSuite(int,int) method. All collaborators here are STUBS.
 * Method bodies below were extracted from the pinned source and its narrow proposed edit.
 * This is neither a compiled real server class nor a scene/gameplay test.
 */
public final class SuiteAckSourceProbe {
    static final class Grasscutter {
        static Logger getLogger() { return new Logger(); }
    }
    static final class Logger {
        void debug(String text,Object...args) {}
    }
    record PacketGroupSuiteNotify(int groupId,int suiteId) {}
    static final class Scene {
        List<PacketGroupSuiteNotify> sent=new ArrayList<>();
        int getId(){return 3;}
        void broadcastPacket(PacketGroupSuiteNotify p){sent.add(p);}
    }
    static final class Group {
        int suites;
        Group(int n){suites=n;}
        Object getSuiteByIndex(int id){return id>=1 && id<=suites ? this : null;}
    }
    static final class Instance {
        Group group;
        Instance(int n){group=new Group(n);}
        Group getLuaGroup(){return group;}
    }
    abstract static class Fixture {
        final Scene scene=new Scene();
        Instance instance;
        int returned, calls, requested;
        Fixture(int suites,int result){instance=new Instance(suites);returned=result;}
        Scene getScene(){return scene;}
        Instance getGroupInstanceById(int group){return instance;}
        Group getGroupById(int group){return instance==null?null:instance.getLuaGroup();}
        int refreshGroup(Instance i,int requestedSuite,boolean excludePrev){
            calls++;requested=requestedSuite;return returned;
        }
        abstract boolean refreshGroupSuite(int groupId,int suiteId);
    }
    static final class Baseline extends Fixture {
        Baseline(int suites,int result){super(suites,result);}
    public boolean refreshGroupSuite(int groupId, int suiteId) {
        var targetGroupInstance = getGroupInstanceById(groupId);
        if (targetGroupInstance == null) {
            getGroupById(groupId); // Load the group, this ensures an instance is created and the if
            // neccesary
            // unloaded, but the suite data is stored
            targetGroupInstance = getGroupInstanceById(groupId);
            Grasscutter.getLogger()
                    .debug(
                            "Tried to refresh group suite {} in an unloaded and uncached group {} in scene {}.",
                            suiteId,
                            groupId,
                            getScene().getId());
            if (targetGroupInstance == null) return false;
        }
        Grasscutter.getLogger().debug("Refreshing group {} suite {}", groupId, suiteId);
        suiteId =
                refreshGroup(
                        targetGroupInstance,
                        suiteId,
                        false); // If suiteId is zero, the value of suiteId changes
        scene.broadcastPacket(new PacketGroupSuiteNotify(groupId, suiteId));

        return true;
    }
    }
    static final class Candidate extends Fixture {
        Candidate(int suites,int result){super(suites,result);}
    public boolean refreshGroupSuite(int groupId, int suiteId) {
        var targetGroupInstance = getGroupInstanceById(groupId);
        if (targetGroupInstance == null) {
            getGroupById(groupId); // Load the group, this ensures an instance is created and the if
            // neccesary
            // unloaded, but the suite data is stored
            targetGroupInstance = getGroupInstanceById(groupId);
            Grasscutter.getLogger()
                    .debug(
                            "Tried to refresh group suite {} in an unloaded and uncached group {} in scene {}.",
                            suiteId,
                            groupId,
                            getScene().getId());
            if (targetGroupInstance == null) return false;
        }
        Grasscutter.getLogger().debug("Refreshing group {} suite {}", groupId, suiteId);
        int requestedSuiteId = suiteId;
        suiteId =
                refreshGroup(
                        targetGroupInstance,
                        suiteId,
                        false); // If suiteId is zero, the value of suiteId changes
        // The lower-level refresh may deliberately defer a valid suite (return 0).
        // Reject only a positive suite that is still absent after its reload attempt.
        if (suiteId <= 0 && requestedSuiteId > 0) {
            var group = targetGroupInstance.getLuaGroup();
            if (group == null || group.getSuiteByIndex(requestedSuiteId) == null) return false;
        }
        scene.broadcastPacket(new PacketGroupSuiteNotify(groupId, suiteId));

        return true;
    }
    }
    record Case(String name,int suites,int applied,int requested,boolean expected,int expectedPackets,int expectedPacketSuite) {}
    static List<Case> cases=List.of(
        new Case("missing positive after attempted reload",1,0,2,false,0,-1),
        new Case("valid positive deliberately delayed",2,0,2,true,1,0),
        new Case("zero reset resolves actual initial suite",2,1,0,true,1,1),
        new Case("zero reset unresolved preserved (not verified)",2,0,0,true,1,0),
        new Case("positive applied",2,2,2,true,1,2)
    );
    static boolean runCase(Fixture f,Case c) {
        boolean actual=f.refreshGroupSuite(901,c.requested());
        int sent=f.scene.sent.size();
        int packetSuite=sent==0?-1:f.scene.sent.get(0).suiteId();
        boolean pass=actual==c.expected() && sent==c.expectedPackets()
            && packetSuite==c.expectedPacketSuite() && f.calls==1 && f.requested==c.requested();
        System.out.println((pass?"PASS":"FAIL")+": "+c.name()+" result="+actual+" packets="+sent+" suite="+packetSuite);
        return pass;
    }
    public static void main(String[] args) {
        int baseline=0,candidate=0;
        System.out.println("BASELINE exact method body, stub collaborators");
        for(Case c:cases) if(runCase(new Baseline(c.suites(),c.applied()),c))baseline++;
        System.out.println("CANDIDATE proposed method body, same stubs");
        for(Case c:cases) if(runCase(new Candidate(c.suites(),c.applied()),c))candidate++;
        System.out.println("BASELINE "+baseline+"/"+cases.size()+" CANDIDATE "+candidate+"/"+cases.size());
        if(baseline!=cases.size()-1 || candidate!=cases.size())throw new AssertionError("unexpected differential result");
    }
}
