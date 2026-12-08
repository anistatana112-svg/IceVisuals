package dev.icevisuals;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
final class BindManagerScreen extends Screen{
 private final Screen parent;private int offset,selected=-1;private boolean down;private final java.util.Set<Integer> held=new java.util.HashSet<>();
 BindManagerScreen(Screen p){super(Text.literal("Keybind Manager"));parent=p;}
 @Override protected void init(){down=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==GLFW.GLFW_PRESS;}
 @Override public boolean shouldCloseOnEsc(){return selected<0;}
 @Override public boolean mouseScrolled(double x,double y,double h,double v){offset=Math.max(0,Math.min(ModuleScreen.N.length-1,offset-(int)Math.signum(v)));return true;}
 @Override public void render(DrawContext c,int mx,int my,float delta){int w=Math.min(380,width-12),h=Math.min(280,height-12),x=(width-w)/2,y=(height-h)/2;IceUi.backdrop(c,width,height);IceUi.panel(c,x,y,w,h);c.drawText(textRenderer,"Keybind Manager",x+12,y+10,IceUi.accent(),false);boolean l=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==1,click=l&&!down;down=l;var s=IceVisualsClient.settings;int rows=Math.max(1,(h-50)/22);offset=Math.min(offset,Math.max(0,ModuleScreen.N.length-rows));for(int j=0;j<rows&&offset+j<ModuleScreen.N.length;j++){int i=offset+j,yy=y+28+j*22;FrostShape.round(c,x+10,yy,w-20,20,5,selected==i?IceUi.HOVER:IceUi.SURFACE);c.drawText(textRenderer,ModuleScreen.N[i],x+16,yy+6,IceUi.TEXT,false);c.drawText(textRenderer,selected==i?"Нажмите клавишу":(i==43?"F9 (фикс.)":i==35?"—":KeybindHud.name(s.binds.get(ModuleScreen.N[i]))),x+w-120,yy+6,IceUi.accent(),false);if(i!=43&&i!=35&&click&&mx>=x+10&&mx<x+w-10&&my>=yy&&my<yy+20){selected=i;held.clear();for(int k:KeyPolicy.KEYS)if(GLFW.glfwGetKey(client.getWindow().getHandle(),k)==1)held.add(k);}}
 if(selected>=0)for(int k:KeyPolicy.KEYS){boolean pressed=GLFW.glfwGetKey(client.getWindow().getHandle(),k)==1;if(pressed&&!held.contains(k)&&k!=GLFW.GLFW_KEY_RIGHT_SHIFT&&k!=GLFW.GLFW_KEY_F9){if(k==GLFW.GLFW_KEY_ESCAPE||k==GLFW.GLFW_KEY_BACKSPACE)s.binds.remove(ModuleScreen.N[selected]);else{final int key=k;s.binds.entrySet().removeIf(e->e.getValue()==key);s.binds.put(ModuleScreen.N[selected],k);}s.save();selected=-1;break;}if(pressed)held.add(k);else held.remove(k);}
 c.drawText(textRenderer,"Назад",x+12,y+h-14,IceUi.accent(),false);if(click&&mx>=x+8&&mx<x+80&&my>=y+h-20&&my<y+h)close();}
 @Override public void close(){client.setScreen(parent);}
}
