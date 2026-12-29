package emu.grasscutter.game.theater;

import static org.junit.jupiter.api.Assertions.*;

import dev.morphia.annotations.Entity;
import java.util.HashMap;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The database knows saved classes by their simple name: two with one name stop every login. */
public class TheaterEntityNamesTest {
    @Test
    public void everySavedClassHasItsOwnName() {
        var names = new HashMap<String, Class<?>>();
        for (var outer :
                List.of(
                        TheaterRun.class,
                        TheaterRecord.class,
                        TheaterReview.class,
                        TheaterSupport.class)) {
            assertTrue(outer.isAnnotationPresent(Entity.class));
            assertNull(names.put(outer.getSimpleName(), outer));
            for (var inner : outer.getDeclaredClasses())
                if (inner.isAnnotationPresent(Entity.class))
                    assertNull(names.put(inner.getSimpleName(), inner), inner.getName());
        }
    }
}
