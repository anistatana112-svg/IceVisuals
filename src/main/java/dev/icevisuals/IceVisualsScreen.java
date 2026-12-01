package dev.icevisuals;

import java.net.URI;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

public final class IceVisualsScreen extends Screen {
    public enum Tab { VISUALS, UPDATE, EXTRAS }
    private final Screen parent;
    private final UpdateChecker updates;
    private final Tab tab;
    private int left, top;

    public IceVisualsScreen(Screen parent, UpdateChecker updates, Tab tab) {
        super(Text.literal("IceVisuals"));
        this.parent = parent;
        this.updates = updates;
        this.tab = tab;
    }
    public Screen parentScreen() { return parent; }

    @Override protected void init() {
        left = (width - 348) / 2;
        top = (height - 245) / 2;
        addDrawableChild(ButtonWidget.builder(Text.literal("Visuals"), b ->
            client.setScreen(new IceVisualsScreen(parent, updates, Tab.VISUALS)))
            .dimensions(left + 15, top + 42, 153, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Update"), b ->
            client.setScreen(new IceVisualsScreen(parent, updates, Tab.UPDATE)))
            .dimensions(left + 180, top + 42, 153, 20).build());

        if (tab == Tab.EXTRAS) {
            addDrawableChild(ButtonWidget.builder(Text.literal("CustomSky"),b->{IceVisualsClient.settings.customSky=!IceVisualsClient.settings.customSky;IceVisualsClient.settings.save();}).dimensions(left+16,top+75,150,20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Trajectories"),b->{IceVisualsClient.settings.trajectories=!IceVisualsClient.settings.trajectories;IceVisualsClient.settings.save();}).dimensions(left+180,top+75,150,20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Music HUD"),b->{IceVisualsClient.settings.music=!IceVisualsClient.settings.music;IceVisualsClient.settings.save();}).dimensions(left+16,top+100,150,20).build());
            String[] media={"Previous","Play / Pause","Next"};int[] keys={177,179,176};for(int i=0;i<3;i++){final int k=keys[i];addDrawableChild(ButtonWidget.builder(Text.literal(media[i]),b->NewVisuals.media(k)).dimensions(left+16+i*106,top+125,102,20).build());}
            String[] labels={"Left","Right","Up","Down","Smaller","Larger"};for(int i=0;i<6;i++){final int k=i;addDrawableChild(ButtonWidget.builder(Text.literal(labels[i]),b->NewVisuals.move(IceVisualsClient.settings,k)).dimensions(left+16+(i%3)*106,top+150+(i/3)*22,102,20).build());}
        } else if (tab == Tab.VISUALS) {
            addDrawableChild(ButtonWidget.builder(
                Text.literal("Watermark: " + (IceVisualsClient.settings.watermark ? "ON" : "OFF")), b -> {
                    IceVisualsClient.settings.watermark = !IceVisualsClient.settings.watermark;
                    IceVisualsClient.settings.save();
                    b.setMessage(Text.literal("Watermark: " + (IceVisualsClient.settings.watermark ? "ON" : "OFF")));
                }).dimensions(left + 18, top + 100, 145, 20).build());
            addDrawableChild(ButtonWidget.builder(
                Text.literal("Update alerts: " + (IceVisualsClient.settings.updateNotifications ? "ON" : "OFF")), b -> {
                    IceVisualsClient.settings.updateNotifications = !IceVisualsClient.settings.updateNotifications;
                    IceVisualsClient.settings.save();
                    b.setMessage(Text.literal("Update alerts: " + (IceVisualsClient.settings.updateNotifications ? "ON" : "OFF")));
                }).dimensions(left + 180, top + 100, 150, 20).build());
            String[] names={"ArmorHUD","TargetHUD","CooldownHUD","SnowParticles","FakeName"};
            for(int i=0;i<names.length;i++){final int n=i;addDrawableChild(ButtonWidget.builder(Text.literal(names[i]+": "+(ExtraVisuals.enabled(IceVisualsClient.settings,n)?"ON":"OFF")),b->{ExtraVisuals.toggle(IceVisualsClient.settings,n);b.setMessage(Text.literal(names[n]+": "+(ExtraVisuals.enabled(IceVisualsClient.settings,n)?"ON":"OFF")));}).dimensions(left+18+(i%2)*155,top+128+(i/2)*22,145,20).build());}
        } else {
            addDrawableChild(ButtonWidget.builder(Text.literal("Проверить обновления"), b ->
                updates.check()).dimensions(left + 16, top + 205, 151, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Открыть GitHub Releases"), b ->
                openGithub()).dimensions(left + 180, top + 205, 152, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Extras"),b->client.setScreen(new IceVisualsScreen(parent,updates,Tab.EXTRAS))).dimensions(left+18,top+225,145,18).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("×"), b -> close())
            .dimensions(left + 310, top + 10, 23, 18).build());
    }

    private void openGithub() {
        UpdateChecker.Release r = updates.release();
        String url = r != null && updates.state() == UpdateChecker.State.NEW_VERSION
            ? r.url() : UpdateChecker.RELEASES_URL;
        Util.getOperatingSystem().open(url);
    }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x99050912);
        ctx.fill(left, top, left + 348, top + 245, 0xF0101E30);
        ctx.fill(left, top, left + 348, top + 3, 0xFF9CE8FF);
        ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,
            IceVisualsClient.LOGO, left + 13, top + 11, 0f, 0f, 19, 19, 48, 48);
        ctx.drawText(textRenderer, "IceVisuals", left + 37, top + 16, 0xFF9CE8FF, true);
        ctx.drawText(textRenderer, "1.0.1  |  Fabric 1.21.11", left + 174, top + 16, 0xFFC5D7E3, false);

        if (tab == Tab.EXTRAS) {ctx.drawText(textRenderer,"Sky / Music / Trajectories / HUD Editor",left+18,top+66,0xFF9CE8FF,false);} else if (tab == Tab.VISUALS) {
            ctx.drawText(textRenderer, "Ледяное оформление Minecraft", left + 18, top + 77, 0xFFE1F6FF, false);
        } else {
            ctx.drawText(textRenderer, "Установленная версия: " + updates.currentVersion(),
                left + 18, top + 72, 0xFFE1F6FF, false);
            switch (updates.state()) {
                case NOT_CHECKED, CHECKING -> ctx.drawText(textRenderer,
                    "Проверка GitHub Releases...", left + 18, top + 91, 0xFFB7D7E9, false);
                case NO_RELEASES -> ctx.drawText(textRenderer,
                    "Опубликованных релизов пока нет.", left + 18, top + 91, 0xFFB7D7E9, false);
                case ERROR -> ctx.drawText(textRenderer,
                    updates.errorMessage(), left + 18, top + 91, 0xFFFFBBAA, false);
                case CURRENT, NEW_VERSION -> {
                    UpdateChecker.Release r = updates.release();
                    ctx.drawText(textRenderer, updates.state() == UpdateChecker.State.NEW_VERSION
                        ? "Вышло обновление! Пора обновиться." : "Установлена актуальная версия.",
                        left + 18, top + 89, updates.state() == UpdateChecker.State.NEW_VERSION
                            ? 0xFF9CE8FF : 0xFFD8E9F6, true);
                    ctx.drawText(textRenderer, "Релиз: " + r.version(),
                        left + 18, top + 108, 0xFFE1F6FF, false);
                    ctx.drawText(textRenderer, "Что изменилось:", left + 18, top + 123, 0xFF9CE8FF, true);
                    int lineY = top + 136;
                    for (OrderedText line : textRenderer.wrapLines(Text.literal(r.changes()), 305)) {
                        if (lineY > top + 190) break;
                        ctx.drawText(textRenderer, line, left + 18, lineY, 0xFFCCDDEA, false);
                        lineY += 11;
                    }
                }
            }
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override public void close() {
        client.setScreen(parent);
    }
}
