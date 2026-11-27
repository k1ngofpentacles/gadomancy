package dev.movingcastle.gadomancy.registry;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.packager.PackagerMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Menu types. */
public final class GMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Gadomancy.MODID);

    /** G3-2: the arcane packager. */
    public static final DeferredHolder<MenuType<?>, MenuType<PackagerMenu>> PACKAGER =
            MENUS.register("arcane_packager", () -> new MenuType<>(PackagerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    /** G3-4: the Infusion Claw. */
    public static final DeferredHolder<MenuType<?>, MenuType<dev.movingcastle.gadomancy.claw.ClawMenu>> CLAW =
            MENUS.register("infusion_claw", () -> new MenuType<>(dev.movingcastle.gadomancy.claw.ClawMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private GMenus() {
    }
}
