package com.saimvibecoder.typewriterkeyboard;
import android.graphics.*;import java.awt.Font;import java.io.*;
public class Web{public static void main(String[] a)throws Exception{Typeface S=new Typeface(Font.createFont(0,new File("assets/key.ttf"))),A=new Typeface(new Font("SansSerif",0,12));new File("/tmp/web").mkdirs();
 StringBuilder j=new StringBuilder("[");
 for(int pg=0;pg<4;pg++){Keys k=new Keys(1080,1080,1,pg==3?0:pg,false,(char)0);
  if(pg<3){j.append(pg>0?",[":"[");boolean f=true;for(Keys.Key q:k.keys){j.append(f?"":",").append("["+q.code+","+Math.round(q.cx)+","+Math.round(q.cy)+","+Math.round(q.w)+","+Math.round(q.h)+","+(int)q.alt+"]");f=false;}j.append("]");}
  for(int t=0;t<3;t++)for(int d=0;d<2;d++){Look.State s=new Look.State();s.keys=k;s.shift=pg==3?1:0;for(Keys.Key q:k.keys)q.down=d;Look l=new Look(Look.THEMES[t],S,A,A);Bitmap b=Bitmap.createBitmap(1080,(int)Math.ceil(k.height),Bitmap.Config.ARGB_8888);l.draw(new Canvas(b),s);javax.imageio.ImageIO.write(b.i,"png",new File("/tmp/web/"+t+pg+d+".png"));}}
 try(FileWriter w=new FileWriter("/tmp/web/keys.json")){w.write(j+"]");}}}
