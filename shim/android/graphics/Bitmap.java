package android.graphics;
import java.awt.image.*;public class Bitmap{public enum Config{ARGB_8888}public BufferedImage i;public static Bitmap createBitmap(int w,int h,Config c){Bitmap b=new Bitmap();b.i=new BufferedImage(w,h,2);return b;}}
