package co.yixiang.yshop.module.pay.service.weixin;

import co.yixiang.yshop.framework.common.order.WeixinCheckout;
import co.yixiang.yshop.framework.common.order.WeixinPayGate;
import co.yixiang.yshop.framework.tenant.core.aop.TenantIgnore;
import co.yixiang.yshop.module.pay.weixin.WeixinNotifyAcceptor;
import co.yixiang.yshop.module.pay.weixin.WeixinPayerIdentity;
import co.yixiang.yshop.module.pay.weixin.WeixinSettlement;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 一个微信网关。预下单和通知都走这里。
 */
@Service
public class WeixinPayGateway implements WeixinNotifyAcceptor {

    private final WeixinCheckout checkout;
    private final WeixinPayerIdentity identity;
    private final AtomicLong sequence = new AtomicLong();

    public WeixinPayGateway(WeixinMerchantPresence presence, PaymentIntentStore intents, EgzosnWeixinPreorder client,
                            List<WeixinSettlement> settlements, WeixinPayerIdentity identity) {
        this.identity = identity;
        this.checkout = new WeixinCheckout(presence, intents, client,
                (targetType, targetId, amountFen, notifyKey) -> {
                    for (WeixinSettlement settlement : settlements) {
                        if (settlement.supports(targetType)) {
                            return settlement.reconcile(targetId, amountFen, notifyKey);
                        }
                    }
                    return false;
                }, this::nextOutTradeNo);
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

    @Override
    @TenantIgnore
    public boolean accept(String callbackDetailsId, boolean signatureValid, boolean resultSuccess, String outTradeNo,
                          String transactionId, int amountFen) {
        return checkout.accept(callbackDetailsId, new WeixinCheckout.Notice(signatureValid, resultSuccess, outTradeNo,
                transactionId, amountFen));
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
