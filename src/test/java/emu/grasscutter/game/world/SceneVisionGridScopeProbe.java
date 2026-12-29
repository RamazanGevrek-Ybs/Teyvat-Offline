package emu.grasscutter.game.world;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.server.Grid;
import emu.grasscutter.utils.JsonUtils;
import java.nio.file.Path;
import java.util.*;
public final class SceneVisionGridScopeProbe {
 static Set<Integer> visible(List<Grid> grids,Position p,int limit){
  var s=new HashSet<Integer>();
  for(int i=0;i<Math.min(limit,grids.size());i++)s.addAll(grids.get(i).getNearbyGroups(i,p));
  return s;
 }
 static double pct(long[] a,double f){var b=a.clone();Arrays.sort(b);return b[(int)Math.ceil(b.length*f)-1];}
 public static void main(String[] a){
  try {
   var grids=JsonUtils.loadToList(Path.of(a[0]),Grid.class);
   if(grids.size()!=6)throw new IllegalStateException("expected six runtime grid levels");
   // Deterministic sampled occupied authored grid cells, not uniform area coverage.
   List<GridPosition> cells=new ArrayList<>(grids.get(0).getGrid().keySet());
   cells.sort(Comparator.comparingInt(GridPosition::getX).thenComparingInt(GridPosition::getZ));
   Collections.shuffle(cells,new Random(20261229));
   List<Position> points=cells.stream().limit(500).map(c->new Position((c.getX()+0.5f)*c.getWidth(),0,(c.getZ()+0.5f)*c.getWidth())).toList();
   for(var p:points){visible(grids,p,4);visible(grids,p,6);}
   long[] old=new long[points.size()],fresh=new long[points.size()],added=new long[points.size()],aN=new long[points.size()],bN=new long[points.size()];
   int affected=0;
   for(int i=0;i<points.size();i++){
    var p=points.get(i);Set<Integer> x,y;
    if(i%2==0){long t=System.nanoTime();x=visible(grids,p,4);old[i]=System.nanoTime()-t;t=System.nanoTime();y=visible(grids,p,6);fresh[i]=System.nanoTime()-t;}
    else {long t=System.nanoTime();y=visible(grids,p,6);fresh[i]=System.nanoTime()-t;t=System.nanoTime();x=visible(grids,p,4);old[i]=System.nanoTime()-t;}
    if(!y.containsAll(x))throw new IllegalStateException("legacy visibility lost");
    aN[i]=x.size();bN[i]=y.size();added[i]=y.size()-x.size();if(added[i]>0)affected++;
   }
   System.out.printf(Locale.ROOT,"GRID_SCOPE n=%d affected=%d old_mean=%.3f new_mean=%.3f added_mean=%.3f added_p95=%.0f added_max=%d old_med_us=%.3f old_p95_us=%.3f new_med_us=%.3f new_p95_us=%.3f%n",points.size(),affected,Arrays.stream(aN).average().orElse(0),Arrays.stream(bN).average().orElse(0),Arrays.stream(added).average().orElse(0),pct(added,.95),Arrays.stream(added).max().orElse(0),pct(old,.5)/1000,pct(old,.95)/1000,pct(fresh,.5)/1000,pct(fresh,.95)/1000);
   System.exit(0);
  }catch(Throwable e){e.printStackTrace();System.exit(1);}
 }
}
