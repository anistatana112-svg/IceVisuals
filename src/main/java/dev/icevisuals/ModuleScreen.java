package dev.icevisuals;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
final class ModuleScreen extends Screen {
 private final Screen parent;private int offset,selected=-1;private boolean left,right,scrollDrag,showUpdate;private int updateOffset;private boolean binding,blurDragging;private int category;private final float[] switches=new float[N.length];private long lastFrame;private float frameStep;private final java.util.Set<Integer> held=new java.util.HashSet<>();
 private static final String[] DESC={"Часы, FPS и пинг","Прочность своей брони","Экипировка и здоровье цели","Активные перезарядки","Информация о музыке","Снежинки на экране","Локальная замена ника","Градиент на экране","Расстояние до попадания стрелы","Дополнительный прицел","Экранные сезонные эффекты","Изменение здоровья цели","Частицы при уроне","Индикация возможного крита","Осенние частицы","Метка блока у прицела","Метки цели у прицела","Подтверждение выхода","Сосулька или сугроб при смерти игрока","Снежный взрыв при срабатывании тотема","FPS-профиль графики","Показ расхода памяти","Здоровье цели","Скорость падения с булавой","Масштаб обеих рук без тотема","Скрытие огня на экране","Статус Discord","Проверка обновлений","Плавное движение рук","Кольца при прыжке","Список назначенных клавиш","Добровольная синхронизация косметики и онлайна","Максимальная яркость ночью и в пещерах","Адаптивная дальность чанков по FPS","Локальный анализ CPU, памяти и FPS","Список и редактирование всех назначенных клавиш","Плавное смешивание кадров при движении","Высота и прогноз урона от падения","Собственные звуки MP3 и WAV","Цветной контур персонажей","Звёзды, кометы и частицы в мире","Игроки рядом с направлением","Содержимое своего инвентаря","Запись видео игры по F9"};
 static final String[] N={"Watermark","Armor HUD","Target HUD","Cooldown HUD","Music HUD","Снежинки","FakeName","Custom Sky","Trajectories","Crosshair Editor","Custom Weather","Damage Numbers","Hit Particles","Critical Effect","Autumn Mode","Block Overlay","Hitbox Helpers","PvP-сейв","Kill Effect","Totem Effect","Optimization","Memory Manager","Damager Helper","Mace Helper","Small Hand","No Fire","Discord RPC","Уведомления","Hand Animations","Trails / Echo","Keybinds HUD","IceVisuals Community","Full Gamma","Chunk Optimizer","Автоанализ ПК","Keybind Manager","Motion Blur","FallSense","Custom Sounds","Body Glow","World Particles","Near","Inventory HUD","Откат"};
 @Override protected void init(){super.init();left=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),GLFW.GLFW_MOUSE_BUTTON_LEFT)==GLFW.GLFW_PRESS;right=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),GLFW.GLFW_MOUSE_BUTTON_RIGHT)==GLFW.GLFW_PRESS;scrollDrag=false;}
 ModuleScreen(Screen p){this(p,0);} ModuleScreen(Screen p,int ignored){super(Text.literal("IceVisuals"));parent=p;showUpdate=ignored==1;}
 static boolean on(int i){var s=IceVisualsClient.settings;return switch(i){case 0->s.watermark;case 1->s.armor;case 2->s.target;case 3->s.cooldown;case 4->s.music;case 5->s.snow;case 6->s.fakeName;case 7->s.customSky;case 8->s.trajectories;case 9->s.crosshairEditor;case 10->s.weather;case 11->s.damageNumbers;case 12->s.hitParticles;case 13->s.criticalEffect;case 14->s.autumn;case 15->s.blockOverlay;case 16->s.hitboxHelpers;case 17->s.pvpSave;case 18->s.killEffect;case 19->s.totemEffect;case 20->s.optimization;case 21->s.memoryManager;case 22->s.damagerHelper;case 23->s.maceHelper;case 24->s.smallOffhand;case 25->s.noFire;case 26->s.discordRpc;case 27->s.updateNotifications;case 28->s.handAnimations;case 29->s.trails;case 30->s.keybindHud;case 31->s.communityEnabled;case 32->s.fullGamma;case 33->s.chunkOptimizer;case 34->s.autoAnalysis;case 35->false;case 36->s.motionBlur;case 37->s.fallPreview;case 38->s.customSounds;case 39->s.bodyGlow;case 40->s.worldParticles;case 41->s.nearHud;case 42->s.inventoryHud;case 43->s.recordingEnabled;default->false;};}
 static void toggle(int i){if(!IceVisualsClient.modulesEnabled())return;var s=IceVisualsClient.settings;switch(i){case 0->{s.watermark=!s.watermark;}case 1->{s.armor=!s.armor;}case 2->{s.target=!s.target;}case 3->{s.cooldown=!s.cooldown;}case 4->{s.music=!s.music;}case 5->{s.snow=!s.snow;}case 6->{s.fakeName=!s.fakeName;}case 7->{s.customSky=!s.customSky;}case 8->{s.trajectories=!s.trajectories;}case 9->{s.crosshairEditor=!s.crosshairEditor;}case 10->{s.weather=!s.weather;}case 11->{s.damageNumbers=!s.damageNumbers;}case 12->{s.hitParticles=!s.hitParticles;}case 13->{s.criticalEffect=!s.criticalEffect;}case 14->{s.autumn=!s.autumn;}case 15->{s.blockOverlay=!s.blockOverlay;}case 16->{s.hitboxHelpers=!s.hitboxHelpers;}case 17->{s.pvpSave=!s.pvpSave;}case 18->{s.killEffect=!s.killEffect;}case 19->{s.totemEffect=!s.totemEffect;}case 20->{s.optimization=!s.optimization;OptimizationProfile.apply(net.minecraft.client.MinecraftClient.getInstance(),s);}case 21->{s.memoryManager=!s.memoryManager;}case 22->{s.damagerHelper=!s.damagerHelper;}case 23->{s.maceHelper=!s.maceHelper;}case 24->{s.smallOffhand=!s.smallOffhand;}case 25->{s.noFire=!s.noFire;}case 26->{s.discordRpc=!s.discordRpc;}case 27->{s.updateNotifications=!s.updateNotifications;}case 28->{s.handAnimations=!s.handAnimations;}case 29->{s.trails=!s.trails;}case 30->{s.keybindHud=!s.keybindHud;}case 31->{s.communityEnabled=!s.communityEnabled;}case 32->{s.fullGamma=!s.fullGamma;}case 33->{s.chunkOptimizer=!s.chunkOptimizer;}case 34->{s.autoAnalysis=!s.autoAnalysis;}case 36->{s.motionBlur=!s.motionBlur;}case 37->{s.fallPreview=!s.fallPreview;}case 38->{s.customSounds=!s.customSounds;}case 39->{s.bodyGlow=!s.bodyGlow;}case 40->{s.worldParticles=!s.worldParticles;}case 41->{s.nearHud=!s.nearHud;}case 42->{s.inventoryHud=!s.inventoryHud;}case 43->{s.recordingEnabled=!s.recordingEnabled;if(!s.recordingEnabled)GameRecorder.stop("Модуль отключён");}}s.save();}
 private boolean hit(int mx,int my,int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
 private static final String[] GROUPS={"Модули","HUD","Визуалы","Эффекты","Помощники","Система"};
 private static final int[][] GROUP_IDS={{},{0,1,2,3,4,30,41,42},{5,6,7,9,10,14,24,25,28,32,39},{11,12,13,18,19,29,36,38,40},{8,15,16,17,22,23,37},{20,21,26,27,31,33,34,35,43}};
 private static final int[] ALL_IDS=java.util.stream.IntStream.range(0,N.length).toArray();
 private int[] ids(){return category==0?ALL_IDS:GROUP_IDS[category];}
 private boolean btn(DrawContext c,String t,int x,int y,int w,int mx,int my,boolean click){return IceUi.button(c,textRenderer,t,x,y,w,20,mx,my,click,false);}
 // All text stays in a separate lane, even with the custom glyph atlas.
 private void cardLabel(DrawContext c,String text,int x,int y,int right,int color){
  int available=right-x;
  if(available<=1)return;
  int maxWidth=available-1; // MenuInk draws one extra pixel beyond the final advance.
  String label=text;
  if(textRenderer.getWidth(label)>maxWidth){
   String ellipsis="…";
   int remaining=maxWidth-textRenderer.getWidth(ellipsis);
   if(remaining<0)return;
   label=textRenderer.trimToWidth(label,remaining).stripTrailing()+ellipsis;
  }
  c.enableScissor(x,y-1,right,y+10);
  try{MenuInk.draw(c,textRenderer,label,x,y,color,false);}finally{c.disableScissor();}
 }
 private int panelW(){return Math.min(468,width-12);}
 private int panelH(){return Math.min(280,height-12);}
 private int cols(){return panelW()>=380?2:1;}
 private int rows(){return Math.max(1,(panelH()-65)/34);}
 @Override public boolean shouldCloseOnEsc(){return !binding;}
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
  if(showUpdate){updateOffset=Math.max(0,updateOffset-(int)Math.signum(vertical));return true;}
  if(selected<0)offset=Math.max(0,Math.min(Math.max(0,(ids().length+cols()-1)/cols()-rows()),offset-(int)Math.signum(vertical)));
  return true;
 }
 @Override public void render(DrawContext c,int mx,int my,float d){
  if(!PlusAccess.linked()){client.setScreen(new LoginScreen(parent,showUpdate?1:0));return;}
  long time=System.nanoTime();frameStep=lastFrame==0?1:Math.min(1,(time-lastFrame)/110000000f);lastFrame=time;
  boolean l=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),0)==GLFW.GLFW_PRESS,r=GLFW.glfwGetMouseButton(client.getWindow().getHandle(),1)==GLFW.GLFW_PRESS;
  boolean click=l&&!left&&!r,rc=r&&!right;left=l;right=r;
  int w=panelW(),h=panelH(),x=(width-w)/2,y=(height-h)/2;
  IceUi.backdrop(c,width,height);IceUi.panel(c,x,y,w,h);
  int side=Math.min(110,Math.max(76,w/4));
  FrostShape.round(c,x+5,y+5,side-4,h-10,8,IceUi.SURFACE);
  c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,IceVisualsClient.LOGO,x+10,y+10,0f,0f,17,17,48,48,48,48);
  IceUi.label(c,textRenderer,"IceVisuals",x+31,y+12,side-35,IceUi.TEXT);
  int navHeight=Math.max(9,Math.min(18,(h-68)/10));
  for(int i=0;i<GROUPS.length;i++){
   if(IceUi.button(c,textRenderer,GROUPS[i],x+9,y+34+i*navHeight,side-12,navHeight-2,mx,my,click,!showUpdate&&category==i)){
    category=i;offset=0;selected=-1;binding=false;showUpdate=false;
   }
  }
  String[] extra={"Редактор HUD","Конфиги","Косметика","Обновления"};
  for(int i=0;i<extra.length;i++){
   if(IceUi.button(c,textRenderer,extra[i],x+9,y+34+(i+6)*navHeight,side-12,navHeight-2,mx,my,click,i==3&&showUpdate)){
    switch(i){
     case 0->{client.setScreen(new LayoutScreen(this));return;}
     case 1->{client.setScreen(new ConfigScreen(this));return;}
     case 2->{client.setScreen(PlusAccess.active()?new CosmeticsScreen(this):new PlusScreen(this));return;}
     case 3->{showUpdate=true;selected=-1;binding=false;updateOffset=0;}
    }
   }
  }
  int py=y+h-31;
  FrostShape.round(c,x+8,py,side-10,24,5,IceUi.PANEL);
  ProfilePreview.draw(c,client,x+11,py+3,18);
  IceUi.label(c,textRenderer,ProfilePreview.name(client),x+33,py+3,side-37,IceUi.TEXT);
  IceUi.label(c,textRenderer,PlusAccess.active()?"PLUS":"FREE",x+33,py+13,side-37,IceUi.accent());
  if(click&&hit(mx,my,x+8,py,side-10,24)){client.setScreen(new PlusScreen(this));return;}
  int closeX=x+w-29;
  if(btn(c,"×",closeX,y+8,20,mx,my,click)){close();return;}
  IceUi.label(c,textRenderer,showUpdate?"Обновления":GROUPS[category],x+side+9,y+12,w-side-43,IceUi.TEXT);
  c.fill(x+side+7,y+30,x+w-9,y+31,IceUi.LINE);
  x+=side;w-=side;
  // Keep the existing settings coordinates relative to the more compact header.
  y-=34;h+=34;
 if(showUpdate){var u=IceVisualsClient.updates;var release=u.release();String status=switch(u.state()){case CURRENT->"Установлена актуальная версия";case NEW_VERSION->"Вышло обновление!";case CHECKING->"Проверка…";case ERROR->u.errorMessage();case NO_RELEASES->"Нет опубликованных релизов";default->"Нажмите Проверить";};MenuInk.draw(c,textRenderer,status,x+12,y+76,IceUi.accent(),false);if(release!=null){MenuInk.draw(c,textRenderer,"Версия: "+release.version(),x+12,y+90,IceUi.TEXT,false);String clean=release.changes().replace("\r","").replace("**","").replace("##","").replace("#","").replace("`","");var lines=new java.util.ArrayList<String>();for(String line:clean.split("\n",-1)){while(textRenderer.getWidth(line)>w-30){String part=textRenderer.trimToWidth(line,w-30);if(part.isEmpty())break;lines.add(part);line=line.substring(part.length());}lines.add(line);}int count=Math.max(1,(h-139)/12);updateOffset=Math.min(updateOffset,Math.max(0,lines.size()-count));for(int i=0;i<count&&i+updateOffset<lines.size();i++)MenuInk.draw(c,textRenderer,lines.get(i+updateOffset),x+12,y+105+i*12,IceUi.TEXT,false);}if(btn(c,"Проверить",x+12,y+h-26,85,mx,my,click))u.check();if(btn(c,"GitHub Releases",x+103,y+h-26,110,mx,my,click))net.minecraft.util.Util.getOperatingSystem().open(java.net.URI.create(UpdateChecker.RELEASES_URL));return;}
 var s=IceVisualsClient.settings;if(selected>=0){if(binding){for(int k:KeyPolicy.KEYS){if(k==GLFW.GLFW_KEY_RIGHT_SHIFT||k==GLFW.GLFW_KEY_F9)continue;boolean down=GLFW.glfwGetKey(client.getWindow().getHandle(),k)==GLFW.GLFW_PRESS;if(down&&!held.contains(k)){if(k==GLFW.GLFW_KEY_ESCAPE||k==GLFW.GLFW_KEY_BACKSPACE)s.binds.remove(N[selected]);else{final int key=k;s.binds.entrySet().removeIf(e->e.getValue()==key);s.binds.put(N[selected],k);}s.save();binding=false;break;}if(down)held.add(k);else held.remove(k);}}MenuInk.draw(c,textRenderer,N[selected],x+12,y+75,IceUi.accent(),false);if(btn(c,on(selected)?"Выключить":"Включить",x+12,y+90,105,mx,my,click))toggle(selected);
 if(selected==36){
  int sx=x+12,sy=y+132,sw=Math.min(180,w-32);
  if(click&&hit(mx,my,sx,sy-6,sw,18))blurDragging=true;
  if(blurDragging&&l)s.motionBlurStrength=Math.max(0,Math.min(100,Math.round((mx-sx)*100f/Math.max(1,sw))));
  if(blurDragging&&!l){blurDragging=false;s.save();}
  IceUi.label(c,textRenderer,"Интенсивность: "+s.motionBlurStrength+"%",sx,sy-15,sw,IceUi.TEXT);
  IceUi.bar(c,sx,sy,sw,s.motionBlurStrength/100f,IceUi.accent());
  FrostShape.round(c,sx+Math.round((sw-8)*s.motionBlurStrength/100f),sy-2,8,8,4,IceUi.TEXT);
 }
 if(selected==35){client.setScreen(new BindManagerScreen(this));selected=-1;return;}
 if(selected==34){MenuInk.draw(c,textRenderer,PcAnalysis.summary(client),x+12,y+120,IceUi.TEXT,false);MenuInk.draw(c,textRenderer,PcAnalysis.recommendation(client),x+12,y+134,IceUi.accent(),false);}
 if(selected==33){if(btn(c,"Цель FPS: "+s.targetFps,x+12,y+116,150,mx,my,click)){s.targetFps=s.targetFps>=120?30:s.targetFps+30;s.save();}IceUi.label(c,textRenderer,"Снижение не чаще раза в 30 сек.",x+12,y+144,w-24,IceUi.MUTED);}
 if(selected==6&&btn(c,"Изменить ник",x+12,y+116,130,mx,my,click)){client.setScreen(new NickScreen(this));return;}
 if(selected==10&&btn(c,"Выбрать сезон",x+12,y+116,130,mx,my,click)){client.setScreen(new WeatherScreen(this));return;}
 if(selected==18&&btn(c,"Стиль: "+(Math.floorMod(s.killStyle,2)==0?"Сосулька":"Сугроб"),x+12,y+116,Math.min(180,w-24),mx,my,click)){s.killStyle=(s.killStyle+1)%2;s.save();}
 if(selected==19)IceUi.label(c,textRenderer,"Снежные частицы вокруг игрока",x+12,y+120,w-24,IceUi.TEXT);
 if(selected==42&&btn(c,"Хотбар: "+(s.inventoryHotbar?"вкл":"выкл"),x+12,y+116,Math.min(180,w-24),mx,my,click)){s.inventoryHotbar=!s.inventoryHotbar;s.save();}
 if(selected==28&&btn(c,"Стиль: "+(s.handStyle+1),x+12,y+116,150,mx,my,click)){s.handStyle=(s.handStyle+1)%3;s.save();}
 if(selected==29)MenuInk.draw(c,textRenderer,"Неоновые кольца при прыжке",x+12,y+118,IceUi.accent(),false);
 if(selected==24){
  int bw=Math.min(205,w-24);
  if(btn(c,"Основная рука: "+Math.round(s.mainHandScale*100)+"%",x+12,y+116,bw,mx,my,click)){s.mainHandScale=nextHandScale(s.mainHandScale);s.save();}
  if(btn(c,"Вторая рука: "+Math.round(s.offhandScale*100)+"%",x+12,y+138,bw,mx,my,click)){s.offhandScale=nextHandScale(s.offhandScale);s.save();}
  if(btn(c,"Меч: "+Math.round(s.swordScale*100)+"%",x+12,y+160,bw,mx,my,click)){s.swordScale=nextHandScale(s.swordScale);s.save();}
  if(btn(c,"Положение меча XYZ →",x+12,y+182,bw,mx,my,click)){client.setScreen(new SwordPoseScreen(this));return;}
  IceUi.label(c,textRenderer,"Тотем и карта — без масштабирования",x+12,y+208,w-24,IceUi.MUTED);
 }
 if(selected==38&&btn(c,"Звуки и громкость",x+12,y+116,Math.min(180,w-24),mx,my,click)){client.setScreen(new SoundScreen(this));return;}
 if(selected==39){
  int bw=Math.min(200,w-24);
  if(btn(c,"Дальность: "+s.glowRange+" м",x+12,y+116,bw,mx,my,click)){s.glowRange=s.glowRange>=128?16:s.glowRange+16;s.save();}
  if(btn(c,"Свой персонаж: "+(s.glowSelf?"вкл":"выкл"),x+12,y+140,bw,mx,my,click)){s.glowSelf=!s.glowSelf;s.save();}
  drawColors(c,x+12,y+168,Math.min(200,w-24),mx,my,click,true);
 }
 if(selected==40){
  int bw=Math.min(200,w-24);
  if(btn(c,"Форма: "+new String[]{"Звёзды + кометы","Кольца","Спирали","Лучи"}[s.worldParticleStyle],x+12,y+116,bw,mx,my,click)){s.worldParticleStyle=(s.worldParticleStyle+1)%4;s.save();}
  if(btn(c,"Турбулентность: "+(s.worldTurbulence?"вкл":"выкл"),x+12,y+140,bw,mx,my,click)){s.worldTurbulence=!s.worldTurbulence;s.save();}
  if(btn(c,"Количество: "+s.worldParticleCount,x+12,y+164,bw,mx,my,click)){s.worldParticleCount=s.worldParticleCount>=128?16:Math.min(128,s.worldParticleCount+16);s.save();}
  drawColors(c,x+12,y+192,bw,mx,my,click,false);
 }
 if(selected==41){
  int bw=Math.min(200,w-24);
  if(btn(c,"Дальность: "+s.nearRange+" м",x+12,y+116,bw,mx,my,click)){s.nearRange=s.nearRange>=256?32:Math.min(256,s.nearRange+32);s.save();}
  if(btn(c,"Строки HUD: "+s.nearRows,x+12,y+140,bw,mx,my,click)){s.nearRows=s.nearRows>=12?3:s.nearRows+1;s.save();}
  IceUi.label(c,textRenderer,"ЛКМ по заголовку в чате — страница",x+12,y+168,w-24,IceUi.MUTED);
 }
 if(selected==20){
  int bw=Math.min(210,w-24);
  if(btn(c,"Авто FPS: "+(s.adaptiveFps?"вкл":"выкл"),x+12,y+116,bw,mx,my,click)){s.adaptiveFps=!s.adaptiveFps;s.save();}
  IceUi.label(c,textRenderer,s.adaptiveFps?FrameBudget.status():"Адаптация выключена",x+12,y+141,w-24,IceUi.accent());
  if(btn(c,"Дальность: "+s.optimizationDistance+" чанков",x+12,y+156,bw,mx,my,click)){s.optimizationDistance=s.optimizationDistance>=14?4:Math.min(14,s.optimizationDistance+2);s.save();if(s.optimization)OptimizationProfile.apply(client,s);}
  IceUi.label(c,textRenderer,"Профиль: без облаков и теней",x+12,y+182,w-24,IceUi.MUTED);
  IceUi.label(c,textRenderer,"Цель Auto FPS: "+s.targetFps+" (Chunk Optimizer)",x+12,y+196,w-24,IceUi.MUTED);
 }
 if(selected==9){if(btn(c,"Размер: "+s.crosshairSize,x+12,y+116,120,mx,my,click)){s.crosshairSize=s.crosshairSize%12+1;s.save();}if(btn(c,"Зазор: "+s.crosshairGap,x+12,y+140,120,mx,my,click)){s.crosshairGap=(s.crosshairGap+1)%10;s.save();}}
 if(selected==4){
  if(btn(c,"Поиск обложек: "+(s.catalogArtwork?"вкл":"выкл"),x+122,y+90,145,mx,my,click)){s.catalogArtwork=!s.catalogArtwork;s.save();}
  int px=x+12,musicY=y+116;
  if(w>=MusicHud.WIDTH+24 && h>=256){MusicHud.render(c,client,px,musicY,mx,my);if(click)MusicHud.click(mx,my,px,musicY);}
  else {MediaStatus.poll();IceUi.label(c,textRenderer,"Откройте чат для управления",px,musicY,w-24,IceUi.TEXT);}
  IceUi.label(c,textRenderer,"T — управление в игре",px,musicY+91,w-24,IceUi.MUTED);
 }
 if(selected==37){IceUi.label(c,textRenderer,"Прогноз вертикального падения",x+12,y+120,w-24,IceUi.TEXT);IceUi.label(c,textRenderer,"Учёт HP, эффектов и зачарований",x+12,y+134,w-24,IceUi.MUTED);}
 if(selected==31){
  IceUi.label(c,textRenderer,s.communityEnabled?CommunityClient.status():"Community выключен",x+12,y+120,w-24,IceUi.accent());
  IceUi.label(c,textRenderer,"Community должен быть включён у обоих",x+12,y+135,w-24,IceUi.MUTED);
  if(btn(c,"Обновить соединение",x+12,y+152,Math.min(180,w-24),mx,my,click))CommunityClient.retry();
 }
 if(selected==43){
  IceUi.label(c,textRenderer,"F9 — начало / остановка записи",x+12,y+120,w-24,IceUi.TEXT);
  IceUi.label(c,textRenderer,s.recordingMode==2?"AVI • GPU до 540p • без звука":"AVI • адаптивный захват • без звука",x+12,y+135,w-24,IceUi.MUTED);
  IceUi.label(c,textRenderer,GameRecorder.status(),x+12,y+150,w-24,IceUi.accent());
  if(btn(c,"Режим: "+new String[]{"Авто","PvP / слабый ПК","Макс. FPS"}[s.recordingMode],x+12,y+166,Math.min(190,w-24),mx,my,click)){s.recordingMode=(s.recordingMode+1)%3;s.save();}
  if(btn(c,"Открыть папку записей",x+12,y+190,Math.min(190,w-24),mx,my,click))GameRecorder.openFolder();
  if(btn(c,"К модулям",x+12,y+h-25,100,mx,my,click)){selected=-1;binding=false;}return;
 }
 if(btn(c,binding?"Нажмите клавишу":"Клавиша: "+KeybindHud.name(s.binds.get(N[selected])),x+12,y+h-50,Math.min(180,w-85),mx,my,click)){binding=true;held.clear();for(int k:KeyPolicy.KEYS)if(GLFW.glfwGetKey(client.getWindow().getHandle(),k)==GLFW.GLFW_PRESS)held.add(k);}if(btn(c,"Сброс",x+Math.min(198,w-73),y+h-50,65,mx,my,click)){s.binds.remove(N[selected]);s.save();binding=false;}if(btn(c,"К модулям",x+12,y+h-25,100,mx,my,click)){selected=-1;binding=false;}return;}
 int[] list=ids();int cols=cols(),rows=rows(),total=(list.length+cols-1)/cols,max=Math.max(0,total-rows),top=y+72,track=rows*34;
 int thumb=Math.max(12,track*rows/Math.max(rows,total));
 offset=Math.min(offset,max);
 if(click&&hit(mx,my,x+w-15,top,10,track))scrollDrag=true;
 if(!l)scrollDrag=false;
 if(scrollDrag&&max>0)offset=Math.max(0,Math.min(max,Math.round((my-top-thumb/2f)*max/Math.max(1,track-thumb))));
 int hover=-1,cw=(w-32-(cols-1)*5)/cols;
 for(int j=0;j<rows*cols;j++){
  int index=offset*cols+j;if(index>=list.length)break;
  int i=list[index],xx=x+12+j%cols*(cw+5),yy=top+j/cols*34;
  boolean over=hit(mx,my,xx,yy,cw,30),enabled=on(i);
  if(over){hover=i;if(rc||(click&&i==35)){selected=i;binding=false;}else if(click)toggle(i);}
  switches[i]+=( (on(i)?1f:0f)-switches[i])*frameStep;
  FrostShape.round(c,xx,yy,cw,30,6,over?IceUi.HOVER:IceUi.SURFACE);
  if(enabled)FrostShape.round(c,xx+3,yy+7,2,16,1,IceUi.accent());
  int switchX=xx+cw-32,textRight=switchX-5;
  cardLabel(c,N[i],xx+9,yy+5,textRight,enabled?IceUi.accent():IceUi.TEXT);
  cardLabel(c,DESC[i],xx+9,yy+17,textRight,IceUi.MUTED);
  if(i==35)IceUi.center(c,textRenderer,">",xx+cw-27,yy+2,23,17,IceUi.MUTED);
  else IceUi.switcher(c,switchX,yy+8,switches[i]);
 }
 FrostShape.round(c,x+w-10,top,3,track,1,IceUi.SURFACE);
 if(max>0)FrostShape.round(c,x+w-10,top+offset*(track-thumb)/max,3,thumb,1,IceUi.accent());
 int count=0;for(int i:list)if(on(i))count++;
 c.fill(x+12,y+h-22,x+w-12,y+h-21,IceUi.LINE);
 String hint=hover>=0?DESC[hover]:"ЛКМ — включить/выключить  •  ПКМ — настройки";
 String counts=count+" / "+list.length;
 IceUi.label(c,textRenderer,hint,x+12,y+h-15,w-36-textRenderer.getWidth(counts),IceUi.MUTED);
 MenuInk.draw(c,textRenderer,counts,x+w-12-textRenderer.getWidth(counts),y+h-15,IceUi.accent(),false);
 }
 private static float nextHandScale(float v){int pct=Math.round(v*100);return (pct>=100?40:pct+5)/100f;}
 private void drawColors(DrawContext c,int x,int y,int w,int mx,int my,boolean click,boolean glow){
  int[] colors={0xFF82D9F2,0xFFF2D09A,0xFFB7A7FF,0xFFEF718D,0xFF82E99D,0xFFFFFFFF};
  var s=IceVisualsClient.settings;int size=Math.min(24,Math.max(10,(w-20)/6));
  for(int i=0;i<colors.length;i++){int xx=x+i*(size+3);FrostShape.round(c,xx,y,size,16,4,(glow?s.glowColor:s.worldParticleColor)==colors[i]?IceUi.TEXT:IceUi.SURFACE);FrostShape.round(c,xx+2,y+2,size-4,12,3,colors[i]);if(click&&hit(mx,my,xx,y,size,16)){if(glow)s.glowColor=colors[i];else s.worldParticleColor=colors[i];s.save();}}
 }
 @Override public void close(){if(blurDragging){IceVisualsClient.settings.save();blurDragging=false;}client.setScreen(parent);}
}
