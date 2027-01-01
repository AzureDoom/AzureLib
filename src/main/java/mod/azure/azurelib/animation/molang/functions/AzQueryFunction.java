package mod.azure.azurelib.animation.molang.functions;

import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;

import java.util.Locale;

import mod.azure.azurelib.animation.molang.AzMolangQueryContext;
import mod.azure.azurelib.core.math.IValue;
import mod.azure.azurelib.core.molang.MolangQueryContext;
import mod.azure.azurelib.core.molang.functions.query.ContextQueryFunction;
import mod.azure.azurelib.core.molang.runtime.MolangSlot;
import mod.azure.azurelib.platform.mc.Mc;
import mod.azure.azurelib.util.AzEquipmentSlot;

/**
 * Base for AzureLib's query functions that need Minecraft types: string arguments naming slots, items and tags, and
 * entity results. They read the entity bound in {@link AzMolangQueryContext}, so they follow the arrow operator.
 * <p>
 * In Alpha an empty slot is a {@code null} stack, so the helpers here return {@code null} for empty and callers check
 * with {@link #isEmpty(ItemStack)}.
 * </p>
 * <p>
 * Item ids come from OSL's item registry ({@code minecraft:bow}, {@code minecraft:diamond_sword}). Alpha has no item
 * tags, so tag queries match nothing.
 * </p>
 */
public abstract class AzQueryFunction extends ContextQueryFunction {

    private final MolangSlot scratch = new MolangSlot();

    protected AzQueryFunction(IValue[] values, String name) throws Exception {
        super(values, name);
    }

    @Override
    protected final double evaluate(MolangQueryContext context) {
        return context instanceof AzMolangQueryContext ? evaluate((AzMolangQueryContext) context) : 0;
    }

    protected abstract double evaluate(AzMolangQueryContext context);

    /**
     * @return the current query context, or {@code null} if it isn't AzureLib's
     */
    protected static AzMolangQueryContext currentContext() {
        MolangQueryContext context = MolangQueryContext.current();
        return context instanceof AzMolangQueryContext ? (AzMolangQueryContext) context : null;
    }

    /**
     * An equipment slot argument: a Bedrock slot name ({@code 'slot.weapon.mainhand'}, {@code 'slot.weapon.offhand'},
     * {@code 'slot.armor.head'}, {@code 'slot.armor.chest'}, {@code 'slot.armor.legs'}, {@code 'slot.armor.feet'}), a
     * hand name ({@code 'main_hand'} / {@code 'off_hand'}), or 0 / 1 for the hands. The offhand is accepted but always
     * empty in Alpha.
     *
     * @return the slot, {@code fallback} if the argument is missing, or {@code null} for an unknown name
     */
    protected AzEquipmentSlot slotArg(int index, AzEquipmentSlot fallback) {
        if (index >= this.args.length) {
            return fallback;
        }

        argInto(index, scratch);
        String name = scratch.string();
        double number = scratch.number();
        scratch.clear();

        if (name == null) {
            return (int) number == OFF_HAND ? AzEquipmentSlot.OFFHAND : AzEquipmentSlot.MAINHAND;
        }

        switch (name.toLowerCase(Locale.ROOT)) {
            case "main_hand":
            case "mainhand":
            case "slot.weapon.mainhand":
                return AzEquipmentSlot.MAINHAND;
            case "off_hand":
            case "offhand":
            case "slot.weapon.offhand":
                return AzEquipmentSlot.OFFHAND;
            case "slot.armor.head":
            case "head":
                return AzEquipmentSlot.HEAD;
            case "slot.armor.chest":
            case "chest":
                return AzEquipmentSlot.CHEST;
            case "slot.armor.legs":
            case "legs":
                return AzEquipmentSlot.LEGS;
            case "slot.armor.feet":
            case "feet":
                return AzEquipmentSlot.FEET;
            default:
                return null;
        }
    }

    /**
     * @return whether {@code stack} is an empty slot
     */
    protected static boolean isEmpty(ItemStack stack) {
        return stack == null || Mc.item(stack) == null || Mc.count(stack) <= 0;
    }

    /**
     * @return the item in {@code slot} of the context's living entity, or {@code null} if the slot is empty
     */
    protected static ItemStack itemIn(AzMolangQueryContext context, AzEquipmentSlot slot) {
        MobEntity living = context.livingEntity();

        if (living == null || slot == null) {
            return null;
        }

        ItemStack stack = slot.getStack(living);
        return isEmpty(stack) ? null : stack;
    }

    /**
     * @return the stack's item name as its namespaced id ({@code minecraft:bow}, {@code minecraft:diamond_sword}), or
     *         {@code null} for an empty stack or an item without a key
     */
    protected static String itemId(ItemStack stack) {
        if (isEmpty(stack)) {
            return null;
        }

        String key = Mc.itemKey(Mc.item(stack));
        return key;
    }

    /**
     * Whether {@code stack}'s item is {@code name}. Ids come from OSL's item registry and are compared
     * case-insensitively. Without a namespace only the path is compared, so {@code 'minecraft:bow'} and {@code 'bow'}
     * both work.
     */
    protected static boolean isItemNamed(ItemStack stack, String name) {
        if (isEmpty(stack) || name == null || name.isEmpty()) {
            return false;
        }

        String key = Mc.itemKey(Mc.item(stack));
        if (key == null) {
            return false;
        }

        return name.indexOf(':') >= 0
            ? key.equalsIgnoreCase(name)
            : key.substring(key.indexOf(':') + 1).equalsIgnoreCase(name);
    }

    /**
     * Item tags don't exist in vanilla Alpha, so no item is in any tag.
     */
    protected boolean hasItemTag(ItemStack stack, String name) {
        return false;
    }
}
