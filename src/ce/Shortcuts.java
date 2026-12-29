package ce;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import static ce.Client.*;

final class Shortcuts {
 static KeyBinding domain,rct;
 static class Tap {
  boolean down;
  int left;
  boolean step(boolean pressed,boolean enabled){
   boolean rising=pressed&&!down;
   down=pressed;
   if(!enabled){left=0;return false;}
   if(rising){
    if(left>0){left=0;return true;}
    left=7;
   }else if(left>0)left--;
   return false;
  }
 }
 static final Tap jump=new Tap();
 static void register(){
  domain=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.ce.domain",InputUtil.Type.KEYSYM,71,"category.ce"));
  rct=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.ce.rct",InputUtil.Type.KEYSYM,66,"category.ce"));
 }
 static boolean consume(KeyBinding k){
  boolean pressed=k.wasPressed();
  while(k.wasPressed()){}
  return pressed;
 }
 static void reset(){jump.step(false,false);consume(domain);consume(rct);}
 static void tick(){
  var c=mc();var p=c.player;var m=self();
  if(p==null||m==null||m.color()<0||!p.isAlive()||p.isSpectator()||c.currentScreen!=null||Scene.active()||stunned()){
   reset();return;
  }
  boolean cast=consume(domain),heal=consume(rct);
  if(heal)send(8,8);
  if(cast)send(8,9);
  boolean flying=(m.bits()&8192)!=0;
  boolean allowed=!shrine&&skills.unlocked(7)&&!p.isCreative()&&!p.hasVehicle()&&!p.isFallFlying()&&(!p.getAbilities().allowFlying||flying);
  if(jump.step(c.options.jumpKey.isPressed(),allowed))send(8,flying?10:7);
 }
 static String hint(int id){
  var key=id==7?mc().options.jumpKey:id==8?rct:domain;
  String name=key.getBoundKeyLocalizedText().getString();
  return id==7?"Полёт • дважды "+name:id==8?"RCT • "+name:"Расширение территории • "+name;
 }
}
