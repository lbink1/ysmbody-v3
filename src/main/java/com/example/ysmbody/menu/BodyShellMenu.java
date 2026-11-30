package com.example.ysmbody.menu;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class BodyShellMenu extends AbstractContainerMenu {
    private final Player player;
    private final Container attachmentContainer;

    public BodyShellMenu(int containerId, Inventory playerInv) {
        super(YsmBodyMod.BODY_MENU.get(), containerId);
        this.player = playerInv.player;

        this.attachmentContainer = new Container() {
            @Override
            public int getContainerSize() {
                return 1;
            }

            @Override
            public boolean isEmpty() {
                return !player.getData(YsmBodyMod.PLAYER_BODY).hasBody();
            }

            @Override
            public ItemStack getItem(int slot) {
                return player.getData(YsmBodyMod.PLAYER_BODY).getEquippedBody();
            }

            @Override
            public ItemStack removeItem(int slot, int amount) {
                if (amount <= 0 || isEmpty() || BodyLogicHandler.isBindingCurseEnabled(player)) {
                    return ItemStack.EMPTY;
                }
                if (player instanceof ServerPlayer serverPlayer) {
                    return BodyLogicHandler.packAndDetachBody(serverPlayer);
                } else {
                    PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
                    ItemStack cur = att.getEquippedBody();
                    att.setEquippedBody(ItemStack.EMPTY);
                    return cur;
                }
            }

            @Override
            public ItemStack removeItemNoUpdate(int slot) {
                return removeItem(slot, 1);
            }

            @Override
            public void setItem(int slot, ItemStack stack) {
                if (player instanceof ServerPlayer serverPlayer) {
                    PlayerBodyAttachment att = serverPlayer.getData(YsmBodyMod.PLAYER_BODY);
                    if (stack == null || stack.isEmpty()) {
                        if (att.hasBody()) {
                            // If already moved by quickMoveStack, ensure player slots are cleared and packed
                            BodyLogicHandler.packAndDetachBody(serverPlayer);
                        }
                    } else {
                        BodyLogicHandler.equipInPlace(serverPlayer, stack);
                    }
                } else {
                    player.getData(YsmBodyMod.PLAYER_BODY).setEquippedBody(stack);
                }
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public void setChanged() {
            }

            @Override
            public boolean stillValid(Player p) {
                return true;
            }

            @Override
            public void clearContent() {
                setItem(0, ItemStack.EMPTY);
            }
        };

        this.addSlot(new Slot(attachmentContainer, 0, 80, 32) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                if (BodyLogicHandler.isBindingCurseEnabled(player)) return false;
                return stack.is(YsmBodyMod.BODY_SHELL.get());
            }

            @Override
            public boolean mayPickup(Player p) {
                return !BodyLogicHandler.isBindingCurseEnabled(p);
            }
        });

        // Player Hotbar ONLY (slots 0..8) at y = 84
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 84));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        if (BodyLogicHandler.isBindingCurseEnabled(p)) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        if (index == 0) {
            // Detach packed body first, then place that single stack into hotbar
            if (p instanceof ServerPlayer serverPlayer) {
                ItemStack packed = BodyLogicHandler.packAndDetachBody(serverPlayer);
                if (packed.isEmpty()) return ItemStack.EMPTY;
                if (!this.moveItemStackTo(packed, 1, 10, true)) {
                    // Hotbar full -> re-equip so it never gets lost
                    BodyLogicHandler.equipInPlace(serverPlayer, packed);
                    return ItemStack.EMPTY;
                }
                return packed;
            }
            return ItemStack.EMPTY;
        } else {
            ItemStack hotbarStack = slot.getItem();
            if (hotbarStack.is(YsmBodyMod.BODY_SHELL.get()) && !this.slots.get(0).hasItem()) {
                ItemStack single = hotbarStack.split(1);
                slot.setChanged();
                this.slots.get(0).set(single);
                return single;
            }
            return ItemStack.EMPTY;
        }
    }

    @Override
    public boolean stillValid(Player p) {
        return true;
    }
}
