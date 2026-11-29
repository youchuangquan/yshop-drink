package co.yixiang.yshop.module.pay.service.weixin;

import co.yixiang.yshop.framework.common.order.WeixinCheckout;
import co.yixiang.yshop.framework.common.order.WeixinPayGate;
import co.yixiang.yshop.module.pay.weixin.WeixinPayerIdentity;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 微信预下单。通知入账在 {@link WeixinNotifyService}，不经过这个 bean。
 * 这样 egzosn 创建 PayServiceManager 时不用再绕回预下单。
 */
@Service
public class WeixinPayGateway {

    private final WeixinCheckout checkout;
    private final WeixinPayerIdentity identity;
    private final AtomicLong sequence = new AtomicLong();

    public WeixinPayGateway(WeixinMerchantPresence presence, PaymentIntentStore intents, EgzosnWeixinPreorder client,
                            WeixinPayerIdentity identity) {
        this.identity = identity;
        this.checkout = new WeixinCheckout(presence, intents, client,
                (targetType, targetId, amountFen, notifyKey) -> false, this::nextOutTradeNo);
    }

    public Map<String, Object> preorder(long uid, long shopId, String targetType, String targetId, int amountFen,
                                        String from, String subject) {
        String detailsId = WeixinPayGate.detailsIdOf(from);
        String openid = null;
        if (WeixinPayGate.jsapi(detailsId)) {
            openid = identity.openid(uid, detailsId);
        }
        return checkout.preorder(new WeixinCheckout.Request(uid, shopId, targetType, targetId, amountFen, from,
                subject, openid));
    }

    private String nextOutTradeNo() {
        String value = "W" + Long.toUnsignedString(System.nanoTime(), 36)
                + Long.toUnsignedString(sequence.incrementAndGet(), 36);
        if (value.length() > 32) {
            value = value.substring(0, 32);
        }
        return value;
    }

}
