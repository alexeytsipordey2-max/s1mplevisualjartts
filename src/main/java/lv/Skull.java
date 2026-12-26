package lv;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;
public class Skull {
  static final int W=40,H=48;
  static double el(double x,double y,double cx,double cy,double rx,double ry){double a=(x-cx)/rx,b=(y-cy)/ry;return a*a+b*b;}
  static int pixel(double x,double y,int tint){
    double ax=Math.abs(x);
    boolean cranium=el(x,y,0,-.35,.92,.82)<1;
    boolean cheek=y>-.2&&y<.5&&ax<.78-Math.max(0,y-.2)*.9;
    boolean maxilla=y>=.3&&y<.72&&ax<.5;
    boolean jaw=y>=.72&&y<1.16&&ax<.58-(y-.72)*.55;
    boolean ramus=y>.3&&y<.85&&ax>.5&&ax<.68-Math.max(0,y-.5)*.3;
    if(!(cranium||cheek||maxilla||jaw||ramus))return 0;
    double light=.98-.34*el(x,y,-.3,-.65,1.25,1.7);
    double eye=el(ax,y-(ax-.39)*.18,.39,-.02,.27,.22);
    if(eye<1)light=eye<.6?.05:.22; else if(eye<1.5)light*=y<0?1.12:.8;
    double nose=(y-.12)/.3;
    if(nose>0&&nose<1&&ax<.04+nose*.13&&!(ax<.02&&nose>.6))light=.07;
    if(el(ax,y,.74,-.12,.17,.34)<1)light*=.72;
    if(el(ax,y,.6,.36,.16,.12)<1)light*=.65;
    if(y>.55&&y<.92&&ax<.42){
      boolean gap=(int)(ax*20)%3==2;
      light=Math.abs(y-.735)<.03?.08:gap?.3:1.0-ax*.35;
    }
    if(Math.abs(y+.3-.05*Math.cos(ax*7))<.028&&ax>.08&&ax<.66)light*=.82;
    if(y<-.45&&Math.abs(x-.2-.07*Math.sin(y*17)-.03*Math.sin(y*41))<.022)light*=.5;
    light*=1+.05*Math.sin(x*37+y*11)*Math.sin(y*29-x*13);
    light=Math.max(0,Math.min(1,light));
    int r=(int)(light*(228+((tint>>16&255)-228)*.15));
    int g=(int)(light*(219+((tint>>8&255)-219)*.15));
    int b=(int)(light*(196+((tint&255)-196)*.15));
    return 0xF0000000|Math.min(r,255)<<16|Math.min(g,255)<<8|Math.min(b,255);
  }
  public static void skull(VertexConsumer buf,Matrix4f m,float health,Module mod){
    float s=.0145f*mod.scale; int tint=mod.rgb();
    for(int j=0;j<H;j++)for(int i=0;i<W;i++){
      int c=pixel((i+.5)/W*2-1,(j+.5)/H*2.4-1.2,tint);
      if(c==0)continue;
      float x=(i-W/2f)*s,y=(H/2f-j-1)*s;
      v(buf,m,x,y,c);v(buf,m,x+s,y,c);v(buf,m,x+s,y+s,c);v(buf,m,x,y+s,c);
    }
  }
  static void v(VertexConsumer b,Matrix4f m,float x,float y,int c){b.vertex(m,x,y,.75f).color(c);}
}
