package co.yixiang.yshop.module.pay.service.weixin;

import co.yixiang.yshop.framework.common.order.WeixinCheckout;
import co.yixiang.yshop.framework.tenant.core.aop.TenantIgnore;
import co.yixiang.yshop.module.pay.weixin.WeixinNotifyAcceptor;
import co.yixiang.yshop.module.pay.weixin.WeixinSettlement;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/**
 * 微信通知入账。不依赖统一下单，也不依赖 PayServiceManager。
 * egzosn 在创建 PayServiceManager 时就要拿到回调处理器；处理器若再要求那个 manager，启动会成环。
 * 对账对象到通知真正到来时才取，避免把预下单网关拉回这条创建链。
 */
@Service
public class WeixinNotifyService implements WeixinNotifyAcceptor {

    private final WeixinCheckout checkout;

    public WeixinNotifyService(WeixinMerchantPresence presence, PaymentIntentStore intents,
                               ObjectProvider<WeixinSettlement> settlements) {
        this.checkout = new WeixinCheckout(presence, intents, (detailsId, wayTrade, subject, amountFen, outTradeNo, openid) -> {
            throw new IllegalStateException("preorder");
        }, (targetType, targetId, amountFen, notifyKey) -> {
            for (WeixinSettlement settlement : settlements.orderedStream().toList()) {
                if (settlement.supports(targetType)) {
                    return settlement.reconcile(targetId, amountFen, notifyKey);
                }
            }
            return false;
        }, () -> {
            throw new IllegalStateException("preorder");
        });
    }

    @Override
    @TenantIgnore
    public boolean accept(String callbackDetailsId, boolean signatureValid, boolean resultSuccess, String outTradeNo,
                          String transactionId, int amountFen) {
        return checkout.accept(callbackDetailsId, new WeixinCheckout.Notice(signatureValid, resultSuccess, outTradeNo,
                transactionId, amountFen));
    }

}
