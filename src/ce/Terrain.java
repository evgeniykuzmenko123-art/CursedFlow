package ce;
import java.util.*;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.block.*;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import net.minecraft.world.BlockView;

final class Terrain {
 record Piece(BlockPos pos,int state){}
 record Debris(Vec3d point,int kind,List<Piece> blocks) implements CustomPayload {
  static final Id<Debris> ID=new Id<>(Identifier.of("ce","debris"));
  static final PacketCodec<RegistryByteBuf,Debris> CODEC=PacketCodec.of((m,b)->{
   b.writeDouble(m.point.x).writeDouble(m.point.y).writeDouble(m.point.z);
   b.writeByte(m.kind);b.writeByte(m.blocks.size());
   for(var v:m.blocks){b.writeBlockPos(v.pos);b.writeVarInt(v.state);}
  },b->{
   var pos=new Vec3d(b.readDouble(),b.readDouble(),b.readDouble());
   int k=b.readUnsignedByte(),n=b.readUnsignedByte();var pieces=new ArrayList<Piece>(n);
   for(int i=0;i<n;i++)pieces.add(new Piece(b.readBlockPos(),b.readVarInt()));
   return new Debris(pos,k,pieces);
  });
  public Id<Debris> getId(){return ID;}
 }
 static double radius(int id,int rank,double boost){
  return id==4?1.5+.2*rank+3.5*boost:Charge.orb(id,boost);
 }
 // Squared distance to an AABB is convex along the projectile path.
 static Vec3d contact(Box box,Vec3d a,Vec3d b,double radius){
  double limit=radius*radius+1e-9;
  if(box.squaredMagnitude(a)<=limit)return a;
  double lo=0,hi=1;
  for(int i=0;i<36;i++){
   double u=(2*lo+hi)/3,v=(lo+2*hi)/3;
   if(box.squaredMagnitude(a.lerp(b,u))<=box.squaredMagnitude(a.lerp(b,v)))hi=v;
   else lo=u;
  }
  if(box.squaredMagnitude(a.lerp(b,hi))>limit)return null;
  lo=0;
  for(int i=0;i<24;i++){
   double m=(lo+hi)*.5;
   if(box.squaredMagnitude(a.lerp(b,m))<=limit)hi=m;else lo=m;
  }
  return a.lerp(b,hi);
 }
 static boolean inSweep(Vec3d pt,Vec3d a,Vec3d b,double r){
  var line=b.subtract(a);double length=line.lengthSquared();
  double t=length<1e-12?0:Math.clamp(pt.subtract(a).dotProduct(line)/length,0.,1.);
  return pt.squaredDistanceTo(a.add(line.multiply(t)))<=r*r;
 }
 static List<BlockPos> volume(Vec3d from,Vec3d to,double r){
  var list=new ArrayList<BlockPos>();Box bounds=new Box(from,to).expand(r);
  for(var v:BlockPos.iterate(BlockPos.ofFloored(bounds.minX,bounds.minY,bounds.minZ),BlockPos.ofFloored(bounds.maxX,bounds.maxY,bounds.maxZ)))
   if(inSweep(v.toCenterPos(),from,to,r))list.add(v.toImmutable());
  return list;
 }
 static boolean eligible(ServerWorld w,ServerPlayerEntity p,BlockPos pos,BlockState state){
  return !state.isAir()&&!state.isLiquid()&&!state.hasBlockEntity()&&state.getHardness(w,pos)>=0&&
    p.canModifyBlocks()&&w.getWorldBorder().contains(pos)&&w.canPlayerModifyAt(p,pos);
 }
 static boolean permit(ServerWorld w,ServerPlayerEntity p,BlockPos pos,BlockState state){
  return eligible(w,p,pos,state)&&PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(w,p,pos,state,null);
 }
 static final class Wave {
  final List<BlockPos> cells;
  int cursor;
  Wave(Vec3d center,double radius){
   cells=volume(center,center,radius);
   cells.sort(Comparator.comparingDouble(v->center.squaredDistanceTo(v.toCenterPos())));
  }
  void includeImpact(BlockPos hit){
   if(!cells.contains(hit))cells.add(0,hit.toImmutable());
  }
  int until(int age){return Math.min(cells.size(),(cells.size()*age+18)/19);}
 }
 static final class Burst {
  final ServerWorld w;
  final ServerPlayerEntity player;
  final Vec3d point;
  final int kind;
  final ArrayList<Piece> sample=new ArrayList<>();
  int count;
  Burst(ServerPlayerEntity p,Vec3d pt,int id){w=p.getServerWorld();player=p;point=pt;kind=id;}
  void erase(BlockPos pos,boolean permitted){
   if(!w.isChunkLoaded(pos)||w.isOutOfHeightLimit(pos))return;
   var state=w.getBlockState(pos);
   if(state.isAir()||state.isLiquid()||state.hasBlockEntity()||(!permitted&&!permit(w,player,pos,state)))return;
   if(!w.setBlockState(pos,state.getFluidState().getBlockState(),Block.NOTIFY_ALL|Block.SKIP_DROPS))return;
   int limit=kind==3?12:kind==4?88:8;
   int slot=++count<=limit?count-1:w.random.nextInt(count);
   if(slot>=limit)return;
   var piece=new Piece(pos,Block.getRawIdFromState(state));
   if(slot>=sample.size())sample.add(piece);else sample.set(slot,piece);
  }
  void send(){
   if(sample.isEmpty())return;
   var msg=new Debris(point,kind,sample);
   for(var client:PlayerLookup.around(w,point,64))ServerPlayNetworking.send(client,msg);
  }
 }
 static void blue(ServerPlayerEntity p,Vec3d center,Wave wave,int tick){
  var effect=new Burst(p,center,3);
  int end=wave.until(tick);
  while(wave.cursor<end)effect.erase(wave.cells.get(wave.cursor++),false);
  effect.send();
 }
 static void red(ServerPlayerEntity p,Vec3d center,double radius){
  var effect=new Burst(p,center,4);
  for(var pos:volume(center,center,radius)){
   double d=pos.toCenterPos().distanceTo(center);
   if(d>radius*.84&&effect.w.random.nextDouble()<(d/radius-.84)*3.8)continue;
   effect.erase(pos,false);
  }
  effect.send();
 }
 static Vec3d purple(ServerPlayerEntity p,Vec3d start,Vec3d to,double radius,Vec3d origin,Vec3d aim){
  var w=p.getServerWorld();var checked=new HashSet<BlockPos>();
  Vec3d end=BlockView.raycast(start,to,p,(player,v)->{
   if(!w.isChunkLoaded(v)||w.isOutOfHeightLimit(v)||!w.getWorldBorder().contains(v))return start;
   var s=w.getBlockState(v);
   if(s.isAir()||s.isLiquid())return null;
   if(!permit(w,p,v,s))return start;
   checked.add(v.toImmutable());return null;
  },player->to);
  if(end==start)return start;
  var effect=new Burst(p,end,5);
  // A tiny projectile can cross a voxel without ever approaching its centre.
  for(var v:checked)effect.erase(v,true);
  for(var v:volume(start,end,radius)){
   if(v.toCenterPos().subtract(origin).dotProduct(aim)<0)continue;
   if(!checked.contains(v))effect.erase(v,false);
  }
  effect.send();return end;
 }
}
