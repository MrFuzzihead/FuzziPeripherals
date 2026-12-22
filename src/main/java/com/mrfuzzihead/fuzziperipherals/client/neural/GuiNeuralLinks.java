package com.mrfuzzihead.fuzziperipherals.client.neural;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;

import com.mrfuzzihead.fuzziperipherals.content.neural.ContainerNeuralLinks;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkSnapshot;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Owner-only worn Neural Links screen: paired hosts, nearby hosts, open/unpair/pair and refresh actions. */
@SideOnly(Side.CLIENT)
public final class GuiNeuralLinks extends GuiContainer {

    private static final int BORDER = 0xFF2A2A2A;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFD8D8D8;
    private static final int TEXT = 0xFF303030;
    private static final int TEXT_MUTED = 0xFF555555;
    private static final int STATUS_READY_COLOR = 0xFF2E5E2E;
    private static final int STATUS_UNAVAILABLE_COLOR = 0xFF8A3A3A;

    private static final int PAGE_SIZE = 8;
    private static final int ROW_HEIGHT = 15;
    private static final int BUTTON_HEIGHT = 14;
    private static final int BUTTON_ID_BASE = 1000;

    private static final int TITLE_Y = 6;
    private static final int PAIRED_HEADER_Y = 24;
    private static final int PAIRED_ROWS_Y = 38;
    private static final int PAGE_BUTTON_Y = PAIRED_ROWS_Y + PAGE_SIZE * ROW_HEIGHT + 2;
    private static final int NEARBY_HEADER_Y = PAGE_BUTTON_Y + 18;
    private static final int NEARBY_ROWS_Y = NEARBY_HEADER_Y + 14;

    private static final int KIND_REFRESH = 0;
    private static final int KIND_OPEN_TERMINAL = 1;
    private static final int KIND_UNPAIR = 2;
    private static final int KIND_PAIR = 3;
    private static final int KIND_PREV_PAGE = 4;
    private static final int KIND_NEXT_PAGE = 5;

    private final List<RowAction> actions = new ArrayList<>();
    private NeuralLinkSnapshot lastSnapshot;
    private int lastRevision = -1;
    private int currentPage;

    public GuiNeuralLinks(EntityPlayer player, ContainerNeuralLinks container) {
        super(container);
        xSize = 280;
        ySize = NEARBY_ROWS_Y + PAGE_SIZE * ROW_HEIGHT + 6;
    }

    @Override
    public void initGui() {
        super.initGui();
        rebuildButtons(ClientNeuralLinkState.getSnapshot());
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        NeuralLinkSnapshot current = ClientNeuralLinkState.getSnapshot();
        int revision = current == null ? -1 : current.getRevision();
        if (current != lastSnapshot || revision != lastRevision) {
            rebuildButtons(current);
        }
    }

    private void rebuildButtons(NeuralLinkSnapshot snapshot) {
        lastSnapshot = snapshot;
        lastRevision = snapshot == null ? -1 : snapshot.getRevision();
        buttonList.clear();
        actions.clear();

        int linkedCount = snapshot == null ? 0
            : snapshot.getLinkedHosts()
                .size();
        int pageCount = Math.max(1, (linkedCount + PAGE_SIZE - 1) / PAGE_SIZE);
        if (currentPage >= pageCount) {
            currentPage = pageCount - 1;
        }
        if (currentPage < 0) {
            currentPage = 0;
        }

        addButton(guiLeft + xSize - 68, guiTop + 4, 64, BUTTON_HEIGHT, "Refresh", new RowAction(KIND_REFRESH), true);

        if (snapshot != null) {
            List<NeuralLinkSnapshot.LinkedHost> linked = snapshot.getLinkedHosts();
            int start = currentPage * PAGE_SIZE;
            int end = Math.min(linked.size(), start + PAGE_SIZE);
            for (int i = start; i < end; i++) {
                NeuralLinkSnapshot.LinkedHost host = linked.get(i);
                int rowY = guiTop + PAIRED_ROWS_Y + (i - start) * ROW_HEIGHT;
                addButton(
                    guiLeft + xSize - 94,
                    rowY,
                    42,
                    BUTTON_HEIGHT,
                    "Open",
                    new RowAction(KIND_OPEN_TERMINAL, host.getLinkId()),
                    host.getStatus() == NeuralLinkSnapshot.STATUS_READY);
                addButton(
                    guiLeft + xSize - 50,
                    rowY,
                    46,
                    BUTTON_HEIGHT,
                    "Unpair",
                    new RowAction(KIND_UNPAIR, host.getLinkId()),
                    true);
            }
            if (pageCount > 1) {
                addButton(
                    guiLeft + 8,
                    guiTop + PAGE_BUTTON_Y,
                    44,
                    BUTTON_HEIGHT,
                    "Prev",
                    new RowAction(KIND_PREV_PAGE),
                    currentPage > 0);
                addButton(
                    guiLeft + 56,
                    guiTop + PAGE_BUTTON_Y,
                    44,
                    BUTTON_HEIGHT,
                    "Next",
                    new RowAction(KIND_NEXT_PAGE),
                    currentPage < pageCount - 1);
            }
            List<NeuralLinkSnapshot.NearbyHost> nearby = snapshot.getNearbyHosts();
            int nearbyRows = Math.min(nearby.size(), NeuralLinkSnapshot.MAX_CANDIDATES);
            for (int i = 0; i < nearbyRows; i++) {
                NeuralLinkSnapshot.NearbyHost host = nearby.get(i);
                int rowY = guiTop + NEARBY_ROWS_Y + i * ROW_HEIGHT;
                addButton(
                    guiLeft + xSize - 54,
                    rowY,
                    48,
                    BUTTON_HEIGHT,
                    "Pair",
                    new RowAction(KIND_PAIR, host.getEntityId()),
                    true);
            }
        }
    }

    private void addButton(int x, int y, int width, int height, String label, RowAction action, boolean enabled) {
        int id = BUTTON_ID_BASE + actions.size();
        GuiButton button = new GuiButton(id, x, y, width, height, label);
        button.enabled = enabled;
        actions.add(action);
        buttonList.add(button);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button == null) {
            return;
        }
        int index = button.id - BUTTON_ID_BASE;
        if (index < 0 || index >= actions.size()) {
            return;
        }
        RowAction action = actions.get(index);
        if (action == null) {
            return;
        }
        switch (action.kind) {
            case KIND_REFRESH:
                NeuralNetwork.sendLinksOpenRequest();
                break;
            case KIND_OPEN_TERMINAL:
                if (action.linkId != null) {
                    NeuralNetwork.sendRemoteTerminalOpen(action.linkId);
                }
                break;
            case KIND_UNPAIR:
                if (action.linkId != null) {
                    NeuralNetwork.sendLinkUnpair(action.linkId);
                }
                break;
            case KIND_PAIR:
                if (action.entityId > 0) {
                    NeuralNetwork.sendLinkPair(action.entityId);
                }
                break;
            case KIND_PREV_PAGE:
                if (currentPage > 0) {
                    currentPage--;
                    rebuildButtons(ClientNeuralLinkState.getSnapshot());
                }
                break;
            case KIND_NEXT_PAGE:
                int pageCount = pageCount(lastSnapshot);
                if (currentPage < pageCount - 1) {
                    currentPage++;
                    rebuildButtons(ClientNeuralLinkState.getSnapshot());
                }
                break;
            default:
                break;
        }
    }

    private static int pageCount(NeuralLinkSnapshot snapshot) {
        int linkedCount = snapshot == null ? 0
            : snapshot.getLinkedHosts()
                .size();
        return Math.max(1, (linkedCount + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, BORDER);
        drawRect(guiLeft + 1, guiTop + 1, guiLeft + xSize - 1, guiTop + ySize - 1, PANEL);
        drawRect(
            guiLeft + 4,
            guiTop + PAIRED_HEADER_Y - 2,
            guiLeft + xSize - 4,
            guiTop + PAIRED_ROWS_Y + PAGE_SIZE * ROW_HEIGHT + 1,
            PANEL_LIGHT);
        drawRect(
            guiLeft + 4,
            guiTop + NEARBY_HEADER_Y - 2,
            guiLeft + xSize - 4,
            guiTop + NEARBY_ROWS_Y + PAGE_SIZE * ROW_HEIGHT - 1,
            PANEL_LIGHT);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString("Neural Links", 8, TITLE_Y, TEXT);
        fontRendererObj.drawString("Paired Hosts", 8, PAIRED_HEADER_Y, TEXT_MUTED);
        NeuralLinkSnapshot snapshot = lastSnapshot;
        int linkedCount = snapshot == null ? 0
            : snapshot.getLinkedHosts()
                .size();
        int pageCount = pageCount(snapshot);
        if (pageCount > 1) {
            String pageLabel = "Page " + (currentPage + 1) + "/" + pageCount;
            fontRendererObj.drawString(
                pageLabel,
                xSize - 8 - fontRendererObj.getStringWidth(pageLabel),
                PAIRED_HEADER_Y,
                TEXT_MUTED);
        }
        if (linkedCount == 0) {
            fontRendererObj.drawString("No paired hosts.", 8, PAIRED_ROWS_Y + 3, TEXT_MUTED);
        } else {
            int start = currentPage * PAGE_SIZE;
            int end = Math.min(linkedCount, start + PAGE_SIZE);
            for (int i = start; i < end; i++) {
                NeuralLinkSnapshot.LinkedHost host = snapshot.getLinkedHosts()
                    .get(i);
                int rowY = PAIRED_ROWS_Y + (i - start) * ROW_HEIGHT + 3;
                String name = sanitizeName(host.getName());
                fontRendererObj.drawString(fit(name, 116), 8, rowY, TEXT);
                String status = statusLabel(host.getStatus());
                int statusColor = statusColor(host.getStatus());
                fontRendererObj.drawString(fit(status, 52), 130, rowY, statusColor);
            }
        }

        fontRendererObj.drawString("Nearby Hosts", 8, NEARBY_HEADER_Y, TEXT_MUTED);
        int nearbyCount = snapshot == null ? 0
            : Math.min(
                snapshot.getNearbyHosts()
                    .size(),
                NeuralLinkSnapshot.MAX_CANDIDATES);
        if (nearbyCount == 0) {
            fontRendererObj.drawString("No nearby hosts.", 8, NEARBY_ROWS_Y + 3, TEXT_MUTED);
        } else {
            for (int i = 0; i < nearbyCount; i++) {
                NeuralLinkSnapshot.NearbyHost host = snapshot.getNearbyHosts()
                    .get(i);
                int rowY = NEARBY_ROWS_Y + i * ROW_HEIGHT + 3;
                String name = sanitizeName(host.getName());
                fontRendererObj.drawString(fit(name, 210), 8, rowY, TEXT);
            }
        }
    }

    private String fit(String text, int maxWidth) {
        return fontRendererObj.trimStringToWidth(text, maxWidth);
    }

    private static String statusLabel(int status) {
        switch (status) {
            case NeuralLinkSnapshot.STATUS_READY:
                return "Ready";
            case NeuralLinkSnapshot.STATUS_UNLOADED:
                return "Unloaded";
            case NeuralLinkSnapshot.STATUS_UNAVAILABLE:
                return "Unavailable";
            default:
                return "Unknown";
        }
    }

    private static int statusColor(int status) {
        switch (status) {
            case NeuralLinkSnapshot.STATUS_READY:
                return STATUS_READY_COLOR;
            case NeuralLinkSnapshot.STATUS_UNAVAILABLE:
                return STATUS_UNAVAILABLE_COLOR;
            default:
                return TEXT_MUTED;
        }
    }

    private static String sanitizeName(String raw) {
        if (raw == null) {
            return "Unnamed";
        }
        StringBuilder builder = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (ch == '\u00A7' || ch < 0x20 || ch == 0x7F) {
                continue;
            }
            builder.append(ch);
        }
        String cleaned = builder.toString()
            .trim();
        return cleaned.isEmpty() ? "Unnamed" : cleaned;
    }

    private static final class RowAction {

        private final int kind;
        private final UUID linkId;
        private final int entityId;

        private RowAction(int kind) {
            this(kind, null, 0);
        }

        private RowAction(int kind, UUID linkId) {
            this(kind, linkId, 0);
        }

        private RowAction(int kind, int entityId) {
            this(kind, null, entityId);
        }

        private RowAction(int kind, UUID linkId, int entityId) {
            this.kind = kind;
            this.linkId = linkId;
            this.entityId = entityId;
        }
    }
}
