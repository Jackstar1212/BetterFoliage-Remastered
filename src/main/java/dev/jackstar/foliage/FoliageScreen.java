package dev.jackstar.foliage;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import org.slf4j.LoggerFactory;

final class FoliageScreen extends Screen {
    private static final String PREFIX = "betterfoliage_remastered.";
    private static final String[][] PAGES = {
        {"trees", "density", "size", "variation", "speciesVariation", "snow", "snowAmount", "leafWind"},
        {"plants", "grassDetail", "flowerDetail", "saplingDetail", "potDetail", "hangingDetail", "bambooDetail"},
        {"wind", "travelingWind", "weather", "windStrength", "windSpeed", "grassWind", "flowerWind",
            "saplingWind", "potWind", "shelter", "deferToShaders"},
        {"water", "seaCurrent", "kelpCurrent", "currentSpeed", "flowStrength", "seaWithShaders"},
        {"general", "enabled", "stableReload", "distanceDetail", "detailDistance"}
    };
    private final JsonObject original;
    private JsonObject draft;
    private int page;
    private boolean failed;

    static void install() {
        var key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.betterfoliage_remastered.settings", InputConstants.KEY_J, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) {
                if (client.level != null && client.gui.screen() == null) client.gui.setScreen(new FoliageScreen());
            }
        });
    }

    FoliageScreen() {
        super(Component.literal("Better Foliage Remastered"));
        original = Settings.readJson();
        draft = Settings.JSON.toJsonTree(Settings.load()).getAsJsonObject();
    }

    private static Component label(String key) {
        return Component.translatable(PREFIX + key);
    }

    private void button(Component text, int x, int y, int w, Button.OnPress action) {
        addRenderableWidget(Button.builder(text, action).bounds(x, y, w, 20).build());
    }

    private void save() {
        try {
            if (original == null || !original.equals(Settings.readJson())) throw new IOException("Check config on disk");
            var merged = original.deepCopy();
            draft.entrySet().forEach(e -> merged.add(e.getKey(), e.getValue()));
            var temp = Files.createTempFile(Settings.FILE.getParent(), "foliage-", ".tmp");
            try {
                Files.writeString(temp, Settings.JSON.toJson(merged) + "\n");
                Files.move(temp, Settings.FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
            onClose();
        } catch (IOException | RuntimeException ex) {
            failed = true;
            LoggerFactory.getLogger("betterfoliage_remastered").warn("Cannot save foliage config", ex);
        }
    }

    @Override
    protected void init() {
        int w = Math.min(370, width - 16);
        int left = (width - w) / 2, y = Math.max(4, (height - 210) / 2);
        int tab = w / PAGES.length;
        for (int i = 0; i < PAGES.length; i++) {
            int index = i;
            var b = Button.builder(label(PAGES[i][0]), ignored -> {
                page = index;
                rebuildWidgets();
            }).bounds(left + tab * i, y + 19, tab - 2, 20).build();
            b.active = i != page;
            addRenderableWidget(b);
        }
        for (int i = 1; i < PAGES[page].length; i++) {
            String key = PAGES[page][i];
            int x = left + (i - 1) % 2 * (w / 2), row = y + 46 + (i - 1) / 2 * 23;
            int size = w / 2 - 3;
            if (draft.getAsJsonPrimitive(key).isBoolean()) {
                button(toggle(key), x, row, size, b -> {
                    draft.addProperty(key, !draft.get(key).getAsBoolean());
                    b.setMessage(toggle(key));
                });
            } else {
                double min = switch (key) {
                    case "size" -> .25;
                    case "detailDistance" -> 32;
                    case "windSpeed", "currentSpeed" -> .1;
                    default -> 0;
                };
                double max = switch (key) {
                    case "size" -> 1.35;
                    case "snowAmount" -> 1.25;
                    case "windStrength", "flowStrength" -> 2;
                    case "windSpeed", "currentSpeed" -> 3;
                    case "detailDistance" -> 224;
                    default -> 1;
                };
                var slider = new AbstractSliderButton(x, row, size, 20, Component.empty(),
                        (draft.get(key).getAsDouble() - min) / (max - min)) {
                    protected void applyValue() {
                        double v = min + value * (max - min);
                        if (key.equals("detailDistance")) draft.addProperty(key, (int)Math.round(v));
                        else draft.addProperty(key, Math.round(v * 100) / 100f);
                    }
                    protected void updateMessage() { setMessage(number(key)); }
                };
                slider.setMessage(number(key));
                addRenderableWidget(slider);
            }
        }
        int third = w / 3;
        button(label("reset"), left, y + 182, third - 2, b -> {
            draft = Settings.JSON.toJsonTree(new Settings()).getAsJsonObject();
            rebuildWidgets();
        });
        button(Component.translatable("gui.cancel"), left + third, y + 182, third - 2, b -> onClose());
        button(label("save"), left + 2 * third, y + 182, third - 2, b -> save());
    }

    private Component number(String key) {
        return label(key).copy().append("  ").append(key.equals("detailDistance") ? draft.get(key).getAsString()
            : String.format(Locale.ROOT, "%.2f", draft.get(key).getAsDouble()));
    }

    private Component toggle(String key) {
        return label(key).copy().append("  ").append(Component.translatable(
            draft.get(key).getAsBoolean() ? "options.on" : "options.off"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui) {
        super.extractRenderState(gui);
        int top = Math.max(4, (height - 210) / 2);
        gui.centeredText(font, title, width / 2, top + 3, 0xffe3f7cd);
        gui.centeredText(font, label(failed ? "error" : "restart"), width / 2, top + 166,
            failed ? 0xffff7777 : 0xffdedede);
    }
}