package emu.grasscutter.game.world;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.config.ConfigContainer;
import emu.grasscutter.data.server.Grid;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.scripts.SceneScriptManager;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
class SceneNearbyVisionGroupsTest {
 ConfigContainer saved;
 @BeforeEach void setup(){saved=Grasscutter.config;Grasscutter.config=new ConfigContainer();}
 @AfterEach void cleanup(){Grasscutter.config=saved;}
 static <T>T allocate(Class<T> c)throws Exception{
  var f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
  return c.cast(((sun.misc.Unsafe)f.get(null)).allocateInstance(c));
 }
 static void field(Object o,Class<?> c,String n,Object v)throws Exception{
  var f=c.getDeclaredField(n);f.setAccessible(true);f.set(o,v);
 }
 static final class Scripts extends SceneScriptManager{
  List<Grid> grids;
  Scripts(){super(null);}
  @Override public List<Grid> getGroupGrids(){return grids;}
 }
 Set<Integer> actual(int count,Position pos)throws Exception{
  var s=allocate(Scene.class);var scripts=allocate(Scripts.class);
  scripts.grids=new ArrayList<>();
  for(int i=0;i<count;i++){
   var g=new Grid();int width=Grasscutter.config.server.game.visionOptions[i].gridWidth;
   g.getGrid().put(new GridPosition(pos,width),Set.of(100+i));
   g.getGrid().put(new GridPosition(new Position(10000,0,10000),width),Set.of(200+i));
   scripts.grids.add(g);
  }
  field(s,Scene.class,"scriptManager",scripts);
  var player=allocate(Player.class);field(player,Player.class,"position",pos);
  return s.getPlayerActiveGroups(player);
 }
 @Test void authoredNearbyAndSuperNearbyAreVisibleAtExactPosition()throws Exception{
  var got=actual(6,new Position(100,0,100));assertTrue(got.containsAll(Set.of(104,105)),got.toString());
 }
 @Test void distantNearbyGroupsAreNotVisible()throws Exception{
  var got=actual(6,new Position(100,0,100));assertFalse(got.contains(204));assertFalse(got.contains(205));
 }
 @Test void ordinaryVisionLevelsRemainVisible()throws Exception{
  var got=actual(6,new Position(100,0,100));assertTrue(got.containsAll(Set.of(100,101,102)));
 }
 @Test void legacyFourGridsRemainSupported()throws Exception{
  var got=actual(4,new Position(100,0,100));assertTrue(got.containsAll(Set.of(100,101,102)));
 }
}
