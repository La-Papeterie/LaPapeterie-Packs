import javax.imageio.ImageIO; import java.awt.*; import java.awt.image.BufferedImage; import java.io.File; import java.util.*; import java.util.List;
/** Planche d'aperçu : une ligne par item, colonnes = Base | Low | High | Very High | Ultra | Réaliste. args: out.png cell rowsMax nomNamespace... */
public class Compare {
  static final String[] P={"Low 32x32","High 128x128","Very High 256x256","Ultra 512x512","Réaliste"};
  public static void main(String[] a) throws Exception {
    File root=new File("items-nouveaux"); String outDir=a[0]; int cell=Integer.parseInt(a[1]); int rowsMax=Integer.parseInt(a[2]);
    for(int k=3;k<a.length;k++){ String ns=a[k];
      File base=new File("items-nouveaux/La Papeterie - Ultra 512x512/assets/"+ns+"/textures/item");
      List<String> rel=new ArrayList<>(); walk(base,base,rel); Collections.sort(rel);
      int sheets=(rel.size()+rowsMax-1)/rowsMax;
      for(int s=0;s<sheets;s++){ List<String> part=rel.subList(s*rowsMax,Math.min(rel.size(),(s+1)*rowsMax));
        int cols=6,lab=12,pad=4; int W=cols*(cell+pad)+pad, H=part.size()*(cell+lab+pad)+pad+24;
        BufferedImage o=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB); Graphics2D g=o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(36,36,44)); g.fillRect(0,0,W,H); g.setFont(new Font("SansSerif",Font.BOLD,12)); g.setColor(Color.WHITE);
        String[] t={"Base 64","Low 32","High 128","Very High 256","Ultra 512","Réaliste 512"}; for(int c=0;c<cols;c++) g.drawString(t[c],pad+c*(cell+pad)+4,16);
        g.setFont(new Font("SansSerif",Font.PLAIN,10));
        for(int r=0;r<part.size();r++){ String f=part.get(r); int y=24+pad+r*(cell+lab+pad);
          for(int c=0;c<cols;c++){ int x=pad+c*(cell+pad); g.setColor(new Color(62,62,74)); g.fillRect(x,y,cell,cell);
            File src= c==0? new File("../Repos/_base") : new File(root,"La Papeterie - "+P[c-1]+"/assets/"+ns+"/textures/item/"+f);
            BufferedImage im= c==0? baseImg(ns,f): ImageIO.read(src);
            if(im!=null){ g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,c==0||c==1?RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR:RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.drawImage(im,x,y,cell,cell,null);} }
          g.setColor(Color.LIGHT_GRAY); g.drawString(f.replace(".png",""),pad+2,y+cell+lab-2); }
        File out=new File(outDir,ns+(sheets>1?"_"+(s+1):"")+".png"); out.getParentFile().mkdirs(); ImageIO.write(o,"png",out); System.out.println(out+" "+W+"x"+H); } }
  }
  public static BufferedImage baseImg(String ns,String f) throws Exception { String[] repos={"LaPapeterie-Casino-main","LaPapeterie-Economie-main","LaPapeterie-MTR-main","LaPapeterie-Vehicules-main","LaPapeterie-MalisisDoors-main","LaPapeterie-FlenixRoads-main","LaPapeterie-PersoManager-main","LaPapeterie-Electricity-main"};
    for(String r:repos){File x=new File("../Repos/"+r+"/src/main/resources/assets/"+ns+"/textures/item/"+f); if(x.exists()) return ImageIO.read(x);}
    File x=new File("../Repos/LaPapeterie-MultimediaAndMore-main/fabric/src/main/resources/assets/"+ns+"/textures/item/"+f); return x.exists()?ImageIO.read(x):null; }
  public static void walk(File root,File d,List<String> out){File[] l=d.listFiles(); if(l==null)return; for(File f:l){ if(f.isDirectory()) walk(root,f,out); else if(f.getName().endsWith(".png")) out.add(root.toPath().relativize(f.toPath()).toString().replace('\\','/')); } }
}
