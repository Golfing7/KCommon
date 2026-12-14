package com.golfing8.kcommon.struct.item;

import com.golfing8.kcommon.config.commented.BukkitSection;
import com.cryptomorin.xseries.XEnchantment;
import com.cryptomorin.xseries.XMaterial;
import com.deanveloper.skullcreator.SkullCreator;
import com.golfing8.kcommon.KCommon;
import com.golfing8.kcommon.NMS;
import com.golfing8.kcommon.NMSVersion;
import com.golfing8.kcommon.config.ConfigEntry;
import com.golfing8.kcommon.config.ConfigTypeRegistry;
import com.golfing8.kcommon.config.exc.ImproperlyConfiguredValueException;
import com.golfing8.kcommon.nms.access.NMSAccess;
import com.golfing8.kcommon.nms.struct.BookData;
import com.golfing8.kcommon.nms.struct.EntityAttribute;
import com.golfing8.kcommon.nms.struct.EntityAttributeModifier;
import com.golfing8.kcommon.nms.struct.PotionData;
import com.golfing8.kcommon.struct.Range;
import com.golfing8.kcommon.struct.placeholder.MultiLinePlaceholder;
import com.golfing8.kcommon.struct.placeholder.Placeholder;
import com.golfing8.kcommon.struct.reflection.FieldType;
import com.golfing8.kcommon.util.ItemUtil;
import com.golfing8.kcommon.util.MS;
import com.golfing8.kcommon.util.Placeholders;
import com.golfing8.kcommon.util.Reflection;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.google.gson.reflect.TypeToken;
import de.tr7zw.changeme.nbtapi.NBT;
import de.tr7zw.changeme.nbtapi.iface.ReadableNBT;
import dev.lone.itemsadder.api.CustomStack;
import lombok.AccessLevel;
import lombok.Getter;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * A builder for a bukkit item stack. Can be used as a factory for item templates as well.
 */
@Getter
public final class ItemStackBuilder {
    /** Used to store the item stack ID */
    public static final String ITEMSTACK_ID = "kcommon_id";
    /**
     * A string ID to use in reference to this item.
     */
    private @Nullable String itemID;
    /**
     * The type of the item stack.
     */
    private String itemType;

    /**
     * Gets the item type as an XMaterial instance
     *
     * @return the item type
     */
    public XMaterial getItemType() {
        return XMaterial.matchXMaterial(itemType).orElse(null);
    }

    /**
     * Gets the item type string
     *
     * @return the item type string
     */
    public String getItemTypeString() {
        return this.itemType;
    }

    /**
     * Used on newer item stacks to apply a custom model data.
     */
    private int customModelData = 0;
    /**
     * The model used for the item. 1.21.4+.
     */
    private @Nullable String itemModel;
    /**
     * The amount of items in the stack.
     */
    private int amount = 1;
    /**
     * If the amount has been set explicitly
     */
    private boolean amountSet = false;
    /**
     * An amount for the item, will override {@link #amount} if set.
     */
    private @Nullable Range variableAmount;

    private int newAmount() {
        return variableAmount == null ? amount : variableAmount.getRandomI();
    }

    /**
     * Item durability, should only be used in cases of older versions.
     */
    private short itemDurability;
    /**
     * If this item is unbreakable or not.
     */
    private boolean unbreakable;
    /**
     * If the item can be made shiny
     */
    private boolean glowing;
    /**
     * The name of the item.
     */
    private @Nullable String itemName;
    /**
     * The lore of the item.
     */
    private List<String> itemLore = new ArrayList<>();
    /**
     * The enchants to apply to the item.
     */
    private Map<XEnchantment, Integer> enchantments = new HashMap<>();
    /**
     * The item flags to apply to the item.
     */
    private Set<ItemFlag> itemFlags = new HashSet<>();
    /**
     * The potion data for this item
     */
    private PotionData potionData;
    /**
     * The text of the book
     */
    private BookData bookData;
    /**
     * Stores attributes modifiers for the item
     */
    private Map<EntityAttribute, Set<EntityAttributeModifier>> attributeModifierMap = new HashMap<>();
    /**
     * The placeholders for the item, applied to all parts.
     */
    private List<Placeholder> placeholders = new ArrayList<>();
    /**
     * Placeholders that will be applied specifically to the lore of the item.
     */
    private List<MultiLinePlaceholder> multiLinePlaceholders = new ArrayList<>();
    /**
     * Extra data to apply to the item via NBT storage.
     */
    private Map<String, Object> extraData = new HashMap<>();
    /**
     * Overrides for the item's components
     */
    private Map<String, Object> components = new HashMap<>();
    /**
     * The skull's base 64 texture. Only applied if this item builder builds a player head.
     */
    private String skullB64;
    /**
     * The UUID of the owner of the skull. Only applied if this item builder builds a player head.
     */
    private UUID skullOwner;
    /**
     * If this item is unstackable.
     */
    private boolean unstackable;
    /**
     * The color of the item if applicable.
     */
    private Color color;
    /**
     * The last built itemstack for this builder.
     */
    @Getter(AccessLevel.PRIVATE)
    private ItemStack cachedBuild;

    /**
     * Default constructor useful for building.
     */
    public ItemStackBuilder() {
        /*Intentionally empty*/
    }

    /**
     * Generates an instance from the given bukkit item stack.
     *
     * @param itemStack the item stack.
     */
    public ItemStackBuilder(ItemStack itemStack) {
        this.itemType = XMaterial.matchXMaterial(itemStack.getType()).name();
        this.amount = itemStack.getAmount();
        this.itemDurability = itemStack.getDurability();
        ItemMeta itemMeta = itemStack.getItemMeta();
        this.unbreakable = NMS.getTheNMS().getMagicItems().isUnbreakable(itemMeta);
        this.itemName = itemMeta.hasDisplayName() ? itemMeta.getDisplayName() : null;
        this.itemLore = itemMeta.hasLore() ? itemMeta.getLore() : new ArrayList<>();
        Map<Enchantment, Integer> enchants = itemMeta.getEnchants();
        for (Map.Entry<Enchantment, Integer> enchant : enchants.entrySet()) {
            this.enchant(XEnchantment.of(enchant.getKey()), enchant.getValue());
        }
        this.itemFlags = itemMeta.getItemFlags();
    }

    /**
     * Creates a copy of the given item stack builder
     *
     * @param toCopy the builder to copy
     */
    public ItemStackBuilder(ItemStackBuilder toCopy) {
        this.itemID = toCopy.itemID;
        this.itemType = toCopy.itemType;
        this.amount = toCopy.amount;
        this.customModelData = toCopy.customModelData;
        this.itemModel = toCopy.itemModel;
        this.cachedBuild = toCopy.cachedBuild;
        this.variableAmount = toCopy.variableAmount;
        this.itemDurability = toCopy.itemDurability;
        this.unbreakable = toCopy.unbreakable;
        this.itemName = toCopy.itemName;
        this.itemLore = new ArrayList<>(toCopy.itemLore);
        this.enchantments = new HashMap<>(toCopy.enchantments);
        this.itemFlags = new HashSet<>(toCopy.itemFlags);
        this.placeholders = new ArrayList<>(toCopy.placeholders);
        this.multiLinePlaceholders = new ArrayList<>(toCopy.multiLinePlaceholders);
        this.skullB64 = toCopy.skullB64;
        this.skullOwner = toCopy.skullOwner;
        this.extraData = new HashMap<>(toCopy.extraData);
        this.components = new HashMap<>(toCopy.components);
        this.potionData = toCopy.potionData;
        this.color = toCopy.color;
        this.bookData = toCopy.bookData;
        this.glowing = toCopy.glowing;
        this.unstackable = toCopy.unstackable;
        this.attributeModifierMap = new HashMap<>(toCopy.attributeModifierMap);
    }

    /**
     * Loads this item stack builder from the given config section.
     *
     * @param section the section to load from.
     */
    public ItemStackBuilder(ConfigurationSection section) {
        Optional<XMaterial> optionalType = XMaterial.matchXMaterial(section.getString("type"));

        this.itemType = optionalType.map(XMaterial::name).orElseGet(() -> section.getString("type"));

        this.placeholders = new ArrayList<>();
        this.multiLinePlaceholders = new ArrayList<>();
        this.itemID = section.getString("item-id");
        this.glowing = section.getBoolean("glowing");
        this.skullB64 = section.getString("skull-texture");
        this.itemDurability = section.contains("durability") ? (short) section.getInt("durability") : optionalType.isPresent() ? optionalType.get().getData() : 0;
        this.unbreakable = section.getBoolean("unbreakable", false);
        this.customModelData = section.getInt("custom-model-data", 0);
        this.itemModel = section.getString("item-model");
        this.itemName = section.getString("name", null);
        this.itemLore = section.contains("lore") ? section.getStringList("lore") : null;
        this.amount = Math.max(section.getInt("amount", 1), 1);
        this.unstackable = section.getBoolean("unstackable", false);
        if (section.contains("book-data")) {
            this.bookData = ConfigTypeRegistry.getFromType(new ConfigEntry(BukkitSection.of(section), "book-data"), BookData.class);
        }
        if (section.contains("nbt-data")) {
            this.extraData = ConfigTypeRegistry.getFromType(new ConfigEntry(BukkitSection.of(section), "nbt-data"), FieldType.extractFrom(new TypeToken<Map<String, Object>>() {
            }));
        }
        if (section.contains("components")) {
            this.components = ConfigTypeRegistry.getFromType(new ConfigEntry(BukkitSection.of(section), "components"), FieldType.extractFrom(new TypeToken<Map<String, Object>>() {
            }));
        }
        if (section.contains("variable-amount")) {
            this.variableAmount = ConfigTypeRegistry.getFromType(new ConfigEntry(BukkitSection.of(section), "variable-amount"), Range.class);
        }
        if (section.contains("potion-data")) {
            this.potionData = ConfigTypeRegistry.getFromType(new ConfigEntry(BukkitSection.of(section), "potion-data"), PotionData.class);
        }
        if (section.contains("color")) {
            this.color = ConfigTypeRegistry.getFromType(new ConfigEntry(BukkitSection.of(section), "color"), Color.class);
        }

        //Load the enchantments.
        if (section.contains("enchantments")) {
            ConfigurationSection enchSection = section.getConfigurationSection("enchantments");
            enchSection.getKeys(false).forEach(key -> {
                //Check that the enchantment is actually defined.
                Optional<XEnchantment> optionalEnchantment = XEnchantment.of(key);
                if (!optionalEnchantment.isPresent()) {
                    throw new ImproperlyConfiguredValueException(BukkitSection.of(enchSection), key);
                }

                //Add the enchantment to the map.
                XEnchantment enchantment = optionalEnchantment.get();
                this.enchantments.put(enchantment, enchSection.getInt(key));
            });
        }

        //Load the item flags.
        if (section.contains("flags")) {
            section.getStringList("flags").forEach(flag -> {
                try {
                    ItemFlag itemFlag = ItemFlag.valueOf(flag);
                    this.itemFlags.add(itemFlag);
                } catch (IllegalArgumentException exc) {
                    throw new ImproperlyConfiguredValueException(BukkitSection.of(section), "flags");
                }
            });
        }
    }

    /*
    Builder methods for the above fields.
     */

    /**
     * Sets the base64 texture of the skull
     *
     * @param b64 the base64 texture
     * @return this
     */
    public ItemStackBuilder skullB64(@Nullable String b64) {
        this.skullB64 = b64;
        return this;
    }

    /**
     * Sets the owner of the skull
     *
     * @param skullOwner the skull owner
     * @return this
     */
    public ItemStackBuilder skullOwner(@Nullable UUID skullOwner) {
        this.skullOwner = skullOwner;
        return this;
    }

    /**
     * Sets the internal item id of the item
     *
     * @param id the id
     * @return this
     */
    public ItemStackBuilder itemID(String id) {
        this.itemID = id;
        return this;
    }

    /**
     * Sets the material/item reference for the item type
     * <p>
     * This supports items from ItemsAdder
     * </p>
     *
     * @param materialOrItemReference the type
     * @return this
     */
    public ItemStackBuilder itemType(String materialOrItemReference) {
        this.itemType = materialOrItemReference;
        return this;
    }

    /**
     * Sets the item type to the given material
     *
     * @param material the material
     * @return this
     */
    public ItemStackBuilder material(XMaterial material) {
        this.itemType = material.name();
        return this;
    }

    /**
     * Sets the amount of this item
     *
     * @param amount the amount
     * @return this
     */
    public ItemStackBuilder amount(int amount) {
        this.amount = amount;
        this.amountSet = true;
        return this;
    }

    /**
     * Sets the variable amount of this item
     *
     * @param range the range of amounts that can be produced
     * @return this
     */
    public ItemStackBuilder variableAmount(@Nullable Range range) {
        this.variableAmount = range;
        return this;
    }

    /**
     * Sets if this builder will produce unbreakable items
     *
     * @param unbreakable if the item is unbreakable
     * @return this
     */
    public ItemStackBuilder unbreakable(boolean unbreakable) {
        this.unbreakable = unbreakable;
        return this;
    }

    /**
     * Sets if this builder will produce glowing items
     *
     * @param glowing if the item is glowing
     * @return this
     */
    public ItemStackBuilder glowing(boolean glowing) {
        this.glowing = glowing;
        return this;
    }

    /**
     * Sets if this builder is unstackable
     *
     * @param unstackable if the item is unstackable
     * @return this
     */
    public ItemStackBuilder unstackable(boolean unstackable) {
        this.unstackable = unstackable;
        return this;
    }

    /**
     * Sets the color of the item
     *
     * @param color the color
     * @return the item
     */
    public ItemStackBuilder color(Color color) {
        this.color = color;
        return this;
    }

    /**
     * Sets the display name of this builder
     *
     * @param name the name
     * @return this
     */
    public ItemStackBuilder name(String name) {
        this.itemName = name;
        return this;
    }

    /**
     * Sets the potion data for this builder.
     * This will be applied if the item is a potion.
     *
     * @param data the potion data
     * @return this
     */
    public ItemStackBuilder potionData(PotionData data) {
        this.potionData = data;
        return this;
    }

    /**
     * Sets the book data of this builder.
     *
     * @param bookData the data
     * @return this
     */
    public ItemStackBuilder bookData(BookData bookData) {
        this.bookData = bookData;
        return this;
    }

    /**
     * Sets the attribute modifier map for this item
     *
     * @param attributeMap the map of attributes
     * @return this
     */
    public ItemStackBuilder attributeModifierMap(Map<EntityAttribute, Set<EntityAttributeModifier>> attributeMap) {
        this.attributeModifierMap = attributeMap;
        return this;
    }

    /**
     * Sets the lore of this builder
     *
     * @param lore the lore
     * @return this
     */
    public ItemStackBuilder lore(String... lore) {
        this.itemLore = lore == null ? Collections.emptyList() : Arrays.asList(lore);
        return this;
    }

    /**
     * Sets the lore of this builder
     *
     * @param lore the lore
     * @return this
     */
    public ItemStackBuilder lore(Collection<String> lore) {
        this.itemLore = lore == null ? Collections.emptyList() : new ArrayList<>(lore);
        return this;
    }

    /**
     * Inserts lore at the given index
     *
     * @param index the index
     * @param lore the lore
     * @return this
     */
    public ItemStackBuilder insertLore(int index, Collection<String> lore) {
        return this.insertLore(index, lore.toArray(new String[0]));
    }

    /**
     * Inserts lore at the given index
     *
     * @param index the index
     * @param lore the lore
     * @return this
     */
    public ItemStackBuilder insertLore(int index, String... lore) {
        if (this.itemLore == null) {
            this.itemLore = new ArrayList<>();
        }
        for (int i = 0; i < lore.length; i++) {
            this.itemLore.add(index + i, lore[i]);
        }
        return this;
    }

    /**
     * Adds lore to this item builder
     *
     * @param lore the lore
     * @return this
     */
    public ItemStackBuilder addLore(String... lore) {
        if (this.itemLore == null) {
            this.itemLore = new ArrayList<>();
        }
        this.itemLore.addAll(Arrays.asList(lore));
        return this;
    }

    /**
     * Adds lore to this item builder
     *
     * @param lore the lore
     * @return this
     */
    public ItemStackBuilder addLore(Collection<String> lore) {
        if (this.itemLore == null) {
            this.itemLore = new ArrayList<>();
        }
        this.itemLore.addAll(lore);
        return this;
    }

    /**
     * Sets the item durability for this item
     *
     * @param dura the durability
     * @return this
     */
    public ItemStackBuilder durability(short dura) {
        this.itemDurability = dura;
        return this;
    }

    /**
     * Sets the custom model data int for this builder
     *
     * @param customModelData the custom model data
     * @return this
     */
    public ItemStackBuilder customModelData(int customModelData) {
        this.customModelData = customModelData;
        return this;
    }

    /**
     * Sets a single enchant level of enchantment for this builder
     *
     * @param enchantment the enchantment type
     * @param level the level
     * @return this
     */
    public ItemStackBuilder enchant(XEnchantment enchantment, int level) {
        this.enchantments.put(enchantment, level);
        return this;
    }

    /**
     * Sets the enchantments for this builder
     *
     * @param enchantments the enchantments
     * @return this
     */
    public ItemStackBuilder enchants(Map<XEnchantment, Integer> enchantments) {
        this.enchantments = enchantments == null ? new HashMap<>() : enchantments;
        return this;
    }

    /**
     * Sets the item flags for this builder
     *
     * @param flags the item flags
     * @return this
     */
    public ItemStackBuilder flags(ItemFlag... flags) {
        this.itemFlags = flags == null ? new HashSet<>() : Sets.newHashSet(flags);
        return this;
    }

    /**
     * Sets the placeholders to use on this item
     *
     * @param placeholders the placeholders
     * @return this
     */
    public ItemStackBuilder placeholders(Placeholder... placeholders) {
        this.placeholders = Lists.newArrayList(placeholders);
        return this;
    }

    /**
     * Sets the placeholders to use on this item
     *
     * @param placeholders the placeholders
     * @return this
     */
    public ItemStackBuilder placeholders(Collection<Placeholder> placeholders) {
        this.placeholders = new ArrayList<>(placeholders);
        return this;
    }

    /**
     * Adds placeholders to use on this item
     *
     * @param placeholders the placeholders
     * @return this
     */
    public ItemStackBuilder addPlaceholders(Placeholder... placeholders) {
        if (this.placeholders == null) {
            this.placeholders = Lists.newArrayList(placeholders);
        } else {
            this.placeholders.addAll(Arrays.asList(placeholders));
        }
        return this;
    }

    /**
     * Adds placeholders to use on this item
     *
     * @param placeholders the placeholders
     * @return this
     */
    public ItemStackBuilder addPlaceholders(Collection<Placeholder> placeholders) {
        if (this.placeholders == null) {
            this.placeholders = Lists.newArrayList(placeholders);
        } else {
            this.placeholders.addAll(placeholders);
        }
        return this;
    }

    /**
     * Sets the multiline placeholders to use on this item
     *
     * @param placeholders the placeholders
     * @return this
     */
    public ItemStackBuilder multiLinePlaceholders(MultiLinePlaceholder... placeholders) {
        this.multiLinePlaceholders = Lists.newArrayList(placeholders);
        return this;
    }

    /**
     * Sets the multiline placeholders to use on this item
     *
     * @param placeholders the placeholders
     * @return this
     */
    public ItemStackBuilder multiLinePlaceholders(Collection<MultiLinePlaceholder> placeholders) {
        this.multiLinePlaceholders = new ArrayList<>(placeholders);
        return this;
    }

    /**
     * Sets a single key of extra (custom component data) for this item builder
     *
     * @param key the key
     * @param value the value
     * @return this
     */
    public ItemStackBuilder extraData(String key, String value) {
        this.extraData.put(key, value);
        return this;
    }

    /**
     * Sets the extra (custom component data) for this item builder
     *
     * @param data the data
     * @return this
     */
    public ItemStackBuilder extraData(Map<String, Object> data) {
        this.extraData = data == null ? new HashMap<>() : new HashMap<>(data);
        return this;
    }

    /**
     * Sets the component data for this item builder
     *
     * @param data the component data
     * @return this
     */
    public ItemStackBuilder components(Map<String, Object> data) {
        this.components = data == null ? new HashMap<>() : new HashMap<>(data);
        return this;
    }

    /**
     * Sets the item model of this item builder
     *
     * @param itemModel the model
     * @return this
     */
    public ItemStackBuilder itemModel(@Nullable String itemModel) {
        this.itemModel = itemModel;
        return this;
    }

    /**
     * Builds an item stack from the given template.
     *
     * @param placeholderTarget the target for parsing placeholderapi placeholders.
     * @return the item stack built from the template.
     */
    public ItemStack buildFromTemplate(@Nullable Player placeholderTarget) {
        ItemStack newCopy = null;
        Placeholder[] placeholderArr = placeholders.toArray(new Placeholder[0]);
        // Try against ItemsAdder first
        if (Bukkit.getPluginManager().isPluginEnabled("ItemsAdder")) {
            CustomStack customStack = CustomStack.getInstance(this.itemType);
            if (customStack != null) {
                newCopy = customStack.getItemStack();
            }
        }

        // Should we get the item from a command?
        int commandItemAmount = 0;
        if (this.itemType.startsWith("/")) {
            // The command might apply a different amount of items, so we should respect that.
            String command = Placeholders.parseFully(this.itemType.substring(1), "PLAYER", NMSAccess.ITEM_CAPTURE_NAME);
            newCopy = ItemUtil.getItemFromCommand(command).orElse(XMaterial.AIR.parseItem());
            commandItemAmount = newCopy != null ? newCopy.getAmount() : 0;
            if (newCopy == null || newCopy.getType() == XMaterial.AIR.get()) {
                KCommon.getInstance().getLogger().warning("Command ItemStackBuilder with command \"" + command + "\" returned AIR or null!");
            }
        }

        if (newCopy == null) {
            XMaterial matchedItemType = XMaterial.matchXMaterial(this.itemType).orElseThrow(() -> new IllegalArgumentException("Material type " + this.itemType + " does not exist!"));
            if (matchedItemType == XMaterial.PLAYER_HEAD) {
                if (skullB64 != null) {
                    newCopy = SkullCreator.itemWithBase64(XMaterial.PLAYER_HEAD.parseItem(), MS.parseSingle(skullB64, (Object[]) placeholderArr));
                } else if (skullOwner != null) {
                    newCopy = SkullCreator.itemFromUuid(skullOwner);
                } else {
                    newCopy = matchedItemType.parseItem();
                }
            } else {
                newCopy = matchedItemType.parseItem();
                if (itemDurability > 0 && newCopy != null) {
                    newCopy.setDurability(itemDurability);
                }
            }
        }

        if (newCopy == null)
            throw new IllegalArgumentException("Item type " + this.itemType + " does not exist!");

        if (newCopy.getItemMeta() != null) {
            applyMetaTo(newCopy, placeholderTarget);
        }

        // Set the amount *after* applying the meta. This is necessary as the server can't serialize itemstacks with > 100 items in the stack.
        if (amountSet || commandItemAmount == 0) {
            newCopy.setAmount(newAmount());
        }

        cachedBuild = newCopy;
        return newCopy;
    }

    /**
     * Applies the meta from this to the given itemstack
     *
     * @param itemStack the item
     */
    public void applyMetaTo(ItemStack itemStack, @Nullable Player placeholderTarget) {
        Placeholder[] placeholderArr = placeholders.toArray(new Placeholder[0]);

        NMS.getTheNMS().getMagicItems().setAttributeModifiers(itemStack, attributeModifierMap);

        ItemMeta meta = itemStack.getItemMeta();
        if (itemModel != null) {
            NMS.getTheNMS().getMagicItems().setItemModel(meta, itemModel);
        }

        if (this.itemName != null) {
            String itemName = this.itemName;
            if (placeholderTarget != null && Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                itemName = PlaceholderAPI.setPlaceholders(placeholderTarget, itemName);
            }
            NMS.getTheNMS().getMagicItems().applyComponentName(meta, MS.toComponent(itemName, (Object[]) placeholderArr));
        }
        if (this.itemLore != null && !this.itemLore.isEmpty()) {
            //Parse both single and multi placeholders.
            List<String> lore = MS.parseAll(this.itemLore, placeholderArr, multiLinePlaceholders);
            if (placeholderTarget != null && Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                lore = PlaceholderAPI.setPlaceholders(placeholderTarget, lore);
            }
            NMS.getTheNMS().getMagicItems().applyComponentLore(meta, MS.toComponentList(lore, placeholderArr, multiLinePlaceholders));
        }

        if (meta instanceof PotionMeta && potionData != null) {
            PotionMeta potionMeta = (PotionMeta) meta;
            NMS.getTheNMS().getMagicItems().setBaseEffect(potionMeta, potionData);
        }

        if (meta instanceof BookMeta && bookData != null) {
            BookMeta bookMeta = (BookMeta) meta;
            NMS.getTheNMS().getMagicItems().setBookData(bookMeta, bookData);
        }

        if (meta instanceof LeatherArmorMeta && color != null) {
            LeatherArmorMeta armorMeta = (LeatherArmorMeta) meta;
            armorMeta.setColor(color);
        }

        //Next, apply item flags
        if (this.itemFlags != null)
            meta.addItemFlags(this.itemFlags.toArray(new ItemFlag[0]));

        //Then, enchants
        if (this.enchantments != null) {
            this.enchantments.forEach((ench, level) -> meta.addEnchant(ench.get(), level, true));
        }

        //Now, try to apply the custom model data.
        if (this.customModelData != 0) {
            NMS.getTheNMS().getMagicItems().setCustomModelData(meta, this.customModelData);
        }

        if (this.itemDurability > 0) {
            itemStack.setDurability(this.itemDurability);
        }

        //Set the item as unbreakable or not.
        if (this.unbreakable) {
            NMS.getTheNMS().getMagicItems().setUnbreakable(meta, this.unbreakable);
        }

        if (this.glowing) {
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            meta.addEnchant(XEnchantment.UNBREAKING.get(), 1, true);
        }

        itemStack.setItemMeta(meta);

        //Add the nbt item and extra data.
        if (KCommon.getInstance().getServerVersion().isAtOrAfter(NMSVersion.v1_21)) {
            NBT.modifyComponents(itemStack, nbt -> {
                ItemUtil.setInNBT(nbt, this.components);
            });
        }
        NBT.modify(itemStack, nbt -> {
            if (this.itemID != null) {
                nbt.setString(ITEMSTACK_ID, this.itemID);
            }
            ItemUtil.setInNBT(nbt, this.extraData);
        });
        NMS.getTheNMS().getMagicItems().setUnstackable(itemStack, this.unstackable);
    }

    /**
     * Builds an item stack from the given template.
     *
     * @return the item stack built from the template.
     */
    public ItemStack buildFromTemplate() {
        return this.buildFromTemplate(null);
    }

    /**
     * Returns a copy of the cached itemstack, being the last built itemstack from this builder.
     *
     * @param placeholderTarget the target for parsing placeholderapi.
     * @return the cached itemstack.
     */
    public ItemStack buildCached(@Nullable Player placeholderTarget) {
        if (cachedBuild == null)
            buildFromTemplate(placeholderTarget);

        return new ItemStack(cachedBuild);
    }

    /**
     * Returns a copy of the cached itemstack, being the last built itemstack from this builder.
     *
     * @return the cached itemstack.
     */
    public ItemStack buildCached() {
        if (cachedBuild == null)
            buildFromTemplate();

        return new ItemStack(cachedBuild);
    }

    /**
     * Reads the item id from the given item stack.
     *
     * @param stack the item stack.
     * @return the item ID, or null if there is no ID present.
     */
    public static @Nullable String readItemID(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta())
            return null;

        ReadableNBT readableNBT = NBT.readNbt(stack);
        if (!readableNBT.hasTag(ITEMSTACK_ID))
            return null;

        return readableNBT.getString(ITEMSTACK_ID);
    }
}
