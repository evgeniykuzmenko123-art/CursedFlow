package ce;
import java.util.*;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.*;
import static java.lang.Math.*;

final class Tiles {
 record Face(Vec3d center,Vec3d a,Vec3d b,Vec3d normal){}
 static final List<Face> outside=new ArrayList<>(),floor=new ArrayList<>();
 static final Vec3d X=new Vec3d(1,0,0),Y=new Vec3d(0,1,0),Z=new Vec3d(0,0,1);
 static {
  for(int x=-16;x<=16;x++)for(int z=-16;z<=16;z++){

   if(Barrier.floor(x,z))floor.add(new Face(new Vec3d(x,-.986,z),X,Z,Y));
   for(int y=-17;y<=16;y++)if(Barrier.shell(x,y,z)){
    for(Direction dir:Direction.values()){
     int i=dir.getOffsetX(),j=dir.getOffsetY(),k=dir.getOffsetZ();
     if(Barrier.distance(x+i,y+j,z+k)<=16.75*16.75)continue;
     Vec3d n=new Vec3d(i,j,k);
     outside.add(new Face(new Vec3d(x,y+.5,z).add(n.multiply(.5)),i!=0?Y:X,k!=0?Y:Z,n));
    }
   }
  }
 }
 static void draw(VertexConsumer b,MatrixStack.Entry m,Vec3d at,double radius){
  boolean inside=at.length()<=radius;
  double scale=inside?1:radius/16;
  for(var f:inside?floor:outside){
   if(inside&&f.center.horizontalLengthSquared()>radius*radius)continue;
   double x=at.x+f.center.x*scale,y=at.y+f.center.y*scale,z=at.z+f.center.z*scale;
   if(!inside&&x*f.normal.x+y*f.normal.y+z*f.normal.z>=0)continue;
   tile(b,m,f,x,y,z,.502*scale,0xff000000);
  }
 }
 static void tile(VertexConsumer b,MatrixStack.Entry m,Face f,double x,double y,double z,double size,int col){
  for(int i=0;i<4;i++){
   double a=i==1||i==2?size:-size,c=i<2?-size:size;
   b.vertex(m,(float)(x+a*f.a.x+c*f.b.x),(float)(y+a*f.a.y+c*f.b.y),(float)(z+a*f.a.z+c*f.b.z))
    .color(col).texture(.5f,.5f).overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(15728880).normal(m,0,1,0);
  }
 }
}
