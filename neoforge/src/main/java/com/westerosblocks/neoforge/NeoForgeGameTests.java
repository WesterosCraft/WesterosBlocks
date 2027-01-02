package com.westerosblocks.neoforge;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.gametest.BlockTests;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Hands each test in {@link BlockTests} to the game's test system. Only a development run
 * registers them; {@code gradlew :neoforge:runGameTestServer} runs them.
 */
final class NeoForgeGameTests {
    private NeoForgeGameTests() {
    }

    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(BuiltInRegistries.TEST_FUNCTION, WesterosBlocks.MOD_ID);
    /** Eight blocks of air each way. */
    private static final Identifier SPACE = WesterosBlocks.id("empty_test_space");

    static void register(IEventBus modBus) {
        BlockTests.ALL.forEach((name, test) -> FUNCTIONS.register(name, () -> test));
        FUNCTIONS.register(modBus);
        modBus.addListener(RegisterGameTestsEvent.class, NeoForgeGameTests::addTests);
    }

    private static void addTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(WesterosBlocks.id("default"));
        for (String name : BlockTests.ALL.keySet()) {
            ResourceKey<Consumer<GameTestHelper>> function =
                    ResourceKey.create(Registries.TEST_FUNCTION, WesterosBlocks.id(name));
            event.registerTest(WesterosBlocks.id(name), data -> new FunctionGameTestInstance(function, data),
                    new TestData<>(environment, SPACE, 200, 0, true));
        }
    }
}
