package ce;
import java.nio.file.*;
import java.util.Arrays;
final class Loadout {
 final int[] slots=new int[9];
 Path file;
 Loadout(){reset();}
 void reset(){Arrays.fill(slots,0);slots[0]=1;slots[1]=2;}
 int find(int id){for(int i=0;i<9;i++)if(slots[i]==id)return i;return -1;}
 void place(int id,int to){
  if(id<1||id>9||to<0||to>=9)return;
  int from=find(id);
  if(from>=0)slots[from]=slots[to];
  slots[to]=id;
 }
 int mask(){return (find(4)>=0?32:0)|(find(8)>=0?16:0)|(find(1)>=0?1:0)|(find(2)>=0?2:0)|(find(7)>=0?4:0)|(find(6)>=0?8:0);}
 void load(Path f){
  file=f;reset();
  try{
   if(!Files.isRegularFile(f))return;
   String s=Files.readString(f).strip();
   if(!s.matches("[0-9]{9}"))return;
   for(char ch='1';ch<='9';ch++)if(s.indexOf(ch)!=s.lastIndexOf(ch))return;
   for(int i=0;i<9;i++)slots[i]=s.charAt(i)-48;
  }catch(Exception e){e.printStackTrace();}
 }
 boolean save(){
  try{
   Files.createDirectories(file.getParent());StringBuilder b=new StringBuilder();
   for(int id:slots)b.append(id);
   Files.writeString(file,b);return true;
  }catch(Exception e){e.printStackTrace();return false;}
 }
}
