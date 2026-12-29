package emu.grasscutter.utils;
import static emu.grasscutter.utils.QaNativeSceneSequence.Phase.*;
public class QaNativeSceneSequenceFixture {
 static void a(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
 var q=new QaNativeSceneSequence.Sequence();q.begin(1200);a(!q.admissible(1200,5000,INIT,true));q.ready(1201);a(!q.admissible(1200,5000,INIT,true));q.ready(1200);a(!q.admissible(1200,0,INIT,true));a(!q.admissible(1200,5000,INIT,false));a(!q.admissible(1200,6000,DONE,true));a(q.admissible(1200,5000,INIT,true));q.completed(1200,5000,INIT);a(!q.admissible(1200,5000,INIT,true));a(q.admissible(1200,6000,DONE,true));q.completed(1200,6000,DONE);a(q.admissible(1200,7000,POST,true));q.completed(1200,7000,POST);a(!q.admissible(1200,7000,POST,true));q.begin(1300);q.ready(1300);a(!q.admissible(1300,1200,INIT,true));a(!q.admissible(1300,5000,INIT,true));a(q.admissible(1300,5100,INIT,true));q.completed(1300,5100,INIT);a(!q.admissible(1300,6000,DONE,true));a(q.admissible(1300,6100,DONE,true));q.completed(1300,6100,DONE);a(!q.admissible(1300,7000,POST,true));a(q.admissible(1300,7100,POST,true));a(!QaNativeSceneSequence.admits(null,null,1,INIT));System.out.println("PASS 18 sequence controls (synthetic), no strict ACK fabricated"); }
}
