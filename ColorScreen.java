package hu.lyricshud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.IntConsumer;

public class ColorScreen extends Screen {
    private final Screen parent;
    private int r, g, b, offset;

    public ColorScreen(Screen parent) {
        super(Text.literal("Szöveg beállításai"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int c = LyricsConfig.color;
        r = (c >> 16) & 255; g = (c >> 8) & 255; b = c & 255;
        offset = LyricsConfig.offsetMs;
        int x = width / 2 - 100, y = height / 2 - 50;
        addDrawableChild(new Sl(x, y, "Piros", 0, 255, 1, r, v -> r = v, ""));
        addDrawableChild(new Sl(x, y + 24, "Zöld", 0, 255, 1, g, v -> g = v, ""));
        addDrawableChild(new Sl(x, y + 48, "Kék", 0, 255, 1, b, v -> b = v, ""));
        addDrawableChild(new Sl(x, y + 78, "Szinkron", -3000, 3000, 100, offset, v -> offset = v, " ms"));
        addDrawableChild(ButtonWidget.builder(Text.literal("Kész"), btn -> close())
                .dimensions(x, y + 106, 200, 20).build());
    }

    private void apply() {
        LyricsConfig.color = (r << 16) | (g << 8) | b;
        LyricsConfig.offsetMs = offset;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 90, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "\u266A Így fog kinézni a szöveg",
                width / 2, height / 2 - 70, 0xFF000000 | LyricsConfig.color);
        super.render(ctx, mx, my, delta);
    }

    @Override
    public void close() {
        apply();
        LyricsConfig.save();
        client.setScreen(parent);
    }

    private class Sl extends SliderWidget {
        private final String name, unit;
        private final int min, max, step;
        private final IntConsumer set;

        Sl(int x, int y, String name, int min, int max, int step, int val, IntConsumer set, String unit) {
            super(x, y, 200, 20, Text.empty(), (val - min) / (double) (max - min));
            this.name = name; this.min = min; this.max = max; this.step = step; this.set = set; this.unit = unit;
            updateMessage();
        }

        private int current() {
            return min + (int) Math.round(value * (max - min) / step) * step;
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(name + ": " + current() + unit));
        }

        @Override
        protected void applyValue() {
            set.accept(current());
            apply();
        }
    }
}
