package android.graphics;
public class RectF{public float left,top,right,bottom;public void set(float a,float b,float c,float d){left=a;top=b;right=c;bottom=d;}public float height(){return bottom-top;}public float width(){return right-left;}}
