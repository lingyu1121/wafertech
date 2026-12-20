package wafertech.machine;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** 存氣體的方塊（儲罐、管線）共用的介面。 */
public interface GasHolder {
    ResourceLocation gas();

    long amount();

    long capacity();

    /** 灌進來，回傳收下的量。不同種的氣體不收。 */
    long insert(ResourceLocation id, long offered, boolean simulate);

    /** 抽出去，回傳抽出的量。 */
    long extract(long wanted, boolean simulate);

    /** 直接設定內容（給其他模組用）。 */
    void set(ResourceLocation id, long amount);

    /** 從這一面灌得進來嗎（face 是這個方塊被接觸的那一面）。 */
    boolean acceptsFrom(Direction face);
}
