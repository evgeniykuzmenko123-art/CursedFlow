package ce;
import net.minecraft.world.World;
import net.minecraft.util.math.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.LivingEntity;
import java.util.*;

// The original sections (including block entity NBT) stay in the save.
// Render workers read an immutable snapshot; overlapping fields are independent.
public final class Hollow {
 private record Zone(Object token,World world,Vec3d center){}
 private static volatile Zone[] zones=new Zone[0];
 static synchronized void set(Object token,World world,Vec3d center){
  var copy=new ArrayList<Zone>();
  for(var z:zones)if(z.token!=token)copy.add(z);
  if(center!=null)copy.add(new Zone(token,world,center));
  zones=copy.toArray(Zone[]::new);
 }
 static synchronized void clear(boolean client){
  zones=Arrays.stream(zones).filter(z->z.world.isClient!=client).toArray(Zone[]::new);
 }
 public static boolean air(World w,BlockPos p){
  for(var z:zones)if((w==null?z.world.isClient:z.world==w)&&z.center.squaredDistanceTo(p.getX()+.5,p.getY()+.5,p.getZ()+.5)<=256)return true;
  return false;
 }
 static void release(Domain d,Vec3d c){
  ServerWorld w=d.world;
  set(d,null,null);
  for(var e:w.getEntitiesByClass(LivingEntity.class,new Box(c,c).expand(17),v->v.isAlive()&&!v.isSpectator()&&!v.noClip)){
   var box=e.getBoundingBox().contract(.0001);
   boolean restored=false;
   for(var pos:BlockPos.iterate(BlockPos.ofFloored(box.minX,box.minY,box.minZ),BlockPos.ofFloored(box.maxX,box.maxY,box.maxZ))){
    if(c.squaredDistanceTo(pos.toCenterPos())<=256&&!w.getBlockState(pos).isAir()){restored=true;break;}
   }
   if(!restored||!w.getBlockCollisions(e,box).iterator().hasNext())continue;
   // Prefer the nearest free landing on the same column.
   for(int i=1;i<=36;i++){
    double y=Math.floor(e.getY())+i;
    if(y+e.getHeight()>w.getTopY())break;
    var next=box.offset(0,y-e.getY(),0);
    if(w.getBlockCollisions(e,next).iterator().hasNext()||w.containsFluid(next))continue;
    e.requestTeleport(e.getX(),y,e.getZ());e.fallDistance=0;break;
   }
  }
 }
}
