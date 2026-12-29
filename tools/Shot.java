package com.saimvibecoder.typewriterkeyboard;
import android.graphics.*;import java.io.File;import java.awt.Font;
public class Shot{
 static Typeface f(String p)throws Exception{return new Typeface(Font.createFont(0,new File(p)));}
 static Typeface S,A,B;
 static Bitmap go(int th,Look.State s)throws Exception{Look l=new Look(Look.THEMES[th],S,A,B);Bitmap b=Bitmap.createBitmap((int)s.keys.width,(int)Math.ceil(s.keys.height),Bitmap.Config.ARGB_8888);l.draw(new Canvas(b),s);return b;}
 static Look.State st(int page,boolean num){Look.State s=new Look.State();s.keys=new Keys(1080,1080,1,page,num,(char)0);s.ideas=new String[]{"I'm","I","The"};return s;}
 static void put(Bitmap b,String n)throws Exception{javax.imageio.ImageIO.write(b.i,"png",new File(n));}
 public static void main(String[] a)throws Exception{S=f("assets/key.ttf");A=new Typeface(new Font("SansSerif",0,12));B=new Typeface(new Font("SansSerif",1,12));
  Look.State s=st(0,false);s.shift=1;put(go(0,s),"/tmp/s0.png");
  for(float t:new float[]{.08f,.3f,.65f}){Look.State q=st(0,false);q.ideas=new String[]{"held","help","hello"};for(Keys.Key k:q.keys.keys)if(k.code=='e')k.down=t<.5?1:.4f;Look.Strike z=new Look.Strike();z.x=Look.barFor(.26f);z.t=t;z.label="E";q.strikes.add(z);put(go(0,q),"/tmp/k"+t+".png");}
  put(go(1,st(0,false)),"/tmp/s1.png");put(go(2,st(0,true)),"/tmp/s2.png");put(go(0,st(1,false)),"/tmp/s3.png");
  Look.State p=st(0,false);p.panel=true;p.quickNames=new String[]{"Sound","Vibrate","Porcelain","Number row","Medium","Settings"};p.quickIcons=new int[]{Look.I_SOUND,Look.I_BUZZ,Look.I_DROP,Look.I_NUM,Look.I_SIZE,Look.I_GEAR};p.quickOn[0]=p.quickOn[1]=true;put(go(0,p),"/tmp/s4.png");
  Look.State u=st(0,false);u.ghost=true;u.shift=2;for(Keys.Key k:u.keys.keys)if(k.code=='s'){k.down=1;u.popupKey=k;u.popup="#";}put(go(1,u),"/tmp/s5.png");}
}
