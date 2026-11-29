package co.yixiang.yshop.module.pay.service.weixin;

import co.yixiang.yshop.framework.common.order.WeixinCheckout;
import co.yixiang.yshop.framework.common.order.WeixinPayGate;
import co.yixiang.yshop.framework.tenant.core.aop.TenantIgnore;
import co.yixiang.yshop.module.pay.dal.dataobject.merchantdetails.WeixinPresenceRow;
import co.yixiang.yshop.module.pay.dal.mysql.merchantdetails.WeixinMerchantPresenceMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 两家店共用 merchant_details 里的一条渠道配置。这里不读取密钥内容。
 */
@Component
public class WeixinMerchantPresence implements WeixinCheckout.PresenceSource {

    @Resource
    private WeixinMerchantPresenceMapper presenceMapper;

    @Override
    @TenantIgnore
    public WeixinPayGate.Presence load(String detailsId) {
        if (detailsId == null || detailsId.isBlank()) {
            return new WeixinPayGate.Presence(false, false, false, false);
        }
        WeixinPresenceRow row = presenceMapper.selectPresence(detailsId);
        if (row == null) {
            return new WeixinPayGate.Presence(false, false, false, false);
        }
        return new WeixinPayGate.Presence(flag(row.getAppPresent()), flag(row.getMchPresent()),
                flag(row.getKeyPresent()), flag(row.getNotifyPresent()));
    }

    private static boolean flag(Integer value) {
        return value != null && value == 1;
    }

}
