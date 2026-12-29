package emu.grasscutter.game.gacha;
import com.google.gson.*;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.utils.Utils;
import java.nio.file.*;
import java.util.*;

/** Read-only count-only private calendar preflight; no native account or game. */
public class PrivateCalendarResourcePreflight {
 record Meta(String type,String material,int rarity,boolean useOnGain,boolean gainOp,boolean avatarExists){}
 static final Map<Integer,Meta> meta=new HashMap<>();
 static final Set<Integer> ids=new HashSet<>(),missing=new HashSet<>(),badType=new HashSet<>(),badRank=new HashSet<>(),badGain=new HashSet<>();
 static String str(JsonArray a,int i){return a.get(i).isJsonNull()?null:a.get(i).getAsString();}
 static void observe(int[] pool,int rarity){
  for(int id:pool){
   if(!ids.contains(id)){missing.add(id);continue;}
   Meta m=meta.get(id);
   if(m==null){badType.add(id);continue;}
   if(m.rarity()!=rarity)badRank.add(id);
   boolean avatar="MATERIAL_AVATAR".equals(m.material());
   if(!avatar&&!"ITEM_WEAPON".equals(m.type()))badType.add(id);
   if(avatar&&(!(m.useOnGain()||m.gainOp())||!m.avatarExists()))badGain.add(id);
  }
 }
 static int[] strip(GachaBanner b,int[] raw,int[] featured){return b.isAutoStripRateUpFromFallback()?Utils.setSubtract(raw,featured):raw;}
 public static void main(String[] args){
  try{
   Files.createDirectories(Path.of("resources/BinOutput")); Files.createDirectories(Path.of("resources/ExcelBinOutput"));
   Class.forName("emu.grasscutter.Grasscutter");
   var root=JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject(); var gson=new Gson();
   for(var id:root.getAsJsonArray("item_ids"))ids.add(id.getAsInt());
   for(var el:root.getAsJsonArray("gacha")){
    var a=el.getAsJsonArray();int id=a.get(0).getAsInt();
    var m=new Meta(str(a,1),str(a,2),a.get(3).getAsInt(),a.get(4).getAsBoolean(),a.get(5).getAsBoolean(),a.get(6).getAsBoolean());
    meta.put(id,m);
    var o=new JsonObject();o.addProperty("id",id);o.addProperty("itemType",m.type());o.addProperty("materialType",m.material());o.addProperty("rankLevel",m.rarity());
    GameData.getItemDataMap().put(id,gson.fromJson(o,ItemData.class));
   }
   var list=PrivateBannerCalendar.load(Path.of(args[1]),args[2],false);GachaEpitomizedCompanionHelper.loadGlobalPools();
   int cases=0,passed=0,failed=0,linked=0,costBad=0;Set<Integer> phases=new TreeSet<>();
   for(var b:list){
    b.ensureFallback4Pools();
    if(b.getScheduleId()==5098||b.getScheduleId()==5099){linked++;continue;}
    if(b.getBannerType()!=GachaBanner.BannerType.STANDARD&&b.getBannerType()!=GachaBanner.BannerType.BEGINNER)phases.add(b.getBeginTime());
    var targets=new HashSet<Integer>();targets.add(0);
    if(b.hasEpitomized())for(int id:b.getRateUpItems5())if(b.isValidEpitomizedWish(id))targets.add(id);
    for(int wish:targets){
     var f4=GachaEpitomizedCompanionHelper.resolveRateUp4(b,wish);var f5=b.getRateUpItems5();
     var a4=strip(b,b.getFallbackItems4Pool1(),f4);var w4=strip(b,b.getFallbackItems4Pool2(),f4);var a5=strip(b,b.getFallbackItems5Pool1(),f5);var w5=strip(b,b.getFallbackItems5Pool2(),f5);
     observe(b.getFallbackItems3(),3);observe(f4,4);observe(f5,5);observe(a4,4);observe(w4,4);observe(a5,5);observe(w5,5);
     if(a4.length==0&&w4.length==0)observe(GachaBanner.DEFAULT_FALLBACK_ITEMS_4_POOL_2,4);
     if(a5.length==0&&w5.length==0)observe(GachaBanner.DEFAULT_FALLBACK_ITEMS_5_POOL_2,5);
     for(int times:new int[]{1,10}){
      cases++;var cost=b.getCost(times);if(cost.getCount()<=0||!ids.contains(cost.getId()))costBad++;
      if(cost.getCount()>0&&PrivateBannerCalendar.validRewardPools(ids::contains,cost.getId(),wish,b.getFallbackItems3(),f4,f5,a4,w4,a5,w5))passed++;else failed++;
     }
    }
   }
   long first=phases.stream().findFirst().orElseThrow();
   int active=(int)list.stream().filter(b->b.isActiveAt(first)).count();
   boolean ok=failed+linked+badGain.size()+badType.size()+badRank.size()==0;
   var out=new LinkedHashMap<String,Object>();
   out.put("state",ok?"METADATA_PREFLIGHT_PASS":"METADATA_PREFLIGHT_BLOCKED");out.put("catalog_item_count",ids.size());out.put("normalized_gacha_rows",meta.size());out.put("calendar_rows",list.size());out.put("provisional_phase_count",phases.size());out.put("active_at_first_provisional_phase",active);out.put("linked_rows_not_evaluated",linked);out.put("cost_cases",cases);out.put("guard_pass",passed);out.put("guard_fail",failed);out.put("invalid_cost_cases",costBad);out.put("missing_unique_drawable_items",missing.size());out.put("invalid_rarity_unique",badRank.size());out.put("invalid_type_unique",badType.size());out.put("invalid_avatar_gain_unique",badGain.size());out.put("derived_four_star_character_count",GachaEpitomizedCompanionHelper.getAllFourStarCharacters().length);out.put("derived_four_star_weapon_count",GachaEpitomizedCompanionHelper.getAllFourStarWeapons().length);
   System.out.println("SUMMARY "+gson.toJson(out));if(!ok)System.exit(3);
  }catch(Throwable e){System.out.println("SUMMARY {\"state\":\"PREFLIGHT_ERROR\",\"error_class\":\""+e.getClass().getSimpleName()+"\"}");System.exit(2);}
 }
}
