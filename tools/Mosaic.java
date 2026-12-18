import javax.imageio.ImageIO; import java.awt.*; import java.awt.image.BufferedImage; import java.io.File; import java.util.*; import java.util.List;
/** Une mosaïque par pack : toutes les icônes d'items, rangées par mod. args: sortieDir cell cols */
public class Mosaic {
  static final String[] P={"Low 32x32","High 128x128","Very High 256x256","Ultra 512x512","Réaliste"};
  static final String[] T={"Low 32x32","High 128x128","Very High 256x256","Ultra 512x512","Réaliste 512x512"};
  public static void main(String[] a) throws Exception {
    int cell=Integer.parseInt(a[1]), cols=Integer.parseInt(a[2]); File outDir=new File(a[0]); outDir.mkdirs();
    File ref=new File("items-nouveaux/La Papeterie - Ultra 512x512/assets"); File[] nss=ref.listFiles(File::isDirectory); Arrays.sort(nss);
    List<String[]> items=new ArrayList<>();
    for(File ns:nss){ List<String> rel=new ArrayList<>(); Compare.walk(new File(ns,"textures/item"),new File(ns,"textures/item"),rel); Collections.sort(rel); for(String r:rel) items.add(new String[]{ns.getName(),r}); }
    for(int v=-1;v<5;v++){ String title= v<0?"Base 64x64 (dans les mods)":T[v];
      int rows=(items.size()+cols-1)/cols, pad=3, head=28; BufferedImage o=new BufferedImage(cols*(cell+pad)+pad,rows*(cell+pad)+pad+head,BufferedImage.TYPE_INT_ARGB); Graphics2D g=o.createGraphics();
      g.setColor(new Color(36,36,44)); g.fillRect(0,0,o.getWidth(),o.getHeight()); g.setColor(Color.WHITE); g.setFont(new Font("SansSerif",Font.BOLD,16)); g.drawString("La Papeterie - icônes d'items - "+title+" ("+items.size()+")",8,20);
      for(int i=0;i<items.size();i++){ int x=pad+(i%cols)*(cell+pad), y=head+pad+(i/cols)*(cell+pad); g.setColor(new Color(62,62,74)); g.fillRect(x,y,cell,cell);
        BufferedImage im= v<0? Compare.baseImg(items.get(i)[0],items.get(i)[1]) : ImageIO.read(new File("items-nouveaux/La Papeterie - "+P[v]+"/assets/"+items.get(i)[0]+"/textures/item/"+items.get(i)[1]));
        if(im!=null){ g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, (v<0||v==0)?RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR:RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.drawImage(im,x,y,cell,cell,null);} }
      File f=new File(outDir,(v+2)+"_"+title.split(" ")[0]+(v==4?"_Realiste":v<0?"_64":"_"+title.split(" ")[1].split("x")[0])+".png"); ImageIO.write(o,"png",f); System.out.println(f+" "+o.getWidth()+"x"+o.getHeight()); }
  }
}
