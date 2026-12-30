package emu.grasscutter.game.world;

import static org.junit.jupiter.api.Assertions.*;
import emu.grasscutter.ServerResourceFixture;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

/** Real file-backed claim state and failure boundaries in isolated temp directories. */
@ExtendWith(ServerResourceFixture.class)
final class ExploreClaimsPersistenceFailureTest {
    @TempDir Path folder;
    ExploreClaims open(){ return new ExploreClaims(folder.resolve("new.json"),folder.resolve("old.json")); }
    @Test void truncatedHistoryCannotBeInterpretedAsUnclaimedOrOverwritten() throws Exception {
        var file=folder.resolve("new.json");
        var corrupt="{\"2\":[10378,";
        Files.writeString(file,corrupt);
        var claims=open();
        assertTrue(claims.contains(2,10378));
        assertTrue(claims.contains(4,20000));
        assertFalse(claims.add(2,10378));
        assertEquals(corrupt,Files.readString(file));
        assertTrue(open().contains(2,10378));
    }
    @Test void malformedShapeCannotLeavePartialHistoryAfterFirstRead() throws Exception {
        var file=folder.resolve("new.json");
        var corrupt="{\"2\":[10378],\"bad\":[5]}";
        Files.writeString(file,corrupt);
        var claims=open();
        assertTrue(claims.contains(2,10378));
        assertTrue(claims.contains(4,20000));
        assertFalse(claims.add(4,20000));
        assertEquals(corrupt,Files.readString(file));
    }
    @Test void malformedLegacySharedHistoryAlsoBlocksWithoutWriting() throws Exception {
        var file=folder.resolve("old.json");
        Files.writeString(file,"{\"17\":1,");
        var claims=open();
        assertTrue(claims.contains(2,17));
        assertFalse(claims.add(2,17));
        assertFalse(Files.exists(folder.resolve("new.json")));
    }
    @Test void writeFailureAfterAdmissionRetainsMemoryAndStopsFurtherClaims() throws Exception {
        var claims=open();
        assertFalse(claims.contains(2,1)); // successful read, empty history
        var file=folder.resolve("new.json");
        Files.createDirectory(file); // deterministic target failure, no privilege assumptions
        assertTrue(claims.add(2,1)); // this caller already granted the reward
        assertTrue(claims.contains(2,1));
        assertTrue(claims.contains(2,2)); // block further fallback, not a false empty history
        assertFalse(claims.add(2,2));
        assertTrue(Files.isDirectory(file));
        try(var paths=Files.list(folder)){
            assertEquals(List.of(file),paths.toList()); // no leaked sibling temp
        }
    }
    @Test void validHistoryRoundTripAndLegacyBytesStayUnchanged() throws Exception {
        var old=folder.resolve("old.json");Files.writeString(old,"{\"17\":1}");
        var c=open();assertTrue(c.contains(2,17));
        assertTrue(c.add(2,10378));
        assertTrue(c.add(4,10379));
        assertFalse(c.add(4,10379));
        var again=open();assertTrue(again.contains(2,10378));assertTrue(again.contains(4,10379));
        assertFalse(again.contains(4,10378));
        assertEquals("{\"17\":1}",Files.readString(old));
        try(var paths=Files.list(folder)){assertEquals(2,paths.count());}
    }
}
