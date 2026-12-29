package android.graphics;
import java.awt.*;public class LinearGradient extends Shader{public LinearGradient(float a,float b,float c,float d,int e,int f,TileMode t){this(a,b,c,d,new int[]{e,f},null,t);}
public LinearGradient(float a,float b,float c,float d,int[] cs,float[] ps,TileMode t){java.awt.Color[] k=new java.awt.Color[cs.length];float[] q=new float[cs.length];for(int i=0;i<k.length;i++){k[i]=new java.awt.Color(cs[i],true);q[i]=ps==null?i/(k.length-1f):ps[i];}p=new LinearGradientPaint(a,b,c,d,q,k);}}
