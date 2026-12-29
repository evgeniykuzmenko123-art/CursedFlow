package ce;
import java.util.*;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.*;

public final class Barrier {
 static final Map<Integer,Vec3d> clientCenters=new HashMap<>();
 static double distance(int x,int y,int z){return x*x+(y+.5)*(y+.5)+z*z;}
 static boolean shell(int x,int y,int z){
  double q=distance(x,y,z);
  return q>15.65*15.65&&q<=16.75*16.75;
 }
 static boolean floor(int x,int z){return x*x+z*z<=256;}
 public static List<VoxelShape> collisions(Entity e,Box box){
  List<VoxelShape> result=null;
  if(e.getWorld().isClient){
   for(var c:clientCenters.values())result=append(result,c,box);
  }else for(var s:CE.states.values()){
   Domain d=s.domain;
   if(d.world==e.getWorld()&&d.solid())result=append(result,d.center,box);
  }
  return result;
 }
 static List<VoxelShape> append(List<VoxelShape> out,Vec3d c,Box box){
  if(!box.intersects(c.x-17,c.y-17,c.z-17,c.x+17,c.y+17,c.z+17))return out;
  Box b=box.offset(-c.x,-c.y,-c.z);
  for(int x=Math.max(-16,MathHelper.floor(b.minX+.5));x<=Math.min(16,MathHelper.floor(b.maxX+.5));x++)
   for(int z=Math.max(-16,MathHelper.floor(b.minZ+.5));z<=Math.min(16,MathHelper.floor(b.maxZ+.5));z++)
    for(int y=Math.max(-17,MathHelper.floor(b.minY));y<=Math.min(16,MathHelper.floor(b.maxY));y++){
     if(!(y==-2&&floor(x,z))&&!shell(x,y,z))continue;
     Box block=new Box(x-.5,y,z-.5,x+.5,y+1,z+.5);
     if(!block.intersects(b))continue;
     if(out==null)out=new ArrayList<>();
     out.add(VoxelShapes.cuboid(block.offset(c)));
    }
  return out;
 }
}
