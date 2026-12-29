package ce;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.server.network.ServerPlayerEntity;

// Timed accents take over from sustained stances. Re-send the elapsed time to new observers.
final class Motion {
 int accent,start,duration,current,since;
 void play(ServerPlayerEntity p,int id,int ticks){
  accent=id;start=p.getServer().getTicks();duration=ticks;current=-1;
 }
 void sync(ServerPlayerEntity p,CE.State s,boolean refresh){
  int now=p.getServer().getTicks();
  int id=0;
  if(!p.isAlive()||p.isSpectator()){duration=0;}
  else if(s.chant!=null)id=17;
  else if(s.spell!=null&&s.spell.flight==0)id=s.spell.id+(s.shrine?10:0);
  else if(now-start<duration)id=accent;
  else if(s.armed)id=14;
  else if(s.fist)id=2;
  else if(s.air)id=7;
  if(id!=current){current=id;since=id==accent?start:now;}
  else if(!refresh)return;
  var packet=new CE.Msg(p.getId(),id,now-since,-11);
  ServerPlayNetworking.send(p,packet);
  for(var v:PlayerLookup.tracking(p))ServerPlayNetworking.send(v,packet);
 }
}
