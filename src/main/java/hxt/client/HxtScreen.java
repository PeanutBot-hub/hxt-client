package hxt.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

public class HxtScreen extends Screen {
    private int tab = 0;

    public HxtScreen() {
        super(Text.literal("HXT Client"));
    }

    @Override
    protected void init() {
        HxtConfig c = HxtConfig.get();
        String[] tabs = {"Sword", "Sky", "3D Skins"};
        for (int i = 0; i < tabs.length; i++) {
            final int index = i;
            String label = i == tab ? "> " + tabs[i] + " <" : tabs[i];
            addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                tab = index;
                clearAndInit();
            }).dimensions(width / 2 - 152 + i * 102, 36, 100, 20).build());
        }

        if (tab == 0) {
            cycle(0, () -> "Animation: " + c.animation,
                    () -> c.animation = next(HxtConfig.Anim.values(), c.animation.ordinal()));
            slider(1, "Item size", 0.4, 1.6, c.itemScale, v -> c.itemScale = (float) v);
            slider(2, "Left / right", -0.5, 0.5, c.itemX, v -> c.itemX = (float) v);
            slider(3, "Down / up", -0.5, 0.5, c.itemY, v -> c.itemY = (float) v);
            slider(4, "Close / far", -0.5, 0.5, c.itemZ, v -> c.itemZ = (float) v);
        } else if (tab == 1) {
            cycle(0, () -> "Sky: " + c.sky, () -> c.sky = next(HxtConfig.Sky.values(), c.sky.ordinal()));
            cycle(1, () -> "Extra stars: " + onOff(c.extraStars), () -> c.extraStars = !c.extraStars);
        } else {
            cycle(0, () -> "My 3D skin: " + onOff(c.skinSelf), () -> c.skinSelf = !c.skinSelf);
            cycle(1, () -> "Other players: " + onOff(c.skinOthers), () -> c.skinOthers = !c.skinOthers);
            slider(2, "Distance (blocks)", 4, 32, c.skinDistance, v -> c.skinDistance = (int) Math.round(v));
            slider(3, "Max other players", 1, 24, c.skinMaxPlayers, v -> c.skinMaxPlayers = (int) Math.round(v));
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(width / 2 - 100, 66 + 5 * 24, 200, 20).build());
    }

    private static <T> T next(T[] values, int current) {
        return values[(current + 1) % values.length];
    }

    private static String onOff(boolean b) {
        return b ? "ON" : "OFF";
    }

    private void cycle(int row, Supplier<String> label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label.get()), b -> {
            action.run();
            b.setMessage(Text.literal(label.get()));
        }).dimensions(width / 2 - 100, 66 + row * 24, 200, 20).build());
    }

    private void slider(int row, String name, double min, double max, double current, DoubleConsumer set) {
        double start = Math.max(0, Math.min(1, (current - min) / (max - min)));
        SliderWidget widget = new SliderWidget(width / 2 - 100, 66 + row * 24, 200, 20, Text.empty(), start) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                double v = min + value * (max - min);
                String shown = max > 3 ? Long.toString(Math.round(v)) : String.format("%.2f", v);
                setMessage(Text.literal(name + ": " + shown));
            }

            @Override
            protected void applyValue() {
                set.accept(min + value * (max - min));
            }
        };
        addDrawableChild(widget);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "HXT CLIENT", width / 2, 18, 0xFFB46CFF);
    }

    @Override
    public void close() {
        HxtConfig.save();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
