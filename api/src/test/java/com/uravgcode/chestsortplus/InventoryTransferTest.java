package com.uravgcode.chestsortplus;

import com.uravgcode.chestsortplus.inventory.InventorySection;
import com.uravgcode.chestsortplus.inventory.InventoryTransfer;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.util.Arrays;
import java.util.Objects;

import static com.uravgcode.chestsortplus.util.InventoryTestUtils.countItems;
import static com.uravgcode.chestsortplus.util.InventoryTestUtils.randomizeInventory;
import static org.junit.jupiter.api.Assertions.*;

@NullMarked
public final class InventoryTransferTest {
    private ServerMock server;
    private Material[] materials;
    private Material[] shulkerBoxes;

    @BeforeEach
    public void setUp() {
        server = MockBukkit.mock();
        materials = Arrays.stream(Material.values())
            .filter(material -> !material.isLegacy())
            .filter(material -> !material.isAir())
            .filter(Material::isItem)
            .toArray(Material[]::new);
        shulkerBoxes = Tag.SHULKER_BOXES.getValues().toArray(Material[]::new);
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    @ParameterizedTest
    @ValueSource(ints = {9, 18, 27, 36, 45, 54})
    void randomizedInventoryTransfer(final int size) {
        final var playerInventory = server.addPlayer().getInventory();
        final var playerStorage = new InventorySection(playerInventory, 9, 35);
        final var containerInventory = server.createInventory(null, size);

        for (final boolean playerToContainer : new boolean[]{true, false}) {
            final var source = playerToContainer ? playerStorage : containerInventory;
            final var target = playerToContainer ? containerInventory : playerStorage;

            for (int occupiedSource = 0; occupiedSource <= source.getSize(); ++occupiedSource) {
                for (int occupiedTarget = 0; occupiedTarget <= target.getSize(); ++occupiedTarget) {
                    for (final boolean transferAll : new boolean[]{true, false}) {
                        final var seed = Objects.hash(size, occupiedSource, occupiedTarget);

                        randomizeInventory(source, occupiedSource, materials, seed);
                        randomizeInventory(target, occupiedTarget, materials, seed + 1);

                        final var before = countItems(playerInventory, containerInventory);
                        InventoryTransfer.quickTransfer(source, target, transferAll);
                        final var after = countItems(playerInventory, containerInventory);

                        assertEquals(before, after);
                    }
                }
            }
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void transferToShulkerBox(final boolean transferAll) {
        final var playerInventory = server.addPlayer().getInventory();
        final var playerStorage = new InventorySection(playerInventory, 9, 35);
        final var shulkerInventory = server.createInventory(null, InventoryType.SHULKER_BOX);

        playerStorage.addItem(ItemStack.of(Material.STONE, 32));
        shulkerInventory.addItem(ItemStack.of(Material.STONE, 32));
        for (final var material : shulkerBoxes) {
            playerStorage.addItem(ItemStack.of(material));
        }

        final var before = countItems(playerInventory, shulkerInventory);
        InventoryTransfer.quickTransfer(playerStorage, shulkerInventory, transferAll);
        final var after = countItems(playerInventory, shulkerInventory);

        assertEquals(before, after);

        assertFalse(playerInventory.contains(Material.STONE));
        assertTrue(shulkerInventory.contains(Material.STONE, 64));
        for (final var material : shulkerBoxes) {
            assertTrue(playerInventory.contains(material));
            assertFalse(shulkerInventory.contains(material));
        }
    }
}
