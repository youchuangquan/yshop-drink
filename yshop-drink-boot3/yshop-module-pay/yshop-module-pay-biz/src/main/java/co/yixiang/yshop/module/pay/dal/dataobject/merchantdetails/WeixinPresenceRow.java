package co.yixiang.yshop.module.pay.dal.dataobject.merchantdetails;

import lombok.Data;

/**
 * 商户配置是否齐。只有 0 和 1，没有密钥内容。
 */
@Data
public class WeixinPresenceRow {

    private Integer appPresent;

    private Integer mchPresent;

    private Integer keyPresent;

    private Integer notifyPresent;

}
