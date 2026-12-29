package emu.grasscutter.utils;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.server.game.GameSession;
import java.util.*;

/** Diagnostic compatibility path for the explicitly isolated, connected native QA player.
 *  The real 7.3 client supplies a nonzero transformed token; the upstream init/done handlers
 *  do not validate it as a raw server token. Preserve strict raw checks everywhere else.
 *  Sequence correlation is not equivalent to validated wire-token authority. */
public final class QaNativeSceneSequence {
    public enum Phase { INIT, DONE, POST }
    static final class Sequence {
        int current, step;
        boolean ready;
        final ArrayDeque<Integer> oldServerTokens = new ArrayDeque<>();
        final EnumMap<Phase,ArrayDeque<Integer>> oldWire = new EnumMap<>(Phase.class);
        final EnumMap<Phase,Integer> currentWire = new EnumMap<>(Phase.class);
        Sequence() { for (var p : Phase.values()) oldWire.put(p,new ArrayDeque<>()); }
        private static void remember(ArrayDeque<Integer> q,int value) {
            if(value!=0) q.addLast(value);
            while(q.size()>16) q.removeFirst();
        }
        void begin(int token) {
            if(current==token && current!=0) return;
            remember(oldServerTokens,current);
            currentWire.forEach((phase,value)->remember(oldWire.get(phase),value));
            currentWire.clear(); current=token; step=0; ready=false;
        }
        void ready(int token) { if(current==token && token!=0) ready=true; }
        boolean admissible(int server,int wire,Phase phase,boolean expectedState) {
            return ready && current==server && server!=0 && wire!=0 && expectedState
                && step==phase.ordinal() && !oldServerTokens.contains(wire)
                && !oldWire.get(phase).contains(wire);
        }
        void completed(int server,int wire,Phase phase) {
            if(current==server && ready && step==phase.ordinal()) {currentWire.put(phase,wire);step++;}
        }
    }
    private static final Map<GameSession,Sequence> sessions=new WeakHashMap<>();
    private QaNativeSceneSequence(){}
    private static boolean enabled(Player p,GameSession s){
        return QaEventTrace.enabledFor(p) && s!=null && s.getPlayer()==p && s.isConnected();
    }
    public static synchronized void begin(Player p){
        var s=p==null?null:p.getSession();if(!enabled(p,s))return;
        sessions.computeIfAbsent(s,k->new Sequence()).begin(p.getEnterSceneToken());
    }
    public static synchronized void ready(Player p){
        var s=p==null?null:p.getSession();if(!enabled(p,s))return;
        var q=sessions.get(s);if(q!=null)q.ready(p.getEnterSceneToken());
    }
    public static synchronized boolean admits(Player p,GameSession s,int wire,Phase phase){
        if(!enabled(p,s)||p.getScene()==null)return false;
        var q=sessions.get(s); if(q==null)return false;
        boolean state=switch(phase){case INIT -> p.getSceneLoadState()==SceneLoadState.LOADING;
            case DONE -> p.getSceneLoadState()==SceneLoadState.INIT;
            case POST -> p.getSceneLoadState()==SceneLoadState.LOADED;};
        return q.admissible(p.getEnterSceneToken(),wire,phase,state);
    }
    public static synchronized void completed(Player p,GameSession s,int wire,Phase phase){
        if(!enabled(p,s))return;var q=sessions.get(s);if(q==null)return;
        int server=p.getEnterSceneToken();q.completed(server,wire,phase);
        // Only ephemeral scene correlation scalars, not authentication tokens or packet payload.
        QaEventTrace.note(p,QaEventTrace.Kind.SCENE_NATIVE_WIRE,phase.ordinal(),server,wire);
    }
}
