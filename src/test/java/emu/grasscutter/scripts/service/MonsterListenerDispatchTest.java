package emu.grasscutter.scripts.service;

import emu.grasscutter.scripts.listener.ScriptMonsterListener;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class MonsterListenerDispatchTest {
    @Test void aDeathListenerCanDetachItselfWithoutDroppingNextRegisteredListener() {
        var service=new ScriptMonsterSpawnService(null);
        var calls=new ArrayList<String>();
        var self=new AtomicReference<ScriptMonsterListener>();
        self.set(monster->{calls.add("first");service.removeMonsterDeadListener(self.get());});
        service.addMonsterDeadListener(self.get());
        service.addMonsterDeadListener(monster->calls.add("second"));
        assertDoesNotThrow(()->service.onMonsterDead(null));
        assertEquals(List.of("first","second"),calls);
        service.onMonsterDead(null);assertEquals(List.of("first","second","second"),calls);
    }
    @Test void newListenerIsNotPublishedIntoAnAlreadyRunningCallbackPass() {
        var service=new ScriptMonsterSpawnService(null);
        var calls=new ArrayList<String>();
        ScriptMonsterListener newListener=monster->calls.add("new");
        var once=new java.util.concurrent.atomic.AtomicBoolean();
        service.addMonsterCreatedListener(monster->{calls.add("old");if(once.compareAndSet(false,true))service.addMonsterCreatedListener(newListener);});
        service.addMonsterCreatedListener(monster->calls.add("other"));
        assertDoesNotThrow(()->service.onMonsterCreatedListener.forEach(l->l.onNotify(null)));
        assertEquals(List.of("old","other"),calls);
        service.onMonsterCreatedListener.forEach(l->l.onNotify(null));
        assertEquals(List.of("old","other","old","other","new"),calls);
    }
    @Test void listenerOrderAndRemovalBeforeDispatchRemainUnchanged() {
        var service=new ScriptMonsterSpawnService(null);
        var calls=new ArrayList<Integer>();
        ScriptMonsterListener first=monster->calls.add(1),second=monster->calls.add(2),third=monster->calls.add(3);
        for(var l:List.of(first,second,third))service.addMonsterDeadListener(l);
        service.removeMonsterDeadListener(second);
        service.onMonsterDead(null);assertEquals(List.of(1,3),calls);
        service.onMonsterDeadListener.clear();service.onMonsterDead(null);assertEquals(List.of(1,3),calls);
    }
}
