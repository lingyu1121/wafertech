package wafertech.guide;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import wafertech.WaferTech;
import wafertech.client.GuideScreen;

/** 工程手冊，右鍵翻開。 */
public class GuideBookItem extends Item {
    private static final String RECEIVED = "wafertech_guide_received";

    public GuideBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            GuideScreen.open();
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    /** 第一次進入世界時送一本。 */
    public static void giveOnFirstJoin(PlayerEvent.PlayerLoggedInEvent event) {
        CompoundTag root = event.getEntity().getPersistentData();
        CompoundTag kept = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!kept.getBoolean(RECEIVED)) {
            kept.putBoolean(RECEIVED, true);
            root.put(Player.PERSISTED_NBT_TAG, kept);
            ItemHandlerHelper.giveItemToPlayer(event.getEntity(), new ItemStack(WaferTech.GUIDE_BOOK.get()));
        }
    }
}
