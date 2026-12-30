package emu.grasscutter.game.home.farm;
import static org.junit.jupiter.api.Assertions.*;
import com.mongodb.client.MongoClients;
import dev.morphia.Morphia;
import dev.morphia.mapping.MapperOptions;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.database.MorphiaDocuments;
import emu.grasscutter.game.home.GameHome;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import java.util.List;

/** Real production Morphia codec options, no datastore queries, writes, index creation or Mongo service. */
@ExtendWith(ServerResourceFixture.class)
final class HomeCropBsonCompatibilityTest {
    @Test @SuppressWarnings("removal")
    void oldDocumentWithoutReceiptRemainsCompatible() {
        try (var client=MongoClients.create("mongodb://127.0.0.1:1/?serverSelectionTimeoutMS=100&connectTimeoutMS=100")) {
            var ds=Morphia.createDatastore(client,"codec_only_fixture",MapperOptions.builder().storeEmpties(true).storeNulls(false).build());
            ds.getMapper().map(HomeCrop.class);
            var old=new Document("sceneId",2007).append("fieldGuid",123).append("index",2)
                    .append("seedId",99101).append("gatherId",99102).append("sownAt",1000);
            var crop=MorphiaDocuments.fromDocument(ds,HomeCrop.class,old);
            assertEquals(2007,crop.getSceneId());
            assertEquals(123,crop.getFieldGuid());
            assertEquals(2,crop.getIndex());
            assertEquals(99101,crop.getSeedId());
            assertEquals(99102,crop.getGatherId());
            assertEquals(1000,crop.getSownAt());
            assertNull(crop.getPickedPoints());
            assertFalse(crop.wasPicked(0));
            var encoded=MorphiaDocuments.toDocument(ds,crop);
            assertFalse(encoded.containsKey("pickedPoints"));
        }
    }
    @Test @SuppressWarnings("removal")
    void embeddedReceiptRoundTripPreservesOnlyCollectedPoint() {
        try (var client=MongoClients.create("mongodb://127.0.0.1:1/?serverSelectionTimeoutMS=100&connectTimeoutMS=100")) {
            var ds=Morphia.createDatastore(client,"codec_only_fixture",MapperOptions.builder().storeEmpties(true).storeNulls(false).build());
            ds.getMapper().map(GameHome.class,HomeCrop.class);
            var home=GameHome.create(991231);
            var crop=new HomeCrop(2007,456,1,99101,99102,1000);
            assertTrue(crop.recordPicked(0));
            home.getCrops().add(crop);
            var doc=MorphiaDocuments.toDocument(ds,home);
            var embedded=doc.getList("crops",Document.class).getFirst();
            assertEquals(List.of(0),embedded.getList("pickedPoints",Integer.class));
            var restored=MorphiaDocuments.fromDocument(ds,GameHome.class,doc);
            assertEquals(1,restored.getCrops().size());
            var recovered=restored.getCrops().getFirst();
            assertTrue(recovered.wasPicked(0));
            assertFalse(recovered.wasPicked(1));
            assertFalse(recovered.recordPicked(0));
            assertTrue(recovered.recordPicked(1));
            assertEquals(456,recovered.getFieldGuid());
            assertEquals(99101,recovered.getSeedId());
            assertEquals(1000,recovered.getSownAt());
        }
    }
}
