package com.saimvibecoder.typewriterkeyboard;
import java.awt.*;import java.awt.geom.*;import java.awt.image.*;import java.io.File;
public class IconArt{public static void main(String[] a)throws Exception{int N=1024;BufferedImage bg=new BufferedImage(N,N,2),fg=new BufferedImage(N,N,2);
 Graphics2D g=bg.createGraphics();h(g);g.setPaint(new GradientPaint(0,0,new Color(0xE4E7EF),0,N,new Color(0xC3C8D5)));g.fillRect(0,0,N,N);
 for(int i=0;i<13;i++){float x=N*(.5f+(i-6)*.075f);g.setColor(new Color(0,0,0,40));g.fill(new RoundRectangle2D.Float(x-20+10,-50,44,N*.56f+14,40,40));g.setPaint(new LinearGradientPaint(x-21,0,x+21,0,new float[]{0,.35f,.7f,1},new Color[]{new Color(0x22242A),new Color(0x6d717c),new Color(0x22242A),new Color(0x0a0a0c)}));g.fill(new RoundRectangle2D.Float(x-21,-50,42,N*.56f,40,40));}
 g=fg.createGraphics();h(g);float R=N*.255f,c=N*.5f;for(int i=30;i>0;i--){g.setColor(new Color(15,17,28,7));g.fill(new Ellipse2D.Float(c-R-i,c-R-i+26,2*R+2*i,2*R+2*i));}
 e(g,c,R,0xFFFFFF,0x8F939F);e(g,c,R-9,0x8F939F,0xFFFFFF);e(g,c,R-19,0xF03A54,0xB5102A);e(g,c,R-44,0xC91B35,0xE42C47);
 Font f=Font.createFont(0,new File("assets/key.ttf")).deriveFont(330f);g.setFont(f);Rectangle2D b=f.createGlyphVector(g.getFontRenderContext(),"T").getVisualBounds();g.setColor(new Color(0xFFF1F2));g.drawString("T",(float)(c-b.getCenterX()),(float)(c-b.getCenterY()));
 int[][] d={{160,48},{240,72},{320,96},{480,144},{640,192}};String[] n={"mdpi","hdpi","xhdpi","xxhdpi","xxxhdpi"};
 BufferedImage full=new BufferedImage(N,N,2);g=full.createGraphics();h(g);g.drawImage(bg,0,0,null);g.drawImage(fg,0,0,null);
 for(int i=0;i<5;i++){int s=d[i][1],ad=s*108/48;String p="res/mipmap-"+n[i]+"/";new File(p).mkdirs();w(bg,ad,p+"ic_bg.png");w(fg,ad,p+"ic_fg.png");
  BufferedImage r=new BufferedImage(N,N,2);g=r.createGraphics();h(g);g.setClip(new Ellipse2D.Float(N*.17f,N*.17f,N*.66f,N*.66f));g.drawImage(full,0,0,null);w(r.getSubimage((int)(N*.16),(int)(N*.16),(int)(N*.68),(int)(N*.68)),s,p+"ic_launcher.png");}
 w(full,512,"/tmp/icon.png");}
 static void e(Graphics2D g,float c,float r,int a,int b){g.setPaint(new GradientPaint(0,c-r,new Color(a),0,c+r,new Color(b)));g.fill(new Ellipse2D.Float(c-r,c-r,2*r,2*r));}
 static void h(Graphics2D g){g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);}
 static void w(BufferedImage i,int s,String p)throws Exception{Image m=i.getScaledInstance(s,s,Image.SCALE_AREA_AVERAGING);BufferedImage o=new BufferedImage(s,s,2);o.createGraphics().drawImage(m,0,0,null);javax.imageio.ImageIO.write(o,"png",new File(p));}}
