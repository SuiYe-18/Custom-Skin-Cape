package com.suiyetr.customskincape.client.gui;

import com.suiyetr.customskincape.client.skin.SkinEntry;
import com.suiyetr.customskincape.client.skin.SkinFileManager;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Skin and cape picker: a borderless 3 x 2 grid on the left, a rotating player
 * preview on the right. PNG files can be dropped straight into the window.
 */
public class AppearanceScreen extends Screen {

    private static final int GAP = 8;
    private static final int COLUMNS = 3;
    private static final int ROWS = 2;
    private static final int PER_PAGE = COLUMNS * ROWS;
    private static final int GRID_LEFT = 20;
    private static final int GRID_TOP = 58;
    private static final String ACCOUNT_ENTRY = "__account__";

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    private final Screen parent;
    private boolean capeTab;
    private int scrollRow;
    private Component status = Component.empty();
    private int statusTicks;

    public AppearanceScreen(Screen parent) {
        super(Component.translatable("customskincape.title"));
        this.parent = parent;
    }

    private SkinFileManager.Library library() {
        return capeTab ? SkinFileManager.CAPES : SkinFileManager.SKINS;
    }

    private List<SkinEntry> entries() {
        List<SkinEntry> list = new ArrayList<>();
        if (!capeTab) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                list.add(new SkinEntry(ACCOUNT_ENTRY, minecraft.player.getSkinTextureLocation(), false, 64, 64));
            }
        }
        list.addAll(library().list());
        return list;
    }

    /** Tiles scale down when the GUI is short, so two rows always fit. */
    private int bottomLimit() {
        return this.height - 58;
    }

    private int tileSize() {
        int usable = bottomLimit() - GRID_TOP - GAP;
        int tile = (usable - GAP) / ROWS;
        return Math.max(40, Math.min(64, tile));
    }

    private int gridWidth() {
        return COLUMNS * tileSize() + (COLUMNS - 1) * GAP;
    }

    @Override
    protected void init() {
        for (SkinEntry entry : library().list()) {
            LOGGER.info("Tile {}: thumbnail={} slim={} size={}x{}", entry.name(),
                    entry.hasThumbnail(), entry.slim(), entry.width(), entry.height());
        }
        int tabWidth = 120;
        addRenderableWidget(Button.builder(Component.translatable("customskincape.tab.skin"), b -> switchTab(false))
                .bounds(GRID_LEFT, 26, tabWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("customskincape.tab.cape"), b -> switchTab(true))
                .bounds(GRID_LEFT + tabWidth + 4, 26, tabWidth, 20).build());

        int syncWidth = 108;
        addRenderableWidget(Button.builder(
                        Component.translatable(com.suiyetr.customskincape.client.ShareState.enabled()
                                ? "customskincape.button.sync_on" : "customskincape.button.sync_off"),
                        b -> toggleSharing())
                .bounds(this.width - syncWidth - 8, 26, syncWidth, 20).build());

        int bottom = this.height - 28;
        addRenderableWidget(Button.builder(Component.translatable("customskincape.button.reload"), b -> reloadFiles())
                .bounds(GRID_LEFT, bottom, 92, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("customskincape.button.open_folder"), b -> openFolder())
                .bounds(GRID_LEFT + 96, bottom, 92, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("customskincape.button.settings"),
                        b -> Minecraft.getInstance().setScreen(SettingsScreenFactory.create(this)))
                .bounds(GRID_LEFT + 192, bottom, 92, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("customskincape.button.reset"), b -> resetToDefault())
                .bounds(this.width - 96, bottom, 76, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),
                        b -> Minecraft.getInstance().setScreen(parent))
                .bounds(this.width - 96, bottom - 24, 76, 20).build());
    }

    private void switchTab(boolean cape) {
        this.capeTab = cape;
        this.scrollRow = 0;
        this.status = Component.empty();
        this.rebuildWidgets();
    }

    /** Turns multiplayer sharing on or off and tells the server immediately. */
    private void toggleSharing() {
        com.suiyetr.customskincape.client.net.ClientSkinSync.toggle();
        boolean on = com.suiyetr.customskincape.client.ShareState.enabled();
        this.status = Component.translatable(on
                ? "customskincape.status.sync_on" : "customskincape.status.sync_off");
        this.statusTicks = 100;
        this.rebuildWidgets();
    }

    private void reloadFiles() {
        int count = library().scan().size();
        this.status = Component.translatable(capeTab
                ? "customskincape.status.capes" : "customskincape.status.skins", String.valueOf(count));
        this.statusTicks = 100;
    }

    private void openFolder() {
        File dir = library().ensureFolder().toFile();
        Util.getPlatform().openFile(dir);
    }

    private void resetToDefault() {
        library().clear();
        this.status = Component.translatable("customskincape.status.account");
        this.statusTicks = 100;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);

        List<SkinEntry> entries = entries();
        String applied = library().appliedName();
        int tile = tileSize();
        int gridWidth = gridWidth();
        int panelBottom = bottomLimit();

        graphics.fill(GRID_LEFT - 4, GRID_TOP - 4, GRID_LEFT + gridWidth + 4, panelBottom, 0x80000000);

        if (entries.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.translatable("customskincape.status.empty"),
                    GRID_LEFT + gridWidth / 2, GRID_TOP + 30, 0xAAAAAA);
        } else {
            for (int index = scrollRow * COLUMNS;
                 index < entries.size() && index < scrollRow * COLUMNS + PER_PAGE; index++) {
                int slot = index - scrollRow * COLUMNS;
                if (slot >= PER_PAGE) {
                    break;
                }
                int x = GRID_LEFT + (slot % COLUMNS) * (tile + GAP);
                int y = GRID_TOP + (slot / COLUMNS) * (tile + GAP);
                SkinEntry entry = entries.get(index);
                drawTile(graphics, entry, x, y, tile,
                        entry.name().equals(applied) || (ACCOUNT_ENTRY.equals(entry.name()) && applied == null));
            }
        }

        int previewLeft = GRID_LEFT + gridWidth + 28;
        int previewRight = this.width - 16;
        graphics.fill(previewLeft, GRID_TOP - 4, previewRight, panelBottom, 0x80000000);
        if (Minecraft.getInstance().player != null) {
            int centerX = (previewLeft + previewRight) / 2;
            PreviewRenderer.drawEntity(graphics, Minecraft.getInstance().player,
                    centerX, panelBottom - 52, 46, PreviewState.angle());
        }
        graphics.drawCenteredString(this.font,
                Component.translatable(capeTab ? "customskincape.tab.cape" : "customskincape.tab.skin"),
                (previewLeft + previewRight) / 2, GRID_TOP - 18, 0xAAAAAA);
        if (applied != null) {
            graphics.drawCenteredString(this.font, applied, (previewLeft + previewRight) / 2,
                    GRID_TOP - 6, 0x55FF55);
        }

        if (statusTicks > 0 && !status.getString().isEmpty()) {
            graphics.drawCenteredString(this.font, status, GRID_LEFT + gridWidth / 2,
                    panelBottom - 12, 0xFFFF55);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /**
     * Borderless thumbnail. Skins use the pre-composited face + hat image, so the
     * second layer is always visible; capes show their front panel at 1 : 1.
     */
    private void drawTile(GuiGraphics graphics, SkinEntry entry, int x, int y, int tile, boolean selected) {
        int textureWidth = entry.width();
        int textureHeight = entry.height();
        int scale = Math.max(1, textureWidth / 64);
        int content = tile - 16;
        if (capeTab) {
            int height = content;
            int width = Math.max(8, height * 10 / 16);
            graphics.blit(entry.texture(), x + (tile - width) / 2, y + 2, width, height,
                    (float) scale, (float) scale, 10 * scale, 16 * scale, textureWidth, textureHeight);
        } else if (entry.hasThumbnail()) {
            int side = 8 * scale;
            graphics.blit(entry.thumbnail(), x + (tile - content) / 2, y + 2, content, content,
                    0.0F, 0.0F, side, side, side, side);
        } else {
            graphics.blit(entry.texture(), x + (tile - content) / 2, y + 2, content, content,
                    8.0F * scale, 8.0F * scale, 8 * scale, 8 * scale, textureWidth, textureHeight);
        }
        String size = entry.width() + "×" + entry.height() + (scale > 1 ? " HD" : "");
        var pose = graphics.pose();
        pose.pushPose();
        pose.scale(0.5F, 0.5F, 1.0F);
        graphics.drawString(this.font, size, (x + 4) * 2, (y + tile - 11) * 2,
                selected ? 0x55FF55 : (scale > 1 ? 0x7FD8FF : 0x9E9E9E), false);
        pose.popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button != 0) {
            return false;
        }
        List<SkinEntry> entries = entries();
        int tile = tileSize();
        for (int index = scrollRow * COLUMNS;
             index < entries.size() && index < scrollRow * COLUMNS + PER_PAGE; index++) {
            int slot = index - scrollRow * COLUMNS;
            if (slot >= PER_PAGE) {
                break;
            }
            int x = GRID_LEFT + (slot % COLUMNS) * (tile + GAP);
            int y = GRID_TOP + (slot / COLUMNS) * (tile + GAP);
            if (mouseX >= x && mouseX <= x + tile && mouseY >= y && mouseY <= y + tile) {
                SkinEntry entry = entries.get(index);
                if (ACCOUNT_ENTRY.equals(entry.name())) {
                    library().clear();
                    com.suiyetr.customskincape.client.net.ClientSkinSync.shareCurrent();
                    this.status = Component.translatable("customskincape.status.account");
                    this.statusTicks = 100;
                    return true;
                }
                if (library().apply(entry.name())) {
                    com.suiyetr.customskincape.client.net.ClientSkinSync.shareCurrent();
                    this.status = Component.translatable(capeTab
                            ? "customskincape.command.cape.applied"
                            : "customskincape.command.skin.applied", entry.name());
                    this.statusTicks = 100;
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        PreviewState.drag((float) dragX);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int totalRows = (entries().size() + COLUMNS - 1) / COLUMNS;
        int lastStart = Math.max(0, totalRows - ROWS);
        if (lastStart > 0 && delta != 0) {
            int step = (int) Math.signum(delta) * ROWS;
            scrollRow = Math.max(0, Math.min(lastStart, scrollRow - step));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    /** Dropping a PNG copies it into the active library folder, then loads and applies it. */
    @Override
    public void onFilesDrop(List<Path> paths) {
        int imported = 0;
        SkinEntry last = null;
        Path folder = library().ensureFolder();
        for (Path path : paths) {
            String name = path.getFileName().toString();
            if (!name.toLowerCase(java.util.Locale.ROOT).endsWith(".png")) {
                continue;
            }
            try {
                Files.createDirectories(folder);
                Path target = folder.resolve(name);
                Files.copy(path, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                imported++;
            } catch (Exception e) {
                this.status = Component.literal("Failed to import " + name);
                this.statusTicks = 100;
            }
        }
        if (imported > 0) {
            library().scan();
            List<SkinEntry> loaded = library().list();
            for (SkinEntry entry : loaded) {
                for (Path path : paths) {
                    String base = path.getFileName().toString();
                    int dot = base.lastIndexOf('.');
                    if (dot > 0) {
                        base = base.substring(0, dot);
                    }
                    if (entry.name().equalsIgnoreCase(base)) {
                        last = entry;
                    }
                }
            }
            if (last != null) {
                library().apply(last.name());
                com.suiyetr.customskincape.client.net.ClientSkinSync.shareCurrent();
            }
            this.status = Component.translatable("customskincape.status.imported", String.valueOf(imported));
            this.statusTicks = 100;
        }
    }

    @Override
    public void tick() {
        if (statusTicks > 0) {
            statusTicks--;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public static void open(Screen parent) {
        Minecraft.getInstance().setScreen(new AppearanceScreen(parent));
    }
}
