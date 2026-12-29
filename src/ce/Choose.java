package ce;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.command.CommandManager;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

final class Choose {
 static int serial;
 static boolean busy(ServerPlayerEntity p,CE.State s){
  return !p.isAlive()||Flow.blocked(p)||s.domain.center!=null||s.domain.rush.remaining>0||s.spell!=null;
 }
 static void register(){
  CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->
   dispatcher.register(CommandManager.literal("ce").requires(src->src.hasPermissionLevel(2))
    .then(CommandManager.literal("choose").then(CommandManager.argument("player",EntityArgumentType.player()).executes(ctx->{
     var p=EntityArgumentType.getPlayer(ctx,"player");var s=CE.state(p);
     var source=ctx.getSource();
     if(busy(p,s)){source.sendError(Text.literal("Игрок занят или мёртв. Повтори команду позже."));return 0;}
     CE.sync(p,s,true);
     if(s.color>=0){
      if(++serial==0)serial++;
      s.choice=serial;
      ServerPlayNetworking.send(p,new CE.Msg(p.getId(),s.color,s.choice,-12));
     }
     source.sendFeedback(()->Text.literal("Меню выбора отправлено игроку "+p.getGameProfile().getName()),false);
     return 1;
    })))));
 }
 static void finish(ServerPlayerEntity p,CE.State s){
  s.choice=0;ServerPlayNetworking.send(p,new CE.Msg(p.getId(),0,0,-12));
 }
}
