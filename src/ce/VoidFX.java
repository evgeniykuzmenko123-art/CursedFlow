package ce;
import java.util.*;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import static java.lang.Math.*;
import static ce.Orbs.*;

final class VoidFX {
 static class Field{Limitless.Pulse pulse;int stale,elapsed;boolean intro,cleared;net.minecraft.client.render.entity.model.PlayerEntityModel<net.minecraft.client.network.AbstractClientPlayerEntity> model;}
 static final Map<Integer,Field> fields=new HashMap<>();
 static void receive(Limitless.Pulse p){
  if(p.stage()==5){restore(fields.remove(p.owner()));return;}
  Field f=fields.computeIfAbsent(p.owner(),k->new Field());
  if(f.pulse==null)f.intro=p.age()==0;f.pulse=p;f.stale=0;sync(f);
 }
 static void sync(Field f){
  var p=f.pulse;
  if(p.rank()>0)return;
  if(p.age()+f.stale>=20){
   Barrier.clientCenters.put(p.owner(),p.pos());
   if(!f.cleared&&Client.mc()!=null&&Client.mc().world!=null){
    f.cleared=true;
    var w=Client.mc().world;
    if(p.age()<25){
     var parts=new ArrayList<Terrain.Piece>();
     var c=net.minecraft.util.math.BlockPos.ofFloored(p.pos());
     for(var pos:net.minecraft.util.math.BlockPos.iterate(c.add(-11,-2,-11),c.add(11,7,11))){
      var state=w.getBlockState(pos);
      if(state.isAir()||state.isLiquid()||state.hasBlockEntity()||pos.getY()<c.getY()-1)continue;
      if(w.random.nextInt(4)==0)parts.add(new Terrain.Piece(pos.toImmutable(),net.minecraft.block.Block.getRawIdFromState(state)));
      if(parts.size()>=80)break;
     }
     Fragments.receive(new Terrain.Debris(p.pos(),9,parts));
    }
    Hollow.set(f,w,p.pos());refresh(p.pos());
   }
  }
  else Barrier.clientCenters.remove(p.owner());
 }
 static void refresh(Vec3d center){
  if(Client.mc().world==null)return;
  var c=net.minecraft.util.math.BlockPos.ofFloored(center);
  int x=c.getX(),y=c.getY(),z=c.getZ();
  Client.mc().worldRenderer.scheduleBlockRenders(x-17,y-17,z-17,x+17,y+17,z+17);
 }
 static void restore(Field f){
  if(f==null)return;
  Barrier.clientCenters.remove(f.pulse.owner());
  if(f.cleared){Hollow.set(f,null,null);refresh(f.pulse.pos());}
 }
 static void tick(){
  fields.values().removeIf(f->{
   f.elapsed++;
   if(++f.stale>16||f.pulse.rank()==0&&f.stale+f.pulse.age()>=Domain.LIFE){restore(f);return true;}
   sync(f);return false;
  });
 }
 static Vec3d unit(double y,double a){double h=sqrt(max(0,1-y*y));return new Vec3d(h*cos(a),y,h*sin(a));}
 static final Vec3d[][] sky=new Vec3d[25][49];
 static final Vec3d[] stars=new Vec3d[920];
 static {
  for(int j=0;j<=24;j++)for(int i=0;i<=48;i++)sky[j][i]=unit(sin(PI*(j-12)/24),PI*i/24);
  for(int k=0;k<stars.length;k++)stars[k]=unit(1-2*(k+.5)/stars.length,k*2.399963);
 }
 static Vec3d radial(Vec3d x,Vec3d y,double a,double radius){return x.multiply(cos(a)*radius).add(y.multiply(sin(a)*radius));}
 static void draw(VertexConsumer b,MatrixStack.Entry m,Vec3d camera,float delta){
  for(Field f:fields.values()){
   var p=f.pulse;double t=p.age()+f.stale+delta,r=Domain.radius(t),fade=min(1,(240-t)/12);
   if(p.rank()>0){OpenShrine.draw(b,m,p,camera,p.rank()-1+f.stale+delta);continue;}
   if(r<.1||fade<=0)continue;
   Vec3d at=p.pos().subtract(camera);
   Tiles.draw(b,m,at,r);
   if(at.length()>r)continue;
   for(int j=0;j<24;j++)for(int i=0;i<48;i++){
    for(int q=0;q<4;q++){
     Vec3d v=sky[j+(q>=2?1:0)][i+(q==1||q==2?1:0)];
     double h=v.y+.18*v.x+.08*sin(7*v.z+t*.026);
     int c=p.id()==12?Glyph.mix(0x13020b,0x990922,(int)(55+21*sin(8*h+t*.055)+15*cos(v.x*13+v.z*11+t*.028))):Glyph.mix(0x030316,0x5130b4,(int)(80*exp(-h*h*25)));
     point(b,m,at,v,r,((int)(fade*248)<<24)|(c&0xffffff));
    }
   }
   if(p.id()==12){ShrineFX.temple(b,m,at,p.aim(),t);continue;}
   for(int k=0;k<stars.length;k++){
    Vec3d v=stars[k],a=v.multiply(r*.976);
    double w=(k%13==0?.038:.016)*r/16;
    ribbon(b,m,at,a,a.add(0,w*2,0).add(v.multiply(-max(0,1-t/36)*2)),w,k%4==0?0x97afff:0xffffff,fade*(.66+.33*sin(t*.18+k)));
   }
   if(at.length()>r||t<4)continue;
   Vec3d hole=at.add(p.aim().multiply(r*.65)).add(0,r*.26,0);
   if(hole.length()<2)continue;
   Vec3d n=hole.normalize(),x=new Vec3d(n.z,0,-n.x).normalize(),y=n.crossProduct(x);
   double size=r*.112*min(1,t/20);
   for(int j=0;j<10;j++){
    double radius=size*(1+j*j*.021);
    for(int i=0;i<96;i++){
     double a=i*PI/48+t*(.018+.004*j);
     Vec3d u=radial(x,y,a,radius),v=radial(x,y,a+PI/48,radius);
     if(j==0){
      int c=((int)(255*fade)<<24)|0x03010d;
      point(b,m,hole,u,1,c);point(b,m,hole,v,1,c);point(b,m,hole,Vec3d.ZERO,1,c);point(b,m,hole,Vec3d.ZERO,1,c);
     }
     ribbon(b,m,hole,u,v,size*(j==0?.033:.013+j*.003),j<2?0xffffff:j<4?0x8fdfff:0x947aff,fade*(j<2?1:(.65+.33*sin(4*a-t*.21+j))*(10-j)/9));
    }
   }
   for(int i=0;i<125;i++){
    double a=i*2.4+t*.004,d=1.1+((i*.618+t*.006)%1)*3.6;
    ribbon(b,m,hole,radial(x,y,a,size*d),radial(x,y,a+.025,size*(d+.48)),.012,i%3==0?0xffdeff:0x928bff,fade*.55);
   }
  }
 }
}
