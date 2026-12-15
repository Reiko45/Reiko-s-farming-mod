package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.harvestdecor.Carving;
import io.github.reiko45.reikosfarming.harvestdecor.PumpkinCarving;
import io.github.reiko45.reikosfarming.harvestdecor.PumpkinFace;
import io.github.reiko45.reikosfarming.harvestdecor.PumpkinLight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.CommonColors;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The carving screen a Carving Knife opens on a pumpkin: the pumpkin's face, big, a square for each cut. Left-click (or drag) to
 * cut, right-click to take back a cut made here; cuts already in the pumpkin stay. Start from a ready-made face, carve with both
 * sides mirrored, then Carve to cut it into the pumpkin.
 */
public class CarvingScreen extends Screen {
    private static final ResourceLocation PUMPKIN = ResourceLocation.withDefaultNamespace("textures/block/pumpkin_side.png");
    /** Pixels on screen for each pixel of the pumpkin's face. */
    private static final int CELL = 10;
    private static final int GRID = 16 * CELL;
    private static final int BUTTON_WIDTH = 110;
    /** The colours of a cut, as {@link CarvedPumpkinRenderer} draws them. */
    private static final int DARK = 0xFF441300;
    private static final int DARK_EDGE = 0xFF2D0003;
    private static final int FLAME = 0xFFFEFFA1;
    private static final int FLAME_EDGE = 0xFFFFE156;
    private static final int FLAME_LEFT = 0xFFFFC264;
    private static final int SOUL = 0xFFC8FFFB;
    private static final int SOUL_EDGE = 0xFF63E8F0;
    private static final int SOUL_LEFT = 0xFF34A9C2;

    private final BlockPos pos;
    private final Direction face;
    /** What's already cut in the pumpkin: it can't be put back. */
    private final Carving base;
    private final PumpkinLight glow;
    private Carving carving;
    private boolean mirror = true;
    private int faceIndex = -1;
    /** While the mouse is held on the grid: whether it's cutting (or taking cuts back). */
    private Boolean dragCutting;
    private Button faceButton;
    private Button mirrorButton;

    public CarvingScreen(BlockPos pos, Direction face, Carving base, PumpkinLight glow) {
        super(Component.translatable("screen.reikosfarming.carving"));
        this.pos = pos;
        this.face = face;
        this.base = base;
        this.glow = glow;
        this.carving = base;
    }

    /** Opens the carving screen for the pumpkin at {@code pos}. */
    public static void open(BlockPos pos, Direction face, Carving carving, PumpkinLight glow) {
        Minecraft.getInstance().setScreen(new CarvingScreen(pos, face, carving, glow));
    }

    private int gridX() {
        return (width - GRID - 12 - BUTTON_WIDTH) / 2;
    }

    private int gridY() {
        return (height - GRID) / 2 + 6;
    }

    @Override
    protected void init() {
        int x = gridX() + GRID + 12;
        int y = gridY();
        faceButton = addRenderableWidget(Button.builder(faceLabel(), button -> nextFace()).bounds(x, y, BUTTON_WIDTH, 20).build());
        mirrorButton = addRenderableWidget(Button.builder(mirrorLabel(), button -> {
            mirror = !mirror;
            button.setMessage(mirrorLabel());
        }).bounds(x, y + 24, BUTTON_WIDTH, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.reikosfarming.carving.clear"), button -> {
            carving = base;
            faceIndex = -1;
            faceButton.setMessage(faceLabel());
        }).bounds(x, y + 48, BUTTON_WIDTH, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.reikosfarming.carving.carve"), button -> carve())
                .bounds(x, y + GRID - 44, BUTTON_WIDTH, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(x, y + GRID - 20, BUTTON_WIDTH, 20).build());
    }

    private Component faceLabel() {
        return faceIndex < 0 ? Component.translatable("screen.reikosfarming.carving.faces")
                : Component.translatable("screen.reikosfarming.carving.face",
                        Component.translatable(PumpkinFace.values()[faceIndex].translationKey()));
    }

    private Component mirrorLabel() {
        return Component.translatable(mirror ? "screen.reikosfarming.carving.mirror_on" : "screen.reikosfarming.carving.mirror_off");
    }

    /** The next ready-made face, cut over what's already in the pumpkin. */
    private void nextFace() {
        faceIndex = (faceIndex + 1) % PumpkinFace.values().length;
        carving = base.plus(PumpkinFace.values()[faceIndex].carving());
        faceButton.setMessage(faceLabel());
    }

    private void carve() {
        if (!carving.equals(base)) {
            PacketDistributor.sendToServer(new PumpkinCarving.Carve(pos, face, carving));
        }
        onClose();
    }

    // --- Cutting with the mouse

    /** The cut under the mouse, as {x, y}, or null off the grid. */
    private int[] cellAt(double mouseX, double mouseY) {
        int x = (int) Math.floor((mouseX - gridX()) / CELL) - 1;
        int y = (int) Math.floor((mouseY - gridY()) / CELL) - 1;
        return Carving.inside(x, y) ? new int[] {x, y} : null;
    }

    private void apply(int[] cell, boolean cut) {
        carving = set(carving, cell[0], cell[1], cut);
        if (mirror) {
            carving = set(carving, Carving.SIZE - 1 - cell[0], cell[1], cut);
        }
    }

    /** Cuts, or takes back a cut, unless it was already cut in the pumpkin. */
    private Carving set(Carving current, int x, int y, boolean cut) {
        if (!cut && base.isCut(x, y)) {
            return current;
        }
        return current.with(x, y, cut);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int[] cell = cellAt(mouseX, mouseY);
        if (cell != null && (button == 0 || button == 1)) {
            dragCutting = button == 0;
            apply(cell, dragCutting);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragCutting != null) {
            int[] cell = cellAt(mouseX, mouseY);
            if (cell != null) {
                apply(cell, dragCutting);
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragCutting = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    // --- Drawing

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int gx = gridX();
        int gy = gridY();
        graphics.drawCenteredString(font, title, width / 2, gy - 18, CommonColors.WHITE);
        graphics.blit(PUMPKIN, gx, gy, GRID, GRID, 0.0F, 0.0F, 16, 16, 16, 16);
        for (int y = 0; y < Carving.SIZE; y++) {
            for (int x = 0; x < Carving.SIZE; x++) {
                if (carving.isCut(x, y)) {
                    int left = gx + (x + 1) * CELL;
                    int top = gy + (y + 1) * CELL;
                    graphics.fill(left, top, left + CELL, top + CELL, color(x, y));
                }
            }
        }
        int[] hover = cellAt(mouseX, mouseY);
        if (hover != null) {
            outline(graphics, hover[0], hover[1]);
            if (mirror && hover[0] != Carving.SIZE - 1 - hover[0]) {
                outline(graphics, Carving.SIZE - 1 - hover[0], hover[1]);
            }
        }
        graphics.drawString(font, Component.translatable("screen.reikosfarming.carving.cuts", carving.cuts()), gx + GRID + 12,
                gy + 76, CommonColors.LIGHT_GRAY);
        graphics.drawCenteredString(font, Component.translatable("screen.reikosfarming.carving.hint"), width / 2, gy + GRID + 6,
                CommonColors.LIGHT_GRAY);
    }

    private void outline(GuiGraphics graphics, int x, int y) {
        int left = gridX() + (x + 1) * CELL;
        int top = gridY() + (y + 1) * CELL;
        graphics.renderOutline(left, top, CELL, CELL, 0xC0FFFFFF);
    }

    /** A cut's colour, shaded as it's drawn on the pumpkin. */
    private int color(int x, int y) {
        boolean leftEdge = !carving.isCut(x - 1, y);
        if (!glow.isLit()) {
            return leftEdge ? DARK_EDGE : DARK;
        }
        boolean edge = !carving.isCut(x + 1, y) || !carving.isCut(x, y - 1) || !carving.isCut(x, y + 1);
        boolean soul = glow == PumpkinLight.SOUL;
        if (leftEdge) {
            return soul ? SOUL_LEFT : FLAME_LEFT;
        }
        if (edge) {
            return soul ? SOUL_EDGE : FLAME_EDGE;
        }
        return soul ? SOUL : FLAME;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
