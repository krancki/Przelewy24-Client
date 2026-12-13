package pl.doubleByte.przelewy24.facade;

import java.util.List;

public interface Przelewy24BlikApi {

    BlikChargeResult chargeBlikByCode(BlikCodeChargeData blikCodeChargeData);

    BlikChargeResult chargeBlikByAlias(BlikAliasChargeData blikAliasChargeData);

    List<BlikAliasInfo> getBlikAliasesByEmail(String email);

    List<BlikAliasInfo> getCustomBlikAliasesByEmail(String email);
}
